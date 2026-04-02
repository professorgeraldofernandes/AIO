# Blueprint da Solucao

## Visao geral

A solucao foi organizada em dois APKs para manter responsabilidades separadas:

- `AIO Core` (`br.com.dmakerlabs.aio`): conecta ao hardware, recebe amostras, normaliza os campos, mostra o dado em varias representacoes e publica no Firebase.
- `AIO Plot` (`br.com.dmakerlabs.aioplot`): consome o Firebase em tempo real, guarda a janela de amostras em memoria e desenha os graficos localmente.

Arquitetura recomendada:

`Hardware -> AIO Core -> Firebase Realtime Database -> AIO Plot`

Esse fluxo evita dependencias delicadas de comunicacao direta entre APKs e fica alinhado com as capacidades nativas do Kodular.

## Prioridade de hardware

1. `ESP32`
2. `ESP8266`
3. `Arduino Nano`
4. `Arduino Uno`
5. `Arduino Mega`

## Perfis padrao por hardware

| Hardware | ADC max | Vref padrao | Pinos/canal | Observacao |
| --- | ---: | ---: | --- | --- |
| ESP32 | 4095 | 3.3 | GPIO32, GPIO33, GPIO34, GPIO35, GPIO36, GPIO39 | Preferir ADC1 com Wi-Fi |
| ESP8266 | 1023 | 3.3 | A0 | Canal unico |
| Arduino Nano | 1023 | 5.0 | A0 a A5 | A6/A7 dependem da placa |
| Arduino Uno | 1023 | 5.0 | A0 a A5 | Perfil padrao 5 V |
| Arduino Mega | 1023 | 5.0 | A0 a A15 | Maior quantidade de canais |

## Modos de comunicacao

### v1 principal

- `Wi-Fi HTTP`
  - `ESP32`
  - `ESP8266`
- `Bluetooth Classic`
  - `Arduino Nano`
  - `Arduino Uno`
  - `Arduino Mega`
  - `ESP32` com serial Bluetooth, se desejado

### v2 posterior

- `USB Serial OTG`
  - manter fora da primeira entrega para evitar dependencia de extensoes sensiveis no Android 12+

## Contrato de dados padronizado

O `AIO Core` deve trabalhar com um payload unico, mesmo quando parte dos campos vier ausente.

Exemplo:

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

### Campos minimos recomendados vindos do hardware

- `device_id`
- `hardware`
- `pin`
- `adc`
- `adc_max`
- `vref`
- `timestamp`

Se `voltage`, `percent`, `current_ma` e `eng_value` nao vierem do hardware, o `AIO Core` deve calcula-los.

## Formulas internas do AIO Core

- `voltage = (adc / adc_max) * vref`
- `percent = (adc / adc_max) * 100`
- `current_ma = 4 + (percent * 16 / 100)`
- `eng_value = eng_min + ((percent / 100) * (eng_max - eng_min))`

### Faixas praticas

- `percent < 0` -> tratar como `0`
- `percent > 100` -> tratar como `100`
- `current_ma < 4` -> status `ABAIXO_DA_FAIXA`
- `current_ma > 20` -> status `SATURADO`
- caso contrario -> status `NORMAL`

## Estrutura do Firebase

### Publicacao em tempo real

Caminho:

`aio/live/{device_id}`

Exemplo:

```json
{
  "hardware": "ESP32",
  "pin": "GPIO34",
  "adc": 2580,
  "voltage": 2.079,
  "percent": 63.0,
  "current_ma": 14.08,
  "eng_value": 63.0,
  "eng_unit": "%",
  "status": "OK",
  "timestamp": 1775079600000
}
```

### Historico

Caminho:

`aio/history/{device_id}/{timestamp}`

Regra sugerida:

- `live`: publicar a cada leitura valida
- `history`: publicar a cada `1000 ms` ou `2000 ms`

## Estrategia de UI

### AIO Core

Usar uma unica tela com arranjos internos ocultos/visiveis:

- `Conexao`
- `Leitura ADC`
- `Tensao`
- `4-20 mA`
- `Barra de nivel`
- `Status`
- `Integracao`

### AIO Plot

Uma unica tela com:

- selecao de `device_id`
- selecao do tipo de sinal
- selecao da janela temporal
- botoes de iniciar, parar e limpar
- `WebViewer` com `chart.html`
- estatisticas locais

## Roadmap recomendado

### AIO Core

- `v1.0.0`: conexao, leitura ADC, tensao, 4-20 mA, barra de nivel, status
- `v1.1.0`: Firebase `live`
- `v1.2.0`: historico, filtros, alarmes

### AIO Plot

- `v1.0.0`: leitura `live`, grafico ao vivo, escolha do sinal
- `v1.1.0`: estatisticas, janelas de tempo, exportacao futura

## Decisoes de implementacao

- Preferir `ESP32` e `ESP8266` na primeira entrega por simplicidade operacional.
- Manter `ADC1` no `ESP32` para evitar conflito com Wi-Fi.
- Refletir na UI que o `ESP8266` possui apenas `A0`.
- Tratar `Bluetooth Classic` como segunda etapa.
- Nao depender de extensoes Android sensiveis para a versao inicial.
