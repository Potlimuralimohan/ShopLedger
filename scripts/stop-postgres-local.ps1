$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$dataDir = Join-Path $projectRoot 'backend\data\postgres-local'
if (Test-Path (Join-Path $dataDir 'PG_VERSION')) {
    & 'C:\Program Files\PostgreSQL\18\bin\pg_ctl.exe' -D $dataDir -m fast -w stop
    if ($LASTEXITCODE -ne 0) { throw 'Local PostgreSQL could not be stopped.' }
}
