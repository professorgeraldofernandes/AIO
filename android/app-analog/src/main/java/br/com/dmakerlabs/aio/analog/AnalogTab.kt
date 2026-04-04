package br.com.dmakerlabs.aio.analog

enum class AnalogTab(val title: String) {
    CONNECTION("Conexão"),
    ADC("Leitura"),
    VOLTAGE("Tensão"),
    CURRENT("4-20 mA"),
    LEVEL("Nível"),
    CALIBRATION("Calibração"),
    STATUS("Status"),
    INTEGRATION("Integração"),
}
