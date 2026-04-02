package br.com.dmakerlabs.aioplot

import br.com.dmakerlabs.aio.protocol.AnalogSample
import br.com.dmakerlabs.aio.protocol.ProtocolExamples

data class PlotPoint(
    val timestamp: Long,
    val value: Double,
)

data class PlotUiState(
    val deviceId: String = "ESP32_01",
    val availableDeviceIds: List<String> = listOf(
        "ESP32_01",
        "ESP8266_01",
        "ARDUINO_NANO_01",
        "ARDUINO_UNO_01",
        "ARDUINO_MEGA_01",
    ),
    val signalType: String = "voltage",
    val windowLabel: String = "60 s",
    val isRunning: Boolean = false,
    val isDarkTheme: Boolean = true,
    val latestSample: AnalogSample = ProtocolExamples.esp32Demo().normalized(),
    val sampleHistory: List<AnalogSample> = emptyList(),
    val points: List<PlotPoint> = emptyList(),
)
