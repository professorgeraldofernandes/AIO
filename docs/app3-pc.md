# App 3 no PC

## Como o hardware e reconhecido no desktop

No PC, o `chart.html` nao acessa USB, COM ou rede por conta propria.

Ele passa a fazer isso quando e carregado dentro do wrapper desktop do `App 3`, que injeta a API `window.aioDesktop`.

## Modos suportados

- `Wi-Fi HTTP`: leitura direta do endpoint configurado
- `USB Serial / COM`: leitura serial de placas conectadas no PC
- `Bluetooth SPP / COM`: leitura serial de modulos pareados no Windows que aparecam como porta COM

## Mapeamento pratico

- `Arduino Nano`, `Arduino Uno`, `Arduino Mega`: USB serial ou Bluetooth SPP via COM
- `ESP32`: USB serial, Bluetooth SPP ou Wi-Fi HTTP
- `ESP8266`: USB serial, Wi-Fi HTTP ou Bluetooth com ponte externa via COM

## Observacao sobre Bluetooth no Windows

Para `HC-05`, `HC-06` e `ESP32 Bluetooth Serial`, o caminho mais estavel no PC e:

1. parear o dispositivo no Windows
2. confirmar qual `COM` foi criada
3. selecionar essa porta no `App 3`

## Como o usuario final deve usar

O usuario final nao precisa usar `npm`.

Os caminhos recomendados sao:

- instalador Windows: `releases/desktop/AIO-SCADA-Desktop-Setup-1.1.0.exe`
- versao portatil: asset `AIO-SCADA-Desktop-Windows-Unpacked-1.1.0.zip` publicado no GitHub Releases

## Firmwares incluidos

O pacote desktop inclui:

- `resources/firmware`
- `resources/docs`

Com isso, o usuario pode instalar o app, localizar o firmware certo e preparar a placa sem depender do repositorio fonte.
