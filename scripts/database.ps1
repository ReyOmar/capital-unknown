#requires -Version 7.2
param([ValidateSet('Up','Down','Run','Verify','CreateUser')][string]$Action = 'Up')

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$envFile = Join-Path $root '.env'
$compose = @('compose','--env-file',$envFile,'-f',(Join-Path $root 'infrastructure/compose.yaml'))

function Invoke-DatabaseCompose {
    & docker @compose @args
    if ($LASTEXITCODE) { throw "Docker Compose failed: $($args[0])" }
}

function Get-MigrationStamp {
    $sql = "SELECT installed_on FROM migrations.flyway_schema_history WHERE version='12' AND success"
    $stamp = Invoke-DatabaseCompose exec -T postgres psql -XAt -v ON_ERROR_STOP=1 -U cu_migrator -d capital_unknown -c $sql
    if (!$stamp) { throw 'Missing successful migration V12' }
    return $stamp
}

function Test-Backend {
    $log = [IO.Path]::GetTempFileName()
    $options = @{
        FilePath = $java
        ArgumentList = @('-jar', 'applications/app-service/build/libs/CapitalUnknown.jar', '--server.port=0', '--server.address=127.0.0.1')
        WorkingDirectory = (Join-Path $root 'backend')
        RedirectStandardOutput = $log
        RedirectStandardError = "$log.err"
        PassThru = $true
    }
    if ($IsWindows) { $options.WindowStyle = 'Hidden' }
    $process = Start-Process @options
    try {
        for ($attempt = 0; $attempt -lt 120; $attempt++) {
            Start-Sleep -Milliseconds 500
            if ($process.HasExited) { throw "Backend failed to start. Check $log and $log.err locally." }
            if ((Get-Content -Raw $log) -match 'Netty started on port (\d+)') {
                $base = "http://127.0.0.1:$($Matches[1])/actuator/health"
                foreach ($suffix in '/readiness','/liveness','') {
                    $result = Invoke-RestMethod "$base$suffix" -TimeoutSec 10
                    if ($result.status -ne 'UP') { throw "Health check failed: $suffix" }
                }
                Write-Host 'Health, readiness and liveness UP'
                return
            }
        }
        throw "Backend timed out. Check $log locally."
    } finally {
        if (!$process.HasExited) { $process.Kill($true); $process.WaitForExit() }
    }
}

if (!(Test-Path $envFile)) {
    if ($Action -eq 'Down') { throw 'No .env found' }
    $lines = foreach ($line in Get-Content (Join-Path $root '.env.example')) {
        if ($line -match '^([A-Z_]+_PASSWORD)=$') {
            $line + [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
        } else { $line }
    }
    $stream = [IO.File]::Open($envFile, 'CreateNew', 'Write', 'None')
    try {
        if (!$IsWindows) { chmod 600 $envFile; if ($LASTEXITCODE) { throw 'Cannot restrict .env' } }
        $stream.Write([Text.Encoding]::UTF8.GetBytes(($lines -join "`n") + "`n"))
    } finally { $stream.Dispose() }
}
$names = 'POSTGRES_PASSWORD','MIGRATION_PASSWORD','APP_PASSWORD','DB_PORT','DB_HOST'
$original = @{}
foreach ($name in $names) { $original[$name] = [Environment]::GetEnvironmentVariable($name) }
try {
    $values = @{}
    foreach ($line in Get-Content $envFile) {
        if ($line -match '^([A-Z_]+)=([A-Za-z0-9_-]+)$') { $values[$Matches[1]]=$Matches[2] }
    }
    foreach ($name in $names[0..3]) {
        if (!$values[$name]) { throw "Missing or invalid $name in .env" }
        [Environment]::SetEnvironmentVariable($name,$values[$name])
    }
    $env:DB_HOST = '127.0.0.1'
    if ($Action -eq 'Down') { Invoke-DatabaseCompose down; return }
    Invoke-DatabaseCompose config --quiet
    Invoke-DatabaseCompose up -d --wait --wait-timeout 90
    if ($Action -eq 'Up') { return }
    $java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java' } else { 'java' }
    $jar = Join-Path $root 'backend/applications/app-service/build/libs/CapitalUnknown.jar'
    if (!(Test-Path $jar)) { throw 'Build the backend JAR first' }
    Remove-Item Env:POSTGRES_PASSWORD
    if ($Action -eq 'CreateUser') {
        & $java '-Dloader.main=com.capitalunknown.tools.CreateOwner' -cp $jar org.springframework.boot.loader.launch.PropertiesLauncher
        if ($LASTEXITCODE) { throw 'Profile creation failed' }
        return
    }
    if ($Action -eq 'Run') {
        & $java -jar $jar
        if ($LASTEXITCODE) { throw 'Backend failed' }
        return
    }
    Test-Backend
    $permissions = @"
SELECT has_schema_privilege(current_user,'finance','USAGE')
   AND NOT has_schema_privilege(current_user,'finance','CREATE')
   AND NOT has_schema_privilege(current_user,'migrations','USAGE')
   AND NOT has_table_privilege(current_user,'finance.owner','INSERT')
   AND NOT has_column_privilege(current_user,'finance.owner','password_hash','UPDATE')
   AND NOT has_column_privilege(current_user,'finance.account','signed_opening','UPDATE')
   AND NOT has_table_privilege(current_user,'finance.account_receipt','UPDATE')
   AND NOT has_table_privilege(current_user,'finance.preferences','UPDATE,DELETE')
   AND NOT has_table_privilege(current_user,'finance.csv_receipt','UPDATE,DELETE')
   AND NOT has_table_privilege(current_user,'finance.recurring','UPDATE')
   AND NOT has_table_privilege(current_user,'finance.recurring_status','UPDATE')
   AND NOT has_table_privilege(current_user,'finance.occurrence','UPDATE,DELETE')
   AND NOT has_table_privilege(current_user,'finance.goal','UPDATE')
   AND NOT has_table_privilege(current_user,'finance.goal_entry','UPDATE')
   AND NOT has_table_privilege(current_user,'finance.goal_entry','DELETE')
   AND NOT has_table_privilege(current_user,'finance.budget_revision','UPDATE')
   AND NOT has_table_privilege(current_user,'finance.budget_revision','DELETE')
   AND NOT has_table_privilege(current_user,'finance.movement_revision','UPDATE')
   AND NOT has_table_privilege(current_user,'finance.movement_revision','DELETE')
   AND NOT has_column_privilege(current_user,'finance.movement','account_id','UPDATE')
   AND NOT has_column_privilege(current_user,'finance.movement','destination_id','UPDATE')
   AND NOT has_database_privilege(current_user,current_database(),'CREATE');
"@
    $allowed = Invoke-DatabaseCompose exec -T postgres psql -XAt -v ON_ERROR_STOP=1 -U cu_app -d capital_unknown -c $permissions
    if ($allowed -ne 't') { throw 'Unexpected runtime privileges' }
    $stamp = Get-MigrationStamp
    Invoke-DatabaseCompose restart postgres
    Invoke-DatabaseCompose up -d --wait --wait-timeout 90
    if ((Get-MigrationStamp) -ne $stamp) { throw 'Migration history lost on restart' }
    Test-Backend
    if ((Get-MigrationStamp) -ne $stamp) { throw 'Migration was reapplied' }
    Write-Host 'Flyway V12 persisted across restart'
} finally {
    foreach ($name in $names) {
        if ($null -eq $original[$name]) {
            Remove-Item -LiteralPath "Env:$name" -ErrorAction SilentlyContinue
        } else {
            [Environment]::SetEnvironmentVariable($name,$original[$name])
        }
    }
}
