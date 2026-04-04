package br.com.dmakerlabs.aio.protocol

import org.json.JSONObject

data class AnalogSample(
    val deviceId: String,
    val hardware: String,
    val pin: String,
    val adc: Int,
    val adcMax: Int,
    val vref: Double,
    val voltage: Double? = null,
    val percent: Double? = null,
    val currentMa: Double? = null,
    val engValue: Double? = null,
    val rawVoltage: Double? = null,
    val rawPercent: Double? = null,
    val rawCurrentMa: Double? = null,
    val rawEngValue: Double? = null,
    val engUnit: String = "%",
    val status: String = "OK",
    val timestamp: Long,
) {
    fun normalized(
        engMin: Double = 0.0,
        engMax: Double = 100.0,
        defaultUnit: String = engUnit,
    ): AnalogSample {
        val safePercent = percent ?: AnalogMath.percent(adc = adc, adcMax = adcMax)
        val safeCurrent = currentMa ?: AnalogMath.currentMa(percent = safePercent)
        val safeVoltage = voltage ?: AnalogMath.voltage(adc = adc, adcMax = adcMax, vref = vref)
        val safeEngValue = engValue ?: AnalogMath.engineeringValue(percent = safePercent, engMin = engMin, engMax = engMax)
        return copy(
            voltage = safeVoltage,
            percent = safePercent,
            currentMa = safeCurrent,
            engValue = safeEngValue,
            rawVoltage = rawVoltage ?: safeVoltage,
            rawPercent = rawPercent ?: safePercent,
            rawCurrentMa = rawCurrentMa ?: safeCurrent,
            rawEngValue = rawEngValue ?: safeEngValue,
            engUnit = defaultUnit,
            status = AnalogMath.signalStatus(currentMa = safeCurrent),
        )
    }

    fun applyingCalibration(profiles: List<CalibrationProfile>): AnalogSample {
        val baseline = normalized().copy(
            rawVoltage = rawVoltage ?: voltage,
            rawPercent = rawPercent ?: percent,
            rawCurrentMa = rawCurrentMa ?: currentMa,
            rawEngValue = rawEngValue ?: engValue,
        )
        if (profiles.isEmpty()) return baseline

        val matchingProfiles = profiles.filter { it.enabled && it.matches(baseline) }
        if (matchingProfiles.isEmpty()) return baseline

        val calibratedVoltage = matchingProfiles.firstOrNull { it.signal == CalibrationSignal.VOLTAGE }?.apply(baseline.rawVoltage) ?: baseline.rawVoltage
        val calibratedPercent = matchingProfiles.firstOrNull { it.signal == CalibrationSignal.PERCENT }?.apply(baseline.rawPercent) ?: baseline.rawPercent
        val calibratedCurrent = matchingProfiles.firstOrNull { it.signal == CalibrationSignal.CURRENT_MA }?.apply(baseline.rawCurrentMa) ?: baseline.rawCurrentMa
        val calibratedEngValue = matchingProfiles.firstOrNull { it.signal == CalibrationSignal.ENG_VALUE }?.apply(baseline.rawEngValue) ?: baseline.rawEngValue

        return baseline.copy(
            voltage = calibratedVoltage,
            percent = calibratedPercent,
            currentMa = calibratedCurrent,
            engValue = calibratedEngValue,
            status = AnalogMath.signalStatus(currentMa = calibratedCurrent ?: baseline.currentMa ?: 0.0),
        )
    }

    fun rawValueFor(signal: CalibrationSignal): Double? = when (signal) {
        CalibrationSignal.VOLTAGE -> rawVoltage ?: voltage
        CalibrationSignal.PERCENT -> rawPercent ?: percent
        CalibrationSignal.CURRENT_MA -> rawCurrentMa ?: currentMa
        CalibrationSignal.ENG_VALUE -> rawEngValue ?: engValue
    }

    fun calibratedValueFor(signal: CalibrationSignal): Double? = when (signal) {
        CalibrationSignal.VOLTAGE -> voltage
        CalibrationSignal.PERCENT -> percent
        CalibrationSignal.CURRENT_MA -> currentMa
        CalibrationSignal.ENG_VALUE -> engValue
    }

    fun toJsonString(): String = JSONObject(
        mapOf(
            "device_id" to deviceId,
            "hardware" to hardware,
            "pin" to pin,
            "adc" to adc,
            "adc_max" to adcMax,
            "vref" to vref,
            "voltage" to voltage,
            "percent" to percent,
            "current_ma" to currentMa,
            "eng_value" to engValue,
            "raw_voltage" to rawVoltage,
            "raw_percent" to rawPercent,
            "raw_current_ma" to rawCurrentMa,
            "raw_eng_value" to rawEngValue,
            "eng_unit" to engUnit,
            "status" to status,
            "timestamp" to timestamp,
        )
    ).toString()

    companion object {
        fun fromTransportString(
            payloadText: String,
            fallback: AnalogSample,
            engMin: Double = 0.0,
            engMax: Double = 100.0,
            defaultUnit: String = fallback.engUnit,
        ): AnalogSample {
            val trimmedPayload = payloadText.trim()
            if (trimmedPayload.startsWith("{")) {
                return fromJsonString(
                    jsonText = trimmedPayload,
                    fallback = fallback,
                    engMin = engMin,
                    engMax = engMax,
                    defaultUnit = defaultUnit,
                )
            }

            val parsedAdc = trimmedPayload.toIntOrNull()
                ?: SIMPLE_ADC_REGEX.find(trimmedPayload)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: throw IllegalArgumentException("Payload analógico inválido: $trimmedPayload")

            return fallback.copy(
                adc = parsedAdc.coerceIn(0, fallback.adcMax),
                timestamp = System.currentTimeMillis(),
            ).normalized(
                engMin = engMin,
                engMax = engMax,
                defaultUnit = defaultUnit,
            )
        }

        fun fromJsonString(
            jsonText: String,
            fallback: AnalogSample,
            engMin: Double = 0.0,
            engMax: Double = 100.0,
            defaultUnit: String = fallback.engUnit,
        ): AnalogSample {
            val json = JSONObject(jsonText.trim())
            val rawSample = AnalogSample(
                deviceId = json.optStringOrDefault("device_id", fallback.deviceId),
                hardware = json.optStringOrDefault("hardware", fallback.hardware),
                pin = json.optStringOrDefault("pin", fallback.pin),
                adc = json.optInt("adc", fallback.adc),
                adcMax = json.optInt("adc_max", fallback.adcMax),
                vref = json.optDoubleOrDefault("vref", fallback.vref),
                voltage = json.optNullableDouble("voltage"),
                percent = json.optNullableDouble("percent"),
                currentMa = json.optNullableDouble("current_ma"),
                engValue = json.optNullableDouble("eng_value"),
                rawVoltage = json.optNullableDouble("raw_voltage"),
                rawPercent = json.optNullableDouble("raw_percent"),
                rawCurrentMa = json.optNullableDouble("raw_current_ma"),
                rawEngValue = json.optNullableDouble("raw_eng_value"),
                engUnit = json.optStringOrDefault("eng_unit", defaultUnit),
                status = json.optStringOrDefault("status", fallback.status),
                timestamp = normalizeTransportTimestamp(
                    json.optLong("timestamp", 0L),
                ),
            )

            val normalized = rawSample.normalized(
                engMin = engMin,
                engMax = engMax,
                defaultUnit = rawSample.engUnit.ifBlank { defaultUnit },
            )

            return if (json.has("status") && rawSample.status.isNotBlank()) {
                normalized.copy(status = rawSample.status)
            } else {
                normalized
            }
        }

        private fun normalizeTransportTimestamp(rawTimestamp: Long): Long {
            if (rawTimestamp <= 0L) {
                return System.currentTimeMillis()
            }
            if (rawTimestamp in 1_000_000_000L..9_999_999_999L) {
                return rawTimestamp * 1000L
            }
            if (rawTimestamp < 1_600_000_000_000L) {
                return System.currentTimeMillis()
            }
            return rawTimestamp
        }

        private val SIMPLE_ADC_REGEX = Regex("""(?:adc|ADC|A0|A1|A2|A3|A4|A5|A6|A7|A8|A9|A10|A11|A12|A13|A14|A15)\s*[:=]\s*(\d{1,5})""")

        private fun JSONObject.optNullableDouble(key: String): Double? {
            if (!has(key) || isNull(key)) return null
            return optDouble(key, Double.NaN).takeUnless { it.isNaN() }
        }

        private fun JSONObject.optDoubleOrDefault(key: String, fallback: Double): Double =
            optNullableDouble(key) ?: fallback

        private fun JSONObject.optStringOrDefault(key: String, fallback: String): String =
            optString(key, fallback).ifBlank { fallback }
    }
}
