#requires -Version 7.2
# Run in a dedicated process via npm run test:e2e. Never load the developer's .env.
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
Set-Location $root
$jar = 'backend/applications/app-service/build/libs/CapitalUnknown.jar'
if (!(Test-Path $jar)) { throw 'Build :app-service:bootJar before running the browser tests.' }

$env:CU_E2E_DB = 'cu-e2e-' + [guid]::NewGuid().ToString('N')
foreach ($name in 'POSTGRES_PASSWORD','MIGRATION_PASSWORD','APP_PASSWORD') {
    [Environment]::SetEnvironmentVariable($name, [guid]::NewGuid().ToString('N'))
}
$env:DB_HOST = '127.0.0.1'
$env:DB_PORT = '0'
$env:COMPOSE_DISABLE_ENV_FILE = '1'
$image = docker compose -f infrastructure/compose.yaml config --images postgres
if ($LASTEXITCODE -or !$image) { throw 'Cannot resolve the PostgreSQL image.' }
$init = (Resolve-Path infrastructure/postgres/init.sql).Path
$log = [IO.Path]::GetTempFileName()
$service = $null
$started = $false
try {
    docker run -d --rm --name $env:CU_E2E_DB -p 127.0.0.1::5432 `
        -e POSTGRES_DB=capital_unknown -e POSTGRES_PASSWORD -e MIGRATION_PASSWORD -e APP_PASSWORD `
        --mount "type=bind,source=$init,target=/docker-entrypoint-initdb.d/init.sql,readonly" $image
    if ($LASTEXITCODE) { throw 'Cannot start the disposable database.' }
    $started = $true
    $env:DB_PORT = (docker port $env:CU_E2E_DB 5432/tcp).Split(':')[-1]
    if ($LASTEXITCODE -or !$env:DB_PORT) { throw 'Cannot locate the disposable database.' }
    for ($i=0; $i -lt 60; $i++) {
        docker exec $env:CU_E2E_DB pg_isready -q -h 127.0.0.1 -U postgres -d capital_unknown
        if (!$LASTEXITCODE) { break }
        Start-Sleep 1
    }
    if ($LASTEXITCODE) { throw 'PostgreSQL did not become ready.' }
    docker exec $env:CU_E2E_DB psql -X -U postgres -d capital_unknown -c 'CREATE EXTENSION pgcrypto'
    if ($LASTEXITCODE) { throw 'Cannot prepare the test profiles.' }
    Remove-Item Env:POSTGRES_PASSWORD
    $options = @{
        FilePath = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java' } else { 'java' }
        ArgumentList = @('-jar', $jar, '--server.port=0', '--server.address=127.0.0.1')
        RedirectStandardOutput = $log
        PassThru = $true
    }
    if ($IsWindows) { $options.WindowStyle = 'Hidden' }
    $service = Start-Process @options
    Remove-Item Env:APP_PASSWORD,Env:MIGRATION_PASSWORD
    $ready = $false
    for ($i=0; $i -lt 120; $i++) {
        if ($service.HasExited) { throw 'API exited during startup.' }
        if ((Get-Content -Raw $log) -match 'Netty started on port (\d+)') {
            $env:CU_E2E_PORT = $Matches[1]
            $url = "http://127.0.0.1:$env:CU_E2E_PORT/actuator/health/readiness"
            try { $ready = (Invoke-RestMethod $url -TimeoutSec 3).status -eq 'UP' }
            catch { $ready = $false }
            if ($ready) { break }
        }
        Start-Sleep -Milliseconds 500
    }
    if (!$ready) { throw 'API did not become ready.' }
    Set-Location frontend
    node node_modules/@playwright/test/cli.js test
    if ($LASTEXITCODE) { throw 'Browser checks failed.' }
} finally {
    if ($service -and !$service.HasExited) { $service.Kill($true); $service.WaitForExit() }
    if ($started) { docker stop $env:CU_E2E_DB }
    Remove-Item -LiteralPath $log
}
