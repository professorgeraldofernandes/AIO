package br.com.dmakerlabs.aioplot.ui

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.dmakerlabs.aioplot.R
import br.com.dmakerlabs.aioplot.PlotUiState
import br.com.dmakerlabs.aioplot.PlotViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

@Composable
fun PlotApp(
    viewModel: PlotViewModel,
    onShare: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var isChartFullscreen by rememberSaveable { mutableStateOf(false) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    BackHandler(enabled = isChartFullscreen) {
        isChartFullscreen = false
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppInfoDrawer(
                appName = "AIO Plot",
                appSubtitle = "Plot em Tempo Real",
                appDescription = "Visualização local de amostras AIO em gráfico ao vivo, com estatísticas e janela de tempo configurável.",
                highlights = listOf(
                    "Recebe amostras locais publicadas pelo AIO Analog.",
                    "Mostra valor atual, mínimo, máximo e média.",
                    "Suporta ADC, tensão, percentual, 4-20 mA e engenharia.",
                    "Modo de tela cheia por toque longo no gráfico.",
                ),
                privacyNote = "Funciona sem conta, sem anúncios e sem envio de leituras para servidores do desenvolvedor.",
            )
        },
        gesturesEnabled = true,
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (!isChartFullscreen) {
                    PlotHeader(
                        state = state,
                        onToggleTheme = viewModel::toggleTheme,
                        onShare = onShare,
                    )
                }
            },
            bottomBar = {
                if (!isChartFullscreen) {
                    PlotCommandBar(
                        state = state,
                        onStart = viewModel::start,
                        onStop = viewModel::stop,
                        onClear = viewModel::clear,
                    )
                }
            },
        ) { padding ->
            if (isChartFullscreen) {
                FullscreenChart(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    state = state,
                    onExitFullscreen = { isChartFullscreen = false },
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        PlotConfiguration(
                            state = state,
                            onDeviceSelected = viewModel::setDeviceId,
                            onSignalSelected = viewModel::setSignalType,
                            onWindowSelected = viewModel::setWindow,
                        )
                    }

                    item {
                        CurrentValueDisplay(state)
                    }

                    item {
                        StatsSection(state)
                    }

                    item {
                        ChartCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(380.dp),
                            state = state,
                            isFullscreen = false,
                            onToggleFullscreen = { isChartFullscreen = true },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppInfoDrawer(
    appName: String,
    appSubtitle: String,
    appDescription: String,
    highlights: List<String>,
    privacyNote: String,
) {
    val uriHandler = LocalUriHandler.current
    val openUri: (String) -> Unit = { uri -> runCatching { uriHandler.openUri(uri) } }

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.company_logo),
                            contentDescription = "Logo DMakerLabs",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                        )
                    }

                    Text(
                        text = appName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = appSubtitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Versão 1.1.1",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            item { HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)) }

            item {
                DrawerInfoBlock(
                    title = "Sobre o app",
                    body = appDescription,
                )
            }

            item {
                DrawerBulletBlock(
                    title = "Recursos",
                    items = highlights,
                )
            }

            item {
                DrawerInfoBlock(
                    title = "Privacidade",
                    body = privacyNote,
                )
            }

            item {
                DrawerActionCard(
                    title = "Contato do desenvolvedor",
                    value = "contato@geraldofernandes.pro.br",
                    onClick = { openUri("mailto:contato@geraldofernandes.pro.br") },
                )
            }

            item {
                DrawerActionCard(
                    title = "Site oficial",
                    value = "geraldofernandes.pro.br",
                    onClick = { openUri("https://geraldofernandes.pro.br/") },
                )
            }

            item {
                DrawerActionCard(
                    title = "Política de privacidade",
                    value = "geraldofernandes.pro.br/politica-de-privacidade",
                    onClick = { openUri("https://geraldofernandes.pro.br/politica-de-privacidade") },
                )
            }
        }
    }
}

@Composable
private fun DrawerInfoBlock(
    title: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.tertiary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Normal,
        )
    }
}

