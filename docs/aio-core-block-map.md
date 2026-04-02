# Mapa de Blocos do AIO Core

## Identidade

- Nome: `AIO Core`
- Package: `br.com.dmakerlabs.aio`
- Screen: `Screen1_AIOCore`

## Estrutura principal

### Arranjos visiveis

- `VSA_Tab_Conexao`
- `VSA_Tab_ADC`
- `VSA_Tab_Tensao`
- `VSA_Tab_420`
- `VSA_Tab_Nivel`
- `VSA_Tab_Status`
- `VSA_Tab_Integracao`

### Componentes nao visiveis

- `Notifier_Main`
- `TinyDB_Config`
- `Clock_Poll`
- `Clock_Watchdog`
- `Clock_PublishHistory`
- `BluetoothClient_Main`
- `Web_Main`
- `FirebaseDB_Main`

## Defaults recomendados

- `Clock_Poll.TimerEnabled = false`
- `Clock_Watchdog.TimerEnabled = true`
- `Clock_Watchdog.TimerInterval = 1000`
- `Clock_PublishHistory.TimerEnabled = true`
- `Clock_PublishHistory.TimerInterval = 1000`
- `BluetoothClient_Main.DelimiterByte = 10`
- `Web_Main.Timeout = 4000`
- `FirebaseDB_Main.ProjectBucket = "aio"`

## Variaveis globais

- `global_hardware`
- `global_commMode`
- `global_deviceId`
- `global_pin`
- `global_adc`
- `global_adcMax`
- `global_vref`
- `global_voltage`
- `global_percent`
- `global_currentMA`
- `global_engMin`
- `global_engMax`
- `global_engValue`
- `global_engUnit`
- `global_status`
- `global_lastTimestamp`
- `global_isConnected`
- `global_isReading`
- `global_publishLive`
- `global_publishHistory`
- `global_pollInterval`
- `global_historyInterval`
- `global_lastPacketMillis`
- `global_lastHistoryPublishMillis`
- `global_pendingHistoryPayload`

## Perfis automaticos por hardware

- `ESP32` -> `adcMax=4095`, `vref=3.3`, pinos `GPIO32,33,34,35,36,39`
- `ESP8266` -> `adcMax=1023`, `vref=3.3`, pino fixo `A0`
- `Nano` e `Uno` -> `adcMax=1023`, `vref=5.0`, pinos `A0..A5`
- `Mega` -> `adcMax=1023`, `vref=5.0`, pinos `A0..A15`

## Procedimentos sugeridos

- `PROC_ShowTab(tabName)`
- `PROC_LoadConfig()`
- `PROC_SaveConfig()`
- `PROC_ApplyHardwareProfile(hardware)`
- `PROC_UpdateConnectionStatus(texto, cor)`
- `PROC_AppendLog(message)`
- `PROC_ValidateConnectionInputs()`
- `PROC_BuildRequestUrl()`
- `PROC_RequestRead()`
- `PROC_ProcessarPacote(textoRecebido)`
- `PROC_NormalizePayload(payload)`
- `PROC_CalculateDerivedValues()`
- `PROC_EvaluateSignalStatus()`
- `PROC_UpdateUI()`
- `PROC_BuildFirebaseLivePayload()`
- `PROC_PublishLive()`
- `PROC_PublishHistoryNow()`
- `PROC_HandleDisconnect(reason)`

## Regras de calculo

```text
voltage = (adc / adc_max) * vref
percent = (adc / adc_max) * 100
percent limitado entre 0 e 100
current_ma = 4 + (percent * 16 / 100)
eng_value = eng_min + ((percent / 100) * (eng_max - eng_min))
```

## Fluxo principal dos eventos

### `Screen.Initialize`

```text
desativar Clock_Poll
ativar Clock_Watchdog e Clock_PublishHistory
carregar TinyDB
aplicar ultima configuracao
mostrar aba Conexao
status = Desconectado
```

### `ListPicker_Hardware.AfterPicking`

```text
global_hardware = selecao
PROC_ApplyHardwareProfile(global_hardware)
```

### `BTN_Conectar.Click`

```text
se campos invalidos -> alertar e sair
se Wi-Fi -> montar URL e chamar Web_Main.Get
se Bluetooth -> conectar dispositivo selecionado
se conectou -> global_isConnected = true
```

### `BTN_StartRead.Click`

```text
global_isReading = true
Clock_Poll.TimerInterval = global_pollInterval
Clock_Poll.TimerEnabled = true
```

### `BTN_StopRead.Click`

```text
global_isReading = false
Clock_Poll.TimerEnabled = false
```

### `Clock_Poll.Timer`

```text
se nao estiver lendo -> sair
se Wi-Fi -> Web_Main.Get
se Bluetooth request/response -> SendText("READ\n")
se houver bytes no Bluetooth -> ReceiveText(-1) e processar
```

### `Web_Main.GotText`

```text
se responseCode = 200:
  global_isConnected = true
  PROC_ProcessarPacote(responseContent)
senao:
  registrar erro HTTP
```

### `PROC_ProcessarPacote`

```text
validar JSON
normalizar campos minimos
calcular voltage, percent, current_ma e eng_value se faltarem
atualizar labels e barras
salvar timestamp
publicar live se habilitado
guardar snapshot para historico
```

### `Clock_PublishHistory.Timer`

```text
se publishHistory ativo e existir payload pendente:
  se passou global_historyInterval:
    publicar em aio/history/{device_id}/{timestamp}
```

### `Clock_Watchdog.Timer`

```text
se Clock.SystemTime - global_lastPacketMillis > global_pollInterval * 3:
  sinalizar perda de comunicacao
```

## Buckets do Firebase

- `aio/live/{device_id}`
- `aio/history/{device_id}/{timestamp}`

## Observacoes de implementacao

- No `ESP32`, preferir `ADC1` quando o Wi-Fi estiver ativo.
- No `ESP8266`, travar a interface para `A0`.
- Nao usar `USB Serial OTG` na primeira versao.
