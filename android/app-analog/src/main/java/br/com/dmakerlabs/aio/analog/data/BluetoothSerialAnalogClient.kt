package br.com.dmakerlabs.aio.analog.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.util.UUID

private val SERIAL_PORT_PROFILE_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

data class BluetoothDeviceOption(
    val address: String,
    val label: String,
)

data class BluetoothReadResult(
    val device: BluetoothDeviceOption,
    val payloadText: String,
)

class BluetoothSerialAnalogClient(
    private val application: Application,
) {
    private val bluetoothManager = application.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val readMutex = Mutex()

    private var activeSocket: BluetoothSocket? = null
    private var activeDeviceOption: BluetoothDeviceOption? = null

    private val adapter = bluetoothManager.adapter

    fun isSupported(): Boolean = adapter != null

    fun isEnabled(): Boolean {
        if (!isSupported()) {
            return false
        }
        if (requiresRuntimePermission()) {
            return false
        }
        return runCatching { adapter?.isEnabled == true }.getOrDefault(false)
    }

    fun requiresRuntimePermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(application, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED

    fun currentDeviceOption(): BluetoothDeviceOption? = activeDeviceOption

    @SuppressLint("MissingPermission")
    fun bondedDevices(): List<BluetoothDeviceOption> {
        ensureSupported()
        ensureEnabled()
        ensurePermission()

        return adapter?.bondedDevices
            ?.map { it.toDeviceOption() }
            ?.sortedBy { it.label }
            .orEmpty()
    }

    suspend fun readAnalogSample(
        preferredAddress: String?,
        pin: String,
    ): BluetoothReadResult = readMutex.withLock {
        val device = selectDevice(preferredAddress)
            ?: throw IOException("Nenhum dispositivo Bluetooth Classic pareado foi encontrado.")

        ensureConnected(device)

        val socket = activeSocket ?: throw IOException("Socket Bluetooth indisponível.")
        val input = socket.inputStream
        val output = socket.outputStream

        discardPendingInput(input)

        val requestCommand = "READ ${pin.trim()}\n"
        output.write(requestCommand.toByteArray(StandardCharsets.UTF_8))
        output.flush()

        val payloadText = readLine(input)
        BluetoothReadResult(
            device = activeDeviceOption ?: device.toDeviceOption(),
            payloadText = payloadText,
        )
    }

    fun close() {
        runCatching { activeSocket?.close() }
        activeSocket = null
        activeDeviceOption = null
    }

    fun release() {
        close()
    }

    @SuppressLint("MissingPermission")
    private fun selectDevice(preferredAddress: String?): BluetoothDevice? {
        ensureSupported()
        ensureEnabled()
        ensurePermission()

        val devices = adapter?.bondedDevices.orEmpty()
        return preferredAddress
            ?.takeIf { it.isNotBlank() }
            ?.let { selectedAddress -> devices.firstOrNull { it.address.equals(selectedAddress, ignoreCase = true) } }
            ?: devices.firstOrNull()
    }

    @SuppressLint("MissingPermission")
    private fun ensureConnected(device: BluetoothDevice) {
        val currentAddress = activeDeviceOption?.address
        if (activeSocket?.isConnected == true && currentAddress.equals(device.address, ignoreCase = true)) {
            return
        }

        close()
        ensureSupported()
        ensureEnabled()
        ensurePermission()

        val socket = try {
            device.createRfcommSocketToServiceRecord(SERIAL_PORT_PROFILE_UUID).also { it.connect() }
        } catch (secureError: IOException) {
            runCatching { activeSocket?.close() }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.GINGERBREAD_MR1) {
                device.createInsecureRfcommSocketToServiceRecord(SERIAL_PORT_PROFILE_UUID).also { insecureSocket ->
                    try {
                        insecureSocket.connect()
                    } catch (insecureError: IOException) {
                        runCatching { insecureSocket.close() }
                        throw IOException(
                            insecureError.message ?: secureError.message ?: "Falha ao conectar ao dispositivo Bluetooth.",
                            insecureError,
                        )
                    }
                }
            } else {
                throw IOException(secureError.message ?: "Falha ao conectar ao dispositivo Bluetooth.", secureError)
            }
        }

        activeSocket = socket
        activeDeviceOption = device.toDeviceOption()
    }

    private fun readLine(input: InputStream): String {
        val buffer = ByteArrayOutputStream()
        val deadline = System.currentTimeMillis() + READ_TIMEOUT_MS

        while (System.currentTimeMillis() < deadline) {
            val availableBytes = try {
                input.available()
            } catch (error: IOException) {
                if (buffer.size() > 0) break
                throw error
            }

            if (availableBytes > 0) {
                val chunk = ByteArray(minOf(availableBytes, 256))
                val bytesRead = input.read(chunk)
                if (bytesRead > 0) {
                    buffer.write(chunk, 0, bytesRead)
                    val text = buffer.toString(StandardCharsets.UTF_8.name())
                    if (text.contains('\n') || text.contains('\r')) {
                        return text
                            .lineSequence()
                            .map { it.trim() }
                            .firstOrNull { it.isNotBlank() }
                            ?: throw IOException("O dispositivo Bluetooth respondeu apenas com quebra de linha vazia.")
                    }
                }
            } else {
                Thread.sleep(POLL_INTERVAL_MS)
            }
        }

        val partial = buffer.toString(StandardCharsets.UTF_8.name()).trim()
        if (partial.isNotBlank()) {
            return partial
        }

        throw SocketTimeoutException("Tempo esgotado aguardando resposta do dispositivo Bluetooth.")
    }

    private fun discardPendingInput(input: InputStream) {
        val drainBuffer = ByteArray(256)
        repeat(4) {
            val availableBytes = try {
                input.available()
            } catch (_: IOException) {
                0
            }
            if (availableBytes <= 0) {
                return
            }
            runCatching { input.read(drainBuffer, 0, minOf(availableBytes, drainBuffer.size)) }
        }
    }

    private fun ensureSupported() {
        if (!isSupported()) {
            throw UnsupportedOperationException("Bluetooth Classic não é suportado neste celular.")
        }
    }

    private fun ensureEnabled() {
        if (!isEnabled()) {
            throw IllegalStateException("Ative o Bluetooth do celular para continuar.")
        }
    }

    private fun ensurePermission() {
        if (requiresRuntimePermission()) {
            throw SecurityException("Permissão Bluetooth não concedida.")
        }
    }

    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.toDeviceOption(): BluetoothDeviceOption {
        val safeName = name?.trim().takeUnless { it.isNullOrBlank() } ?: "Dispositivo sem nome"
        return BluetoothDeviceOption(
            address = address,
            label = "$safeName • $address",
        )
    }

    private companion object {
        const val READ_TIMEOUT_MS = 2_500L
        const val POLL_INTERVAL_MS = 40L
    }
}