@Composable
private fun DrawerBulletBlock(
    title: String,
    items: List<String>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.tertiary,
            fontWeight = FontWeight.Bold,
        )
        items.forEach { item ->
            Text(
                text = "- $item",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Normal,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DrawerActionCard(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun PlotHeader(
    state: PlotUiState,
    onToggleTheme: () -> Unit,
    onShare: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.surface,
                    ),
                ),
            )
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AIO",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Plot em Tempo Real",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                    fontWeight = FontWeight.Normal,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeaderIconButton(
                    onClick = onToggleTheme,
                    icon = if (state.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Alternar tema",
                )
                HeaderIconButton(
                    onClick = onShare,
                    icon = Icons.Rounded.Share,
                    contentDescription = "Compartilhar",
                )
            }
        }

        StreamIndicator(isRunning = state.isRunning)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(MaterialTheme.colorScheme.tertiary),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeaderIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
) {
    Card(
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        onClick = onClick,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun StreamIndicator(isRunning: Boolean) {
    val statusColor = if (isRunning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
    val label = if (isRunning) "Aquisição em execução" else "Aquisição parada"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(statusColor, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun PlotConfiguration(
    state: PlotUiState,
    onDeviceSelected: (String) -> Unit,
    onSignalSelected: (String) -> Unit,
    onWindowSelected: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DropdownSelector(
            label = "Dispositivo",
            value = state.deviceId,
            options = state.availableDeviceIds,
            optionLabel = { it },
            onSelected = onDeviceSelected,
        )
        DropdownSelector(
            label = "Sinal",
            value = signalLabel(state.signalType),
            options = listOf("adc", "voltage", "percent", "current_ma", "eng_value"),
            optionLabel = ::signalLabel,
            onSelected = onSignalSelected,
        )
        DropdownSelector(
            label = "Janela de tempo",
            value = state.windowLabel,
            options = listOf("30 s", "60 s", "5 min", "15 min"),
            optionLabel = { it },
            onSelected = onWindowSelected,
        )
    }
}

@Composable
private fun CurrentValueDisplay(state: PlotUiState) {
    val unit = signalUnit(state)
    val value = state.points.lastOrNull()?.value ?: resolveCurrentValue(state)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = signalLabel(state.signalType).uppercase(Locale("pt", "BR")),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = state.windowLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF05090E), RoundedCornerShape(6.dp))
                    .border(1.dp, Color(0xFF163043), RoundedCornerShape(6.dp))
                    .padding(horizontal = 14.dp, vertical = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = formatPlotValue(value),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color(0xFF98F5B6),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Normal,
                    )
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color(0xFF98F5B6),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsSection(state: PlotUiState) {
    val values = state.points.map { it.value }
    val current = values.lastOrNull() ?: resolveCurrentValue(state)
    val min = values.minOrNull()
    val max = values.maxOrNull()
    val avg = if (values.isEmpty()) null else values.average()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfoCard("Atual", formatPlotValue(current), Modifier.weight(1f))
            InfoCard("Mínimo", formatPlotValue(min), Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfoCard("Máximo", formatPlotValue(max), Modifier.weight(1f))
            InfoCard("Média", formatPlotValue(avg), Modifier.weight(1f))
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Normal,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> DropdownSelector(
    label: String,
    value: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelected: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
            Box {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    onClick = { expanded = true },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Normal,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(optionLabel(option)) },
                            onClick = {
                                expanded = false
                                onSelected(option)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlotCommandBar(
    state: PlotUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onClear: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Status do gráfico",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (state.isRunning) "Atualizando em tempo real" else "Aguardando leitura",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Normal,
                )
            }

            Text(
                text = "${state.points.size} pts",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary,
                fontWeight = FontWeight.Bold,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FooterActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.PlayArrow,
                tone = MaterialTheme.colorScheme.tertiary,
                enabled = !state.isRunning,
                contentDescription = "Iniciar",
                onClick = onStart,
            )
            FooterActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Stop,
                tone = Color(0xFF14263D),
                enabled = state.isRunning,
                contentDescription = "Parar",
                onClick = onStop,
            )
            FooterActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.DeleteSweep,
                tone = MaterialTheme.colorScheme.primary,
                enabled = true,
                contentDescription = "Limpar",
                onClick = onClear,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FooterActionButton(
    modifier: Modifier,
    icon: ImageVector,
    tone: Color,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = if (enabled) tone else tone.copy(alpha = 0.28f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        onClick = { if (enabled) onClick() },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (tone == MaterialTheme.colorScheme.tertiary) Color(0xFF06240F) else MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun ChartCard(
    modifier: Modifier = Modifier,
    state: PlotUiState,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(if (isFullscreen) 0.dp else 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isFullscreen) 12.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isFullscreen) "Gráfico ao vivo • Tela cheia" else "Gráfico ao vivo",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (isFullscreen) "Pressione e segure para voltar" else "Pressione e segure para ampliar",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                ChartWebView(
                    modifier = Modifier.fillMaxSize(),
                    state = state,
                    onLongPress = onToggleFullscreen,
                )
            }
        }
    }
}

@Composable
private fun FullscreenChart(
    modifier: Modifier = Modifier,
    state: PlotUiState,
    onExitFullscreen: () -> Unit,
) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(0.dp),
    ) {
        ChartCard(
            modifier = Modifier.fillMaxSize(),
            state = state,
            isFullscreen = true,
            onToggleFullscreen = onExitFullscreen,
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ChartWebView(
    modifier: Modifier = Modifier,
    state: PlotUiState,
    onLongPress: () -> Unit,
) {
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val command = remember(state.signalType, state.windowLabel, state.points, state.latestSample.engUnit, state.deviceId) {
        JSONObject().apply {
            put("type", "replace")
            put("title", "AIO")
            put("signal", state.signalType)
            put("windowMs", when (state.windowLabel) {
                "30 s" -> 30_000
                "5 min" -> 300_000
                "15 min" -> 900_000
                else -> 60_000
            })
            put("unit", signalUnit(state))
            put(
                "points",
                JSONArray().apply {
                    state.points.forEach { point ->
                        put(
                            JSONObject().apply {
                                put("timestamp", point.timestamp)
                                put("value", point.value)
                            },
                        )
                    }
                },
            )
        }.toString()
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                isLongClickable = true
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                webViewClient = WebViewClient()
                setOnLongClickListener {
                    currentOnLongPress()
                    true
                }
                loadUrl("file:///android_asset/chart.html")
            }
        },
        update = { webView ->
            webView.setOnLongClickListener {
                currentOnLongPress()
                true
            }
            webView.post {
                webView.evaluateJavascript(
                    "window.__AIO_CHART_COMMAND__ = ${JSONObject.quote(command)};",
                    null,
                )
            }
        },
    )
}

private fun resolveCurrentValue(state: PlotUiState): Double = when (state.signalType) {
    "adc" -> state.latestSample.adc.toDouble()
    "percent" -> state.latestSample.percent ?: 0.0
    "current_ma" -> state.latestSample.currentMa ?: 0.0
    "eng_value" -> state.latestSample.engValue ?: 0.0
    else -> state.latestSample.voltage ?: 0.0
}

private fun signalLabel(signalType: String): String = when (signalType) {
    "adc" -> "ADC"
    "percent" -> "Percentual"
    "current_ma" -> "4-20 mA"
    "eng_value" -> "Engenharia"
    else -> "Tensão"
}

private fun signalUnit(state: PlotUiState): String = when (state.signalType) {
    "adc" -> "ADC"
    "current_ma" -> "mA"
    "eng_value" -> state.latestSample.engUnit.ifBlank { "EU" }
    "percent" -> "%"
    else -> "V"
}

private fun formatPlotValue(value: Double?): String {
    if (value == null) return "---,---"
    return DecimalFormat("0.000", DecimalFormatSymbols(Locale("pt", "BR"))).format(value)
}


