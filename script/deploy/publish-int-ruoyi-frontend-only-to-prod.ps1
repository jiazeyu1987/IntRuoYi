param(
    [string]$ServerHost = '172.30.30.57',
    [string]$ServerUser = 'root',
    [string]$RemoteAppDir = '/opt/intruoyi/runtime',
    [int]$FrontendPort = 8081,
    [int]$BackendPort = 48081,
    [string]$ConfirmText = ''
)

$ErrorActionPreference = 'Stop'
if (Get-Variable -Name PSNativeCommandUseErrorActionPreference -ErrorAction SilentlyContinue) {
    $PSNativeCommandUseErrorActionPreference = $false
}

function Fail([string]$Message) {
    Write-Host "[FAIL] $Message" -ForegroundColor Red
    exit 1
}

function Info([string]$Message) {
    Write-Host "[INFO] $Message"
}

function Remove-SshNoise([string]$Text) {
    if ([string]::IsNullOrWhiteSpace($Text)) {
        return ''
    }
    return (($Text -split "`r?`n") | Where-Object {
        $_ -and $_ -notlike 'close - IO is still pending on closed socket.*'
    }) -join "`n"
}

function Require-Command([string]$Name) {
    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        Fail "Missing command: $Name"
    }
}

function Invoke-ProcessCapture {
    param(
        [Parameter(Mandatory = $true)]
        [string]$FilePath,
        [string[]]$ArgumentList = @(),
        [string]$WorkingDirectory = $null
    )

    $tempDir = Join-Path ([System.IO.Path]::GetTempPath()) ("publish-int-ruoyi-frontend-only-" + [System.Guid]::NewGuid().ToString("N"))
    New-Item -ItemType Directory -Force -Path $tempDir | Out-Null
    $stdoutPath = Join-Path $tempDir 'stdout.log'
    $stderrPath = Join-Path $tempDir 'stderr.log'
    try {
        $effectiveWorkingDirectory = if ($WorkingDirectory) { $WorkingDirectory } else { (Get-Location).Path }
        $process = Start-Process -FilePath $FilePath `
            -ArgumentList $ArgumentList `
            -WorkingDirectory $effectiveWorkingDirectory `
            -RedirectStandardOutput $stdoutPath `
            -RedirectStandardError $stderrPath `
            -NoNewWindow `
            -Wait `
            -PassThru
        $stdout = if (Test-Path $stdoutPath) { Get-Content -LiteralPath $stdoutPath -Raw -ErrorAction SilentlyContinue } else { '' }
        $stderr = if (Test-Path $stderrPath) { Get-Content -LiteralPath $stderrPath -Raw -ErrorAction SilentlyContinue } else { '' }
        return @{
            ExitCode = $process.ExitCode
            StdOut = $stdout
            StdErr = $stderr
        }
    } finally {
        Remove-Item -LiteralPath $tempDir -Recurse -Force -ErrorAction SilentlyContinue
    }
}

function Invoke-CheckedCommand {
    param(
        [Parameter(Mandatory = $true)]
        [string]$FilePath,
        [string[]]$ArgumentList = @(),
        [string]$WorkingDirectory = $null
    )

    Info ("Run: {0} {1}" -f $FilePath, ($ArgumentList -join ' '))
    $result = Invoke-ProcessCapture -FilePath $FilePath -ArgumentList $ArgumentList -WorkingDirectory $WorkingDirectory
    $stdOut = if ($null -ne $result.StdOut) { $result.StdOut } else { '' }
    $stdErr = if ($null -ne $result.StdErr) { $result.StdErr } else { '' }
    $cleanOutput = Remove-SshNoise (($stdOut + "`n" + $stdErr).Trim())
    if ($cleanOutput) {
        Write-Host $cleanOutput
    }
    if ($result.ExitCode -ne 0) {
        Fail "Command failed with exit code $($result.ExitCode): $FilePath`n$cleanOutput"
    }
}

function Invoke-FrontendViteBuild {
    param(
        [Parameter(Mandatory = $true)]
        [string]$FrontendDir
    )

    $viteCli = Join-Path $FrontendDir 'node_modules\vite\bin\vite.js'
    if (-not (Test-Path -LiteralPath $viteCli)) {
        Fail "Missing frontend Vite CLI: $viteCli"
    }
    Invoke-CheckedCommand -FilePath 'node' -ArgumentList @($viteCli, 'build', '--mode', 'test') -WorkingDirectory $FrontendDir
}

function Assert-FrontendBuildStaticAssetContract {
    param(
        [Parameter(Mandatory = $true)]
        [string]$FrontendDir
    )

    $distDir = Join-Path $FrontendDir 'dist-intruoyi-test'
    $indexPath = Join-Path $distDir 'index.html'
    if (-not (Test-Path -LiteralPath $indexPath)) {
        Fail "Frontend build output missing: $indexPath"
    }

    $html = [System.IO.File]::ReadAllText($indexPath, [System.Text.UTF8Encoding]::new($false))
    if ($html.Contains('/admin-ui-vue3/assets/') -or $html.Contains('/admin-ui-vue3/pdfjs/') -or $html.Contains('/admin-ui-vue3/favicon.ico') -or $html.Contains('/admin-ui-vue3/logo.gif')) {
        Fail 'Frontend build index must use VITE_BASE_PATH=/ for this Nginx root deployment; found /admin-ui-vue3/ static asset references.'
    }

    $references = [regex]::Matches($html, '(?:src|href)="([^"]+\.(?:js|mjs|css|ico|gif|png|svg))"')
    if ($references.Count -eq 0) {
        Fail "Frontend build index references no static JS/CSS assets: $indexPath"
    }

    foreach ($reference in $references) {
        $assetUri = $reference.Groups[1].Value
        if ($assetUri -match '^https?://') {
            continue
        }
        if (-not $assetUri.StartsWith('/')) {
            Fail "Frontend static asset reference must be root-relative: $assetUri"
        }
        $assetRelativePath = $assetUri.TrimStart('/').Replace('/', [System.IO.Path]::DirectorySeparatorChar)
        $assetPath = Join-Path $distDir $assetRelativePath
        if (-not (Test-Path -LiteralPath $assetPath)) {
            Fail "Referenced frontend static asset missing: $assetUri ($assetPath)"
        }
    }
}

function Invoke-SshCapture {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Command
    )

    $result = Invoke-ProcessCapture -FilePath 'ssh' -ArgumentList @(
        '-o', 'BatchMode=yes',
        '-o', 'StrictHostKeyChecking=no',
        "$ServerUser@$ServerHost",
        $Command
    )
    $text = Remove-SshNoise ((($result.StdOut + "`n" + $result.StdErr).Trim()))
    if ($result.ExitCode -ne 0) {
        Fail "SSH command failed ($($result.ExitCode)): $Command`n$text"
    }
    return $text
}

