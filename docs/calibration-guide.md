# Guia de Calibracao

## Finalidade

A calibracao atual do AIO corrige a leitura no software, sem alterar o firmware da placa.

Em outras palavras:

- o hardware continua enviando o valor bruto
- o App 1 e o App 3 aplicam `ganho` e `offset` depois da aquisicao
- o sistema mostra `Bruto x Calibrado` ao mesmo tempo

Isso e util para:

- comissionamento de sensores
- ajuste rapido em bancada
- compensacao de erro de offset e escala
- validar o comportamento antes de levar os coeficientes para o C++

## O que ela faz hoje

- corrige `tensao`, `percentual`, `corrente 4-20 mA` ou `valor de engenharia`
- suporta `2 pontos` ou `regressao linear`
- preserva o valor bruto para diagnostico
- salva o perfil no Android por `device_id + hardware + pino + sinal`
- no desktop, nesta versao, o ajuste vale para a sessao atual

## O que ela ainda nao faz

- nao grava automaticamente os coeficientes no firmware C++
- nao substitui uma calibracao metrologica formal
- ainda nao persiste a calibracao do desktop apos fechar o app

## Modos de calibracao

### 1. Calibracao de 2 pontos

Use quando o sensor for aproximadamente linear e voce tiver um ponto baixo e um ponto alto de referencia.

Formula:

```text
ganho = (referencia2 - referencia1) / (medido2 - medido1)
offset = referencia1 - ganho * medido1
calibrado = bruto * ganho + offset
```

### 2. Regressao linear

Use quando quiser capturar `3` ou mais pontos e calcular a melhor reta media para todo o curso do sensor.

Formula geral:

```text
calibrado = bruto * ganho + offset
```

Mas aqui `ganho` e `offset` sao obtidos por ajuste linear de multiplos pontos.

## Exemplo pratico: potenciometro

O caso mais comum e usar o potenciometro como um sinal de `0 a 100`.

### Quando usar `2 pontos`

Recomendado para quase todos os testes com potenciometro.

Passo a passo:

1. Conecte a placa e confirme que a leitura varia ao girar o potenciometro.
2. Escolha o sinal a calibrar.
   Para potenciometro, normalmente use `Percentual` ou `Valor de engenharia`.
3. Escolha o modo `2 pontos`.
4. Gire o potenciometro para o minimo fisico.
5. Digite a `Referencia real`, por exemplo `0`.
6. Clique em `Capturar ponto`.
7. Gire o potenciometro para o maximo fisico.
8. Digite a `Referencia real`, por exemplo `100`.
9. Clique em `Capturar ponto`.
10. Clique em `Aplicar calibracao`.

Exemplo:

```text
P1: bruto 10.655 -> referencia 0.000
P2: bruto 91.398 -> referencia 100.000
```

Depois disso, qualquer valor entre esses dois pontos passa a ser corrigido automaticamente.

### Quando usar `Regressao`

Use se quiser melhorar o ajuste em todo o curso do potenciometro.

Exemplo de pontos:

```text
0
25
50
75
100
```

Em cada posicao:

1. coloque o potenciometro na posicao desejada
2. informe a referencia real
3. clique em `Capturar ponto`

Ao final, clique em `Aplicar calibracao`.

## Como interpretar `Bruto x Calibrado`

- `Bruto`: valor original lido do hardware
- `Calibrado`: valor corrigido pelo perfil ativo

Se ambos estiverem iguais, isso significa:

- nao ha calibracao ativa
- ou o ajuste atual nao mudou aquele ponto

## Quando vale levar o ajuste para o firmware

Depois de validar que o ajuste esta correto no app, voce pode usar os coeficientes calculados como base para uma futura calibracao no C++.

Fluxo recomendado:

1. testar o sensor com leitura bruta
2. calibrar no app
3. validar em campo
4. so depois mover o ajuste para o firmware, se realmente fizer sentido
