$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
& (Join-Path $PSScriptRoot 'start-postgres-local.ps1')
$secretFile = Join-Path $projectRoot 'backend\data\postgres-local-credentials.secret'
$secrets = @(Get-Content -LiteralPath $secretFile)
$appSecret = ConvertTo-SecureString $secrets[1]
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $appSecret).Password
$env:DB_URL = 'jdbc:postgresql://127.0.0.1:55432/shopledger'
$env:DB_USERNAME = 'shopledger'
if (Test-Path 'C:\Program Files\Java\jdk-21\bin\java.exe') {
    $env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
    $env:Path = "$env:JAVA_HOME\bin;$env:Path"
}
Push-Location (Join-Path $projectRoot 'backend')
try { & mvn.cmd spring-boot:run } finally {
    Pop-Location
    Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
}
