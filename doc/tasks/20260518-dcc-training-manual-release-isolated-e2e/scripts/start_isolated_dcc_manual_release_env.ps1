$ErrorActionPreference = 'Stop'

function Fail($message) {
    Write-Host "[FAIL] $message" -ForegroundColor Red
    exit 1
}

function Info($message) {
    Write-Host "[INFO] $message"
}

function Require-Command($name) {
    if (-not (Get-Command $name -ErrorAction SilentlyContinue)) {
        Fail "Missing command: $name"
    }
}

function Stop-ListenerProcesses($label, $port) {
    $owners = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
        Select-Object -ExpandProperty OwningProcess -Unique
    foreach ($owner in $owners) {
        if (-not $owner -or $owner -eq $PID) {
            continue
        }
        $process = Get-Process -Id $owner -ErrorAction SilentlyContinue
        if (-not $process) {
            continue
        }
        Info "Stopping $label listener PID $owner on port ${port}: $($process.ProcessName)"
        Stop-Process -Id $owner -Force -ErrorAction SilentlyContinue
    }
}

function Wait-NoListener($port, $timeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($timeoutSeconds)
    do {
        $listener = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
        if (-not $listener) {
            return
        }
        Start-Sleep -Seconds 1
    } while ((Get-Date) -lt $deadline)
    Fail "Port $port is still occupied after $timeoutSeconds seconds."
}

function Wait-FrontendOk($url, $timeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($timeoutSeconds)
    do {
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri $url -TimeoutSec 5
            if ($response.StatusCode -eq 200) {
                Info "$url returned HTTP 200"
                return
            }
        } catch {
        }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)
    Fail "$url did not return HTTP 200 within $timeoutSeconds seconds."
}

