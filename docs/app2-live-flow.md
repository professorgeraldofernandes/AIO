# Fluxo em Tempo Real do App 2

## Como funciona

O `chart.html` não faz leitura direta de Arduino, ESP32, ESP8266, Bluetooth, USB ou Wi‑Fi.

O fluxo atual é:

1. O hardware responde ao `App 1` pelo transporte configurado.
2. O `App 1` converte a leitura para `AnalogSample`.
3. O `App 1` publica a amostra para o `App 2` por broadcast Android explícito.
4. O `App 2` filtra a amostra pelo `device_id` selecionado.
5. O `App 2` envia comandos JSON para o `chart.html` dentro do `WebView`.
6. O `chart.html` desenha a curva e atualiza as estatísticas.

## Comportamento importante

- o `App 2` precisa estar aberto para receber as amostras
- a janela de tempo é aplicada em memória no próprio `App 2`
- o toque longo no gráfico alterna o modo tela cheia

## Ponte usada

Arquivo compartilhado:

- `android/shared-protocol/src/main/java/br/com/dmakerlabs/aio/protocol/AioRealtimeBridge.kt`

Ação publicada:

- `br.com.dmakerlabs.aio.ACTION_LIVE_SAMPLE`
