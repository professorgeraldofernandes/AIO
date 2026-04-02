package br.com.dmakerlabs.aio.protocol

object AnalogMath {
    fun voltage(adc: Int, adcMax: Int, vref: Double): Double = (adc.toDouble() / adcMax) * vref

    fun percent(adc: Int, adcMax: Int): Double = clamp((adc.toDouble() / adcMax) * 100.0, 0.0, 100.0)

    fun currentMa(percent: Double): Double = 4.0 + (percent * 16.0 / 100.0)

    fun engineeringValue(percent: Double, engMin: Double, engMax: Double): Double =
        engMin + ((percent / 100.0) * (engMax - engMin))

    fun signalStatus(currentMa: Double): String = when {
        currentMa < 4.0 -> "ABAIXO_DA_FAIXA"
        currentMa > 20.0 -> "SATURADO"
        else -> "OK"
    }

    private fun clamp(value: Double, min: Double, max: Double): Double =
        when {
            value < min -> min
            value > max -> max
            else -> value
        }
}
