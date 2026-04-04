package br.com.dmakerlabs.aio.analog

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.dmakerlabs.aio.analog.data.BluetoothDeviceOption
import br.com.dmakerlabs.aio.analog.data.BluetoothSerialAnalogClient
import br.com.dmakerlabs.aio.analog.data.UsbSerialAnalogClient
import br.com.dmakerlabs.aio.analog.data.UsbSerialDeviceOption
import br.com.dmakerlabs.aio.analog.data.WifiHttpAnalogClient
import br.com.dmakerlabs.aio.protocol.AioRealtimeBridge
import br.com.dmakerlabs.aio.protocol.AnalogSample
import br.com.dmakerlabs.aio.protocol.AnalogSensorProfile
import br.com.dmakerlabs.aio.protocol.CalibrationMath
import br.com.dmakerlabs.aio.protocol.CalibrationMode
import br.com.dmakerlabs.aio.protocol.CalibrationPoint
import br.com.dmakerlabs.aio.protocol.CalibrationProfile
import br.com.dmakerlabs.aio.protocol.CalibrationSignal
import br.com.dmakerlabs.aio.protocol.CommunicationMode
import br.com.dmakerlabs.aio.protocol.HardwareProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AnalogViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val bluetoothSerialAnalogClient = BluetoothSerialAnalogClient(application)
    private val usbSerialAnalogClient = UsbSerialAnalogClient(application)
    private val preferences = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(AnalogUiState())
    val uiState: StateFlow<AnalogUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var connectJob: Job? = null

    init {
        val state = _uiState.value
        val calibrationProfiles = loadCalibrationProfiles()
        _uiState.value = state.copy(
            calibrationProfiles = calibrationProfiles,
            sample = applyCalibrationToSample(
                sample = buildSample(
                    profile = state.hardwareProfile,
                    deviceId = state.deviceId,
                    engMin = state.engMin,
                    engMax = state.engMax,
                    engUnit = state.engUnit,
                ),
                calibrationProfiles = calibrationProfiles,
            ),
        )
        refreshBluetoothDevices(logResult = false)
        refreshUsbDevices(logResult = false)
    }

    fun selectTab(tab: AnalogTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectHardware(profile: HardwareProfile) {
        _uiState.update { state ->
            val nextDeviceId = defaultDeviceId(profile)
            state.copy(
                hardwareProfile = profile,
                deviceId = nextDeviceId,
                sample = applyCalibrationToSample(
                    sample = buildSample(
                        profile = profile,
                        deviceId = nextDeviceId,
                        engMin = state.engMin,
                        engMax = state.engMax,
                        engUnit = state.engUnit,
                    ),
                    calibrationProfiles = state.calibrationProfiles,
                ),
                logs = appendLog(state.logs, "Hardware selecionado: ${profile.displayName}"),
            )
        }
    }

    fun selectSensorProfile(profile: AnalogSensorProfile) {
        _uiState.update { state ->
            state.copy(
                selectedSensorProfile = profile,
                logs = appendLog(state.logs, "Sensor selecionado: ${profile.displayName}"),
            )
        }
    }
    fun selectCommunication(mode: CommunicationMode) {
        val previousMode = _uiState.value.communicationMode
        if (previousMode != mode) {
            closeActiveTransport(previousMode)
        }

        _uiState.update { state ->
            state.copy(
                communicationMode = mode,
                endpointUrl = when (mode) {
                    CommunicationMode.WIFI_HTTP -> defaultEndpoint(mode)
                    CommunicationMode.BLUETOOTH_CLASSIC -> state.selectedBluetoothAddress?.let(::bluetoothEndpoint) ?: defaultEndpoint(mode)
                    CommunicationMode.USB_SERIAL_OTG -> defaultEndpoint(mode)
                },
                logs = appendLog(state.logs, "Modo de comunicação: ${mode.displayName}"),
            )
        }

        when (mode) {
            CommunicationMode.WIFI_HTTP -> Unit
            CommunicationMode.BLUETOOTH_CLASSIC -> refreshBluetoothDevices(logResult = true)
            CommunicationMode.USB_SERIAL_OTG -> refreshUsbDevices(logResult = true)
        }
    }
    fun selectAnalogPin(pin: String) {
        _uiState.update { state ->
            state.copy(
                sample = applyCalibrationToSample(
                    sample = state.sample.copy(pin = pin),
                    calibrationProfiles = state.calibrationProfiles,
                ),
                logs = appendLog(state.logs, "Pino analógico selecionado: $pin"),
            )
        }
    }

    fun selectBluetoothDevice(option: BluetoothDeviceOption) {
        _uiState.update { state ->
            state.copy(
                selectedBluetoothAddress = option.address,
                bluetoothDeviceLabel = option.label,
                endpointUrl = bluetoothEndpoint(option.address),
                logs = appendLog(state.logs, "Dispositivo Bluetooth selecionado: ${option.label}"),
            )
        }
    }

    fun selectUsbDevice(option: UsbSerialDeviceOption) {
        _uiState.update { state ->
            state.copy(
                selectedUsbDeviceId = option.deviceId,
                usbDeviceLabel = option.label,
                logs = appendLog(state.logs, "Dispositivo USB selecionado: ${option.label}"),
            )
        }
    }

    fun isBluetoothSupported(): Boolean = bluetoothSerialAnalogClient.isSupported()

    fun isBluetoothPermissionRequired(): Boolean =
        _uiState.value.communicationMode == CommunicationMode.BLUETOOTH_CLASSIC &&
            bluetoothSerialAnalogClient.requiresRuntimePermission()

    fun isBluetoothEnableRequired(): Boolean =
        _uiState.value.communicationMode == CommunicationMode.BLUETOOTH_CLASSIC &&
            bluetoothSerialAnalogClient.isSupported() &&
            !bluetoothSerialAnalogClient.requiresRuntimePermission() &&
            !bluetoothSerialAnalogClient.isEnabled()

    fun onBluetoothPermissionDenied() {
        _uiState.update {
            it.copy(logs = appendLog(it.logs, "Permissão Bluetooth negada pelo Android."))
        }
        refreshBluetoothDevices(logResult = false)
    }

    fun onBluetoothEnableCancelled() {
        _uiState.update {
            it.copy(logs = appendLog(it.logs, "Ativação do Bluetooth cancelada pelo usuário."))
        }
        refreshBluetoothDevices(logResult = false)
    }

    fun updateDeviceId(value: String) {
        _uiState.update { state ->
            val safeValue = value.ifBlank { defaultDeviceId(state.hardwareProfile) }
            state.copy(
                deviceId = safeValue,
                sample = applyCalibrationToSample(
                    sample = state.sample.copy(deviceId = safeValue),
                    calibrationProfiles = state.calibrationProfiles,
                ),
            )
        }
    }

    fun updateEndpointUrl(value: String) {
        _uiState.update { it.copy(endpointUrl = value) }
    }

    fun updateSerialBaudRate(value: String) {
        val normalized = value.filter(Char::isDigit).take(7)
        _uiState.update {
            it.copy(serialBaudRate = normalized.ifBlank { DEFAULT_SERIAL_BAUD.toString() })
        }
    }

    fun selectCalibrationSignal(signal: CalibrationSignal) {
        _uiState.update { state ->
            state.copy(
                calibrationSignal = signal,
                calibrationReferenceInput = "",
                calibrationCapturePoints = emptyList(),
                logs = appendLog(state.logs, "Calibração pronta para ${signal.displayName.lowercase()}."),
            )
        }
    }

    fun selectCalibrationMode(mode: CalibrationMode) {
        _uiState.update { state ->
            state.copy(
                calibrationMode = mode,
                calibrationCapturePoints = emptyList(),
                logs = appendLog(state.logs, "Método de calibração: ${mode.displayName}."),
            )
        }
    }

    fun updateCalibrationReferenceInput(value: String) {
        _uiState.update { it.copy(calibrationReferenceInput = value.replace(',', '.')) }
    }

    fun addCalibrationPoint() {
        _uiState.update { state ->
            val reference = state.calibrationReferenceInput.toDoubleOrNull()
                ?: return@update state.copy(
                    logs = appendLog(state.logs, "Digite a referência real antes de capturar."),
                )
            val measured = state.sample.rawValueFor(state.calibrationSignal)
                ?: state.sample.calibratedValueFor(state.calibrationSignal)
                ?: return@update state.copy(
                    logs = appendLog(state.logs, "Não há leitura válida para capturar o ponto."),
                )
            val nextPoint = CalibrationPoint(measured = measured, reference = reference)
            val nextPoints = when (state.calibrationMode) {
                CalibrationMode.TWO_POINT -> (state.calibrationCapturePoints + nextPoint).takeLast(2)
                CalibrationMode.LINEAR_REGRESSION -> (state.calibrationCapturePoints + nextPoint).takeLast(12)
            }
            state.copy(
                calibrationReferenceInput = "",
                calibrationCapturePoints = nextPoints,
                logs = appendLog(state.logs, "Ponto ${nextPoints.size} capturado: bruto ${measured} -> ref ${reference}."),
            )
        }
    }

    fun clearCalibrationPoints() {
        _uiState.update { state ->
            state.copy(
                calibrationReferenceInput = "",
                calibrationCapturePoints = emptyList(),
                logs = appendLog(state.logs, "Pontos de calibração limpos."),
            )
        }
    }

    fun applyCalibrationForSelectedSignal() {
        val state = _uiState.value
        val rawSample = uncalibratedSample(state.sample)
        val profile = runCatching {
            CalibrationMath.fit(
                sample = rawSample,
                signal = state.calibrationSignal,
                mode = state.calibrationMode,
                points = state.calibrationCapturePoints,
            )
        }.getOrElse { error ->
            _uiState.update {
                it.copy(logs = appendLog(it.logs, "Falha na calibração: ${error.userMessage()}"))
            }
            return
        }
        val nextProfiles = replaceCalibrationProfile(state.calibrationProfiles, profile)
        saveCalibrationProfiles(nextProfiles)
        _uiState.update {
            it.copy(
                calibrationProfiles = nextProfiles,
                calibrationCapturePoints = emptyList(),
                calibrationReferenceInput = "",
                sample = applyCalibrationToSample(rawSample, nextProfiles),
                logs = appendLog(it.logs, "Calibração aplicada em ${profile.signal.displayName.lowercase()}."),
            )
        }
    }

    fun removeCalibrationForSelectedSignal() {
        val state = _uiState.value
        val rawSample = uncalibratedSample(state.sample)
        val nextProfiles = state.calibrationProfiles.filterNot {
            it.signal == state.calibrationSignal && it.matches(rawSample)
        }
        saveCalibrationProfiles(nextProfiles)
        _uiState.update {
            it.copy(
                calibrationProfiles = nextProfiles,
                calibrationCapturePoints = emptyList(),
                calibrationReferenceInput = "",
                sample = applyCalibrationToSample(rawSample, nextProfiles),
                logs = appendLog(it.logs, "Calibração removida do sinal selecionado."),
            )
        }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun connect() {
        val state = _uiState.value
        if (state.connectionState == ConnectionState.CONNECTING || state.connectionState == ConnectionState.CONNECTED) {
            return
        }

        connectJob?.cancel()
        pollingJob?.cancel()
        _uiState.update {
            it.copy(
                connectionState = ConnectionState.CONNECTING,
                isConnected = false,
                isReading = false,
                logs = appendLog(it.logs, "Tentando conexão com ${it.hardwareProfile.displayName}..."),
            )
        }

        connectJob = viewModelScope.launch {
            try {
                when (_uiState.value.communicationMode) {
                    CommunicationMode.WIFI_HTTP -> Unit
                    CommunicationMode.BLUETOOTH_CLASSIC -> {
                        requireBluetoothReady()
                        val devices = refreshBluetoothDevices(logResult = true)
                        if (devices.isEmpty()) {
                            throw IllegalStateException(
                                "Nenhum dispositivo Bluetooth Classic pareado foi encontrado. Pareie um HC-05, HC-06, ESP32 Bluetooth Serial ou ponte equivalente nas configurações do Android e tente novamente.",
                            )
                        }
                    }
                    CommunicationMode.USB_SERIAL_OTG -> {
                        val devices = refreshUsbDevices(logResult = true)
                        if (devices.isEmpty()) {
                            throw IllegalStateException(
                                "Nenhum dispositivo USB serial OTG compatível foi detectado. Conecte o ESP32, ESP8266, Arduino Nano, Uno ou Mega ao cabo OTG e tente novamente.",
                            )
                        }
                    }
                }

                val sample = readCurrentSample(_uiState.value)
                syncBluetoothDeviceMetadata()
                syncUsbDeviceMetadata()
                _uiState.update { stateAfterRead ->
                    stateAfterRead.copy(
                        connectionState = ConnectionState.CONNECTED,
                        isConnected = true,
                        isReading = true,
                        sample = sample,
                        logs = appendLog(stateAfterRead.logs, "Conectado via ${stateAfterRead.communicationMode.displayName}."),
                    )
                }
                publishLiveSample(sample)
                startPolling()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                closeActiveTransport(_uiState.value.communicationMode)
                _uiState.update {
                    it.copy(
                        connectionState = ConnectionState.DISCONNECTED,
                        isConnected = false,
                        isReading = false,
                        logs = appendLog(it.logs, "Falha na conexão: ${error.userMessage()}"),
                    )
                }
            }
        }
    }

    fun disconnect() {
        connectJob?.cancel()
        stopReading()
        closeActiveTransport(_uiState.value.communicationMode)
        _uiState.update {
            it.copy(
                connectionState = ConnectionState.DISCONNECTED,
                isConnected = false,
                logs = appendLog(it.logs, "Conexão encerrada."),
            )
        }
    }

    fun refreshNow() {
        viewModelScope.launch {
            try {
                val snapshot = _uiState.value
                when (snapshot.communicationMode) {
                    CommunicationMode.WIFI_HTTP -> Unit
                    CommunicationMode.BLUETOOTH_CLASSIC -> {
                        requireBluetoothReady()
                        if (!snapshot.isConnected) {
                            val devices = refreshBluetoothDevices(logResult = true)
                            if (devices.isEmpty()) {
                                return@launch
                            }
                        }
                    }
                    CommunicationMode.USB_SERIAL_OTG -> {
                        if (!snapshot.isConnected) {
                            val devices = refreshUsbDevices(logResult = true)
                            if (devices.isEmpty()) {
                                return@launch
                            }
                        }
                    }
                }

                val sample = readCurrentSample(_uiState.value)
                syncBluetoothDeviceMetadata()
                syncUsbDeviceMetadata()
                _uiState.update { state ->
                    state.copy(
                        sample = sample,
                        logs = appendLog(state.logs, "Leitura atualizada manualmente."),
                    )
                }
                publishLiveSample(sample)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(logs = appendLog(it.logs, "Falha na leitura manual: ${error.userMessage()}"))
                }
            }
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                val currentState = _uiState.value
                if (!currentState.isConnected) break

                try {
                    val sample = readCurrentSample(currentState)
                    syncBluetoothDeviceMetadata()
                    syncUsbDeviceMetadata()
                    _uiState.update {
                        it.copy(
                            sample = sample,
                            isReading = true,
                        )
                    }
                    publishLiveSample(sample)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Throwable) {
                    closeActiveTransport(_uiState.value.communicationMode)
                    _uiState.update {
                        it.copy(
                            connectionState = ConnectionState.DISCONNECTED,
                            isConnected = false,
                            isReading = false,
                            logs = appendLog(it.logs, "Leitura interrompida: ${error.userMessage()}"),
                        )
                    }
                    break
                }
            }
        }
    }

    fun stopReading() {
        pollingJob?.cancel()
        pollingJob = null
        _uiState.update { it.copy(isReading = false) }
    }

    fun buildSharePayload(): String {
        val state = _uiState.value
        return buildString {
            appendLine("AIO - Entrada/Saída Analógica")
            appendLine("Hardware: ${state.hardwareProfile.displayName}")
            appendLine("Comunicação: ${state.communicationMode.displayName}")
            appendLine("Sensor: ${state.selectedSensorProfile.displayName}")
            appendLine("ID do dispositivo: ${state.deviceId}")
            appendLine("Pino: ${state.sample.pin}")
            appendLine("Status: ${state.connectionState.label}")
            currentCalibrationProfile(state)?.let { profile ->
                appendLine("Calibração: ${profile.signal.displayName} • ${profile.mode.displayName}")
                appendLine("Ganho/offset: ${profile.gain} / ${profile.offset}")
            }
            when (state.communicationMode) {
                CommunicationMode.WIFI_HTTP -> appendLine("Endpoint: ${state.endpointUrl}")
                CommunicationMode.BLUETOOTH_CLASSIC -> {
                    appendLine("Dispositivo Bluetooth: ${state.bluetoothDeviceLabel}")
                    appendLine("Canal Bluetooth: ${state.endpointUrl}")
                    appendLine("Sessão: Bluetooth Classic SPP")
                }
                CommunicationMode.USB_SERIAL_OTG -> {
                    appendLine("Canal USB OTG: ${state.usbDeviceLabel}")
                    appendLine("Taxa serial: ${serialBaudRateValue(state)} baud")
                }
            }
            appendLine()
            append(state.sample.toJsonString())
        }
    }

    private suspend fun readCurrentSample(state: AnalogUiState): AnalogSample = when (state.communicationMode) {
        CommunicationMode.WIFI_HTTP -> withContext(Dispatchers.IO) {
            val response = WifiHttpAnalogClient.read(state.endpointUrl)
            AnalogSample.fromTransportString(
                payloadText = response,
                fallback = fallbackSample(state),
                engMin = state.engMin,
                engMax = state.engMax,
                defaultUnit = state.engUnit,
            )
        }

        CommunicationMode.BLUETOOTH_CLASSIC -> {
            val readResult = withContext(Dispatchers.IO) {
                bluetoothSerialAnalogClient.readAnalogSample(
                    preferredAddress = state.selectedBluetoothAddress,
                    pin = state.sample.pin,
                )
            }
            syncBluetoothDeviceMetadata(readResult.device)
            AnalogSample.fromTransportString(
                payloadText = readResult.payloadText,
                fallback = fallbackSample(state),
                engMin = state.engMin,
                engMax = state.engMax,
                defaultUnit = state.engUnit,
            )
        }

        CommunicationMode.USB_SERIAL_OTG -> withContext(Dispatchers.IO) {
            val readResult = usbSerialAnalogClient.readAnalogSample(
                preferredDeviceId = state.selectedUsbDeviceId,
                baudRate = serialBaudRateValue(state),
                pin = state.sample.pin,
            )
            AnalogSample.fromTransportString(
                payloadText = readResult.payloadText,
                fallback = fallbackSample(state),
                engMin = state.engMin,
                engMax = state.engMax,
                defaultUnit = state.engUnit,
            )
        }
    }.applyingCalibration(state.calibrationProfiles)

    private fun fallbackSample(state: AnalogUiState): AnalogSample = uncalibratedSample(state.sample).copy(
        deviceId = state.deviceId,
        hardware = state.hardwareProfile.displayName,
        pin = state.sample.pin,
        adcMax = state.hardwareProfile.adcMax,
        vref = state.hardwareProfile.vref,
    )

    private fun buildSample(
        profile: HardwareProfile,
        deviceId: String,
        engMin: Double,
        engMax: Double,
        engUnit: String,
    ): AnalogSample = AnalogSample(
        deviceId = deviceId,
        hardware = profile.displayName,
        pin = profile.pins.first(),
        adc = profile.adcMax / 2,
        adcMax = profile.adcMax,
        vref = profile.vref,
        engUnit = engUnit,
        timestamp = System.currentTimeMillis(),
    ).normalized(
        engMin = engMin,
        engMax = engMax,
        defaultUnit = engUnit,
    )

    private fun requireBluetoothReady() {
        if (!bluetoothSerialAnalogClient.isSupported()) {
            throw UnsupportedOperationException("Bluetooth Classic não é suportado neste celular.")
        }
        if (bluetoothSerialAnalogClient.requiresRuntimePermission()) {
            throw SecurityException("Permita o acesso Bluetooth para listar e conectar aos dispositivos pareados.")
        }
        if (!bluetoothSerialAnalogClient.isEnabled()) {
            throw IllegalStateException("Ative o Bluetooth do celular para continuar.")
        }
    }

    private fun refreshBluetoothDevices(logResult: Boolean): List<BluetoothDeviceOption> {
        val bluetoothSupported = bluetoothSerialAnalogClient.isSupported()
        val permissionRequired = bluetoothSerialAnalogClient.requiresRuntimePermission()
        val bluetoothEnabled = bluetoothSerialAnalogClient.isEnabled()
        val devices = if (bluetoothSupported && !permissionRequired && bluetoothEnabled) {
            runCatching { bluetoothSerialAnalogClient.bondedDevices() }.getOrElse { emptyList() }
        } else {
            emptyList()
        }
        updateBluetoothCatalogState(
            devices = devices,
            logResult = logResult,
            bluetoothSupported = bluetoothSupported,
            permissionRequired = permissionRequired,
            bluetoothEnabled = bluetoothEnabled,
        )
        return devices
    }

    private fun updateBluetoothCatalogState(
        devices: List<BluetoothDeviceOption>,
        logResult: Boolean,
        bluetoothSupported: Boolean,
        permissionRequired: Boolean,
        bluetoothEnabled: Boolean,
    ) {
        _uiState.update { state ->
            val selected = devices.firstOrNull {
                it.address.equals(state.selectedBluetoothAddress, ignoreCase = true)
            } ?: devices.firstOrNull()
            val nextLogs = when {
                !logResult -> state.logs
                !bluetoothSupported -> appendLog(state.logs, "Bluetooth Classic não é suportado neste celular.")
                permissionRequired -> appendLog(state.logs, "Permita o acesso Bluetooth para listar os dispositivos pareados.")
                !bluetoothEnabled -> appendLog(state.logs, "Ative o Bluetooth do celular para listar os dispositivos pareados.")
                devices.isEmpty() -> appendLog(state.logs, "Nenhum dispositivo Bluetooth Classic pareado foi encontrado.")
                devices.size == 1 -> appendLog(state.logs, "Dispositivo Bluetooth pareado detectado: ${selected?.label.orEmpty()}")
                else -> appendLog(state.logs, "${devices.size} dispositivos Bluetooth pareados encontrados.")
            }
            val statusLabel = when {
                !bluetoothSupported -> "Bluetooth indisponível"
                permissionRequired -> "Permissão Bluetooth necessária"
                !bluetoothEnabled -> "Bluetooth desativado"
                selected != null -> selected.label
                else -> "Nenhum dispositivo pareado"
            }
            state.copy(
                bluetoothDeviceOptions = devices,
                selectedBluetoothAddress = selected?.address,
                bluetoothDeviceLabel = statusLabel,
                endpointUrl = if (state.communicationMode == CommunicationMode.BLUETOOTH_CLASSIC) {
                    selected?.address?.let(::bluetoothEndpoint) ?: defaultEndpoint(CommunicationMode.BLUETOOTH_CLASSIC)
                } else {
                    state.endpointUrl
                },
                logs = nextLogs,
            )
        }
    }

    private fun syncBluetoothDeviceMetadata(
        currentDevice: BluetoothDeviceOption? = bluetoothSerialAnalogClient.currentDeviceOption(),
    ) {
        val device = currentDevice ?: return
        _uiState.update { state ->
            if (state.communicationMode != CommunicationMode.BLUETOOTH_CLASSIC) {
                state
            } else {
                val mergedOptions = (state.bluetoothDeviceOptions + device)
                    .distinctBy { it.address }
                    .sortedBy { it.label }
                state.copy(
                    bluetoothDeviceOptions = mergedOptions,
                    selectedBluetoothAddress = device.address,
                    bluetoothDeviceLabel = device.label,
                    endpointUrl = bluetoothEndpoint(device.address),
                )
            }
        }
    }

    private fun refreshUsbDevices(logResult: Boolean): List<UsbSerialDeviceOption> {
        val devices = usbSerialAnalogClient.scanDevices()
        _uiState.update { state ->
            val selected = devices.firstOrNull { it.deviceId == state.selectedUsbDeviceId } ?: devices.firstOrNull()
            val nextLogs = when {
                !logResult -> state.logs
                devices.isEmpty() -> appendLog(state.logs, "Nenhum dispositivo USB serial OTG detectado.")
                devices.size == 1 -> appendLog(state.logs, "Dispositivo USB detectado: ${selected?.label.orEmpty()}")
                else -> appendLog(state.logs, "${devices.size} dispositivos USB serial OTG detectados.")
            }
            state.copy(
                usbDeviceOptions = devices,
                selectedUsbDeviceId = selected?.deviceId,
                usbDeviceLabel = selected?.label ?: "Nenhum dispositivo OTG detectado",
                logs = nextLogs,
            )
        }
        return devices
    }

    private fun syncUsbDeviceMetadata() {
        val currentDevice = usbSerialAnalogClient.currentDeviceOption() ?: return
        _uiState.update { state ->
            if (state.communicationMode != CommunicationMode.USB_SERIAL_OTG) {
                state
            } else {
                val mergedOptions = (state.usbDeviceOptions + currentDevice)
                    .distinctBy { it.deviceId }
                    .sortedBy { it.label }
                state.copy(
                    usbDeviceOptions = mergedOptions,
                    selectedUsbDeviceId = currentDevice.deviceId,
                    usbDeviceLabel = currentDevice.label,
                )
            }
        }
    }

    private fun serialBaudRateValue(state: AnalogUiState): Int =
        state.serialBaudRate.toIntOrNull()?.coerceIn(1_200, 2_000_000) ?: DEFAULT_SERIAL_BAUD

    private fun defaultDeviceId(profile: HardwareProfile): String =
        profile.displayName.uppercase().replace(" ", "_") + "_01"

    private fun defaultEndpoint(mode: CommunicationMode): String = when (mode) {
        CommunicationMode.WIFI_HTTP -> "http://192.168.4.1/read"
        CommunicationMode.BLUETOOTH_CLASSIC -> "bt://paired/spp"
        CommunicationMode.USB_SERIAL_OTG -> "usb://serial/read"
    }

    private fun bluetoothEndpoint(address: String): String = "bt://$address/spp"

    private fun closeActiveTransport(mode: CommunicationMode) {
        when (mode) {
            CommunicationMode.WIFI_HTTP -> Unit
            CommunicationMode.BLUETOOTH_CLASSIC -> bluetoothSerialAnalogClient.close()
            CommunicationMode.USB_SERIAL_OTG -> usbSerialAnalogClient.close()
        }
    }
    private fun publishLiveSample(sample: AnalogSample) {
        val application = getApplication<Application>()
        val intent = Intent(AioRealtimeBridge.ACTION_LIVE_SAMPLE).apply {
            setPackage(AioRealtimeBridge.PLOT_PACKAGE)
            putExtra(AioRealtimeBridge.EXTRA_SAMPLE_JSON, sample.toJsonString())
        }
        application.sendBroadcast(intent)
    }

    private fun applyCalibrationToSample(
        sample: AnalogSample,
        calibrationProfiles: List<CalibrationProfile>,
    ): AnalogSample = uncalibratedSample(sample).applyingCalibration(calibrationProfiles)

    private fun uncalibratedSample(sample: AnalogSample): AnalogSample = sample.copy(
        voltage = sample.rawVoltage ?: sample.voltage,
        percent = sample.rawPercent ?: sample.percent,
        currentMa = sample.rawCurrentMa ?: sample.currentMa,
        engValue = sample.rawEngValue ?: sample.engValue,
        rawVoltage = sample.rawVoltage ?: sample.voltage,
        rawPercent = sample.rawPercent ?: sample.percent,
        rawCurrentMa = sample.rawCurrentMa ?: sample.currentMa,
        rawEngValue = sample.rawEngValue ?: sample.engValue,
    )

    private fun currentCalibrationProfile(
        state: AnalogUiState,
        signal: CalibrationSignal = state.calibrationSignal,
    ): CalibrationProfile? {
        val sample = uncalibratedSample(state.sample)
        return state.calibrationProfiles.lastOrNull { it.signal == signal && it.matches(sample) && it.enabled }
    }

    private fun replaceCalibrationProfile(
        profiles: List<CalibrationProfile>,
        profile: CalibrationProfile,
    ): List<CalibrationProfile> = profiles.filterNot {
        it.signal == profile.signal &&
            it.deviceId.equals(profile.deviceId, ignoreCase = true) &&
            it.hardware.equals(profile.hardware, ignoreCase = true) &&
            it.pin.equals(profile.pin, ignoreCase = true)
    } + profile

    private fun loadCalibrationProfiles(): List<CalibrationProfile> =
        CalibrationMath.deserializeProfiles(preferences.getString(PREF_KEY_CALIBRATION_PROFILES, null))

    private fun saveCalibrationProfiles(profiles: List<CalibrationProfile>) {
        preferences.edit()
            .putString(PREF_KEY_CALIBRATION_PROFILES, CalibrationMath.serializeProfiles(profiles))
            .apply()
    }

    private fun appendLog(logs: List<String>, message: String): List<String> =
        (listOf(message) + logs).take(24)

    private fun Throwable.userMessage(): String = message?.takeIf { it.isNotBlank() } ?: "erro desconhecido"

    override fun onCleared() {
        connectJob?.cancel()
        pollingJob?.cancel()
        bluetoothSerialAnalogClient.release()
        usbSerialAnalogClient.release()
        super.onCleared()
    }
    private companion object {
        const val DEFAULT_SERIAL_BAUD = 115_200
        const val PREFS_NAME = "aio_analog_preferences"
        const val PREF_KEY_CALIBRATION_PROFILES = "calibration_profiles"
    }
}
























