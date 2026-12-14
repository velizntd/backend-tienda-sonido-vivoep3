$ErrorActionPreference = "Stop"

$clave = Read-Host "Password de MySQL" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $clave).Password

$mysql = Get-ChildItem "C:\laragon\bin\mysql" -Recurse -Filter mysql.exe -ErrorAction SilentlyContinue |
    Select-Object -First 1 -ExpandProperty FullName

if ($mysql) {
    $sql = "CREATE USER IF NOT EXISTS 'sonidovivo_app'@'localhost' IDENTIFIED BY '$($env:DB_PASSWORD)'; " +
        "ALTER USER 'sonidovivo_app'@'localhost' IDENTIFIED BY '$($env:DB_PASSWORD)'; " +
        'GRANT ALL PRIVILEGES ON `sonidovivo%`.* TO ''sonidovivo_app''@''localhost''; FLUSH PRIVILEGES;'

    & $mysql -u root -e $sql

    if ($LASTEXITCODE -eq 0) {
        Write-Host "Usuario sonidovivo_app listo en MySQL." -ForegroundColor Green
    } else {
        Write-Host "No se pudo crear el usuario sonidovivo_app con root. Usa el SQL del README." -ForegroundColor Yellow
    }
} else {
    Write-Host "No se encontro MySQL en C:\laragon. Crea el usuario sonidovivo_app con el SQL del README." -ForegroundColor Yellow
}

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
