# LaylaTrip supplier-enabled application; uses real PostgreSQL and no demo data.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
Write-Host 'LaylaTrip — supplier-backed environment' -ForegroundColor Cyan
$envFile = Join-Path $PSScriptRoot '.env.production.local'
if (Test-Path $envFile) {
    foreach ($line in Get-Content $envFile) {
        $entry = $line.Trim()
        if (-not $entry -or $entry.StartsWith('#')) { continue }
        $parts = $entry.Split('=', 2)
        if ($parts.Count -eq 2 -and $parts[0].Trim() -match '^[A-Z][A-Z0-9_]*$') {
            [Environment]::SetEnvironmentVariable($parts[0].Trim(), $parts[1].Trim().Trim('"').Trim("'"), 'Process')
        }
    }
}
foreach ($key in @('DB_URL', 'DB_USER', 'DB_PASSWORD', 'JWT_SECRET_BASE64')) {
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($key))) {
        throw "Missing $key. Create .env.production.local using .env.production.example. PostgreSQL and a private JWT secret are required. No demo fallback will start."
    }
}
$java = Get-Command java -ErrorAction SilentlyContinue
if (-not $java) { throw 'Java 17+ is required. Install Temurin JDK 17.' }
$env:SPRING_PROFILES_ACTIVE = 'production'
$gradle = Get-Command gradle -ErrorAction SilentlyContinue
if ($gradle) { & gradle bootRun --args='--spring.profiles.active=production'; exit $LASTEXITCODE }
$tools = Join-Path $env:USERPROFILE 'LaylaTripTools'
$dist = Join-Path $tools 'gradle-8.14.8'
$exe = Join-Path $dist 'bin\gradle.bat'
if (-not (Test-Path $exe)) {
    New-Item -ItemType Directory -Force -Path $tools | Out-Null
    $zip = Join-Path $tools 'gradle-8.14.8-bin.zip'
    Write-Host 'Downloading Gradle 8.14.8 from the official distribution...'
    Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-8.14.8-bin.zip' -OutFile $zip
    Expand-Archive $zip -DestinationPath $tools -Force
    Remove-Item $zip
}
Write-Host 'Starting LaylaTrip on http://localhost:8080' -ForegroundColor Green
if ([string]::IsNullOrWhiteSpace($env:DUFFEL_ACCESS_TOKEN)) { Write-Warning 'DUFFEL_ACCESS_TOKEN not configured. Search will return 503, never fake prices.' }
& $exe bootRun --args='--spring.profiles.active=production'
exit $LASTEXITCODE