function Wait-BackendLoginOk($url, $timeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($timeoutSeconds)
    $headers = @{
        'Content-Type' = 'application/json'
        'tenant-id'    = '1'
    }
    $body = '{"username":"admin","password":"admin123","captchaVerification":""}'
    do {
        try {
            $response = Invoke-RestMethod -Method Post -Uri $url -Headers $headers -Body $body -TimeoutSec 8
            if ($response.code -eq 0 -and $response.data.accessToken) {
                Info "Backend login probe succeeded."
                return
            }
        } catch {
        }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)
    Fail "Backend login probe did not succeed within $timeoutSeconds seconds."
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Resolve-Path (Join-Path $scriptDir '..\..\..\..')
$workspaceRoot = Split-Path -Parent $repoRoot
$frontendDir = Join-Path $workspaceRoot 'yudao-ui-admin-vue3'
$backendJar = Join-Path $repoRoot 'yudao-server\target\yudao-server.jar'
$setupScript = Join-Path $scriptDir 'setup_isolated_dcc_manual_release_env.py'
$thresholdServerScript = Join-Path $scriptDir 'isolated_threshold_server.py'
$targetDb = 'ruoyi_vue_pro_dcc_manual_release_e2e'
$backendPort = 48082
$frontendPort = 8082
$thresholdServerPort = 19999
$redisPort = 26379
$redisDb = 15
$logDir = Join-Path $workspaceRoot 'output\runtime\dcc-manual-release-isolated'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'

Require-Command python
Require-Command java
Require-Command pnpm

if (-not (Test-Path -LiteralPath $backendJar)) {
    Fail "Backend jar not found: $backendJar"
}
if (-not (Test-Path -LiteralPath (Join-Path $frontendDir 'package.json'))) {
    Fail "Frontend package.json not found: $frontendDir"
}
if (-not (Test-Path -LiteralPath (Join-Path $frontendDir 'node_modules'))) {
    Fail "Frontend node_modules not found: $frontendDir"
}

New-Item -ItemType Directory -Force -Path $logDir | Out-Null

Info "Cloning source database into $targetDb and applying isolated DCC setup."
$cloneResult = python $setupScript --target-db $targetDb
if ($LASTEXITCODE -ne 0) {
    Fail "Database clone/setup script failed."
}
Info "Clone result: $cloneResult"

Stop-ListenerProcesses 'isolated backend' $backendPort
Stop-ListenerProcesses 'isolated frontend' $frontendPort
Stop-ListenerProcesses 'isolated threshold helper' $thresholdServerPort
Wait-NoListener $backendPort 30
Wait-NoListener $frontendPort 30
Wait-NoListener $thresholdServerPort 30

$runtimeBackendJar = Join-Path $logDir "backend-$stamp.jar"
Copy-Item -LiteralPath $backendJar -Destination $runtimeBackendJar -Force

$backendArgs = @(
    '-jar', $runtimeBackendJar,
    "--server.port=$backendPort",
    '--spring.profiles.active=local',
    "--spring.datasource.dynamic.datasource.master.url=jdbc:mysql://127.0.0.1:23306/${targetDb}?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true",
    '--spring.datasource.dynamic.datasource.master.username=root',
    '--spring.datasource.dynamic.datasource.master.password=123456',
    "--spring.datasource.dynamic.datasource.slave.url=jdbc:mysql://127.0.0.1:23306/${targetDb}?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&rewriteBatchedStatements=true&nullCatalogMeansCurrent=true",
    '--spring.datasource.dynamic.datasource.slave.username=root',
    '--spring.datasource.dynamic.datasource.slave.password=123456',
    '--spring.data.redis.host=127.0.0.1',
    "--spring.data.redis.port=$redisPort",
    "--spring.data.redis.database=$redisDb"
)

Info 'Starting isolated backend.'
Start-Process -FilePath 'java' `
    -ArgumentList $backendArgs `
    -WorkingDirectory $repoRoot `
    -RedirectStandardOutput (Join-Path $logDir "backend-$stamp.out.log") `
    -RedirectStandardError (Join-Path $logDir "backend-$stamp.err.log") `
    -WindowStyle Hidden

Info 'Starting isolated threshold helper.'
Start-Process -FilePath 'python' `
    -ArgumentList @($thresholdServerScript) `
    -WorkingDirectory $repoRoot `
    -RedirectStandardOutput (Join-Path $logDir "threshold-$stamp.out.log") `
    -RedirectStandardError (Join-Path $logDir "threshold-$stamp.err.log") `
    -WindowStyle Hidden

$frontendScript = @"
`$env:VITE_PORT = '$frontendPort'
`$env:VITE_OPEN = 'false'
`$env:VITE_BASE_URL = 'http://127.0.0.1:$backendPort'
pnpm dev
"@
$frontendEncoded = [Convert]::ToBase64String([Text.Encoding]::Unicode.GetBytes($frontendScript))

Info 'Building isolated frontend bundle.'
$env:NODE_OPTIONS = '--max-old-space-size=8192'
$env:VITE_PORT = $frontendPort
$env:VITE_OPEN = 'false'
$env:VITE_BASE_URL = "http://127.0.0.1:$backendPort"
Push-Location $frontendDir
try {
    $buildLog = Join-Path $logDir "frontend-build-$stamp.log"
    cmd /c "pnpm.cmd build:local > `"$buildLog`" 2>&1"
    if ($LASTEXITCODE -ne 0) {
        Fail 'Frontend build failed.'
    }
} finally {
    Pop-Location
}

Info 'Starting isolated frontend static server.'
Start-Process -FilePath 'npx.cmd' `
    -ArgumentList @('--yes', '--package', 'serve', 'serve', '-s', 'dist', '-l', "$frontendPort") `
    -WorkingDirectory $frontendDir `
    -RedirectStandardOutput (Join-Path $logDir "frontend-$stamp.out.log") `
    -RedirectStandardError (Join-Path $logDir "frontend-$stamp.err.log") `
    -WindowStyle Hidden

Info 'Waiting for isolated backend/frontend readiness.'
Wait-BackendLoginOk "http://127.0.0.1:$backendPort/admin-api/system/auth/login" 180
Wait-FrontendOk "http://127.0.0.1:$frontendPort/login" 180
Wait-FrontendOk "http://127.0.0.1:$thresholdServerPort/health" 60

Write-Host ''
Write-Host 'Isolated DCC manual-release environment is ready.'
Write-Host "Database: $targetDb"
Write-Host "Frontend: http://127.0.0.1:$frontendPort"
Write-Host "Backend: http://127.0.0.1:$backendPort"
Write-Host "Threshold helper: http://127.0.0.1:$thresholdServerPort/health"
Write-Host "Logs: $logDir"
