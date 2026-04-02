# App 3 no PC

## Como o hardware é reconhecido no desktop

No PC, o `chart.html` não acessa USB, COM ou rede por conta própria.

Ele passa a fazer isso quando é carregado dentro do wrapper desktop do `App 3`, que injeta a API `window.aioDesktop`.

## Modos suportados

- `Wi‑Fi HTTP`: leitura direta do endpoint configurado
- `USB Serial / COM`: leitura serial de placas conectadas no PC
- `Bluetooth SPP / COM`: leitura serial de módulos pareados no Windows que apareçam como porta COM

## Mapeamento prático

- `Arduino Nano`, `Arduino Uno`, `Arduino Mega`: USB serial ou Bluetooth SPP via COM
- `ESP32`: USB serial, Bluetooth SPP ou Wi‑Fi HTTP
- `ESP8266`: USB serial, Wi‑Fi HTTP ou Bluetooth com ponte externa via COM

## Observação sobre Bluetooth no Windows

Para `HC-05`, `HC-06` e `ESP32 Bluetooth Serial`, o caminho mais estável no PC é:

1. parear o dispositivo no Windows
2. confirmar qual `COM` foi criada
3. selecionar essa porta no `App 3`

## Próximo passo de uso

No diretório `desktop/aio-scada-desktop`:

- instalar dependências com `npm.cmd install`
- iniciar com `npm.cmd start`