function Invoke-SshCommand([string]$Command) {
    Invoke-CheckedCommand -FilePath 'ssh' -ArgumentList @(
        '-o', 'BatchMode=yes',
        '-o', 'StrictHostKeyChecking=no',
        "$ServerUser@$ServerHost",
        $Command
    )
}

function Copy-ToServer {
    param(
        [Parameter(Mandatory = $true)]
        [string]$LocalPath,
        [Parameter(Mandatory = $true)]
        [string]$RemotePath
    )

    Invoke-CheckedCommand -FilePath 'scp' -ArgumentList @(
        '-o', 'BatchMode=yes',
        '-o', 'StrictHostKeyChecking=no',
        $LocalPath,
        "${ServerUser}@${ServerHost}:${RemotePath}"
    )
}

function Wait-HttpOk {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Url,
        [int]$TimeoutSeconds = 180
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $lastError = ''
    do {
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri $Url -TimeoutSec 10
            if ([int]$response.StatusCode -ge 200 -and [int]$response.StatusCode -lt 400) {
                Info "HTTP ready: $Url"
                return
            }
            $lastError = "HTTP $($response.StatusCode)"
        } catch {
            $lastError = $_.Exception.Message
        }
        Start-Sleep -Seconds 3
    } while ((Get-Date) -lt $deadline)

    Fail "URL did not become ready within $TimeoutSeconds seconds: $Url`n$lastError"
}

function Wait-RemoteHttpOk {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Url,
        [int]$TimeoutSeconds = 180
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $lastStatus = ''
    do {
        $result = Invoke-ProcessCapture -FilePath 'ssh' -ArgumentList @(
            '-o', 'BatchMode=yes',
            '-o', 'StrictHostKeyChecking=no',
            "$ServerUser@$ServerHost",
            "curl -fsS '$Url' >/dev/null && echo OK"
        )
        $text = Remove-SshNoise ((($result.StdOut + "`n" + $result.StdErr).Trim()))
        if ($result.ExitCode -eq 0 -and $text -match 'OK') {
            Info "Remote HTTP ready: $Url"
            return
        }
        $lastStatus = $text
        Start-Sleep -Seconds 3
    } while ((Get-Date) -lt $deadline)

    Fail "Remote URL did not become ready within $TimeoutSeconds seconds: $Url`n$lastStatus"
}

if ($ConfirmText -ne 'FRONTEND-ONLY PROD') {
    Fail "Explicit confirmation required: -ConfirmText 'FRONTEND-ONLY PROD'"
}

