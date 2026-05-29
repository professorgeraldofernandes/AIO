package br.com.dmakerlabs.aio.analog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.UsbOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.dmakerlabs.aio.analog.AnalogTab
import br.com.dmakerlabs.aio.analog.data.BluetoothDeviceOption
import br.com.dmakerlabs.aio.analog.data.UsbSerialDeviceOption
import br.com.dmakerlabs.aio.analog.AnalogUiState
import br.com.dmakerlabs.aio.protocol.AnalogSensorProfile
import br.com.dmakerlabs.aio.protocol.SensorCompatibilityStatus
import br.com.dmakerlabs.aio.protocol.adcRangeLabel
import br.com.dmakerlabs.aio.protocol.adcTechnicalNote
import br.com.dmakerlabs.aio.analog.AnalogViewModel
import br.com.dmakerlabs.aio.analog.ConnectionState
import br.com.dmakerlabs.aio.analog.R
import br.com.dmakerlabs.aio.protocol.CommunicationMode
import br.com.dmakerlabs.aio.protocol.HardwareProfile
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AnalogApp(
    viewModel: AnalogViewModel,
    onShare: () -> Unit,
    onConnectRequested: () -> Unit,
    onRefreshRequested: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    AioAnalogTheme(darkTheme = state.isDarkTheme) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                AppInfoDrawer(
                    appName = "AIO Analog",
                    appSubtitle = "Entrada/Saída Analógica",
                    appDescription = "Aquisição local de sinais analógicos por Wi-Fi HTTP, USB Serial OTG e Bluetooth Classic SPP.",
                    highlights = listOf(
                        "Leitura de ADC, tensão, percentual, 4-20 mA e unidade de engenharia.",
                        "Perfis para Arduino, ESP32 e ESP8266.",
                        "Calibração por 2 pontos ou regressão linear.",
                        "Bluetooth usado apenas para dispositivos já pareados.",
                    ),
                    privacyNote = "Sem conta, sem anúncios e sem envio de leituras para servidores do desenvolvedor.",
                )
            },
            gesturesEnabled = true,
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    HeaderPanel(
                        state = state,
                        onToggleTheme = viewModel::toggleTheme,
                        onShare = onShare,
                    )
                },
                bottomBar = {
                    ConnectionCommandBar(
                        state = state,
                        onConnect = onConnectRequested,
                        onDisconnect = viewModel::disconnect,
                        onRefresh = onRefreshRequested,
                    )
                },
            ) { padding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        DropdownSelector(
                            label = "Página",
                            value = state.selectedTab.title,
                            options = AnalogTab.entries,
                            optionLabel = { it.title },
                            onSelected = viewModel::selectTab,
                        )
                    }

                    item {
                        when (state.selectedTab) {
                            AnalogTab.CONNECTION -> ConnectionTab(state = state, viewModel = viewModel)
                            AnalogTab.ADC -> MetricTab(
                                title = "Leitura",
                                displayValue = formatDisplayValue(state.sample.adc.toDouble()),
                                rawValue = formatDisplayValue(state.sample.adc.toDouble()),
                                unit = "ADC",
                                detailLine = "Faixa de leitura: 0 a ${state.sample.adcMax}",
                                state = state,
                            )
                            AnalogTab.VOLTAGE -> MetricTab(
                                title = "Tensão",
                                displayValue = formatDisplayValue(state.sample.voltage),
                                rawValue = formatDisplayValue(state.sample.rawVoltage ?: state.sample.voltage),
                                unit = "V",
                                detailLine = "Referência: ${formatDisplayValue(state.sample.vref)} V",
                                state = state,
                            )
                            AnalogTab.CURRENT -> MetricTab(
                                title = "4-20 mA",
                                displayValue = formatDisplayValue(state.sample.currentMa),
                                rawValue = formatDisplayValue(state.sample.rawCurrentMa ?: state.sample.currentMa),
                                unit = "mA",
                                detailLine = "Sinal equivalente: ${formatDisplayValue(state.sample.percent)} %",
                                state = state,
                            )
                            AnalogTab.LEVEL -> MetricTab(
                                title = "Nível",
                                displayValue = formatDisplayValue(state.sample.engValue),
                                rawValue = formatDisplayValue(state.sample.rawEngValue ?: state.sample.engValue),
                                unit = state.sample.engUnit.ifBlank { "EU" },
                                detailLine = "Escala de engenharia: ${formatDisplayValue(state.engMin)} a ${formatDisplayValue(state.engMax)} ${state.sample.engUnit}",
                                state = state,
                            )
                            AnalogTab.CALIBRATION -> CalibrationTabPanel(state = state, viewModel = viewModel)
                            AnalogTab.STATUS -> StatusTab(state)
                            AnalogTab.INTEGRATION -> IntegrationTab(state)
                        }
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
private fun HeaderPanel(
    state: AnalogUiState,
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
                    text = "Entrada/Saída Analógica",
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

        ConnectionIndicator(
            connectionState = state.connectionState,
            communicationMode = state.communicationMode,
        )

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
private fun ConnectionIndicator(
    connectionState: ConnectionState,
    communicationMode: CommunicationMode,
) {
    val statusColor = when (connectionState) {
        ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.outline
        ConnectionState.CONNECTING -> Color(0xFFFFC107)
        ConnectionState.CONNECTED -> MaterialTheme.colorScheme.tertiary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = transportStatusIcon(communicationMode, connectionState),
            contentDescription = null,
            tint = statusColor,
        )
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(statusColor, CircleShape),
        )
        Text(
            text = "${communicationLabel(communicationMode)} • ${connectionState.label}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ConnectionTab(
    state: AnalogUiState,
    viewModel: AnalogViewModel,
) {
    val sensorCompatibility = state.selectedSensorProfile.compatibilityFor(state.hardwareProfile)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DropdownSelector(
            label = "Hardware",
            value = state.hardwareProfile.displayName,
            options = HardwareProfile.entries,
            optionLabel = { it.displayName },
            onSelected = viewModel::selectHardware,
        )

        DropdownSelector(
            label = "Sensor analógico",
            value = state.selectedSensorProfile.displayName,
            options = AnalogSensorProfile.entries.toList(),
            optionLabel = { it.displayName },
            onSelected = viewModel::selectSensorProfile,
        )

        DropdownSelector(
            label = "Comunicação",
            value = communicationLabel(state.communicationMode),
            options = CommunicationMode.entries,
            optionLabel = ::communicationLabel,
            onSelected = viewModel::selectCommunication,
        )

        DropdownSelector(
            label = "Pino analógico",
            value = state.sample.pin,
            options = state.hardwareProfile.pins,
            optionLabel = { it },
            onSelected = viewModel::selectAnalogPin,
        )

        InfoCard(
            title = "Faixa ADC da placa",
            value = state.hardwareProfile.adcRangeLabel(),
        )

        TechnicalStatusCard(
            title = "Compatibilidade elétrica",
            headline = sensorCompatibility.headline,
            body = sensorCompatibility.detail,
            status = sensorCompatibility.status,
        )

        TechnicalNoteCard(
            title = "Nota da placa",
            body = state.hardwareProfile.adcTechnicalNote(),
        )

        TechnicalNoteCard(
            title = "Faixa típica do sensor",
            body = "${state.selectedSensorProfile.displayName}: ${state.selectedSensorProfile.outputRangeLabel}. ${state.selectedSensorProfile.quickNote}",
        )

        InputCard(
            label = "ID do dispositivo",
            value = state.deviceId,
            onValueChange = viewModel::updateDeviceId,
        )

        when (state.communicationMode) {
            CommunicationMode.WIFI_HTTP -> {
                InputCard(
                    label = "Endpoint",
                    value = state.endpointUrl,
                    onValueChange = viewModel::updateEndpointUrl,
                )
            }

            CommunicationMode.BLUETOOTH_CLASSIC -> {
                if (state.bluetoothDeviceOptions.isNotEmpty()) {
                    DropdownSelector(
                        label = "Dispositivo Bluetooth",
                        value = state.bluetoothDeviceLabel,
                        options = state.bluetoothDeviceOptions,
                        optionLabel = BluetoothDeviceOption::label,
                        onSelected = viewModel::selectBluetoothDevice,
                    )
                } else {
                    InfoCard(
                        title = "Dispositivo Bluetooth",
                        value = "Pareie o módulo ou placa nas configurações do Android e toque em atualizar para listar HC-05, HC-06, ESP32 Bluetooth Serial ou ponte equivalente.",
                    )
                }
                TechnicalNoteCard(
                    title = "Protocolo Bluetooth",
                    body = "Bluetooth Classic SPP. Arduino Nano, Uno e Mega normalmente usam HC-05 ou HC-06. ESP32 pode usar SPP nativo. ESP8266 requer ponte serial Bluetooth externa.",
                )
                TechnicalNoteCard(
                    title = "Parâmetro serial",
                    body = "No Bluetooth Classic SPP, a taxa serial é ajustada no módulo ou no firmware da placa. O aplicativo só abre a sessão Bluetooth e envia o comando de leitura.",
                )
                TechnicalNoteCard(
                    title = "Comando de leitura",
                    body = "Comando: READ <PINO> | Ex.: READ ${state.sample.pin} | Resposta: JSON AIO ou ADC bruto.",
                )
            }
            CommunicationMode.USB_SERIAL_OTG -> {
                if (state.usbDeviceOptions.isNotEmpty()) {
                    DropdownSelector(
                        label = "Dispositivo USB OTG",
                        value = state.usbDeviceLabel,
                        options = state.usbDeviceOptions,
                        optionLabel = UsbSerialDeviceOption::label,
                        onSelected = viewModel::selectUsbDevice,
                    )
                } else {
                    InfoCard(
                        title = "Dispositivo USB OTG",
                        value = "Conecte o ESP32, ESP8266, Arduino Nano, Uno ou Mega ao cabo OTG e toque em atualizar para varrer a porta serial.",
                    )
                }
                InputCard(
                    label = "Taxa serial (baud)",
                    value = state.serialBaudRate,
                    onValueChange = viewModel::updateSerialBaudRate,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                TechnicalNoteCard(
                    title = "Protocolo serial",
                    body = "Comando: READ <PINO> | Ex.: READ ${state.sample.pin} | Resposta: JSON AIO ou ADC bruto.",
                )
            }
        }
    }
}

@Composable
private fun ConnectionCommandBar(
    state: AnalogUiState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = transportStatusIcon(state.communicationMode, state.connectionState),
                        contentDescription = null,
                        tint = transportStatusColor(state.connectionState),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Conexão",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${communicationLabel(state.communicationMode)} • ${state.connectionState.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Normal,
                    )
                }
            }

            Text(
                text = if (state.isReading) "Leitura ativa" else "Pronto",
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
                label = "Conectar",
                icon = transportConnectIcon(state.communicationMode),
                tone = MaterialTheme.colorScheme.tertiary,
                enabled = state.connectionState != ConnectionState.CONNECTED && state.connectionState != ConnectionState.CONNECTING,
                onClick = onConnect,
            )
            FooterActionButton(
                modifier = Modifier.weight(1f),
                label = "Desconectar",
                icon = transportDisconnectIcon(state.communicationMode),
                tone = Color(0xFF14263D),
                enabled = state.connectionState != ConnectionState.DISCONNECTED,
                onClick = onDisconnect,
            )
            FooterActionButton(
                modifier = Modifier.weight(1f),
                label = "Atualizar",
                icon = Icons.Rounded.Autorenew,
                tone = MaterialTheme.colorScheme.primary,
                enabled = true,
                onClick = onRefresh,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FooterActionButton(
    modifier: Modifier,
    label: String,
    icon: ImageVector,
    tone: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) tone else tone.copy(alpha = 0.28f),
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        onClick = { if (enabled) onClick() },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (tone == MaterialTheme.colorScheme.tertiary) Color(0xFF06240F) else MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun MetricTab(
    title: String,
    displayValue: String,
    rawValue: String,
    unit: String,
    detailLine: String,
    state: AnalogUiState,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DigitalDisplayCard(
            title = title,
            displayValue = displayValue,
            unit = unit,
            detailLine = detailLine,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfoCard("Bruto", rawValue, modifier = Modifier.weight(1f))
            InfoCard("Calibrado", displayValue, modifier = Modifier.weight(1f))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfoCard("Pino", state.sample.pin, modifier = Modifier.weight(1f))
            InfoCard("Última leitura", formatTimestamp(state.sample.timestamp), modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DigitalDisplayCard(
    title: String,
    displayValue: String,
    unit: String,
    detailLine: String,
) {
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
                    text = title.uppercase(Locale("pt", "BR")),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Resolução de 0,001",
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
                        text = displayValue,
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

            Text(
                text = detailLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Normal,
            )
        }
    }
}
@Composable
private fun StatusTab(state: AnalogUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InfoCard("Estado atual", state.sample.status)
        InfoCard("Conexão", state.connectionState.label)
        TerminalLogCard(lines = state.logs.takeLast(12))
    }
}

@Composable
private fun IntegrationTab(state: AnalogUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InfoCard("Barramento local", if (state.publishLocalBus) "Ativo" else "Desativado")
        InfoCard("Espelho do Firebase", if (state.publishFirebaseMirror) "Ativo" else "Desativado")
        InfoCard("Payload atual", state.sample.toJsonString())
    }
}

