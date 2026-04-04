package br.com.dmakerlabs.aio.analog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.dmakerlabs.aio.analog.AnalogUiState
import br.com.dmakerlabs.aio.analog.AnalogViewModel
import br.com.dmakerlabs.aio.protocol.CalibrationMode
import br.com.dmakerlabs.aio.protocol.CalibrationPoint
import br.com.dmakerlabs.aio.protocol.CalibrationProfile
import br.com.dmakerlabs.aio.protocol.CalibrationSignal
import androidx.compose.foundation.text.KeyboardOptions

@Composable
internal fun CalibrationTabPanel(
    state: AnalogUiState,
    viewModel: AnalogViewModel,
) {
    val activeProfile = currentCalibrationProfileUi(state)
    val rawValue = state.sample.rawValueFor(state.calibrationSignal) ?: state.sample.calibratedValueFor(state.calibrationSignal)
    val calibratedValue = state.sample.calibratedValueFor(state.calibrationSignal)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DropdownSelector(
            label = "Sinal",
            value = state.calibrationSignal.displayName,
            options = CalibrationSignal.entries.toList(),
            optionLabel = CalibrationSignal::displayName,
            onSelected = viewModel::selectCalibrationSignal,
        )

        DropdownSelector(
            label = "Método",
            value = state.calibrationMode.displayName,
            options = CalibrationMode.entries.toList(),
            optionLabel = CalibrationMode::displayName,
            onSelected = viewModel::selectCalibrationMode,
        )

        TechnicalNoteCard(
            title = "Fluxo",
            body = "${state.calibrationMode.shortHint} Digite a referência e capture a leitura atual.",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfoCard("Bruto", formatDisplayValue(rawValue), modifier = Modifier.weight(1f))
            InfoCard("Calibrado", formatDisplayValue(calibratedValue), modifier = Modifier.weight(1f))
        }

        InputCard(
            label = "Referência real (${state.calibrationSignal.unitLabel})",
            value = state.calibrationReferenceInput,
            onValueChange = viewModel::updateCalibrationReferenceInput,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ActionTextButton(
                label = "Capturar",
                enabled = true,
                onClick = viewModel::addCalibrationPoint,
                modifier = Modifier.weight(1f),
            )
            ActionTextButton(
                label = "Aplicar",
                enabled = state.calibrationCapturePoints.size >= state.calibrationMode.minPoints,
                onClick = viewModel::applyCalibrationForSelectedSignal,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ActionTextButton(
                label = "Limpar pontos",
                enabled = state.calibrationCapturePoints.isNotEmpty(),
                onClick = viewModel::clearCalibrationPoints,
                modifier = Modifier.weight(1f),
            )
            ActionTextButton(
                label = "Remover ajuste",
                enabled = activeProfile != null,
                onClick = viewModel::removeCalibrationForSelectedSignal,
                modifier = Modifier.weight(1f),
            )
        }

        CalibrationActiveCard(activeProfile)
        CalibrationPointListCard(points = state.calibrationCapturePoints)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionTextButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.height(52.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        onClick = { if (enabled) onClick() },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun CalibrationActiveCard(profile: CalibrationProfile?) {
    if (profile == null) {
        TechnicalNoteCard(
            title = "Calibração ativa",
            body = "Nenhuma calibração salva para este dispositivo, pino e sinal.",
        )
        return
    }

    TechnicalNoteCard(
        title = "Calibração ativa",
        body = "${profile.signal.displayName} • ${profile.mode.displayName} • ganho ${formatDisplayValue(profile.gain)} • offset ${formatDisplayValue(profile.offset)} • pontos ${profile.pointCount}",
    )
}

@Composable
private fun CalibrationPointListCard(points: List<CalibrationPoint>) {
    val body = if (points.isEmpty()) {
        "Nenhum ponto capturado."
    } else {
        points.mapIndexed { index, point ->
            "P${index + 1}: bruto ${formatDisplayValue(point.measured)} • ref ${formatDisplayValue(point.reference)}"
        }.joinToString("\n")
    }

    TechnicalNoteCard(
        title = "Pontos",
        body = body,
    )
}

internal fun currentCalibrationProfileUi(state: AnalogUiState): CalibrationProfile? =
    state.calibrationProfiles.lastOrNull {
        it.signal == state.calibrationSignal &&
            it.deviceId.equals(state.sample.deviceId, ignoreCase = true) &&
            it.hardware.equals(state.sample.hardware, ignoreCase = true) &&
            it.pin.equals(state.sample.pin, ignoreCase = true) &&
            it.enabled
    }
