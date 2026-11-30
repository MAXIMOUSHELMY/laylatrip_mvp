param([Parameter(Mandatory = $true)][string]$PostgresBin, [switch]$Offline, [string]$LoadConcurrency)

$ErrorActionPreference = 'Stop'
$PostgresBin = (Resolve-Path -LiteralPath $PostgresBin).Path
$port = 55483
$root = Join-Path $PSScriptRoot ('build/pg-test-' + [guid]::NewGuid().ToString('N'))
$data = Join-Path $root 'data'
$log = Join-Path $root 'postgres.log'
$started = $false
$previous = $env:LAYLATRIP_RUN_POSTGRES_TESTS
$previousLoad = $env:LAYLATRIP_LOAD_CONCURRENCY
if ($LoadConcurrency -and $LoadConcurrency -notin @('100','500','1000','5000')) { throw 'Unsupported load concurrency' }

function Invoke-Checked([string]$program, [string[]]$arguments) {
    & (Join-Path $PostgresBin $program) @arguments
    if ($LASTEXITCODE -ne 0) { throw "$program failed with exit code $LASTEXITCODE" }
}

New-Item -ItemType Directory -Path $root -Force | Out-Null
Push-Location $PSScriptRoot
try {
    Invoke-Checked 'initdb.exe' @('-D', $data, '-U', 'laylatrip_test', '--auth=trust', '--no-locale', '-E', 'UTF8')
    Invoke-Checked 'pg_ctl.exe' @('-D', $data, '-l', $log, '-o',
        "-h 127.0.0.1 -p $port -c cluster_name=laylatrip_automated_test", '-w', 'start')
    $started = $true
    Invoke-Checked 'createdb.exe' @('-h', '127.0.0.1', '-p', "$port", '-U', 'laylatrip_test', 'laylatrip_test')
    $env:LAYLATRIP_RUN_POSTGRES_TESTS = 'true'
    if ($LoadConcurrency) { $env:LAYLATRIP_LOAD_CONCURRENCY = $LoadConcurrency }
    $gradleArgs = @('test', '--rerun', '--console=plain')
    if ($Offline) { $gradleArgs += '--offline' }
    & .\gradlew.bat @gradleArgs
    if ($LASTEXITCODE -ne 0) { throw "Gradle tests failed with exit code $LASTEXITCODE" }
} finally {
    $env:LAYLATRIP_RUN_POSTGRES_TESTS = $previous
    $env:LAYLATRIP_LOAD_CONCURRENCY = $previousLoad
    try {
        if ($started) {
            Invoke-Checked 'pg_ctl.exe' @('-D', $data, '-m', 'fast', '-w', 'stop')
        }
    } finally {
        Pop-Location
    }
}
