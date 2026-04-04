package br.com.dmakerlabs.aio.protocol

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

enum class CalibrationSignal(
    val id: String,
    val displayName: String,
    val unitLabel: String,
) {
    VOLTAGE("voltage", "Tensão", "V"),
    PERCENT("percent", "Percentual", "%"),
    CURRENT_MA("current_ma", "4-20 mA", "mA"),
    ENG_VALUE("eng_value", "Engenharia", "EU");

    companion object {
        fun fromId(id: String?): CalibrationSignal =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ENG_VALUE
    }
}

enum class CalibrationMode(
    val id: String,
    val displayName: String,
    val minPoints: Int,
    val shortHint: String,
) {
    TWO_POINT("two_point", "2 pontos", 2, "Capture 2 pontos."),
    LINEAR_REGRESSION("linear_regression", "Regressão", 3, "Capture 3+ pontos.");

    companion object {
        fun fromId(id: String?): CalibrationMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: TWO_POINT
    }
}

data class CalibrationPoint(
    val measured: Double,
    val reference: Double,
    val timestamp: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject(
        mapOf(
            "measured" to measured,
            "reference" to reference,
            "timestamp" to timestamp,
        ),
    )

    companion object {
        fun fromJson(json: JSONObject): CalibrationPoint = CalibrationPoint(
            measured = json.optDouble("measured", 0.0),
            reference = json.optDouble("reference", 0.0),
            timestamp = json.optLong("timestamp", System.currentTimeMillis()),
        )
    }
}

data class CalibrationProfile(
    val deviceId: String,
    val hardware: String,
    val pin: String,
    val signal: CalibrationSignal,
    val mode: CalibrationMode,
    val gain: Double,
    val offset: Double,
    val pointCount: Int,
    val enabled: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis(),
) {
    fun matches(sample: AnalogSample): Boolean =
        deviceId.equals(sample.deviceId, ignoreCase = true) &&
            hardware.equals(sample.hardware, ignoreCase = true) &&
            pin.equals(sample.pin, ignoreCase = true)

    fun apply(value: Double?): Double? = value?.let { (it * gain) + offset }

    fun toJson(): JSONObject = JSONObject(
        mapOf(
            "device_id" to deviceId,
            "hardware" to hardware,
            "pin" to pin,
            "signal" to signal.id,
            "mode" to mode.id,
            "gain" to gain,
            "offset" to offset,
            "point_count" to pointCount,
            "enabled" to enabled,
            "last_updated" to lastUpdated,
        ),
    )

    companion object {
        fun fromJson(json: JSONObject): CalibrationProfile = CalibrationProfile(
            deviceId = json.optString("device_id"),
            hardware = json.optString("hardware"),
            pin = json.optString("pin"),
            signal = CalibrationSignal.fromId(json.optString("signal")),
            mode = CalibrationMode.fromId(json.optString("mode")),
            gain = json.optDouble("gain", 1.0),
            offset = json.optDouble("offset", 0.0),
            pointCount = json.optInt("point_count", 0),
            enabled = json.optBoolean("enabled", true),
            lastUpdated = json.optLong("last_updated", System.currentTimeMillis()),
        )
    }
}

object CalibrationMath {
    fun fit(
        sample: AnalogSample,
        signal: CalibrationSignal,
        mode: CalibrationMode,
        points: List<CalibrationPoint>,
    ): CalibrationProfile {
        val sanitizedPoints = points.filter { it.measured.isFinite() && it.reference.isFinite() }
        require(sanitizedPoints.size >= mode.minPoints) {
            "Pontos insuficientes para ${mode.displayName.lowercase()}."
        }

        val fit = when (mode) {
            CalibrationMode.TWO_POINT -> fitTwoPoint(sanitizedPoints.takeLast(2))
            CalibrationMode.LINEAR_REGRESSION -> fitLinearRegression(sanitizedPoints)
        }

        return CalibrationProfile(
            deviceId = sample.deviceId,
            hardware = sample.hardware,
            pin = sample.pin,
            signal = signal,
            mode = mode,
            gain = fit.gain,
            offset = fit.offset,
            pointCount = sanitizedPoints.size,
        )
    }

    fun serializeProfiles(profiles: List<CalibrationProfile>): String =
        JSONArray().apply {
            profiles.forEach { put(it.toJson()) }
        }.toString()

    fun deserializeProfiles(jsonText: String?): List<CalibrationProfile> {
        if (jsonText.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(jsonText)
            buildList {
                for (index in 0 until array.length()) {
                    add(CalibrationProfile.fromJson(array.getJSONObject(index)))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun fitTwoPoint(points: List<CalibrationPoint>): FitResult {
        require(points.size >= 2) { "A calibração de 2 pontos exige 2 pontos válidos." }
        val first = points.first()
        val second = points.last()
        val deltaMeasured = second.measured - first.measured
        require(abs(deltaMeasured) > 1.0e-12) {
            "Os valores medidos não podem ser iguais."
        }
        val gain = (second.reference - first.reference) / deltaMeasured
        val offset = first.reference - (gain * first.measured)
        return FitResult(gain = gain, offset = offset)
    }

    private fun fitLinearRegression(points: List<CalibrationPoint>): FitResult {
        require(points.size >= 3) { "A regressão exige 3 ou mais pontos válidos." }
        val count = points.size.toDouble()
        val sumMeasured = points.sumOf { it.measured }
        val sumReference = points.sumOf { it.reference }
        val sumMeasuredSquared = points.sumOf { it.measured * it.measured }
        val sumMeasuredReference = points.sumOf { it.measured * it.reference }
        val denominator = (count * sumMeasuredSquared) - (sumMeasured * sumMeasured)
        require(abs(denominator) > 1.0e-12) {
            "Os pontos não permitem regressão linear."
        }
        val gain = ((count * sumMeasuredReference) - (sumMeasured * sumReference)) / denominator
        val offset = (sumReference - (gain * sumMeasured)) / count
        return FitResult(gain = gain, offset = offset)
    }

    private data class FitResult(
        val gain: Double,
        val offset: Double,
    )
}
