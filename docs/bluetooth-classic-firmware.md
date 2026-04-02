# Firmware Bluetooth Classic

## Visão geral

O `App 1` usa Bluetooth Classic no perfil serial (`SPP`).

Os comandos aceitos pelos templates são:

- `READ`
- `READ A0`
- `READ GPIO34`
- `PIN A0`
- `PING`

A resposta ideal é uma linha JSON AIO. O app também aceita ADC bruto em uma linha quando o template for simplificado.

## Arduino Nano, Uno e Mega

Template:

- `packages/aio-protocol/firmware/arduino-bt/arduino-bt-template/arduino-bt-template.ino`

Uso típico:

- `Nano` ou `Uno` com `HC-05` ou `HC-06` em `SoftwareSerial`
- `Mega` com `HC-05` ou `HC-06` em `Serial1`

## ESP32

Template:

- `packages/aio-protocol/firmware/esp32-bt/esp32-bt-template.ino`

Uso típico:

- Bluetooth Serial nativo via `BluetoothSerial`
- preferir pinos do `ADC1` para leitura analógica

## ESP8266

Template:

- `packages/aio-protocol/firmware/esp8266-bt-bridge/esp8266-bt-bridge-template.ino`

Observação:

- o `ESP8266` não tem Bluetooth nativo
- é necessário usar uma ponte serial externa, como `HC-05` ou `HC-06`

## Nota prática

No Android, o dispositivo Bluetooth precisa estar previamente pareado nas configurações do sistema antes da conexão pelo `App 1`.
