# AIO Protocol

## Papel

Módulo compartilhado entre os apps Android e o firmware do hardware.

Ele concentra:

- schema do payload
- exemplos JSON
- convenções de status
- fórmulas oficiais de cálculo
- templates C++ por hardware

## Objetivo

Garantir que qualquer firmware publique dados no mesmo formato esperado pelo `App 1`.

## Firmwares base

- `firmware/esp32-http/esp32-http-template.ino`
- `firmware/esp8266-http/esp8266-http-template.ino`
- `firmware/arduino-bt/arduino-bt-template/arduino-bt-template.ino`
- `firmware/esp32-bt/esp32-bt-template.ino`
- `firmware/esp8266-bt-bridge/esp8266-bt-bridge-template.ino`
- `firmware/arduino-usb-otg/arduino-usb-otg-template/arduino-usb-otg-template.ino`
- `firmware/esp32-usb-otg/esp32-usb-otg-template.ino`
- `firmware/esp8266-usb-otg/esp8266-usb-otg-template.ino`

## Protocolos suportados pelo App 1

### Wi‑Fi HTTP

O firmware expõe um endpoint que responde um payload JSON AIO.

### USB Serial OTG

O `App 1` envia por serial comandos como:

- `READ A0`
- `READ A1`
- `READ GPIO34`
- `PING`

O firmware pode responder de duas formas:

- payload JSON AIO
- valor ADC bruto em uma linha, por exemplo `512`

### Bluetooth Classic

O `App 1` usa o mesmo padrão lógico do USB serial:

- `READ`
- `READ A0`
- `READ GPIO34`
- `PIN A0`
- `PING`

O firmware responde com uma linha JSON AIO ou ADC bruto, conforme o template adotado.

## Fórmulas de cálculo

As fórmulas oficiais usadas no projeto estão documentadas em:

- `docs/analog-calculations.md`

Resumo das principais conversões:

```text
voltage = (adc / adc_max) * vref
percent = clamp((adc / adc_max) * 100, 0, 100)
current_ma = 4 + (percent * 16 / 100)
eng_value = eng_min + ((percent / 100) * (eng_max - eng_min))
```

Status do sinal:

```text
current_ma < 4   -> ABAIXO_DA_FAIXA
current_ma > 20  -> SATURADO
senão            -> OK
```
