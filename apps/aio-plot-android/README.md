# AIO Plot Android

## Papel

App Android de gráficos em tempo real.

Esse módulo empacota o runtime HTML compartilhado e recebe amostras já normalizadas do `App 1`.

## Fonte de dados atual

- broadcast Android explícito enviado pelo `App 1`

Fluxo:

`App 1 -> AioRealtimeBridge -> App 2 -> chart.html`

## Funções mínimas

- selecionar `device_id`
- selecionar sinal: `adc`, `voltage`, `percent`, `current_ma`, `eng_value`
- selecionar janela: `30 s`, `60 s`, `5 min`, `15 min`
- mostrar `atual`, `mínimo`, `máximo` e `média`
- plotar gráfico ao vivo

## Runtime compartilhado

Baseado em `packages/chart-runtime/chart.html`

Observação importante:

- o `chart.html` não acessa o hardware diretamente
- ele apenas renderiza os pontos recebidos pelo `App 2`
