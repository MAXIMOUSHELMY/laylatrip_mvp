$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$localGradle=Join-Path $env:USERPROFILE 'LaylaTripTools\gradle-8.14.8\bin\gradle.bat'
if(Get-Command gradle -ErrorAction SilentlyContinue){ & gradle test }
elseif(Test-Path $localGradle){ & $localGradle test }
else { Write-Host 'Run start-windows.ps1 once to download Gradle first.'; exit 1 }
