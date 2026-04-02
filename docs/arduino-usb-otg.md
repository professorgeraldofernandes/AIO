# USB Serial OTG no App 1

Estado em 2 de abril de 2026:

O `AIO Analog` agora suporta leitura real por `USB Serial OTG` para:

- `Arduino Nano`
- `Arduino Uno`
- `Arduino Mega`
- `ESP32`
- `ESP8266`

## Como o app conversa com o hardware

O app abre a porta serial OTG, configura `115200 baud` e envia:

- `READ A0`
- `READ A1`
- `READ GPIO34`
- `READ GPIO35`
- ...

A resposta pode ser:

- JSON AIO completo
- JSON parcial com `adc`, `adc_max` e `vref`
- valor ADC bruto em uma única linha, como `512`

## Cabo e ligação

Você precisa de:

- celular Android com suporte OTG
- adaptador ou cabo OTG de dados
- cabo USB de dados do hardware

Ligação do potenciômetro:

- `Arduino Nano`, `Arduino Uno`, `Arduino Mega`: uma ponta em `5V`, uma em `GND` e o cursor no analógico selecionado
- `ESP32`: uma ponta em `3V3`, uma em `GND` e o cursor em `GPIO32`, `GPIO33`, `GPIO34`, `GPIO35`, `GPIO36` ou `GPIO39`
- `ESP8266`: usar `A0` conforme a placa de desenvolvimento

## Sketches base

Use como ponto de partida:

- `packages/aio-protocol/firmware/arduino-usb-otg/arduino-usb-otg-template.ino`
- `packages/aio-protocol/firmware/esp32-usb-otg/esp32-usb-otg-template.ino`
- `packages/aio-protocol/firmware/esp8266-usb-otg/esp8266-usb-otg-template.ino`

## Fluxo no app

Na aba `Conexão`:

- selecione o hardware
- selecione `USB Serial OTG`
- selecione o `Pino analógico`
- conecte o hardware ao OTG
- toque em `Atualizar` para varrer o dispositivo USB
- toque em `Conectar`

## Observações importantes

- Para `ESP32`, prefira `ADC1` se o projeto também usar Wi‑Fi.
- `ESP8266` tem apenas `A0`.
- Se o firmware não enviar `timestamp`, o app usa o horário do celular.
- O reconhecimento USB depende da ponte serial da placa, como `CP210x`, `CH34x`, `FTDI`, `Prolific` ou USB nativo compatível.
