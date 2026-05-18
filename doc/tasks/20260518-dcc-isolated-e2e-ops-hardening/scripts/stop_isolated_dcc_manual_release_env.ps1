$ErrorActionPreference = 'Stop'

function Info($message) {
    Write-Host "[INFO] $message"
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
            return $true
        }
        Start-Sleep -Seconds 1
    } while ((Get-Date) -lt $deadline)
    return $false
}

$backendPort = 48082
$frontendPort = 8082
$thresholdPort = 19999

Stop-ListenerProcesses 'isolated backend' $backendPort
Stop-ListenerProcesses 'isolated frontend' $frontendPort
Stop-ListenerProcesses 'isolated threshold helper' $thresholdPort

$backendStopped = Wait-NoListener $backendPort 30
$frontendStopped = Wait-NoListener $frontendPort 30
$thresholdStopped = Wait-NoListener $thresholdPort 30

[pscustomobject]@{
    backendPort = $backendPort
    backendStopped = $backendStopped
    frontendPort = $frontendPort
    frontendStopped = $frontendStopped
    thresholdPort = $thresholdPort
    thresholdStopped = $thresholdStopped
} | ConvertTo-Json -Compress
