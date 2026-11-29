# LaylaTrip v1.3.1 - one-click LOCAL development startup.
# Stores real local user accounts in a persistent H2 DB; never creates fake inventory or payments.
# Production remains separate via RUN-PRODUCTION.bat and PostgreSQL credentials.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
Write-Host ''
Write-Host 'LaylaTrip - LOCAL launch (no PostgreSQL password required)' -ForegroundColor Cyan
Write-Host 'Local-only H2 storage; real supplier access is separately configured.' -ForegroundColor DarkCyan

# Generate a per-install secret the first time; don't ship hard-coded credentials.
$localEnv = Join-Path $PSScriptRoot '.env.local'
$existingSecret = $null
if (Test-Path $localEnv) {
    foreach ($line in Get-Content $localEnv) {
        if ($line -match "^(LAYLA_OLLAMA_URL|LAYLA_OLLAMA_MODEL|LAYLA_OTP_ENABLED|SPRING_MAIL_HOST|SPRING_MAIL_PORT|SPRING_MAIL_USERNAME|SPRING_MAIL_PASSWORD|SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH|SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE|SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_REQUIRED|LAYLA_MAIL_FROM|LAYLA_PUBLIC_URL)=(.*)$") { [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2].Trim(), "Process") }
        if ($line -match '^JWT_SECRET_BASE64\s*=\s*(\S+)\s*$') { $existingSecret = $Matches[1] }
    }
}
if ([string]::IsNullOrWhiteSpace($existingSecret)) {
    $secretBytes = New-Object 'byte[]' 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($secretBytes) } finally { $rng.Dispose() }
    $existingSecret = [Convert]::ToBase64String($secretBytes)
    if (Test-Path $localEnv) {
        Add-Content -LiteralPath $localEnv -Value ('JWT_SECRET_BASE64=' + $existingSecret) -Encoding ASCII
    } else {
        Set-Content -LiteralPath $localEnv -Value @('# Local machine only - do not upload or commit.', ('JWT_SECRET_BASE64=' + $existingSecret)) -Encoding ASCII
    }
    Write-Host 'Created a private local JWT key in .env.local' -ForegroundColor Green
}
try {
    $raw = [Convert]::FromBase64String($existingSecret)
    if ($raw.Length -lt 32) { throw 'JWT key too short.' }
} catch { throw 'Invalid JWT_SECRET_BASE64 in .env.local. Restore a valid base64 secret of at least 32 bytes.' }
$env:JWT_SECRET_BASE64 = $existingSecret
$env:SPRING_PROFILES_ACTIVE = 'local'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:8080,http://127.0.0.1:8080'
$env:APP_DEMO_ENABLED = 'false'

# Optional local supplier token, never printed. No supplier token => clear unavailable state.
if (Test-Path $localEnv) {
    foreach ($line in Get-Content $localEnv) {
        if ($line -match "^(LAYLA_OLLAMA_URL|LAYLA_OLLAMA_MODEL|LAYLA_OTP_ENABLED|SPRING_MAIL_HOST|SPRING_MAIL_PORT|SPRING_MAIL_USERNAME|SPRING_MAIL_PASSWORD|SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH|SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE|SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_REQUIRED|LAYLA_MAIL_FROM|LAYLA_PUBLIC_URL)=(.*)$") { [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2].Trim(), "Process") }
        if ($line -match '^LAYLA_ADMIN_EMAIL\s*=\s*(.+)\s*$') { $env:LAYLA_ADMIN_EMAIL = $Matches[1].Trim() }
        if ($line -match '^DUFFEL_ACCESS_TOKEN\s*=\s*(.+)\s*$') {
            $token = $Matches[1].Trim().Trim('"').Trim("'")
            if ($token -and $token -notmatch '^(REPLACE|YOUR_|PLACEHOLDER)') { $env:DUFFEL_ACCESS_TOKEN = $token }
        }
    }
}

# Avoid crashing with an opaque port-in-use exception.
try {
    $listeners = @(Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue)
    if ($listeners.Count -gt 0) {
        $owner = ($listeners | Select-Object -First 1).OwningProcess
        throw "Port 8080 is being used by PID $owner. Close the old LaylaTrip terminal before starting this version."
    }
} catch [System.Management.Automation.CommandNotFoundException] {
    # Older Windows systems may lack Get-NetTCPConnection; Boot will report the conflict.
}

$java = Get-Command java -ErrorAction SilentlyContinue
if (-not $java) { throw 'Java 17 or newer is required. Install JDK 17 and retry.' }
New-Item -ItemType Directory -Force -Path (Join-Path $PSScriptRoot 'data') | Out-Null

# Prefer already installed Gradle, then project wrapper, then previously downloaded distribution.
$gradleCmd = Get-Command gradle -ErrorAction SilentlyContinue
$localWrapper = Join-Path $PSScriptRoot 'gradlew.bat'
$tools = Join-Path $env:USERPROFILE 'LaylaTripTools'
$gradleExe = Join-Path $tools 'gradle-8.14.8\bin\gradle.bat'
if ($gradleCmd) { $gradleExecutable = $gradleCmd.Source }
elseif (Test-Path $localWrapper) { $gradleExecutable = $localWrapper }
else {
    if (-not (Test-Path $gradleExe)) {
        New-Item -ItemType Directory -Force -Path $tools | Out-Null
        $zip = Join-Path $tools 'gradle-8.14.8-bin.zip'
        Write-Host 'Downloading Gradle 8.14.8 (first run only)...' -ForegroundColor Yellow
        try {
            Invoke-WebRequest -UseBasicParsing -Uri 'https://services.gradle.org/distributions/gradle-8.14.8-bin.zip' -OutFile $zip
            Expand-Archive -LiteralPath $zip -DestinationPath $tools -Force
        } catch {
            throw ('Gradle installation failed. Check your internet connection. Details: ' + $_.Exception.Message)
        } finally {
            if (Test-Path $zip) { Remove-Item -LiteralPath $zip -Force }
        }
    }
    $gradleExecutable = $gradleExe
}

Write-Host ''
Write-Host 'Starting LaylaTrip at http://localhost:8080' -ForegroundColor Green
Write-Host 'Accounts persist in .\data\laylatrip-local.mv.db; no live bookings or payments are enabled.'
if ([string]::IsNullOrWhiteSpace($env:DUFFEL_ACCESS_TOKEN)) {
    Write-Host 'Live flight/hotel search unavailable until you add a supplier API token.' -ForegroundColor Yellow
}
& $gradleExecutable bootRun --args='--spring.profiles.active=local'
if ($LASTEXITCODE -ne 0) { throw "Gradle bootRun exited with code $LASTEXITCODE. See the error above." }
