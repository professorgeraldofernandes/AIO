# AIO Analog

## Papel

App Android principal da suíte.

Responsabilidades:

- conectar com `ESP32`, `ESP8266`, `Arduino Nano`, `Arduino Uno` e `Arduino Mega`
- adquirir amostras por `Wi‑Fi HTTP`, `Bluetooth Classic` e `USB Serial OTG`
- normalizar o payload
- calcular `voltage`, `percent`, `current_ma` e `eng_value`
- publicar amostras ao `App 2` em tempo real por broadcast Android explícito

## Transportes atuais

- `Wi‑Fi HTTP`: pronto
- `USB Serial OTG`: pronto
- `Bluetooth Classic`: pronto

## UI mínima

- aba de conexão
- aba de leitura ADC
- aba de tensão
- aba de 4-20 mA
- aba de nível
- aba de status
- aba de integração

## Fórmulas de cálculo

As fórmulas oficiais do projeto estão em:

- `docs/analog-calculations.md`

Resumo operacional:

```text
voltage = (adc / adc_max) * vref
percent = clamp((adc / adc_max) * 100, 0, 100)
current_ma = 4 + (percent * 16 / 100)
eng_value = eng_min + ((percent / 100) * (eng_max - eng_min))
```
