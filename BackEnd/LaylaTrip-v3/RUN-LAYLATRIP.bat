@echo off
setlocal
cd /d "%~dp0"
title LaylaTrip - Local Development
echo ==================================================
echo LaylaTrip v1.4 - React + Spring Boot local launch
echo ==================================================
echo Local H2 storage; production uses PostgreSQL.
echo No fake supplier inventory, payments or booking confirmations.
echo.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-windows.ps1"
if errorlevel 1 (
  echo.
  echo Startup encountered a problem. See the last ERROR line above.
)
echo.
pause
