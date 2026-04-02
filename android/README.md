# Android Suite

Projeto Android multiapp com dois APKs:

- `app-analog` -> `br.com.dmakerlabs.aio`
- `app-plot` -> `br.com.dmakerlabs.aioplot`
- `shared-protocol` -> biblioteca Android compartilhada

## Requisitos para build

- `JDK 17`
- `Android SDK 34`
- `Gradle Wrapper`

## Estado atual

O ambiente local já gera APKs `debug` e `release`.

### App 1 - AIO Analog

Suportes implementados:

- `Wi‑Fi HTTP` real
- `USB Serial OTG` real para `Arduino Nano`, `Arduino Uno`, `Arduino Mega`, `ESP32` e `ESP8266`
- `Bluetooth Classic` real para `Arduino Nano`, `Arduino Uno`, `Arduino Mega` e `ESP32`
- `ESP8266` em Bluetooth via ponte serial externa, como `HC-05` ou `HC-06`

### App 2 - AIO Plot

- wrapper Android do runtime de gráfico compartilhado
- interface industrial alinhada ao App 1
- gráfico com modo tela cheia por toque longo
- consumo de amostras reais do `App 1` por broadcast Android explícito

## Ponte em tempo real

A comunicação local entre os apps usa `AioRealtimeBridge` no módulo `shared-protocol`.

Fluxo:

`hardware -> app-analog -> AnalogSample normalizado -> broadcast explícito -> app-plot -> chart.html`

Observação:

- o `App 2` precisa estar aberto para receber as amostras em tempo real
- o `chart.html` não acessa o hardware diretamente
