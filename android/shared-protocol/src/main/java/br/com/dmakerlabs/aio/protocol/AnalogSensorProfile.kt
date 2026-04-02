package br.com.dmakerlabs.aio.protocol

enum class AnalogSensorProfile(
    val displayName: String,
    val outputRangeLabel: String,
    val quickNote: String,
    private val electricalClass: SensorElectricalClass,
) {
    POTENTIOMETER(
        displayName = "Potenciômetro",
        outputRangeLabel = "0 V até VCC do circuito",
        quickNote = "Alimente o potenciômetro com a mesma tensão aceita pelo ADC da placa.",
        electricalClass = SensorElectricalClass.MATCH_ADC_SUPPLY,
    ),
    LDR_PHOTORESISTOR(
        displayName = "LDR / Fotoresistor",
        outputRangeLabel = "0 V até VCC do divisor",
        quickNote = "O divisor resistivo deve usar a mesma faixa do ADC para evitar sobretensão.",
        electricalClass = SensorElectricalClass.MATCH_ADC_SUPPLY,
    ),
    THERMISTOR_NTC_PTC(
        displayName = "Termistor NTC/PTC",
        outputRangeLabel = "0 V até VCC do divisor",
        quickNote = "Monte o divisor com referência compatível com a entrada analógica da placa.",
        electricalClass = SensorElectricalClass.MATCH_ADC_SUPPLY,
    ),
    LM35_TMP36(
        displayName = "LM35 / TMP36",
        outputRangeLabel = "Baixa tensão, tipicamente até 2,0 V",
        quickNote = "Normalmente compatível direto com ADC de 3,3 V e 5 V, respeitando alimentação do sensor.",
        electricalClass = SensorElectricalClass.DIRECT_LOW_VOLTAGE,
    ),
    SOIL_MOISTURE_ANALOG(
        displayName = "Umidade do solo analógico",
        outputRangeLabel = "Módulos comuns variam até 5,0 V",
        quickNote = "Muitos módulos AO trabalham em 5 V e exigem divisor quando usados em placas de 3,3 V.",
        electricalClass = SensorElectricalClass.LIKELY_FIVE_VOLTS,
    ),
    MQ_GAS_AO(
        displayName = "Sensor de gás MQ (AO)",
        outputRangeLabel = "Módulos comuns variam até 5,0 V",
        quickNote = "Saída analógica costuma acompanhar a alimentação do módulo.",
        electricalClass = SensorElectricalClass.LIKELY_FIVE_VOLTS,
    ),
    SOUND_ANALOG(
        displayName = "Som / Microfone analógico",
        outputRangeLabel = "Varia por módulo, comum até 5,0 V",
        quickNote = "Confira a tensão máxima na saída AO antes de ligar em ESP32 ou ESP8266.",
        electricalClass = SensorElectricalClass.LIKELY_FIVE_VOLTS,
    ),
    FLAME_ANALOG(
        displayName = "Sensor de chama analógico",
        outputRangeLabel = "Varia por módulo, comum até 5,0 V",
        quickNote = "Módulos de chama com AO normalmente seguem a alimentação do comparador.",
        electricalClass = SensorElectricalClass.LIKELY_FIVE_VOLTS,
    ),
    FSR_FORCE(
        displayName = "FSR / Sensor de força",
        outputRangeLabel = "0 V até VCC do divisor",
        quickNote = "Monte o divisor com a mesma faixa de referência do ADC.",
        electricalClass = SensorElectricalClass.MATCH_ADC_SUPPLY,
    ),
    FLEX_SENSOR(
        displayName = "Flex sensor",
        outputRangeLabel = "0 V até VCC do divisor",
        quickNote = "Use divisor ajustado para a tensão de referência da placa.",
        electricalClass = SensorElectricalClass.MATCH_ADC_SUPPLY,
    ),
    JOYSTICK_ANALOG(
        displayName = "Joystick analógico",
        outputRangeLabel = "0 V até VCC do módulo",
        quickNote = "Alimente o joystick com a mesma tensão que o ADC suporta.",
        electricalClass = SensorElectricalClass.MATCH_ADC_SUPPLY,
    ),
    PRESSURE_TRANSDUCER_ANALOG(
        displayName = "Transdutor de pressão analógico",
        outputRangeLabel = "Faixa variável, comum 0,5 a 4,5 V",
        quickNote = "Muitos transdutores industriais ultrapassam 3,3 V e precisam de condicionamento.",
        electricalClass = SensorElectricalClass.VARIABLE_OUTPUT,
    ),
    CURRENT_VOLTAGE_ANALOG(
        displayName = "Sensor de corrente/tensão analógico",
        outputRangeLabel = "Faixa variável, comum até 5,0 V",
        quickNote = "Verifique se a saída AO foi escalada para a tensão máxima do ADC.",
        electricalClass = SensorElectricalClass.VARIABLE_OUTPUT,
    ),
    LEVEL_ANALOG(
        displayName = "Sensor de nível analógico",
        outputRangeLabel = "Faixa variável conforme o sensor",
        quickNote = "Sensores de nível podem exigir divisor, filtro ou amplificação dependendo do modelo.",
        electricalClass = SensorElectricalClass.VARIABLE_OUTPUT,
    ),
    HALL_LINEAR(
        displayName = "Sensor Hall linear",
        outputRangeLabel = "Tipicamente em torno de VCC/2",
        quickNote = "Alimente o sensor com a tensão compatível com o ADC da placa.",
        electricalClass = SensorElectricalClass.MATCH_ADC_SUPPLY,
    );

    fun compatibilityFor(hardware: HardwareProfile): SensorCompatibility = when (electricalClass) {
        SensorElectricalClass.DIRECT_LOW_VOLTAGE -> SensorCompatibility(
            headline = "Compatibilidade direta",
            detail = "${displayName}: ${quickNote}",
            status = SensorCompatibilityStatus.SAFE,
        )

        SensorElectricalClass.MATCH_ADC_SUPPLY -> {
            if (hardware.vref >= 5.0) {
                SensorCompatibility(
                    headline = "Compatível direto com a placa",
                    detail = "${displayName}: use a mesma alimentação do ADC. Nesta placa, a faixa analógica padrão é ${hardware.adcRangeLabel()}.",
                    status = SensorCompatibilityStatus.SAFE,
                )
            } else {
                SensorCompatibility(
                    headline = "Compatível se o sensor seguir 3,3 V",
                    detail = "${displayName}: ${quickNote} Para ${hardware.displayName}, evite alimentar o sensor em 5 V se a saída analógica puder subir acima de ${hardware.adcRangeLabel()}.",
                    status = SensorCompatibilityStatus.CAUTION,
                )
            }
        }

        SensorElectricalClass.LIKELY_FIVE_VOLTS -> {
            if (hardware.vref >= 5.0) {
                SensorCompatibility(
                    headline = "Normalmente compatível em 5 V",
                    detail = "${displayName}: ${quickNote} Ainda assim, confirme a tensão real de saída do módulo antes da ligação.",
                    status = SensorCompatibilityStatus.CAUTION,
                )
            } else {
                SensorCompatibility(
                    headline = "Atenção: provável necessidade de divisor",
                    detail = "${displayName}: ${quickNote} Em ${hardware.displayName}, use divisor de tensão, condicionamento analógico ou alimente o módulo em 3,3 V apenas se o fabricante permitir.",
                    status = SensorCompatibilityStatus.WARNING,
                )
            }
        }

        SensorElectricalClass.VARIABLE_OUTPUT -> {
            if (hardware.vref >= 5.0) {
                SensorCompatibility(
                    headline = "Verificar faixa do sensor",
                    detail = "${displayName}: ${quickNote} O Arduino aceita ${hardware.adcRangeLabel()}, mas a saída do sensor deve ser confirmada no datasheet.",
                    status = SensorCompatibilityStatus.CAUTION,
                )
            } else {
                SensorCompatibility(
                    headline = "Verificação obrigatória antes de ligar",
                    detail = "${displayName}: ${quickNote} Em ${hardware.displayName}, qualquer saída acima de ${hardware.adcRangeLabel()} exige divisor, filtro ou amplificação adequada.",
                    status = SensorCompatibilityStatus.WARNING,
                )
            }
        }
    }
}

