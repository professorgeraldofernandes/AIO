$ErrorActionPreference = "Stop"

$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.18.8-hotspot"
$env:ANDROID_HOME = "C:\Android"

Push-Location "C:\CODEX\AIO\android"
try {
    & ".\gradlew.bat" assembleDebug
} finally {
    Pop-Location
}
