package br.com.dmakerlabs.aio.protocol

enum class HardwareProfile(
    val displayName: String,
    val adcMax: Int,
    val vref: Double,
    val pins: List<String>,
) {
    ESP32(
        displayName = "ESP32",
        adcMax = 4095,
        vref = 3.3,
        pins = listOf("GPIO32", "GPIO33", "GPIO34", "GPIO35", "GPIO36", "GPIO39"),
    ),
    ESP8266(
        displayName = "ESP8266",
        adcMax = 1023,
        vref = 3.3,
        pins = listOf("A0"),
    ),
    ARDUINO_NANO(
        displayName = "Arduino Nano",
        adcMax = 1023,
        vref = 5.0,
        pins = listOf("A0", "A1", "A2", "A3", "A4", "A5"),
    ),
    ARDUINO_UNO(
        displayName = "Arduino Uno",
        adcMax = 1023,
        vref = 5.0,
        pins = listOf("A0", "A1", "A2", "A3", "A4", "A5"),
    ),
    ARDUINO_MEGA(
        displayName = "Arduino Mega",
        adcMax = 1023,
        vref = 5.0,
        pins = (0..15).map { "A$it" },
    );

    companion object {
        fun fromDisplayName(name: String): HardwareProfile =
            entries.firstOrNull { it.displayName == name } ?: ESP32
    }
}
