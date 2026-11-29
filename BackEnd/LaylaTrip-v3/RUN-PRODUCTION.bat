@echo off
setlocal
cd /d "%~dp0"
title LaylaTrip - Production (PostgreSQL Required)
echo LaylaTrip PRODUCTION - requires .env.production.local and real PostgreSQL credentials.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-production-windows.ps1"
if errorlevel 1 echo Production startup failed; review the error above.
pause
