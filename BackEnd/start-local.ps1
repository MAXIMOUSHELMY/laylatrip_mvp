$envFile = Join-Path $PSScriptRoot '.env'
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        if ($_ -match '^\s*([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
            [Environment]::SetEnvironmentVariable($matches[1], $matches[2].Trim().Trim('"').Trim("'"), 'Process')
        }
    }
}
if (-not $env:CORS_ALLOWED_ORIGINS) { $env:CORS_ALLOWED_ORIGINS = 'http://localhost:3000,http://127.0.0.1:3000' }
$ErrorActionPreference = 'Stop'
if (-not $env:SPRING_DATASOURCE_URL) {
    throw 'Set SPRING_DATASOURCE_URL to your dedicated local integration database. See frontend-handover/SETUP.md.'
}
if ($env:SPRING_DATASOURCE_URL -notmatch '^jdbc:postgresql://(localhost|127\.0\.0\.1):[0-9]+/[A-Za-z0-9_-]+$') {
    throw 'The local runner expects a loopback PostgreSQL URL with an explicit port and database name.'
}
if (-not $env:DB_USERNAME -or -not $env:DB_PASSWORD -or -not $env:JWT_SECRET_BASE64) {
    throw 'Set DB_USERNAME, DB_PASSWORD and JWT_SECRET_BASE64 in your process environment.'
}
$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:SERVER_ADDRESS = '127.0.0.1'
Push-Location $PSScriptRoot
try {
    & .\gradlew.bat bootRun
    if ($LASTEXITCODE -ne 0) { throw "Gradle bootRun failed with exit code $LASTEXITCODE" }
} finally {
    Pop-Location
}