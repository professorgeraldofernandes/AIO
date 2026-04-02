package br.com.dmakerlabs.aio.protocol

enum class CommunicationMode(val displayName: String) {
    WIFI_HTTP("Wi-Fi"),
    BLUETOOTH_CLASSIC("Bluetooth"),
    USB_SERIAL_OTG("USB Serial");
}
