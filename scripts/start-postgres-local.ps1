$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$pgBin = 'C:\Program Files\PostgreSQL\18\bin'
$dataDir = Join-Path $projectRoot 'backend\data\postgres-local'
$secretFile = Join-Path $projectRoot 'backend\data\postgres-local-credentials.secret'
$logFile = Join-Path $projectRoot 'backend\data\postgres-local.log'

function New-ShopLedgerPassword {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return [BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
}

function Read-ShopLedgerSecret([string]$encrypted) {
    $secure = ConvertTo-SecureString $encrypted
    return [System.Net.NetworkCredential]::new('', $secure).Password
}

if (-not (Test-Path (Join-Path $pgBin 'initdb.exe'))) {
    throw 'PostgreSQL 18 tools were not found in C:\Program Files\PostgreSQL\18\bin.'
}
New-Item -ItemType Directory -Force -Path (Split-Path $dataDir -Parent) | Out-Null
if (-not (Test-Path (Join-Path $dataDir 'PG_VERSION'))) {
    if ((Test-Path $dataDir) -or (Test-Path $secretFile)) {
        throw 'An incomplete local setup exists. Inspect backend\data\postgres-local before continuing.'
    }
    $adminPassword = New-ShopLedgerPassword
    $appPassword = New-ShopLedgerPassword
    @($adminPassword, $appPassword) | ForEach-Object {
        ConvertTo-SecureString $_ -AsPlainText -Force | ConvertFrom-SecureString
    } | Set-Content -LiteralPath $secretFile -Encoding ASCII
    $passwordFile = [System.IO.Path]::GetTempFileName()
    try {
        [System.IO.File]::WriteAllText($passwordFile, $adminPassword, [System.Text.UTF8Encoding]::new($false))
        & (Join-Path $pgBin 'initdb.exe') -D $dataDir -U shopledger_admin --auth=scram-sha-256 --encoding=UTF8 "--pwfile=$passwordFile"
        if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL initialization failed.' }
    } finally {
        Remove-Item -LiteralPath $passwordFile -Force -ErrorAction SilentlyContinue
    }
} else {
    if (-not (Test-Path $secretFile)) { throw 'Local PostgreSQL credentials are missing.' }
    $secrets = @(Get-Content -LiteralPath $secretFile)
    if ($secrets.Count -ne 2) { throw 'Local PostgreSQL credentials are incomplete.' }
    $adminPassword = Read-ShopLedgerSecret $secrets[0]
    $appPassword = Read-ShopLedgerSecret $secrets[1]
}

& (Join-Path $pgBin 'pg_ctl.exe') -D $dataDir status *> $null
if ($LASTEXITCODE -ne 0) {
    & (Join-Path $pgBin 'pg_ctl.exe') -D $dataDir -l $logFile -o '-h 127.0.0.1 -p 55432' -w start
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL did not start. Check backend\data\postgres-local.log.' }
}
$previousPassword = $env:PGPASSWORD
try {
    $env:PGPASSWORD = $adminPassword
    $psql = Join-Path $pgBin 'psql.exe'
    $role = & $psql -X -w -h 127.0.0.1 -p 55432 -U shopledger_admin -d postgres -tAc "SELECT 1 FROM pg_roles WHERE rolname = 'shopledger'"
    if ($LASTEXITCODE -ne 0) { throw 'Could not connect to local PostgreSQL.' }
    if ($role -ne '1') {
        "CREATE ROLE shopledger LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD '$appPassword';" | & $psql -X -w -v ON_ERROR_STOP=1 -h 127.0.0.1 -p 55432 -U shopledger_admin -d postgres -q
        if ($LASTEXITCODE -ne 0) { throw 'Could not create the application login.' }
    }
    $database = & $psql -X -w -h 127.0.0.1 -p 55432 -U shopledger_admin -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = 'shopledger'"
    if ($LASTEXITCODE -ne 0) { throw 'Could not check the application database.' }
    if ($database -ne '1') {
        & (Join-Path $pgBin 'createdb.exe') -w -h 127.0.0.1 -p 55432 -U shopledger_admin -O shopledger shopledger
        if ($LASTEXITCODE -ne 0) { throw 'Could not create the application database.' }
    }
    $env:PGPASSWORD = $appPassword
    & $psql -X -w -h 127.0.0.1 -p 55432 -U shopledger -d shopledger -tAc 'SELECT current_database(), current_user'
    if ($LASTEXITCODE -ne 0) { throw 'The application login could not connect.' }
} finally {
    $env:PGPASSWORD = $previousPassword
}
