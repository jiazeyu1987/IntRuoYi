param(
    [string]$ServerHost,
    [string]$ServerUser = 'root',
    [string]$RemoteAppDir,
    [int]$FrontendPort = 8081,
    [int]$BackendPort = 48081
)

$ErrorActionPreference = 'Stop'

function Fail([string]$Message) {
    Write-Host "[FAIL] $Message" -ForegroundColor Red
    exit 1
}

function Info([string]$Message) {
    Write-Host "[INFO] $Message"
}

function Invoke-SshCommand {
    param([string]$Command)
    & ssh -o BatchMode=yes -o StrictHostKeyChecking=no "$ServerUser@$ServerHost" $Command
    if ($LASTEXITCODE -ne 0) {
        Fail "SSH command failed: $Command"
    }
}

function Wait-HttpOk {
    param(
        [string]$Url,
        [int]$TimeoutSeconds = 180
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri $Url -TimeoutSec 5
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 400) {
                Info "$Url returned HTTP $($response.StatusCode)"
                return
            }
        } catch {
        }
        Start-Sleep -Seconds 3
    } while ((Get-Date) -lt $deadline)

    Fail "$Url did not become ready within $TimeoutSeconds seconds"
}

if ([string]::IsNullOrWhiteSpace($ServerHost)) {
    Fail 'Missing ServerHost'
}

if ([string]::IsNullOrWhiteSpace($RemoteAppDir)) {
    Fail 'Missing RemoteAppDir'
}

Info "Restarting remote runtime on $ServerHost"
Invoke-SshCommand "cd '$RemoteAppDir' && docker compose restart backend frontend"

Wait-HttpOk -Url "http://${ServerHost}:$BackendPort/actuator/health" -TimeoutSeconds 180
Wait-HttpOk -Url "http://${ServerHost}:$FrontendPort/" -TimeoutSeconds 180

Write-Host ''
Write-Host 'Restart completed.'
Write-Host "Frontend: http://${ServerHost}:$FrontendPort"
Write-Host "Backend health: http://${ServerHost}:$BackendPort/actuator/health"
