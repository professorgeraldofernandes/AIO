# Sensores Analógicos e Faixa ADC

O `AIO Analog` agora inclui perfis práticos de sensores para orientar testes em bancada e evitar sobretensão no ADC.

## Sensores já previstos na interface

- Potenciômetro
- LDR / Fotoresistor
- Termistor NTC/PTC
- LM35 / TMP36
- Umidade do solo analógico
- Sensor de gás MQ com AO
- Som / Microfone analógico
- Sensor de chama analógico
- FSR / Sensor de força
- Flex sensor
- Joystick analógico
- Transdutor de pressão analógico
- Sensor de corrente/tensão analógico
- Sensor de nível analógico
- Sensor Hall linear

## Regras por placa

### Arduino Uno / Nano / Mega

- ADC de 10 bits
- Faixa padrão: `0 a 5,0 V`
- Sensores e módulos `0–5 V` costumam funcionar diretamente, desde que o sinal não ultrapasse a referência

### ESP32

- ADC de 12 bits
- Trabalhar dentro de `0 a 3,3 V`
- Preferir pinos do `ADC1` em projetos com Wi‑Fi
- Sensores ou módulos `0–5 V` normalmente exigem divisor ou condicionamento analógico

### ESP8266

- ADC único de 10 bits
- Um canal analógico por vez
- Trabalhar dentro da faixa suportada pelo `A0` da placa
- Saídas acima de `3,3 V` exigem proteção, divisor ou escala adequada

## Regra de ouro

Antes de ligar qualquer sensor analógico:

1. verifique a faixa de saída do sensor
2. compare com a faixa aceita pelo ADC da placa
3. adicione divisor, filtro ou amplificação quando necessário

## Comportamento no app

Na aba `Conexão`, o app cruza `hardware + sensor analógico` e mostra:

- faixa ADC da placa
- compatibilidade elétrica
- nota técnica da placa
- faixa típica do sensor

Isso não substitui o datasheet, mas reduz bastante o risco de ligação incorreta em bancada.
