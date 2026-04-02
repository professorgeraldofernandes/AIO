@echo off
setlocal
cd /d "%~dp0"
if not exist node_modules (
  echo Dependencias nao encontradas. Execute primeiro: npm.cmd install
  pause
  exit /b 1
)
start "AIO SCADA Desktop" cmd /c "npm.cmd start"
