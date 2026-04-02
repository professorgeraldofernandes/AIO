package br.com.dmakerlabs.aio.analog.data

import android.app.Application
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import android.os.Build
import com.hoho.android.usbserial.driver.UsbSerialDriver
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import kotlin.coroutines.resume

data class UsbSerialDeviceOption(
    val deviceId: Int,
    val label: String,
)

data class UsbSerialReadResult(
    val device: UsbSerialDeviceOption,
    val payloadText: String,
)

class UsbSerialAnalogClient(
    private val application: Application,
) {
    private val usbManager = application.getSystemService(Context.USB_SERVICE) as UsbManager
    private val serialProber = UsbSerialProber.getDefaultProber()
    private val readMutex = Mutex()
    private val permissionAction = "${application.packageName}.USB_SERIAL_PERMISSION"

    private var permissionReceiverRegistered = false
    private var permissionContinuation: CancellableContinuation<Boolean>? = null
    private var permissionDeviceId: Int? = null

    private var activeDriver: UsbSerialDriver? = null
    private var activeConnection: UsbDeviceConnection? = null
    private var activePort: UsbSerialPort? = null
    private var activeDeviceOption: UsbSerialDeviceOption? = null

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != permissionAction) return

            val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
            val continuation = permissionContinuation
            val expectedDeviceId = permissionDeviceId

            if (continuation != null && (expectedDeviceId == null || device?.deviceId == expectedDeviceId)) {
                permissionContinuation = null
                permissionDeviceId = null
                continuation.resume(granted)
            }
        }
    }

    init {
        registerPermissionReceiver()
    }

    fun scanDevices(): List<UsbSerialDeviceOption> =
        serialProber.findAllDrivers(usbManager)
            .map { it.toDeviceOption() }
            .sortedBy { it.label }

    fun currentDeviceOption(): UsbSerialDeviceOption? = activeDeviceOption

    suspend fun readAnalogSample(
        preferredDeviceId: Int?,
        baudRate: Int,
        pin: String,
    ): UsbSerialReadResult = readMutex.withLock {
        val driver = selectDriver(preferredDeviceId)
            ?: throw IOException("Nenhum dispositivo serial USB OTG compatível foi detectado.")

        ensureConnected(
            driver = driver,
            baudRate = baudRate,
        )

        val port = activePort ?: throw IOException("Porta serial USB indisponível.")
        discardPendingInput(port)

        val requestCommand = "READ ${pin.trim()}\n"
        port.write(requestCommand.toByteArray(StandardCharsets.UTF_8), WRITE_TIMEOUT_MS)

        val payloadText = readLine(port)
        UsbSerialReadResult(
            device = activeDeviceOption ?: driver.toDeviceOption(),
            payloadText = payloadText,
        )
    }

    fun close() {
        closeInternal()
    }

    fun release() {
        closeInternal()
        unregisterPermissionReceiver()
    }

    private fun selectDriver(preferredDeviceId: Int?): UsbSerialDriver? {
        val drivers = serialProber.findAllDrivers(usbManager)
        return preferredDeviceId
            ?.let { selectedId -> drivers.firstOrNull { it.device.deviceId == selectedId } }
            ?: drivers.firstOrNull()
    }

    private suspend fun ensureConnected(
        driver: UsbSerialDriver,
        baudRate: Int,
    ) {
        val currentDeviceId = activeDriver?.device?.deviceId
        if (activePort != null && currentDeviceId == driver.device.deviceId) {
            return
        }

        closeInternal()

        if (!usbManager.hasPermission(driver.device)) {
            val granted = requestPermission(driver.device)
            if (!granted) {
                throw IOException("Permissão USB OTG negada para ${driver.toDeviceOption().label}.")
            }
        }

        val connection = usbManager.openDevice(driver.device)
            ?: throw IOException("Não foi possível abrir o dispositivo USB. Verifique o cabo OTG e a autorização USB.")
        val port = driver.ports.firstOrNull()
            ?: throw IOException("O dispositivo USB detectado não expôs uma porta serial utilizável.")

        try {
            port.open(connection)
            port.setParameters(
                baudRate.coerceAtLeast(MIN_BAUD_RATE),
                8,
                UsbSerialPort.STOPBITS_1,
                UsbSerialPort.PARITY_NONE,
            )
            runCatching { port.dtr = true }
            runCatching { port.rts = true }
        } catch (error: Throwable) {
            runCatching { port.close() }
            connection.close()
            throw IOException(error.message ?: "Falha ao inicializar a porta serial USB.", error)
        }

        activeDriver = driver
        activeConnection = connection
        activePort = port
        activeDeviceOption = driver.toDeviceOption()

        delay(DEVICE_BOOT_DELAY_MS)
        discardPendingInput(port)
    }

    private suspend fun requestPermission(device: UsbDevice): Boolean = suspendCancellableCoroutine { continuation ->
        permissionContinuation?.cancel()
        permissionContinuation = continuation
        permissionDeviceId = device.deviceId

        val intent = Intent(permissionAction).setPackage(application.packageName)
        val permissionIntent = PendingIntent.getBroadcast(
            application,
            device.deviceId,
            intent,
            pendingIntentFlags(),
        )

        continuation.invokeOnCancellation {
            if (permissionDeviceId == device.deviceId) {
                permissionContinuation = null
                permissionDeviceId = null
            }
        }

        usbManager.requestPermission(device, permissionIntent)
    }

    private fun readLine(port: UsbSerialPort): String {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(256)
        val deadline = System.currentTimeMillis() + READ_TIMEOUT_MS.toLong()

        while (System.currentTimeMillis() < deadline) {
            val remaining = (deadline - System.currentTimeMillis()).toInt().coerceAtLeast(80)
            val bytesRead = try {
                port.read(chunk, remaining.coerceAtMost(250))
            } catch (_: SocketTimeoutException) {
                0
            } catch (error: IOException) {
                if (buffer.size() > 0) break
                throw error
            }

            if (bytesRead <= 0) {
                continue
            }

            buffer.write(chunk, 0, bytesRead)
            val text = buffer.toString(StandardCharsets.UTF_8.name())
            if (text.contains('\n') || text.contains('\r')) {
                return text
                    .lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.isNotBlank() }
                    ?: throw IOException("O dispositivo serial respondeu apenas com quebra de linha vazia.")
            }

            if (buffer.size() >= MAX_BUFFER_SIZE) {
                break
            }
        }

        val partial = buffer.toString(StandardCharsets.UTF_8.name()).trim()
        if (partial.isNotBlank()) {
            return partial
        }

        throw SocketTimeoutException("Tempo esgotado aguardando resposta do dispositivo serial OTG.")
    }

    private fun discardPendingInput(port: UsbSerialPort) {
        val drainBuffer = ByteArray(128)
        repeat(4) {
            val bytesRead = try {
                port.read(drainBuffer, DRAIN_TIMEOUT_MS)
            } catch (_: IOException) {
                0
            }
            if (bytesRead <= 0) {
                return
            }
        }
    }

    private fun closeInternal() {
        runCatching { activePort?.close() }
        runCatching { activeConnection?.close() }
        activePort = null
        activeConnection = null
        activeDriver = null
        activeDeviceOption = null
    }

    private fun registerPermissionReceiver() {
        if (permissionReceiverRegistered) return

        val filter = IntentFilter(permissionAction)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            application.registerReceiver(permissionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            application.registerReceiver(permissionReceiver, filter)
        }
        permissionReceiverRegistered = true
    }

    private fun unregisterPermissionReceiver() {
        if (!permissionReceiverRegistered) return

        runCatching { application.unregisterReceiver(permissionReceiver) }
        permissionReceiverRegistered = false
    }

    private fun pendingIntentFlags(): Int {
        val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        return PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
    }

    private fun UsbSerialDriver.toDeviceOption(): UsbSerialDeviceOption {
        val baseName = buildString {
            val manufacturer = device.manufacturerName?.trim().orEmpty()
            val product = device.productName?.trim().orEmpty()
            when {
                manufacturer.isNotBlank() && product.isNotBlank() -> append("$manufacturer $product")
                product.isNotBlank() -> append(product)
                manufacturer.isNotBlank() -> append(manufacturer)
                else -> append("Dispositivo USB Serial")
            }
        }

        val bridgeChip = device.bridgeChipName()
        val targetHint = device.targetHint()
        val vendorHex = device.vendorId.toString(16).uppercase().padStart(4, '0')
        val productHex = device.productId.toString(16).uppercase().padStart(4, '0')
        val descriptorParts = listOfNotNull(
            bridgeChip?.takeIf { !baseName.contains(it, ignoreCase = true) },
            targetHint?.takeIf { !baseName.contains(it, ignoreCase = true) },
        )

        val descriptor = if (descriptorParts.isNotEmpty()) {
            " • ${descriptorParts.joinToString(" • ")}"
        } else {
            ""
        }

        return UsbSerialDeviceOption(
            deviceId = device.deviceId,
            label = "$baseName$descriptor • VID:$vendorHex PID:$productHex • ${ports.size} porta(s)",
        )
    }

    private fun UsbDevice.bridgeChipName(): String? = when (vendorId) {
        0x10C4 -> "CP210x"
        0x1A86 -> "CH34x"
        0x0403 -> "FTDI"
        0x067B -> "Prolific"
        0x303A -> "USB nativo Espressif"
        else -> null
    }

    private fun UsbDevice.targetHint(): String? {
        val combinedText = listOfNotNull(manufacturerName, productName)
            .joinToString(" ")
            .lowercase()

        return when {
            combinedText.contains("esp32") -> "ESP32"
            combinedText.contains("esp8266") -> "ESP8266"
            combinedText.contains("arduino") -> "Arduino"
            vendorId == 0x303A -> "ESP32"
            else -> null
        }
    }

    private companion object {
        const val MIN_BAUD_RATE = 1_200
        const val WRITE_TIMEOUT_MS = 1_000
        const val READ_TIMEOUT_MS = 2_000
        const val DRAIN_TIMEOUT_MS = 80
        const val MAX_BUFFER_SIZE = 8_192
        const val DEVICE_BOOT_DELAY_MS = 1_400L
    }
}