Require-Command 'docker'
Require-Command 'ssh'
Require-Command 'scp'
Require-Command 'node'

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendRepo = (Resolve-Path (Join-Path $scriptDir '..\..')).Path
$workspaceRoot = (Resolve-Path (Join-Path $backendRepo '..')).Path
$frontendDir = Join-Path $workspaceRoot 'yudao-ui-admin-vue3'
$frontendDockerfile = Join-Path $backendRepo 'script\deploy\int-ruoyi-test\Dockerfile.frontend'
$tagLine = Invoke-SshCapture "cd '$RemoteAppDir' && grep '^IMAGE_TAG=' .env"
$imageTag = ($tagLine -replace '^IMAGE_TAG=', '').Trim()
if ([string]::IsNullOrWhiteSpace($imageTag)) {
    Fail "Missing IMAGE_TAG in production runtime: $RemoteAppDir/.env"
}

$runId = Get-Date -Format 'yyyyMMdd_HHmmss'
$releaseDir = Join-Path (Join-Path $backendRepo 'tmp\publish-int-ruoyi-frontend-only-to-prod') $runId
New-Item -ItemType Directory -Force -Path $releaseDir | Out-Null
$imageTar = Join-Path $releaseDir "intruoyi-frontend_${imageTag}.tar"
$remoteReleaseDir = "/opt/intruoyi/releases/frontend-only-$runId"
$remoteImageTar = "$remoteReleaseDir/intruoyi-frontend_$imageTag.tar"

Info "Production IMAGE_TAG remains unchanged: $imageTag"
Info "Checking SSH access to $ServerHost"
Invoke-SshCommand 'echo SSH_OK'
Info "Checking docker compose on $ServerHost"
Invoke-SshCommand 'docker compose version'

Info "Building frontend assets for production backend http://${ServerHost}:$BackendPort"
$oldNodeOptions = $env:NODE_OPTIONS
$oldBaseUrl = $env:VITE_BASE_URL
$oldBasePath = $env:VITE_BASE_PATH
$oldOutDir = $env:VITE_OUT_DIR
try {
    $env:NODE_OPTIONS = '--max-old-space-size=8192'
    $env:VITE_BASE_URL = "http://${ServerHost}:$BackendPort"
    $env:VITE_BASE_PATH = '/'
    $env:VITE_OUT_DIR = 'dist-intruoyi-test'
    $viteCacheDir = Join-Path $frontendDir 'node_modules\.vite'
    if (Test-Path -LiteralPath $viteCacheDir) {
        Remove-Item -LiteralPath $viteCacheDir -Recurse -Force
    }
    Invoke-FrontendViteBuild -FrontendDir $frontendDir
    Assert-FrontendBuildStaticAssetContract -FrontendDir $frontendDir
} finally {
    if ($null -eq $oldNodeOptions) { Remove-Item Env:\NODE_OPTIONS -ErrorAction SilentlyContinue } else { $env:NODE_OPTIONS = $oldNodeOptions }
    if ($null -eq $oldBaseUrl) { Remove-Item Env:\VITE_BASE_URL -ErrorAction SilentlyContinue } else { $env:VITE_BASE_URL = $oldBaseUrl }
    if ($null -eq $oldBasePath) { Remove-Item Env:\VITE_BASE_PATH -ErrorAction SilentlyContinue } else { $env:VITE_BASE_PATH = $oldBasePath }
    if ($null -eq $oldOutDir) { Remove-Item Env:\VITE_OUT_DIR -ErrorAction SilentlyContinue } else { $env:VITE_OUT_DIR = $oldOutDir }
}

Info 'Building frontend image only'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('build', '-t', "intruoyi-frontend:$imageTag", '-f', $frontendDockerfile, $workspaceRoot)

Info 'Exporting frontend image only'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('save', '-o', $imageTar, "intruoyi-frontend:$imageTag")

Info 'Uploading frontend image to production'
Invoke-SshCommand "mkdir -p '$remoteReleaseDir'"
Copy-ToServer -LocalPath $imageTar -RemotePath $remoteImageTar

Info 'Loading frontend image on production'
Invoke-SshCommand "docker load -i '$remoteImageTar'"

Info 'Recreating frontend container only'
Invoke-SshCommand "cd '$RemoteAppDir' && docker compose up -d --no-deps --force-recreate frontend"

Info 'Waiting for frontend readiness'
Wait-RemoteHttpOk -Url "http://127.0.0.1:$FrontendPort/" -TimeoutSeconds 180
Wait-HttpOk -Url "http://${ServerHost}:$FrontendPort/" -TimeoutSeconds 180

Info 'Cleaning remote frontend-only temp image tar'
Invoke-SshCommand "rm -f '$remoteImageTar'"

Write-Host ''
Write-Host 'Frontend-only production publish completed.'
Write-Host "Production frontend: http://${ServerHost}:$FrontendPort"
Write-Host "Production backend target baked into frontend: http://${ServerHost}:$BackendPort"