enum class SensorCompatibilityStatus {
    SAFE,
    CAUTION,
    WARNING,
}

data class SensorCompatibility(
    val headline: String,
    val detail: String,
    val status: SensorCompatibilityStatus,
)

private enum class SensorElectricalClass {
    MATCH_ADC_SUPPLY,
    DIRECT_LOW_VOLTAGE,
    LIKELY_FIVE_VOLTS,
    VARIABLE_OUTPUT,
}

fun HardwareProfile.adcRangeLabel(): String = when (this) {
    HardwareProfile.ESP32, HardwareProfile.ESP8266 -> "0 a 3,3 V"
    HardwareProfile.ARDUINO_NANO, HardwareProfile.ARDUINO_UNO, HardwareProfile.ARDUINO_MEGA -> "0 a 5,0 V"
}

fun HardwareProfile.adcTechnicalNote(): String = when (this) {
    HardwareProfile.ESP32 -> "ADC de 12 bits com faixa prática dependente de atenuação. Prefira pinos do ADC1 e mantenha o sinal dentro de 0 a 3,3 V; ADC2 pode conflitar com Wi‑Fi."
    HardwareProfile.ESP8266 -> "ADC único de 10 bits. A placa trabalha com um único canal analógico por vez e o sinal deve permanecer dentro da faixa suportada pela entrada A0 da sua placa."
    HardwareProfile.ARDUINO_NANO -> "ADC de 10 bits, normalmente 0 a 5,0 V. A6 e A7 existem apenas em algumas versões do Nano e podem variar conforme a placa."
    HardwareProfile.ARDUINO_UNO -> "ADC de 10 bits, 0 a 5,0 V por padrão. As entradas A0 a A5 aceitam muito bem sensores analógicos diretos nessa faixa."
    HardwareProfile.ARDUINO_MEGA -> "ADC de 10 bits, 0 a 5,0 V por padrão, com mais canais analógicos disponíveis para bancada e testes multicanais."
}
