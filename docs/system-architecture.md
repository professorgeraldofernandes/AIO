# Arquitetura da Suite Local

## Visao geral

A suite foi dividida em quatro modulos:

- `App 1 - AIO Analog`: app Android para aquisicao, normalizacao e publicacao dos dados.
- `App 2 - AIO Plot Android`: app Android de graficos em tempo real.
- `App 3 - AIO SCADA Desktop`: supervisorio para PC.
- `App 4 - AIO Protocol`: pacote compartilhado com protocolo, exemplos e templates C++.

## Fluxo local atual no Android

`Hardware -> App 1 -> amostra normalizada -> calibracao opcional -> broadcast Android explicito -> App 2 -> chart.html`

Detalhamento:

1. O hardware responde por `Wi-Fi HTTP`, `Bluetooth Classic` ou `USB Serial OTG`.
2. O `App 1` converte a resposta em `AnalogSample` normalizado.
3. O `App 1` pode aplicar um perfil local de calibracao por `device_id + hardware + pino + sinal`.
4. O `App 1` publica a amostra para o `App 2` por broadcast Android explicito (`AioRealtimeBridge`).
5. O `App 2` armazena a janela de amostras em memoria e envia comandos JSON para o `chart.html` no `WebView`.
6. O `chart.html` renderiza o grafico e as estatisticas em tempo real.

## Fluxo local no PC

`Hardware -> App 3 desktop -> amostra normalizada -> calibracao opcional -> chart.html`

Detalhamento:

1. O wrapper desktop detecta `COM/serial` e `Wi-Fi HTTP` localmente.
2. No Windows, `USB` e `Bluetooth SPP` sao tratados como porta `COM` quando o sistema os expoe dessa forma.
3. O wrapper desktop injeta a API `window.aioDesktop` no `chart.html`.
4. O runtime desktop pode aplicar calibracao local na sessao atual, preservando `Bruto x Calibrado`.
5. O `chart.html` habilita automaticamente o modo aquisicao local e passa a comandar a leitura no PC.

## Camada de calibracao

Hoje a calibracao do AIO e uma camada de ajuste no software, nao no firmware.

- a leitura original e preservada como `Bruto`
- o valor corrigido aparece como `Calibrado`
- o ajuste pode ser feito por `2 pontos` ou `regressao linear`
- o Android salva o perfil localmente
- o desktop aplica o ajuste na sessao atual

Guia detalhado:

- `docs/calibration-guide.md`

## Contrato de payload

```json
{
  "device_id": "ESP32_01",
  "hardware": "ESP32",
  "pin": "GPIO34",
  "adc": 2580,
  "adc_max": 4095,
  "vref": 3.3,
  "voltage": 2.079,
  "percent": 63.0,
  "current_ma": 14.08,
  "eng_value": 63.0,
  "eng_unit": "%",
  "status": "OK",
  "timestamp": 1775079600000
}
```

Campos obrigatorios recebidos do hardware:

- `device_id`
- `hardware`
- `pin`
- `adc`
- `adc_max`
- `vref`
- `timestamp`

Campos derivados calculados pelo runtime quando ausentes:

- `voltage`
- `percent`
- `current_ma`
- `eng_value`

## Formulas oficiais

As formulas usadas pelo runtime compartilhado estao centralizadas em:

- `docs/analog-calculations.md`

Resumo:

```text
voltage = (adc / adc_max) * vref
percent = clamp((adc / adc_max) * 100, 0, 100)
current_ma = 4 + (percent * 16 / 100)
eng_value = eng_min + ((percent / 100) * (eng_max - eng_min))
```

## Reaproveitamento do runtime grafico

O motor de graficos em HTML fica em `packages/chart-runtime`.

- `App 2` usa esse runtime dentro de um wrapper Android.
- `App 3` usa o mesmo runtime em um wrapper desktop com `Electron`.

## Proximas evolucoes naturais

1. Persistencia da calibracao no desktop.
2. Exportacao de coeficientes para firmware C++.
3. Gateway `Modbus TCP/RTU`.
4. Modos `MQTT publish/subscribe`.
