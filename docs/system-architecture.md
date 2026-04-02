# Arquitetura da Suíte Local

## Visão geral

A suíte foi dividida em quatro módulos:

- `App 1 - AIO Analog`: app Android para aquisição, normalização e publicação dos dados.
- `App 2 - AIO Plot Android`: app Android de gráficos em tempo real.
- `App 3 - AIO SCADA Desktop`: supervisório para PC.
- `App 4 - AIO Protocol`: pacote compartilhado com protocolo, exemplos e templates C++.

## Fluxo local atual no Android

`Hardware -> App 1 -> broadcast Android explícito -> App 2 -> chart.html`

Detalhamento:

1. O hardware responde por `Wi‑Fi HTTP`, `Bluetooth Classic` ou `USB Serial OTG`.
2. O `App 1` converte a resposta em `AnalogSample` normalizado.
3. O `App 1` publica a amostra para o `App 2` por broadcast Android explícito (`AioRealtimeBridge`).
4. O `App 2` armazena a janela de amostras em memória e envia comandos JSON para o `chart.html` no `WebView`.
5. O `chart.html` renderiza o gráfico e as estatísticas em tempo real.

## Fluxo local no PC

`Hardware -> App 3 desktop -> chart.html`

Detalhamento:

1. O wrapper desktop detecta `COM/serial` e `Wi‑Fi HTTP` localmente.
2. No Windows, `USB` e `Bluetooth SPP` são tratados como porta `COM` quando o sistema os expõe dessa forma.
3. O wrapper desktop injeta a API `window.aioDesktop` no `chart.html`.
4. O `chart.html` habilita automaticamente o modo aquisição local e passa a comandar a leitura no PC.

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

Campos obrigatórios recebidos do hardware:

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

## Fórmulas oficiais

As fórmulas usadas pelo runtime compartilhado estão centralizadas em:

- `docs/analog-calculations.md`

Resumo:

```text
voltage = (adc / adc_max) * vref
percent = clamp((adc / adc_max) * 100, 0, 100)
current_ma = 4 + (percent * 16 / 100)
eng_value = eng_min + ((percent / 100) * (eng_max - eng_min))
```

## Reaproveitamento do runtime gráfico

O motor de gráficos em HTML fica em `packages/chart-runtime`.

- `App 2` usa esse runtime dentro de um wrapper Android.
- `App 3` usa o mesmo runtime em um wrapper desktop com `Electron`.

## Próximas evoluções naturais

1. Persistência opcional de histórico no `App 1`.
2. Exportação de dados e capturas no `App 3`.
3. Espelhamento remoto opcional para nuvem/Firebase.
