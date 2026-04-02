# Mapa de Blocos do AIO Plot

## Identidade

- Nome: `AIO Plot`
- Package: `br.com.dmakerlabs.aioplot`
- Screen: `Screen1_AIOPlot`

## Componentes

### Nao visiveis

- `FirebaseDB_Plot`
- `TinyDB_Plot`
- `Clock_Redraw`
- `Notifier_Plot`

### Visiveis

- `Spinner_DeviceID`
- `Spinner_SignalType`
- `Spinner_TimeWindow`
- `BTN_StartPlot`
- `BTN_StopPlot`
- `BTN_Clear`
- `WebViewer_Chart`
- `LBL_CurrentValue`
- `LBL_Min`
- `LBL_Max`
- `LBL_Avg`

## Defaults recomendados

- `FirebaseDB_Plot.ProjectBucket = "aio/live"`
- `Clock_Redraw.TimerEnabled = true`
- `Clock_Redraw.TimerInterval = 250`
- `Spinner_SignalType = adc, voltage, percent, current_ma, eng_value`
- `Spinner_TimeWindow = 30 s, 60 s, 5 min, 15 min`

## Variaveis globais

- `global_plotRunning`
- `global_selectedDeviceId`
- `global_selectedSignal`
- `global_windowMs`
- `global_points`
- `global_currentValue`
- `global_minValue`
- `global_maxValue`
- `global_avgValue`
- `global_knownDevices`

## Estrutura dos pontos em memoria

```json
{
  "timestamp": 1775079600000,
  "value": 2.079
}
```

## Procedimentos sugeridos

- `PROC_LoadPlotConfig()`
- `PROC_SavePlotConfig()`
- `PROC_MapWindowSelection(selection)`
- `PROC_ExtractSignal(payload, signalName)`
- `PROC_AddPoint(timestamp, value)`
- `PROC_PruneWindow()`
- `PROC_RecalculateStats()`
- `PROC_GetSignalUnit(signalName)`
- `PROC_SendChartInit()`
- `PROC_SendChartSeries()`
- `PROC_ClearPlot()`

## Mapa de janela temporal

- `30 s` -> `30000`
- `60 s` -> `60000`
- `5 min` -> `300000`
- `15 min` -> `900000`

## Fluxo principal dos eventos

### `Screen.Initialize`

```text
FirebaseDB_Plot.ProjectBucket = "aio/live"
WebViewer_Chart.GoToUrl("file:///android_asset/chart.html")
carregar TinyDB
enviar comando init para o chart
ativar Clock_Redraw
```

### `Spinner_DeviceID.AfterSelecting`

```text
global_selectedDeviceId = selecao
salvar config
limpar serie atual
reenviar init
```

### `Spinner_SignalType.AfterSelecting`

```text
global_selectedSignal = selecao
salvar config
reenviar init
reenviar serie
```

### `Spinner_TimeWindow.AfterSelecting`

```text
global_windowMs = mapa da selecao
podar pontos antigos
recalcular estatisticas
salvar config
reenviar init
reenviar serie
```

### `BTN_StartPlot.Click`

```text
se nao houver device_id selecionado -> alertar
senao global_plotRunning = true
```

### `BTN_StopPlot.Click`

```text
global_plotRunning = false
```

### `BTN_Clear.Click`

```text
PROC_ClearPlot()
```

### `FirebaseDB_Plot.DataChanged(tag, value)`

```text
se tag nao estiver em global_knownDevices:
  adicionar no spinner

se plot nao estiver ativo -> sair
se tag diferente do device selecionado -> sair

signalValue = PROC_ExtractSignal(value, global_selectedSignal)
timestamp = value["timestamp"] ou Clock.SystemTime

se signalValue existir:
  PROC_AddPoint(timestamp, signalValue)
```

### `Clock_Redraw.Timer`

```text
PROC_PruneWindow()
PROC_RecalculateStats()
PROC_SendChartSeries()
```

## Integracao com o chart.html

O fluxo recomendado no Kodular e:

- o app escreve JSON em `WebViewer_Chart.WebViewString`
- o `chart.html` le via `window.AppInventor.getWebViewString()`
- o HTML redesenha a curva localmente

Comando `init`:

```json
{"type":"init","title":"AIO Plot","signal":"voltage","windowMs":60000,"unit":"V"}
```

Comando `replace`:

```json
{"type":"replace","signal":"voltage","windowMs":60000,"unit":"V","points":[{"timestamp":1775079600000,"value":2.079}]}
```

## Regras de UX

- default em `voltage` com `60 s`
- ao trocar `device_id`, limpar a serie
- se nao houver pontos, mostrar `--`
- descobrir `device_id` automaticamente pelos eventos do Firebase
