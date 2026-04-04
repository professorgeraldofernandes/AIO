package br.com.dmakerlabs.aio.analog

import br.com.dmakerlabs.aio.analog.data.BluetoothDeviceOption
import br.com.dmakerlabs.aio.analog.data.UsbSerialDeviceOption
import br.com.dmakerlabs.aio.protocol.AnalogSample
import br.com.dmakerlabs.aio.protocol.AnalogSensorProfile
import br.com.dmakerlabs.aio.protocol.CalibrationMode
import br.com.dmakerlabs.aio.protocol.CalibrationPoint
import br.com.dmakerlabs.aio.protocol.CalibrationProfile
import br.com.dmakerlabs.aio.protocol.CalibrationSignal
import br.com.dmakerlabs.aio.protocol.CommunicationMode
import br.com.dmakerlabs.aio.protocol.HardwareProfile
import br.com.dmakerlabs.aio.protocol.ProtocolExamples

data class AnalogUiState(
    val selectedTab: AnalogTab = AnalogTab.CONNECTION,
    val hardwareProfile: HardwareProfile = HardwareProfile.ESP32,
    val selectedSensorProfile: AnalogSensorProfile = AnalogSensorProfile.POTENTIOMETER,
    val communicationMode: CommunicationMode = CommunicationMode.WIFI_HTTP,
    val deviceId: String = "ESP32_01",
    val endpointUrl: String = "http://192.168.4.1/read",
    val serialBaudRate: String = "115200",
    val bluetoothDeviceOptions: List<BluetoothDeviceOption> = emptyList(),
    val selectedBluetoothAddress: String? = null,
    val bluetoothDeviceLabel: String = "Seleção do dispositivo pareado",
    val usbDeviceOptions: List<UsbSerialDeviceOption> = emptyList(),
    val selectedUsbDeviceId: Int? = null,
    val usbDeviceLabel: String = "Detecção automática ao conectar",
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val isConnected: Boolean = false,
    val isReading: Boolean = false,
    val isDarkTheme: Boolean = true,
    val engMin: Double = 0.0,
    val engMax: Double = 100.0,
    val engUnit: String = "%",
    val calibrationSignal: CalibrationSignal = CalibrationSignal.ENG_VALUE,
    val calibrationMode: CalibrationMode = CalibrationMode.TWO_POINT,
    val calibrationReferenceInput: String = "",
    val calibrationCapturePoints: List<CalibrationPoint> = emptyList(),
    val calibrationProfiles: List<CalibrationProfile> = emptyList(),
    val publishLocalBus: Boolean = true,
    val publishFirebaseMirror: Boolean = false,
    val sample: AnalogSample = ProtocolExamples.esp32Demo().normalized(),
    val logs: List<String> = listOf("AIO pronto para receber configuração de conexão."),
)
