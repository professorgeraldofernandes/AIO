package br.com.dmakerlabs.aio.protocol

object ProtocolExamples {
    fun esp32Demo(): AnalogSample = AnalogSample(
        deviceId = "ESP32_01",
        hardware = HardwareProfile.ESP32.displayName,
        pin = "GPIO34",
        adc = 2580,
        adcMax = HardwareProfile.ESP32.adcMax,
        vref = HardwareProfile.ESP32.vref,
        timestamp = System.currentTimeMillis(),
    ).normalized()
}
