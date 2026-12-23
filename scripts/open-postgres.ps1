$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
& (Join-Path $PSScriptRoot 'start-postgres-local.ps1')
$secrets = @(Get-Content (Join-Path $projectRoot 'backend\data\postgres-local-credentials.secret'))
$previousPassword = $env:PGPASSWORD
try {
    $env:PGPASSWORD = [System.Net.NetworkCredential]::new('', (ConvertTo-SecureString $secrets[1])).Password
    & 'C:\Program Files\PostgreSQL\18\bin\psql.exe' -X -w -h 127.0.0.1 -p 55432 -U shopledger -d shopledger
} finally {
    $env:PGPASSWORD = $previousPassword
}
