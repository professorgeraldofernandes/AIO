# Build Android

## O que ja esta pronto

- `JDK 17` instalado em `C:\Program Files\Microsoft\jdk-17.0.18.8-hotspot`
- `Android SDK` configurado em `C:\Android`
- `Gradle Wrapper` gerado em `android/`
- build `debug` validado com sucesso

## APKs gerados

- `android/app-analog/build/outputs/apk/debug/app-analog-debug.apk`
- `android/app-plot/build/outputs/apk/debug/app-plot-debug.apk`

## Como rebuildar

Opcoes:

1. executar `scripts/build-android.ps1`
2. ou rodar manualmente:

```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.18.8-hotspot"
$env:ANDROID_HOME = "C:\Android"
cd C:\CODEX\AIO\android
.\gradlew.bat assembleDebug
```

## Observacao

O build mostrou um aviso de compatibilidade de XML do SDK, mas os dois APKs `debug` foram gerados com sucesso.
