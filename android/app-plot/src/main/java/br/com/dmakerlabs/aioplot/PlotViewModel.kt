package br.com.dmakerlabs.aioplot

import androidx.lifecycle.ViewModel
import br.com.dmakerlabs.aio.protocol.AnalogSample
import br.com.dmakerlabs.aio.protocol.ProtocolExamples
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class PlotViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PlotUiState())
    val uiState: StateFlow<PlotUiState> = _uiState.asStateFlow()

    private val ptBrSymbols = DecimalFormatSymbols(Locale("pt", "BR"))

    init {
        val sample = ProtocolExamples.esp32Demo().normalized()
        _uiState.value = PlotUiState(
            latestSample = sample,
            points = emptyList(),
        )
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun setDeviceId(deviceId: String) {
        _uiState.update { state ->
            state.copy(
                deviceId = deviceId,
                sampleHistory = emptyList(),
                points = emptyList(),
            )
        }
    }

    fun setSignalType(signalType: String) {
        _uiState.update { state ->
            val points = state.sampleHistory.map { sample ->
                PlotPoint(timestamp = sample.timestamp, value = resolveValue(sample, signalType))
            }
            state.copy(
                signalType = signalType,
                points = points,
            )
        }
    }

    fun setWindow(windowLabel: String) {
        _uiState.update { state ->
            val referenceTimestamp = state.sampleHistory.lastOrNull()?.timestamp ?: System.currentTimeMillis()
            val trimmedHistory = trimSamples(state.sampleHistory, windowLabel, referenceTimestamp)
            state.copy(
                windowLabel = windowLabel,
                sampleHistory = trimmedHistory,
                points = trimmedHistory.map { sample ->
                    PlotPoint(timestamp = sample.timestamp, value = resolveValue(sample, state.signalType))
                },
            )
        }
    }

    fun start() {
        _uiState.update { it.copy(isRunning = true) }
    }

    fun stop() {
        _uiState.update { it.copy(isRunning = false) }
    }

    fun clear() {
        _uiState.update { it.copy(sampleHistory = emptyList(), points = emptyList()) }
    }

    fun onExternalSampleJson(jsonText: String) {
        val currentState = _uiState.value
        val parsedSample = runCatching {
            AnalogSample.fromJsonString(
                jsonText = jsonText,
                fallback = currentState.latestSample,
                defaultUnit = currentState.latestSample.engUnit,
            )
        }.getOrNull() ?: return

        _uiState.update { state ->
            val nextDeviceIds = (state.availableDeviceIds + parsedSample.deviceId)
                .distinct()
                .sorted()

            val isSelectedDevice = parsedSample.deviceId == state.deviceId
            val nextLatestSample = if (isSelectedDevice) parsedSample else state.latestSample

            val nextHistory = if (state.isRunning && isSelectedDevice) {
                trimSamples(state.sampleHistory + parsedSample, state.windowLabel, parsedSample.timestamp)
            } else {
                state.sampleHistory
            }

            state.copy(
                availableDeviceIds = nextDeviceIds,
                latestSample = nextLatestSample,
                sampleHistory = nextHistory,
                points = nextHistory.map { sample ->
                    PlotPoint(timestamp = sample.timestamp, value = resolveValue(sample, state.signalType))
                },
            )
        }
    }

    fun buildSharePayload(): String {
        val state = _uiState.value
        return buildString {
            appendLine("AIO Plot - Gráficos em Tempo Real")
            appendLine("Dispositivo: ${state.deviceId}")
            appendLine("Sinal: ${signalLabel(state.signalType)}")
            appendLine("Janela: ${state.windowLabel}")
            appendLine("Status: ${if (state.isRunning) "Em execução" else "Parado"}")
            appendLine()
            appendLine("Valor atual: ${formatValue(resolveValue(state.latestSample, state.signalType))}")
            appendLine("Pontos na janela: ${state.points.size}")
        }
    }

    private fun resolveValue(sample: AnalogSample, signalType: String): Double =
        when (signalType) {
            "adc" -> sample.adc.toDouble()
            "percent" -> sample.percent ?: 0.0
            "current_ma" -> sample.currentMa ?: 0.0
            "eng_value" -> sample.engValue ?: 0.0
            else -> sample.voltage ?: 0.0
        }

    private fun trimSamples(
        samples: List<AnalogSample>,
        windowLabel: String,
        referenceTimestamp: Long,
    ): List<AnalogSample> {
        val cutoff = referenceTimestamp - windowDurationMs(windowLabel)
        return samples.filter { it.timestamp >= cutoff }
    }

    private fun formatValue(value: Double): String = DecimalFormat("0.000", ptBrSymbols).format(value)

    private fun windowDurationMs(windowLabel: String): Long = when (windowLabel) {
        "30 s" -> 30_000L
        "5 min" -> 300_000L
        "15 min" -> 900_000L
        else -> 60_000L
    }

    private fun signalLabel(signalType: String): String = when (signalType) {
        "adc" -> "ADC"
        "percent" -> "Percentual"
        "current_ma" -> "4-20 mA"
        "eng_value" -> "Engenharia"
        else -> "Tensão"
    }
}
