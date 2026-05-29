# Dados, Privacidade e Permissoes

## Resumo recomendado

Os apps nao exigem login, nao possuem anuncios e nao enviam dados para servidores do desenvolvedor.

As leituras de sensores sao processadas localmente no aparelho. No AIO Analog, comandos e leituras podem trafegar entre o Android e o hardware configurado pelo usuario por Wi-Fi local, USB OTG ou Bluetooth Classic. O compartilhamento de status acontece somente quando o usuario usa a acao de compartilhar do Android.

## AIO Analog - permissoes declaradas

- `INTERNET`: comunica com endpoints HTTP locais de hardware configurado pelo usuario.
- `ACCESS_NETWORK_STATE`: verifica disponibilidade de rede para o modo Wi-Fi HTTP.
- `BLUETOOTH` com `maxSdkVersion=30`: compatibilidade legada com Android 11 ou anterior.
- `BLUETOOTH_ADMIN` com `maxSdkVersion=30`: compatibilidade legada com Android 11 ou anterior.
- `BLUETOOTH_CONNECT`: lista dispositivos Bluetooth Classic ja pareados e abre conexao SPP.

Permissoes removidas/evitadas:

- `BLUETOOTH_SCAN`: removida, porque o app nao faz varredura BLE nem descoberta de dispositivos.
- `ACCESS_FINE_LOCATION`: nao declarada.
- `ACCESS_COARSE_LOCATION`: nao declarada.

Declaracao sugerida para Nearby devices/Bluetooth:

> O app usa Bluetooth Classic SPP somente para listar e conectar dispositivos ja pareados pelo usuario no Android, como HC-05, HC-06 ou ESP32 SPP. O app nao usa Bluetooth para inferir localizacao, rastrear proximidade de pessoas ou realizar varredura BLE.

## AIO Plot - permissoes declaradas

O AIO Plot nao declara permissoes perigosas na build preparada para a Play Store. Ele recebe amostras locais do AIO Analog e renderiza o grafico no proprio dispositivo.

## Formulario de seguranca de dados

Sugestao de preenchimento, assumindo que a build publicada nao inclua analytics, anuncios, crash reporting externo ou SDKs de terceiros com coleta:

- O app coleta ou compartilha dados obrigatorios de usuario? `Nao`.
- O app envia dados para servidores do desenvolvedor? `Nao`.
- O usuario pode solicitar exclusao de dados? `Nao aplicavel`, porque nao ha conta nem armazenamento no servidor.
- Os dados sao criptografados em transito? `Nao aplicavel` para coleta pelo desenvolvedor; as conexoes de hardware local seguem a configuracao do proprio usuario.
- O usuario pode apagar dados locais? `Sim`, apagando os dados do app nas configuracoes do Android.

Dados locais do AIO Analog:

- perfis de calibracao salvos no dispositivo;
- configuracoes e leituras em memoria durante o uso;
- dispositivo Bluetooth selecionado durante a sessao.

Dados locais do AIO Plot:

- amostras recebidas em memoria durante a sessao;
- preferencias temporarias de visualizacao.
