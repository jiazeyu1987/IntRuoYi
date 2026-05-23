param(
    [ValidateSet('frontend', 'backend', 'full', 'website')]
    [string]$Component = 'full',
    [switch]$Json
)

$ErrorActionPreference = 'Stop'

function Probe-HttpStatus {
    param([string]$Url)
    try {
        $response = Invoke-WebRequest -UseBasicParsing -Uri $Url -TimeoutSec 5
        return "HTTP $($response.StatusCode)"
    } catch {
        return "ERROR: $($_.Exception.Message)"
    }
}

function Test-PortListening {
    param([int]$Port)
    try {
        $connections = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction Stop
        return ($connections | Measure-Object).Count -gt 0
    } catch {
        $netstat = netstat -ano | Select-String -Pattern (":$Port\s+")
        return $null -ne $netstat
    }
}

function New-Status {
    param(
        [string]$Name,
        [int]$Port,
        [string]$Url
    )
    $httpStatus = Probe-HttpStatus -Url $Url
    $listening = Test-PortListening -Port $Port
    $status = if ($httpStatus -like 'HTTP 2*' -or $httpStatus -like 'HTTP 3*') {
        'running'
    } elseif ($listening) {
        'degraded'
    } else {
        'stopped'
    }
    return [ordered]@{
        status = $status
        httpStatus = $httpStatus
        runtimeState = if ($listening) { 'listening' } else { 'not-listening' }
        blockedReason = $null
    }
}

if ($Component -eq 'full') {
    $frontend = New-Status -Name 'intruoyi-frontend' -Port 8081 -Url 'http://127.0.0.1:8081/'
    $backend = New-Status -Name 'intruoyi-backend' -Port 48081 -Url 'http://127.0.0.1:48081/actuator/health'
    $combinedStatus = if ($frontend.status -eq 'running' -and $backend.status -eq 'running') { 'running' } else { 'degraded' }
    $result = [ordered]@{
        status = $combinedStatus
        httpStatus = "frontend=$($frontend.httpStatus); backend=$($backend.httpStatus)"
        runtimeState = "frontend=$($frontend.runtimeState); backend=$($backend.runtimeState)"
        blockedReason = $null
    }
} else {
    $result = switch ($Component) {
        'frontend' { New-Status -Name 'intruoyi-frontend' -Port 8081 -Url 'http://127.0.0.1:8081/' }
        'backend' { New-Status -Name 'intruoyi-backend' -Port 48081 -Url 'http://127.0.0.1:48081/actuator/health' }
        'website' { New-Status -Name 'website-frontend' -Port 4173 -Url 'http://127.0.0.1:4173/' }
    }
}

if ($Json) {
    $result | ConvertTo-Json -Depth 5
    exit 0
}

Write-Host "Component: $Component"
Write-Host "Status: $($result.status)"
Write-Host "HTTP: $($result.httpStatus)"
Write-Host "Runtime: $($result.runtimeState)"
