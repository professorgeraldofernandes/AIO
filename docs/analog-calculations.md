# Cálculos Analógicos do AIO

Este documento consolida as fórmulas usadas pelo `AIO Analog` e pelo módulo compartilhado `shared-protocol` para normalizar leituras analógicas.

A implementação de referência está em:

- `android/shared-protocol/src/main/java/br/com/dmakerlabs/aio/protocol/AnalogMath.kt`
- `android/shared-protocol/src/main/java/br/com/dmakerlabs/aio/protocol/AnalogSample.kt`

## Entradas mínimas esperadas

O hardware pode enviar apenas:

- `adc`
- `adc_max`
- `vref`

Com isso, o app calcula internamente os demais campos derivados.

## Variáveis usadas

- `adc`: valor bruto lido no conversor analógico-digital
- `adc_max`: valor máximo do ADC da placa
- `vref`: tensão de referência usada para a conversão
- `eng_min`: valor mínimo da escala de engenharia
- `eng_max`: valor máximo da escala de engenharia

## Fórmulas principais

### 1. Fração do ADC

```text
adc_fraction = adc / adc_max
```

Essa fração representa a posição da leitura dentro da escala total do ADC.

### 2. Tensão calculada

```text
voltage = (adc / adc_max) * vref
```

Exemplo:

```text
adc = 512
adc_max = 1023
vref = 5,0 V

voltage = (512 / 1023) * 5,0 = 2,502 V
```

### 3. Percentual da escala

Fórmula base:

```text
percent_raw = (adc / adc_max) * 100
```

Fórmula aplicada no projeto:

```text
percent = clamp(percent_raw, 0, 100)
```

Ou seja, o percentual nunca fica abaixo de `0` nem acima de `100`.

### 4. Corrente equivalente em 4–20 mA

```text
current_ma = 4 + (percent * 16 / 100)
```

Como a faixa útil entre `4 mA` e `20 mA` tem amplitude de `16 mA`, o percentual é convertido linearmente dentro dessa janela.

Exemplo:

```text
percent = 50
current_ma = 4 + (50 * 16 / 100) = 12 mA
```

### 5. Valor em unidade de engenharia

```text
eng_value = eng_min + ((percent / 100) * (eng_max - eng_min))
```

Exemplo:

```text
eng_min = 0
eng_max = 100
percent = 63

eng_value = 0 + ((63 / 100) * (100 - 0)) = 63
```

Outro exemplo:

```text
eng_min = 0
eng_max = 10
percent = 50

eng_value = 0 + ((50 / 100) * 10) = 5
```

## Regras de status do sinal

O status de sinal usado pelo projeto segue a corrente equivalente calculada:

```text
se current_ma < 4    -> ABAIXO_DA_FAIXA
se current_ma > 20   -> SATURADO
caso contrário       -> OK
```

## Comportamento de normalização

O `AIO Analog` e o `shared-protocol` seguem estas regras:

- se `voltage` vier no payload, o valor recebido é mantido
- se `percent` vier no payload, o valor recebido é mantido
- se `current_ma` vier no payload, o valor recebido é mantido
- se `eng_value` vier no payload, o valor recebido é mantido
- se algum desses campos faltar, o app calcula usando as fórmulas acima
- o `status` é calculado automaticamente, a menos que o payload já traga um `status` explícito

## Fórmulas por placa

As fórmulas são as mesmas para todas as placas. O que muda é `adc_max` e, em geral, `vref`.

### Arduino Uno / Nano / Mega

```text
adc_max = 1023
vref padrão = 5,0 V
```

### ESP32

```text
adc_max = 4095
vref padrão de projeto = 3,3 V
```

Observação:

- a faixa prática do ESP32 depende da atenuação configurada
- em projetos com Wi‑Fi, prefira canais do `ADC1`

### ESP8266

```text
adc_max = 1023
vref padrão de projeto = 3,3 V
```

## Exemplo completo

```text
adc = 2580
adc_max = 4095
vref = 3,3 V
eng_min = 0
eng_max = 100
```

Passo a passo:

```text
adc_fraction = 2580 / 4095 = 0,6300
voltage = 0,6300 * 3,3 = 2,079 V
percent = 63,00
current_ma = 4 + (63 * 16 / 100) = 14,08 mA
eng_value = 0 + ((63 / 100) * 100) = 63,00
status = OK
```
