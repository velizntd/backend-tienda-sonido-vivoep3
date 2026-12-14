$ErrorActionPreference = "Stop"

$clave = Read-Host "Password de MySQL" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $clave).Password

$secret = [Environment]::GetEnvironmentVariable("JWT_SECRET", "User")

if ([string]::IsNullOrWhiteSpace($secret)) {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $secret = [Convert]::ToBase64String($bytes)
    $rng.Dispose()
}

$env:JWT_SECRET = $secret

$claveInterna = [Environment]::GetEnvironmentVariable("INTERNAL_SERVICE_KEY", "User")

if ([string]::IsNullOrWhiteSpace($claveInterna)) {
    $claveInterna = [guid]::NewGuid().ToString("N")
}

$env:INTERNAL_SERVICE_KEY = $claveInterna

[Environment]::SetEnvironmentVariable("JWT_SECRET", $env:JWT_SECRET, "User")
[Environment]::SetEnvironmentVariable("DB_PASSWORD", $env:DB_PASSWORD, "User")
[Environment]::SetEnvironmentVariable("INTERNAL_SERVICE_KEY", $env:INTERNAL_SERVICE_KEY, "User")

Write-Host "Variables configuradas correctamente." -ForegroundColor Green
