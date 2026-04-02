# Recomendacao de Stack

## App 1 - AIO Analog

Recomendacao:

- `Kotlin + Jetpack Compose`
- servidor local `HTTP/WebSocket` embutido

Motivo:

- melhor acesso a `Bluetooth Classic`
- melhor controle de permissoes Android
- mais adequado para comunicacao com hardware

## App 2 - AIO Plot Android

Recomendacao:

- wrapper Android com `WebView`
- runtime visual em `packages/chart-runtime/chart.html`

Motivo:

- reaproveita o motor HTML
- facilita empacotamento em APK
- mantem a camada grafica desacoplada

## App 3 - AIO SCADA Desktop

Recomendacao:

- `Electron` com bridge local para `COM/serial`, `Wi‑Fi HTTP` e `chart.html`
- mesma base visual do `chart-runtime`, com o runtime habilitando modo desktop quando detectar `window.aioDesktop`

Motivo:

- acelera a evolucao do App 2 para PC
- permite adicionar telas supervisiorias sem reescrever os graficos

## App 4 - AIO Protocol

Recomendacao:

- modulo documental + templates `C++`

Motivo:

- o firmware precisa de exemplos claros por hardware
- o contrato de dados deve permanecer independente do app cliente

