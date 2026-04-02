# AIO SCADA Desktop

## Papel

Supervisório para PC construído sobre o mesmo runtime do `App 2`.

## Estado atual

O App 3 agora já nasce como wrapper desktop do `packages/chart-runtime/chart.html`.

Ele pode:

- listar portas `COM` do PC
- falar com hardware por `USB Serial / COM`
- falar com módulos Bluetooth `SPP` pareados no Windows quando eles aparecerem como `COM`
- ler `Wi‑Fi HTTP`
- plotar os mesmos sinais do App 2 em tempo real

## Fluxo no PC

`Hardware -> wrapper desktop -> chart.html`

## Arquivos principais

- `desktop/aio-scada-desktop/main.js`
- `desktop/aio-scada-desktop/preload.js`
- `desktop/aio-scada-desktop/src/main/desktopAnalogService.js`
- `packages/chart-runtime/chart.html`
- `packages/chart-runtime/chart-desktop.js`

## Observação importante

O `chart.html` continua sendo o motor gráfico.

Quem acessa o hardware no PC é o wrapper desktop. O runtime detecta a API `aioDesktop` e habilita o modo aquisição local automaticamente.
