# Roteiro da Comunidade

## Proposito

A suite AIO existe para ajudar estudantes, makers, tecnicos, integradores e professores a adquirir sinais analogicos de hardware acessivel, normalizar esses dados de forma consistente e visualiza-los em Android e Windows com a mesma linguagem operacional.

## O que ja esta entregue

- aquisicao analogica no Android por `Wi-Fi HTTP`, `Bluetooth Classic` e `USB Serial OTG`
- plotagem em tempo real no Android com runtime compartilhado
- supervisao no Windows com `USB / COM`, `Bluetooth SPP / COM` e `Wi-Fi HTTP`
- auto deteccao da melhor `COM` no desktop
- assistente de calibracao com `2 pontos` e `regressao linear`
- comparativo `Bruto x Calibrado`
- templates de firmware para Arduino, ESP32 e ESP8266
- pacote desktop com firmwares incluidos para facilitar a conexao inicial

## Melhorias de alto valor

- persistencia da calibracao tambem no desktop
- exportacao dos coeficientes de calibracao para uso no firmware C++
- sistema de alarmes por faixa, variacao e perda de sinal
- exportacao CSV e JSON no Android e no desktop
- historico com filtros, reproducao e comparacao
- gateway `Modbus TCP/RTU`
- modos de publicacao e assinatura `MQTT`
- aquisicao multicanal e dashboards
- onboarding guiado para usuarios leigos
- mais idiomas e exemplos completos por sensor

## Como a comunidade pode ajudar

- validar diagramas de ligacao para modulos especificos
- compartilhar presets testados de firmware por placa e sensor
- contribuir com exemplos de calibracao em bancada
- enviar capturas, datasets e paineis SCADA
- melhorar a acessibilidade do instalador e do runtime desktop
- reportar bugs informando hardware, transporte, firmware e logs de serial
