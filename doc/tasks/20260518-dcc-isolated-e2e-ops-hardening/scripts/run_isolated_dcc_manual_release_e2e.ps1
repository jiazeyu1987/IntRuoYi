param(
    [switch]$KeepRunning
)

$ErrorActionPreference = 'Stop'

function Fail($message) {
    Write-Host "[FAIL] $message" -ForegroundColor Red
    exit 1
}

function Info($message) {
    Write-Host "[INFO] $message"
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Resolve-Path (Join-Path $scriptDir '..\..\..\..')
$workspaceRoot = Split-Path -Parent $repoRoot
$startScript = Join-Path $repoRoot 'doc\tasks\20260518-dcc-training-manual-release-isolated-e2e\scripts\start_isolated_dcc_manual_release_env.ps1'
$stopScript = Join-Path $scriptDir 'stop_isolated_dcc_manual_release_env.ps1'
$verifyScript = Join-Path $workspaceRoot 'yudao-ui-admin-vue3\doc\tasks\20260518-dcc-training-manual-release-isolated-e2e\scripts\verify-dcc-training-manual-release-isolated-e2e.mjs'
$sessionName = 'dcc-training-manual-release-isolated-e2e'

if (-not (Test-Path -LiteralPath $startScript)) {
    Fail "Missing start script: $startScript"
}
if (-not (Test-Path -LiteralPath $stopScript)) {
    Fail "Missing stop script: $stopScript"
}
if (-not (Test-Path -LiteralPath $verifyScript)) {
    Fail "Missing E2E script: $verifyScript"
}

try {
    Info 'Starting isolated DCC manual-release environment.'
    powershell -NoProfile -ExecutionPolicy Bypass -File $startScript
    if ($LASTEXITCODE -ne 0) {
        Fail 'Isolated environment start failed.'
    }

    Info 'Opening Playwright browser session.'
    & npx.cmd --yes --package @playwright/cli playwright-cli --session $sessionName open http://127.0.0.1:8082/login --headed
    if ($LASTEXITCODE -ne 0) {
        Fail 'Playwright browser session open failed.'
    }

    Info 'Running isolated DCC manual-release E2E.'
    cmd /c "npx.cmd --yes --package @playwright/cli playwright-cli --session $sessionName run-code --filename `"$verifyScript`" 2>&1"
    if ($LASTEXITCODE -ne 0) {
        Fail 'Isolated DCC manual-release E2E failed.'
    }
}
finally {
    if (-not $KeepRunning) {
        Info 'Stopping isolated environment.'
        powershell -NoProfile -ExecutionPolicy Bypass -File $stopScript
    }
}