@Composable
private fun TechnicalStatusCard(
    title: String,
    headline: String,
    body: String,
    status: SensorCompatibilityStatus,
) {
    val accent = when (status) {
        SensorCompatibilityStatus.SAFE -> MaterialTheme.colorScheme.tertiary
        SensorCompatibilityStatus.CAUTION -> Color(0xFFFFC107)
        SensorCompatibilityStatus.WARNING -> Color(0xFFFF7043)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = headline,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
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
}

@Composable
internal fun TechnicalNoteCard(
    title: String,
    body: String,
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
}

@Composable
internal fun InfoCard(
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
internal fun InputCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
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
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(6.dp),
                colors = industrialTextFieldColors(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
                keyboardOptions = keyboardOptions,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> DropdownSelector(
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
                            text = {
                                Text(
                                    text = optionLabel(option),
                                    fontWeight = FontWeight.Normal,
                                )
                            },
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
private fun TerminalLogCard(lines: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1118)),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Monitor serial",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "RX/TX",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF98F5B6),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Normal,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF05090E), RoundedCornerShape(6.dp))
                    .border(1.dp, Color(0xFF163043), RoundedCornerShape(6.dp))
                    .padding(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (lines.isEmpty()) {
                        Text(
                            text = "> aguardando comunicação...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF98F5B6),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Normal,
                        )
                    } else {
                        lines.forEach { line ->
                            Text(
                                text = "> $line",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF98F5B6),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun industrialTextFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
    focusedIndicatorColor = MaterialTheme.colorScheme.tertiary,
    unfocusedIndicatorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    cursorColor = MaterialTheme.colorScheme.tertiary,
)

private fun transportStatusIcon(
    communicationMode: CommunicationMode,
    connectionState: ConnectionState,
): ImageVector = when (communicationMode) {
    CommunicationMode.WIFI_HTTP -> if (connectionState == ConnectionState.CONNECTED) Icons.Rounded.Wifi else Icons.Rounded.WifiOff
    CommunicationMode.BLUETOOTH_CLASSIC -> if (connectionState == ConnectionState.CONNECTED) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled
    CommunicationMode.USB_SERIAL_OTG -> if (connectionState == ConnectionState.DISCONNECTED) Icons.Rounded.UsbOff else Icons.Rounded.Usb
}

private fun transportConnectIcon(communicationMode: CommunicationMode): ImageVector = when (communicationMode) {
    CommunicationMode.WIFI_HTTP -> Icons.Rounded.Wifi
    CommunicationMode.BLUETOOTH_CLASSIC -> Icons.Rounded.Bluetooth
    CommunicationMode.USB_SERIAL_OTG -> Icons.Rounded.Usb
}

private fun transportDisconnectIcon(communicationMode: CommunicationMode): ImageVector = when (communicationMode) {
    CommunicationMode.WIFI_HTTP -> Icons.Rounded.WifiOff
    CommunicationMode.BLUETOOTH_CLASSIC -> Icons.Rounded.BluetoothDisabled
    CommunicationMode.USB_SERIAL_OTG -> Icons.Rounded.UsbOff
}

@Composable
private fun transportStatusColor(connectionState: ConnectionState): Color = when (connectionState) {
    ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.outline
    ConnectionState.CONNECTING -> Color(0xFFFFC107)
    ConnectionState.CONNECTED -> MaterialTheme.colorScheme.tertiary
}

internal fun formatDisplayValue(value: Double?): String {
    if (value == null) return "---,---"
    return DecimalFormat("0.000", DecimalFormatSymbols(Locale("pt", "BR"))).format(value)
}

private fun formatTimestamp(timestamp: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale("pt", "BR")).format(Date(timestamp))

private fun communicationLabel(mode: CommunicationMode): String = when (mode) {
    CommunicationMode.WIFI_HTTP -> "Wi‑Fi"
    CommunicationMode.BLUETOOTH_CLASSIC -> "Bluetooth"
    CommunicationMode.USB_SERIAL_OTG -> "USB Serial OTG"
}












