# Run from a dedicated PowerShell process. Use an empty local database named layla_chat_dev.
# Requires Java 25 and PostgreSQL 18. Use only synthetic test data.
# In another terminal under FrontEnd: npm ci, then set REACT_APP_API_URL
# to http://127.0.0.1:8080/api and run npm start on localhost:3000.
# Email is disabled. After registering the synthetic account locally, use
# pgAdmin on layla_chat_dev ONLY to create the same fixture as the tests:
# UPDATE users SET account_state='ACTIVE',email_verified_at=CURRENT_TIMESTAMP
# WHERE current_database()='layla_chat_dev' AND email='layla-test@example.com'
# AND account_state='PENDING';
# Log in again after activating the fixture or restarting this script.
param([string]$DbUser = 'postgres', [ValidateRange(1,65535)][int]$DbPort = 5432)
$ErrorActionPreference = 'Stop'

function Read-LaylaSecret([string]$Prompt) {
    $secure = Read-Host $Prompt -AsSecureString
    if ($secure.Length -eq 0) { throw 'A nonempty value is required.' }
    return [System.Net.NetworkCredential]::new('', $secure).Password
}

$settings = @{
    SPRING_DATASOURCE_URL = "jdbc:postgresql://127.0.0.1:$DbPort/layla_chat_dev"
    DB_USERNAME = $DbUser
    CORS_ALLOWED_ORIGINS = 'http://localhost:3000'
    AI_PROVIDER = 'gemini'
    GEMINI_DAILY_CALLS = '100'
    GEMINI_USER_DAILY_CALLS = '20'
    SERVER_PORT = '8080'
    SERVER_ADDRESS = '127.0.0.1'
    SPRING_PROFILES_ACTIVE = 'dev'
    EMAIL_MODE = 'disabled'
}
$settings.DB_PASSWORD = Read-LaylaSecret 'Local PostgreSQL password'
$settings.GEMINI_API_KEY = Read-LaylaSecret 'Gemini API key'
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
$settings.JWT_SECRET_BASE64 = [Convert]::ToBase64String($bytes)
$previous = @{}
try {
    foreach ($name in $settings.Keys) {
        $previous[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
        [Environment]::SetEnvironmentVariable($name, $settings[$name], 'Process')
    }
    & (Join-Path $PSScriptRoot 'start-local.ps1')
} finally {
    foreach ($name in $previous.Keys) {
        [Environment]::SetEnvironmentVariable($name, $previous[$name], 'Process')
    }
}
