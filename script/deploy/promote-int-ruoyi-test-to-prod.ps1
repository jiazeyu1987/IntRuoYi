param(
    [string]$SourceServerHost = '172.30.30.58',
    [string]$SourceServerUser = 'root',
    [string]$SourceRemoteAppDir = '/opt/intruoyi/runtime',
    [int]$SourceFrontendPort = 8081,
    [int]$SourceBackendPort = 48081,
    [int]$SourceWebsitePort = 8083,
    [string]$TargetServerHost = '172.30.30.57',
    [string]$TargetServerUser = 'root',
    [string]$TargetRemoteAppDir = '/opt/intruoyi/runtime',
    [string]$SourceReleaseRoot = '/var/lib/docker/intruoyi-releases',
    [string]$TargetReleaseRoot = '/var/lib/docker/intruoyi-releases',
    [int]$TargetFrontendPort = 8081,
    [int]$TargetBackendPort = 48081,
    [int]$TargetWebsitePort = 8083,
    [string]$SourceMySqlContainer = 'intruoyi-mysql',
    [string]$SourceMinioContainer = 'ragflow_compose-minio-1',
    [string]$TargetMinioContainer = 'ragflow_compose-minio-1',
    [string]$EdhrS3Endpoint = $env:EDHR_S3_ENDPOINT,
    [string]$EdhrS3Bucket = $env:EDHR_S3_BUCKET,
    [string]$EdhrS3Region = $env:EDHR_S3_REGION,
    [string]$EdhrS3AccessKey = $env:EDHR_S3_ACCESS_KEY,
    [string]$EdhrS3SecretKey = $env:EDHR_S3_SECRET_KEY,
    [string]$EdhrS3RetentionMode = $env:EDHR_S3_RETENTION_MODE,
    [string]$EdhrS3RetainUntilDays = $env:EDHR_S3_RETAIN_UNTIL_DAYS,
    [string]$EdhrS3RequireLegalHold = $env:EDHR_S3_REQUIRE_LEGAL_HOLD,
    [switch]$SkipDatabaseSync,
    [switch]$SkipMinioSync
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

    $tempDir = Join-Path ([System.IO.Path]::GetTempPath()) ("promote-int-ruoyi-" + [System.Guid]::NewGuid().ToString("N"))
    New-Item -ItemType Directory -Force -Path $tempDir | Out-Null
    $stdoutPath = Join-Path $tempDir 'stdout.log'
    $stderrPath = Join-Path $tempDir 'stderr.log'
    try {
        $effectiveWorkingDirectory = if ($WorkingDirectory) { $WorkingDirectory } else { (Get-Location).Path }
        $resolvedCommand = Get-Command $FilePath -ErrorAction SilentlyContinue
        $effectiveFilePath = $FilePath
        $effectiveArguments = @($ArgumentList)
        if ($resolvedCommand) {
            $resolvedSource = if ($resolvedCommand.Source) { $resolvedCommand.Source } else { $resolvedCommand.Path }
            if ($resolvedSource) {
                if ($resolvedSource.ToLower().EndsWith('.ps1')) {
                    $cmdSibling = [System.IO.Path]::ChangeExtension($resolvedSource, '.cmd')
                    if (Test-Path -LiteralPath $cmdSibling) {
                        $effectiveFilePath = 'cmd.exe'
                        $effectiveArguments = @('/c', $cmdSibling) + $ArgumentList
                    } else {
                        $effectiveFilePath = 'powershell.exe'
                        $effectiveArguments = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', $resolvedSource) + $ArgumentList
                    }
                } elseif ($resolvedSource.ToLower().EndsWith('.cmd') -or $resolvedSource.ToLower().EndsWith('.bat')) {
                    $effectiveFilePath = 'cmd.exe'
                    $effectiveArguments = @('/c', $resolvedSource) + $ArgumentList
                } else {
                    $effectiveFilePath = $resolvedSource
                }
            }
        }
        $process = Start-Process -FilePath $effectiveFilePath `
            -ArgumentList $effectiveArguments `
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
    $previous = Get-Location
    try {
        if ($WorkingDirectory) {
            Set-Location -LiteralPath $WorkingDirectory
        }
        $result = Invoke-ProcessCapture -FilePath $FilePath -ArgumentList $ArgumentList -WorkingDirectory ((Get-Location).Path)
        $stdOut = if ($null -ne $result.StdOut) { $result.StdOut } else { '' }
        $stdErr = if ($null -ne $result.StdErr) { $result.StdErr } else { '' }
        $cleanOutput = Remove-SshNoise (($stdOut + "`n" + $stdErr).Trim())
        if ($cleanOutput) {
            Write-Host $cleanOutput
        }
        if ($result.ExitCode -ne 0) {
            Fail "Command failed with exit code $($result.ExitCode): $FilePath`n$cleanOutput"
        }
    } finally {
        if ($WorkingDirectory) {
            Set-Location -LiteralPath $previous
        }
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

function Invoke-CheckedShell {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Command,
        [string]$WorkingDirectory = $null
    )

    Info "Run shell: $Command"
    $previous = Get-Location
    try {
        if ($WorkingDirectory) {
            Set-Location -LiteralPath $WorkingDirectory
        }
        Invoke-Expression $Command
        if ($LASTEXITCODE -ne 0) {
            Fail "Shell command failed with exit code $LASTEXITCODE"
        }
    } finally {
        if ($WorkingDirectory) {
            Set-Location -LiteralPath $previous
        }
    }
}

function Invoke-SshCommand {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ServerHost,
        [Parameter(Mandatory = $true)]
        [string]$ServerUser,
        [Parameter(Mandatory = $true)]
        [string]$Command
    )

    Invoke-CheckedCommand -FilePath 'ssh' -ArgumentList @(
        '-o', 'BatchMode=yes',
        '-o', 'StrictHostKeyChecking=no',
        "$ServerUser@$ServerHost",
        $Command
    )
}

function Invoke-SshCapture {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ServerHost,
        [Parameter(Mandatory = $true)]
        [string]$ServerUser,
        [Parameter(Mandatory = $true)]
        [string]$Command,
        [switch]$IgnoreExitCode
    )

    $result = Invoke-ProcessCapture -FilePath 'ssh' -ArgumentList @(
        '-o', 'BatchMode=yes',
        '-o', 'StrictHostKeyChecking=no',
        "$ServerUser@$ServerHost",
        $Command
    )
    $exitCode = $result.ExitCode
    $stdOut = if ($null -ne $result.StdOut) { $result.StdOut } else { '' }
    $stdErr = if ($null -ne $result.StdErr) { $result.StdErr } else { '' }
    $text = Remove-SshNoise (($stdOut + "`n" + $stdErr).Trim())
    if ($exitCode -ne 0 -and -not $IgnoreExitCode) {
        Fail "SSH command failed ($exitCode): $Command`n$text"
    }
    return @{
        Ok = ($exitCode -eq 0)
        Output = $text
        ExitCode = $exitCode
    }
}

function Copy-ToServer {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ServerHost,
        [Parameter(Mandatory = $true)]
        [string]$ServerUser,
        [Parameter(Mandatory = $true)]
        [string]$LocalPath,
        [Parameter(Mandatory = $true)]
        [string]$RemotePath,
        [switch]$Recursive
    )

    $args = @(
        '-o', 'BatchMode=yes',
        '-o', 'StrictHostKeyChecking=no'
    )
    if ($Recursive) {
        $args += '-r'
    }
    $args += @($LocalPath, "${ServerUser}@${ServerHost}:${RemotePath}")
    Invoke-CheckedCommand -FilePath 'scp' -ArgumentList $args
}

function Copy-FromServer {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ServerHost,
        [Parameter(Mandatory = $true)]
        [string]$ServerUser,
        [Parameter(Mandatory = $true)]
        [string]$RemotePath,
        [Parameter(Mandatory = $true)]
        [string]$LocalPath,
        [switch]$Recursive
    )

    $localParent = Split-Path -Parent $LocalPath
    if (-not [string]::IsNullOrWhiteSpace($localParent)) {
        New-Item -ItemType Directory -Force -Path $localParent | Out-Null
    }
    $args = @(
        '-o', 'BatchMode=yes',
        '-o', 'StrictHostKeyChecking=no'
    )
    if ($Recursive) {
        $args += '-r'
    }
    $args += @("${ServerUser}@${ServerHost}:${RemotePath}", $LocalPath)
    Invoke-CheckedCommand -FilePath 'scp' -ArgumentList $args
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
            $response = Invoke-WebRequest -UseBasicParsing -Uri $Url -TimeoutSec 5
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 400) {
                Info "$Url returned HTTP $($response.StatusCode)"
                return
            }
            $lastError = "HTTP $($response.StatusCode)"
        } catch {
            $lastError = $_.Exception.Message
        }
        Start-Sleep -Seconds 3
    } while ((Get-Date) -lt $deadline)

    Fail "$Url did not become ready within $TimeoutSeconds seconds. Last error: $lastError"
}

function Wait-RemoteContainerHealth {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ServerHost,
        [Parameter(Mandatory = $true)]
        [string]$ServerUser,
        [Parameter(Mandatory = $true)]
        [string]$ContainerName,
        [int]$TimeoutSeconds = 180
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $lastStatus = ''
    do {
        $result = Invoke-SshCapture -ServerHost $ServerHost -ServerUser $ServerUser -Command "docker inspect -f '{{.State.Health.Status}}' $ContainerName" -IgnoreExitCode
        if ($result.Ok -and $result.Output -eq 'healthy') {
            Info "Remote container $ContainerName is healthy on $ServerHost"
            return
        }
        $lastStatus = $result.Output
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)

    Fail "Remote container $ContainerName did not become healthy within $TimeoutSeconds seconds on $ServerHost. Last status: $lastStatus"
}

function Wait-RemoteMySqlReady {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ServerHost,
        [Parameter(Mandatory = $true)]
        [string]$ServerUser,
        [Parameter(Mandatory = $true)]
        [string]$MySqlRootPassword,
        [string]$ContainerName = 'intruoyi-mysql',
        [int]$TimeoutSeconds = 180
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $lastStatus = ''
    do {
        $result = Invoke-SshCapture -ServerHost $ServerHost -ServerUser $ServerUser -Command "docker exec $ContainerName mysqladmin -uroot -p$MySqlRootPassword ping --silent" -IgnoreExitCode
        if ($result.Ok) {
            Info "Remote MySQL accepts client connections on $ServerHost"
            return
        }
        $lastStatus = $result.Output
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)

    Fail "Remote MySQL did not accept client connections within $TimeoutSeconds seconds on $ServerHost. Last status: $lastStatus"
}

function Wait-RemoteHttpOk {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ServerHost,
        [Parameter(Mandatory = $true)]
        [string]$ServerUser,
        [Parameter(Mandatory = $true)]
        [string]$Url,
        [int]$TimeoutSeconds = 180
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $lastStatus = ''
    do {
        $result = Invoke-SshCapture -ServerHost $ServerHost -ServerUser $ServerUser -Command "curl -fsS '$Url' >/dev/null && echo OK" -IgnoreExitCode
        if ($result.Ok -and $result.Output -match 'OK') {
            Info "Remote URL ready on ${ServerHost}: $Url"
            return
        }
        $lastStatus = $result.Output
        Start-Sleep -Seconds 3
    } while ((Get-Date) -lt $deadline)

    Fail "Remote URL did not become ready within $TimeoutSeconds seconds on ${ServerHost}: $Url`n$lastStatus"
}

function Get-RemoteContainerEnvValue {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ServerHost,
        [Parameter(Mandatory = $true)]
        [string]$ServerUser,
        [Parameter(Mandatory = $true)]
        [string]$ContainerName,
        [Parameter(Mandatory = $true)]
        [string]$Key
    )

    $result = Invoke-SshCapture -ServerHost $ServerHost -ServerUser $ServerUser -Command "docker inspect --format '{{range .Config.Env}}{{println .}}{{end}}' $ContainerName"
    foreach ($line in ($result.Output -split "`r?`n")) {
        if ($line -like "$Key=*") {
            return $line.Substring($Key.Length + 1)
        }
    }
    return ''
}

function Get-DotEnvValue {
    param(
        [Parameter(Mandatory = $true)]
        [string[]]$Lines,
        [Parameter(Mandatory = $true)]
        [string]$Key
    )

    foreach ($line in $Lines) {
        if ($line -like "$Key=*") {
            return $line.Substring($Key.Length + 1)
        }
    }
    return ''
}

function Set-DotEnvValue {
    param(
        [Parameter(Mandatory = $true)]
        [string[]]$Lines,
        [Parameter(Mandatory = $true)]
        [string]$Key,
        [Parameter(Mandatory = $true)]
        [string]$Value
    )

    $updated = New-Object System.Collections.Generic.List[string]
    $replaced = $false
    foreach ($line in $Lines) {
        if ($line -like "$Key=*") {
            $updated.Add("$Key=$Value")
            $replaced = $true
        } else {
            $updated.Add($line)
        }
    }
    if (-not $replaced) {
        $updated.Add("$Key=$Value")
    }
    return $updated.ToArray()
}

function Get-EdhrProtectedStorageSettings {
    return @{
        EDHR_S3_ENDPOINT = $EdhrS3Endpoint
        EDHR_S3_BUCKET = $EdhrS3Bucket
        EDHR_S3_REGION = $EdhrS3Region
        EDHR_S3_ACCESS_KEY = $EdhrS3AccessKey
        EDHR_S3_SECRET_KEY = $EdhrS3SecretKey
        EDHR_S3_RETENTION_MODE = $EdhrS3RetentionMode
        EDHR_S3_RETAIN_UNTIL_DAYS = $EdhrS3RetainUntilDays
        EDHR_S3_REQUIRE_LEGAL_HOLD = $EdhrS3RequireLegalHold
    }
}

function Assert-EdhrProtectedStorageConfig {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Context,
        [Parameter(Mandatory = $true)]
        [hashtable]$Settings
    )

    foreach ($key in @(
        'EDHR_S3_ENDPOINT',
        'EDHR_S3_BUCKET',
        'EDHR_S3_REGION',
        'EDHR_S3_ACCESS_KEY',
        'EDHR_S3_SECRET_KEY',
        'EDHR_S3_RETENTION_MODE',
        'EDHR_S3_RETAIN_UNTIL_DAYS',
        'EDHR_S3_REQUIRE_LEGAL_HOLD'
    )) {
        if ([string]::IsNullOrWhiteSpace([string]$Settings[$key])) {
            Fail "Missing $key for $Context; eDHR protected storage/Object Lock is fail-fast and cannot be bypassed."
        }
    }

    $mode = ([string]$Settings['EDHR_S3_RETENTION_MODE']).Trim().ToUpperInvariant()
    if ($mode -notin @('GOVERNANCE', 'COMPLIANCE')) {
        Fail 'Invalid EDHR_S3_RETENTION_MODE; expected GOVERNANCE or COMPLIANCE for eDHR protected storage/Object Lock.'
    }

    $days = 0
    if (-not [int]::TryParse(([string]$Settings['EDHR_S3_RETAIN_UNTIL_DAYS']).Trim(), [ref]$days) -or $days -le 0) {
        Fail 'Invalid EDHR_S3_RETAIN_UNTIL_DAYS; expected a positive integer for eDHR protected storage/Object Lock.'
    }

    $legalHold = ([string]$Settings['EDHR_S3_REQUIRE_LEGAL_HOLD']).Trim().ToLowerInvariant()
    if ($legalHold -notin @('1', 'true', 'yes', 'y', 'on', '0', 'false', 'no', 'n', 'off')) {
        Fail 'Invalid EDHR_S3_REQUIRE_LEGAL_HOLD; expected true or false for eDHR protected storage/Object Lock.'
    }
}

function Set-EdhrStorageVerifierEnvironment {
    param(
        [Parameter(Mandatory = $true)]
        [hashtable]$Settings
    )

    foreach ($key in $Settings.Keys) {
        [System.Environment]::SetEnvironmentVariable($key, [string]$Settings[$key], 'Process')
    }
}

function Invoke-EdhrStorageRetentionVerifier {
    param(
        [Parameter(Mandatory = $true)]
        [string]$BackendRepo
    )

    $verifier = Join-Path $BackendRepo 'tool\edhr-storage-retention-verifier\verify.py'
    if (-not (Test-Path -LiteralPath $verifier)) {
        Fail "Missing eDHR storage retention verifier: $verifier"
    }

    Info 'Verifying eDHR protected storage/Object Lock target before production promotion'
    $result = Invoke-ProcessCapture -FilePath 'python' -ArgumentList @('-X', 'utf8', $verifier) -WorkingDirectory $BackendRepo
    $output = Remove-SshNoise ((($result.StdOut + "`n" + $result.StdErr)).Trim())
    if ($output) {
        Write-Host $output
    }
    if ($result.ExitCode -ne 0) {
        Fail "eDHR protected storage verifier failed with exit code $($result.ExitCode)."
    }
    try {
        $json = $result.StdOut | ConvertFrom-Json
    } catch {
        Fail "eDHR protected storage verifier did not return valid JSON: $($_.Exception.Message)"
    }
    if ($json.status -ne 'PASS') {
        Fail "eDHR protected storage verifier status is $($json.status), expected PASS."
    }
}

function ConvertTo-SqlStringLiteral {
    param(
        [AllowNull()]
        [string]$Value
    )

    if ($null -eq $Value) {
        return 'NULL'
    }
    return "'" + $Value.Replace("'", "''") + "'"
}

function ConvertTo-JsonBooleanExpression {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Value
    )

    $normalized = $Value.Trim().ToLowerInvariant()
    if ($normalized -in @('1', 'true', 'yes', 'y', 'on')) {
        return "JSON_EXTRACT('true', '$')"
    }
    if ($normalized -in @('0', 'false', 'no', 'n', 'off')) {
        return "JSON_EXTRACT('false', '$')"
    }
    Fail 'Invalid EDHR_S3_REQUIRE_LEGAL_HOLD while building eDHR protected storage SQL.'
}

function Update-EdhrProtectedStorageSql {
    $endpoint = ConvertTo-SqlStringLiteral $EdhrS3Endpoint
    $domain = ConvertTo-SqlStringLiteral (([string]$EdhrS3Endpoint).TrimEnd('/') + '/' + $EdhrS3Bucket)
    $bucket = ConvertTo-SqlStringLiteral $EdhrS3Bucket
    $region = ConvertTo-SqlStringLiteral $EdhrS3Region
    $accessKey = ConvertTo-SqlStringLiteral $EdhrS3AccessKey
    $accessSecret = ConvertTo-SqlStringLiteral $EdhrS3SecretKey
    $retentionMode = ConvertTo-SqlStringLiteral (([string]$EdhrS3RetentionMode).Trim().ToUpperInvariant())
    $retentionDays = [int](([string]$EdhrS3RetainUntilDays).Trim())
    $legalHoldRequired = ConvertTo-JsonBooleanExpression $EdhrS3RequireLegalHold
    $configClass = ConvertTo-SqlStringLiteral 'cn.iocoder.yudao.module.infra.framework.file.core.client.s3.S3FileClientConfig'

    return @"
UPDATE infra_file_config
SET master = b'0'
WHERE deleted = b'0';

SET @edhr_s3_config = JSON_OBJECT(
    '@class', $configClass,
    'endpoint', $endpoint,
    'domain', $domain,
    'bucket', $bucket,
    'accessKey', $accessKey,
    'accessSecret', $accessSecret,
    'enablePathStyleAccess', JSON_EXTRACT('true', '$'),
    'enablePublicAccess', JSON_EXTRACT('false', '$'),
    'region', $region,
    'objectLockRequired', JSON_EXTRACT('true', '$'),
    'retentionMode', $retentionMode,
    'retentionDays', $retentionDays,
    'legalHoldRequired', $legalHoldRequired
);

INSERT INTO infra_file_config (id, name, storage, remark, master, config, creator, create_time, updater, update_time, deleted)
VALUES (28, 'eDHR protected S3 storage', 20, 'Managed by promote script after verifier PASS', b'1', CAST(@edhr_s3_config AS CHAR), 'deploy', NOW(), 'deploy', NOW(), b'0')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    storage = VALUES(storage),
    remark = VALUES(remark),
    master = b'1',
    config = VALUES(config),
    updater = 'deploy',
    update_time = NOW(),
    deleted = b'0';
"@
}

function New-WebsiteNginxConfig {
    param(
        [Parameter(Mandatory = $true)]
        [string]$TemplatePath,
        [Parameter(Mandatory = $true)]
        [string]$BackendOrigin,
        [Parameter(Mandatory = $true)]
        [string]$OutputPath
    )

    $template = [System.IO.File]::ReadAllText($TemplatePath, [System.Text.UTF8Encoding]::new($false))
    $content = $template.Replace('__BACKEND_ORIGIN__', $BackendOrigin)
    [System.IO.File]::WriteAllText($OutputPath, $content, [System.Text.UTF8Encoding]::new($false))
}

if ($SourceServerHost -eq $TargetServerHost) {
    Fail 'SourceServerHost and TargetServerHost must be different'
}

Require-Command 'docker'
Require-Command 'node'
Require-Command 'ssh'
Require-Command 'scp'
Require-Command 'python'

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendRepo = (Resolve-Path (Join-Path $scriptDir '..\..')).Path
$workspaceRoot = (Resolve-Path (Join-Path $backendRepo '..')).Path
$frontendDir = Join-Path $workspaceRoot 'yudao-ui-admin-vue3'
$frontendDockerfile = Join-Path $backendRepo 'script\deploy\int-ruoyi-test\Dockerfile.frontend'
$localTempRoot = Join-Path $backendRepo 'tmp\promote-int-ruoyi-test-to-prod'
$promotionRunId = Get-Date -Format 'yyyyMMdd_HHmmss'
$releaseDir = Join-Path $localTempRoot $promotionRunId
$sourceComposeLocal = Join-Path $releaseDir 'source-docker-compose.yml'
$sourceEnvLocal = Join-Path $releaseDir 'source.env'
$websiteRuntimeLocal = Join-Path $releaseDir 'website'
$websiteDistLocal = Join-Path $websiteRuntimeLocal 'dist'
$websiteNginxLocal = Join-Path $websiteRuntimeLocal 'nginx.conf'
$websiteNginxTemplate = Join-Path $backendRepo 'script\deploy\int-ruoyi-test\website.nginx.conf'

if (-not (Test-Path -LiteralPath (Join-Path $frontendDir 'package.json'))) {
    Fail "Missing frontend workspace: $frontendDir"
}
if (-not (Test-Path -LiteralPath $frontendDockerfile)) {
    Fail "Missing frontend Dockerfile: $frontendDockerfile"
}

$edhrProtectedStorageSettings = Get-EdhrProtectedStorageSettings
Assert-EdhrProtectedStorageConfig -Context 'target production environment' -Settings $edhrProtectedStorageSettings
Set-EdhrStorageVerifierEnvironment -Settings $edhrProtectedStorageSettings
Invoke-EdhrStorageRetentionVerifier -BackendRepo $backendRepo

New-Item -ItemType Directory -Force -Path $releaseDir | Out-Null

Info 'Checking local Docker daemon for MinIO mirror operations'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('info')

Info "Checking SSH access to source test server $SourceServerHost"
Invoke-CheckedCommand -FilePath 'ssh' -ArgumentList @(
    '-o', 'BatchMode=yes',
    '-o', 'StrictHostKeyChecking=no',
    "$SourceServerUser@$SourceServerHost",
    'echo SSH_OK'
)

Info "Checking SSH access to target production server $TargetServerHost"
Invoke-CheckedCommand -FilePath 'ssh' -ArgumentList @(
    '-o', 'BatchMode=yes',
    '-o', 'StrictHostKeyChecking=no',
    "$TargetServerUser@$TargetServerHost",
    'echo SSH_OK'
)

Info 'Fetching current tested runtime compose and env from the test server'
Copy-FromServer -ServerHost $SourceServerHost -ServerUser $SourceServerUser -RemotePath "$SourceRemoteAppDir/docker-compose.yml" -LocalPath $sourceComposeLocal
Copy-FromServer -ServerHost $SourceServerHost -ServerUser $SourceServerUser -RemotePath "$SourceRemoteAppDir/.env" -LocalPath $sourceEnvLocal

$sourceEnvLines = [System.IO.File]::ReadAllLines($sourceEnvLocal)
$imageTag = Get-DotEnvValue -Lines $sourceEnvLines -Key 'IMAGE_TAG'
if ([string]::IsNullOrWhiteSpace($imageTag)) {
    Fail "Missing IMAGE_TAG in source env: $SourceRemoteAppDir/.env"
}

$mySqlRootPassword = Get-DotEnvValue -Lines $sourceEnvLines -Key 'MYSQL_ROOT_PASSWORD'
if ([string]::IsNullOrWhiteSpace($mySqlRootPassword)) {
    Fail "Missing MYSQL_ROOT_PASSWORD in source env: $SourceRemoteAppDir/.env"
}

$dccSignatureEvidenceHmacSecret = Get-DotEnvValue -Lines $sourceEnvLines -Key 'DCC_SIGNATURE_EVIDENCE_HMAC_SECRET'
if ([string]::IsNullOrWhiteSpace($dccSignatureEvidenceHmacSecret)) {
    Fail "Missing DCC_SIGNATURE_EVIDENCE_HMAC_SECRET in source env: $SourceRemoteAppDir/.env"
}

$dccSignatureEvidenceKeyVersion = Get-DotEnvValue -Lines $sourceEnvLines -Key 'DCC_SIGNATURE_EVIDENCE_KEY_VERSION'
if ([string]::IsNullOrWhiteSpace($dccSignatureEvidenceKeyVersion)) {
    Fail "Missing DCC_SIGNATURE_EVIDENCE_KEY_VERSION in source env: $SourceRemoteAppDir/.env"
}

$mySqlDatabase = Get-DotEnvValue -Lines $sourceEnvLines -Key 'MYSQL_DATABASE'
if ([string]::IsNullOrWhiteSpace($mySqlDatabase)) {
    $mySqlDatabase = 'ruoyi-vue-pro'
}

$sourceFrontendPortValue = Get-DotEnvValue -Lines $sourceEnvLines -Key 'FRONTEND_HOST_PORT'
if (-not [string]::IsNullOrWhiteSpace($sourceFrontendPortValue)) {
    $SourceFrontendPort = [int]$sourceFrontendPortValue
}

$sourceWebsitePortValue = Get-DotEnvValue -Lines $sourceEnvLines -Key 'WEBSITE_HOST_PORT'
if (-not [string]::IsNullOrWhiteSpace($sourceWebsitePortValue)) {
    $SourceWebsitePort = [int]$sourceWebsitePortValue
}

$sourceBackendPortValue = Get-DotEnvValue -Lines $sourceEnvLines -Key 'BACKEND_HOST_PORT'
if (-not [string]::IsNullOrWhiteSpace($sourceBackendPortValue)) {
    $SourceBackendPort = [int]$sourceBackendPortValue
}

Info "Checking target docker compose on $TargetServerHost"
Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command 'docker compose version'

Info "Checking that the tested release is live on $SourceServerHost"
Wait-RemoteHttpOk -ServerHost $SourceServerHost -ServerUser $SourceServerUser -Url "http://127.0.0.1:$SourceBackendPort/actuator/health" -TimeoutSeconds 180
Wait-RemoteHttpOk -ServerHost $SourceServerHost -ServerUser $SourceServerUser -Url "http://127.0.0.1:$SourceFrontendPort/" -TimeoutSeconds 180
Wait-RemoteHttpOk -ServerHost $SourceServerHost -ServerUser $SourceServerUser -Url "http://127.0.0.1:$SourceWebsitePort/showroom" -TimeoutSeconds 180

$sourceReleaseDir = "$SourceReleaseRoot/$imageTag"
$sourceImageTarRemote = "$sourceReleaseDir/intruoyi-images_$imageTag.tar"
$sourceDbDumpRemote = "$sourceReleaseDir/$mySqlDatabase-current.sql"
$sourceImageTarLocal = Join-Path $releaseDir "intruoyi-images_$imageTag.tar"
$sourceDbDumpLocal = Join-Path $releaseDir "$mySqlDatabase-current.sql"
$sourceWebsiteRemote = "$SourceRemoteAppDir/website/dist"
$targetReleaseDir = "$TargetReleaseRoot/$imageTag"
$targetImageTarRemote = "$targetReleaseDir/intruoyi-images_$imageTag.tar"
$targetImageTarLocal = Join-Path $releaseDir "intruoyi-images_${imageTag}_target.tar"
$targetDbDumpRemote = "$targetReleaseDir/$mySqlDatabase-current.sql"
$targetResetDbSqlRemote = "$targetReleaseDir/reset-db.sql"
$targetPostImportSqlRemote = "$targetReleaseDir/post-import.sql"
$targetComposeRemote = "$TargetRemoteAppDir/docker-compose.yml"
$targetEnvRemote = "$TargetRemoteAppDir/.env"
$targetEnvLocal = Join-Path $releaseDir '.env'
$targetResetDbSqlLocal = Join-Path $releaseDir 'reset-db.sql'
$targetPostImportSqlLocal = Join-Path $releaseDir 'post-import.sql'
$targetWebsiteRemote = "$TargetRemoteAppDir/website"

Info "Exporting tested images on $SourceServerHost"
Invoke-SshCommand -ServerHost $SourceServerHost -ServerUser $SourceServerUser -Command "mkdir -p '$sourceReleaseDir'"
Invoke-SshCommand -ServerHost $SourceServerHost -ServerUser $SourceServerUser -Command "docker image inspect intruoyi-backend:$imageTag >/dev/null"
Invoke-SshCommand -ServerHost $SourceServerHost -ServerUser $SourceServerUser -Command "docker save -o '$sourceImageTarRemote' intruoyi-backend:$imageTag"

if (-not $SkipDatabaseSync) {
    Info "Dumping tested MySQL database on $SourceServerHost"
    Invoke-SshCommand -ServerHost $SourceServerHost -ServerUser $SourceServerUser -Command "docker exec $SourceMySqlContainer mysqldump --single-transaction --routines --triggers --hex-blob --default-character-set=utf8mb4 -uroot -p$mySqlRootPassword --databases $mySqlDatabase > '$sourceDbDumpRemote'"
} else {
    Info 'Skipping database sync for code-only promotion'
}

Info 'Copying tested release bundle from the test server to the operator machine'
Copy-FromServer -ServerHost $SourceServerHost -ServerUser $SourceServerUser -RemotePath $sourceImageTarRemote -LocalPath $sourceImageTarLocal
if (-not $SkipDatabaseSync) {
    Copy-FromServer -ServerHost $SourceServerHost -ServerUser $SourceServerUser -RemotePath $sourceDbDumpRemote -LocalPath $sourceDbDumpLocal
}
Copy-FromServer -ServerHost $SourceServerHost -ServerUser $SourceServerUser -RemotePath $sourceWebsiteRemote -LocalPath $websiteDistLocal -Recursive

Info 'Loading tested release images into local Docker before rebuilding the target frontend'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('load', '-i', $sourceImageTarLocal)

Info "Building frontend assets for target production backend http://${TargetServerHost}:$TargetBackendPort"
$previousNodeOptions = $env:NODE_OPTIONS
$previousViteBaseUrl = $env:VITE_BASE_URL
$previousViteBasePath = $env:VITE_BASE_PATH
$previousViteOutDir = $env:VITE_OUT_DIR
try {
    $env:NODE_OPTIONS = '--max-old-space-size=8192'
    $env:VITE_BASE_URL = "http://${TargetServerHost}:$TargetBackendPort"
    $env:VITE_BASE_PATH = '/'
    $env:VITE_OUT_DIR = 'dist-intruoyi-test'

    $viteCacheDir = Join-Path $frontendDir 'node_modules\.vite'
    if (Test-Path -LiteralPath $viteCacheDir) {
        Remove-Item -LiteralPath $viteCacheDir -Recurse -Force
    }

    Invoke-FrontendViteBuild -FrontendDir $frontendDir
} finally {
    if ($null -eq $previousNodeOptions) { Remove-Item Env:\NODE_OPTIONS -ErrorAction SilentlyContinue } else { $env:NODE_OPTIONS = $previousNodeOptions }
    if ($null -eq $previousViteBaseUrl) { Remove-Item Env:\VITE_BASE_URL -ErrorAction SilentlyContinue } else { $env:VITE_BASE_URL = $previousViteBaseUrl }
    if ($null -eq $previousViteBasePath) { Remove-Item Env:\VITE_BASE_PATH -ErrorAction SilentlyContinue } else { $env:VITE_BASE_PATH = $previousViteBasePath }
    if ($null -eq $previousViteOutDir) { Remove-Item Env:\VITE_OUT_DIR -ErrorAction SilentlyContinue } else { $env:VITE_OUT_DIR = $previousViteOutDir }
}

Info 'Building target-specific frontend image'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('build', '-t', "intruoyi-frontend:$imageTag", '-f', $frontendDockerfile, $workspaceRoot)

Info 'Exporting target release images with the target-specific frontend'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('save', '-o', $targetImageTarLocal, "intruoyi-backend:$imageTag", "intruoyi-frontend:$imageTag")

New-Item -ItemType Directory -Force -Path $websiteRuntimeLocal | Out-Null
New-WebsiteNginxConfig -TemplatePath $websiteNginxTemplate -BackendOrigin "${TargetServerHost}:$TargetBackendPort" -OutputPath $websiteNginxLocal

$targetEnvLines = $sourceEnvLines
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'IMAGE_TAG' -Value $imageTag
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'SERVER_HOST' -Value $TargetServerHost
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'FRONTEND_HOST_PORT' -Value $TargetFrontendPort
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'BACKEND_HOST_PORT' -Value $TargetBackendPort
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'WEBSITE_HOST_PORT' -Value $TargetWebsitePort
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'EDHR_S3_ENDPOINT' -Value $EdhrS3Endpoint
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'EDHR_S3_BUCKET' -Value $EdhrS3Bucket
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'EDHR_S3_REGION' -Value $EdhrS3Region
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'EDHR_S3_ACCESS_KEY' -Value $EdhrS3AccessKey
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'EDHR_S3_SECRET_KEY' -Value $EdhrS3SecretKey
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'EDHR_S3_RETENTION_MODE' -Value $EdhrS3RetentionMode
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'EDHR_S3_RETAIN_UNTIL_DAYS' -Value $EdhrS3RetainUntilDays
$targetEnvLines = Set-DotEnvValue -Lines $targetEnvLines -Key 'EDHR_S3_REQUIRE_LEGAL_HOLD' -Value $EdhrS3RequireLegalHold
[System.IO.File]::WriteAllText($targetEnvLocal, (($targetEnvLines -join "`n") + "`n"), [System.Text.UTF8Encoding]::new($false))

$resetDbSql = @'
DROP DATABASE IF EXISTS `ruoyi-vue-pro`;
CREATE DATABASE `ruoyi-vue-pro` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
'@
$edhrProtectedStorageSql = Update-EdhrProtectedStorageSql
$postImportSql = @"
UPDATE infra_file
SET url = REPLACE(url, 'http://${SourceServerHost}:9000', 'http://${TargetServerHost}:9000')
WHERE config_id = 28;

UPDATE infra_file_config
SET config = REPLACE(
    REPLACE(config, 'http://${SourceServerHost}:9000/yudao', 'http://${TargetServerHost}:9000/yudao'),
    'http://${SourceServerHost}:9000',
    'http://host.docker.internal:9000'
)
WHERE id = 28;

$edhrProtectedStorageSql
"@
if (-not $SkipDatabaseSync) {
    [System.IO.File]::WriteAllText($targetResetDbSqlLocal, $resetDbSql, [System.Text.UTF8Encoding]::new($false))
    [System.IO.File]::WriteAllText($targetPostImportSqlLocal, $postImportSql, [System.Text.UTF8Encoding]::new($false))
}

if (-not $SkipMinioSync) {
    $sourceMinioAccessKey = Get-RemoteContainerEnvValue -ServerHost $SourceServerHost -ServerUser $SourceServerUser -ContainerName $SourceMinioContainer -Key 'MINIO_ROOT_USER'
    if ([string]::IsNullOrWhiteSpace($sourceMinioAccessKey)) {
        $sourceMinioAccessKey = Get-RemoteContainerEnvValue -ServerHost $SourceServerHost -ServerUser $SourceServerUser -ContainerName $SourceMinioContainer -Key 'MINIO_USER'
    }
    $sourceMinioSecretKey = Get-RemoteContainerEnvValue -ServerHost $SourceServerHost -ServerUser $SourceServerUser -ContainerName $SourceMinioContainer -Key 'MINIO_ROOT_PASSWORD'
    if ([string]::IsNullOrWhiteSpace($sourceMinioSecretKey)) {
        $sourceMinioSecretKey = Get-RemoteContainerEnvValue -ServerHost $SourceServerHost -ServerUser $SourceServerUser -ContainerName $SourceMinioContainer -Key 'MINIO_PASSWORD'
    }
    $targetMinioAccessKey = Get-RemoteContainerEnvValue -ServerHost $TargetServerHost -ServerUser $TargetServerUser -ContainerName $TargetMinioContainer -Key 'MINIO_ROOT_USER'
    if ([string]::IsNullOrWhiteSpace($targetMinioAccessKey)) {
        $targetMinioAccessKey = Get-RemoteContainerEnvValue -ServerHost $TargetServerHost -ServerUser $TargetServerUser -ContainerName $TargetMinioContainer -Key 'MINIO_USER'
    }
    $targetMinioSecretKey = Get-RemoteContainerEnvValue -ServerHost $TargetServerHost -ServerUser $TargetServerUser -ContainerName $TargetMinioContainer -Key 'MINIO_ROOT_PASSWORD'
    if ([string]::IsNullOrWhiteSpace($targetMinioSecretKey)) {
        $targetMinioSecretKey = Get-RemoteContainerEnvValue -ServerHost $TargetServerHost -ServerUser $TargetServerUser -ContainerName $TargetMinioContainer -Key 'MINIO_PASSWORD'
    }

    if (
        [string]::IsNullOrWhiteSpace($sourceMinioAccessKey) -or
        [string]::IsNullOrWhiteSpace($sourceMinioSecretKey) -or
        [string]::IsNullOrWhiteSpace($targetMinioAccessKey) -or
        [string]::IsNullOrWhiteSpace($targetMinioSecretKey)
    ) {
        Fail 'Missing source or target MinIO credentials from running containers'
    }
} else {
    Info 'Skipping MinIO sync for code-only promotion'
}

Info "Preparing target runtime directories on $TargetServerHost"
Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "mkdir -p '$TargetRemoteAppDir' '$targetReleaseDir' '$TargetRemoteAppDir/data/mysql' '$TargetRemoteAppDir/data/redis' '$TargetRemoteAppDir/data/backend-logs'"
Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "rm -rf '$targetWebsiteRemote'"
Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "mkdir -p '$targetWebsiteRemote'"
Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "mkdir -p '$targetWebsiteRemote/dist'"

Info 'Copying tested release bundle to the production server'
Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $sourceComposeLocal -RemotePath $targetComposeRemote
Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $targetEnvLocal -RemotePath $targetEnvRemote
Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $targetImageTarLocal -RemotePath $targetImageTarRemote
if (-not $SkipDatabaseSync) {
    Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $sourceDbDumpLocal -RemotePath $targetDbDumpRemote
    Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $targetResetDbSqlLocal -RemotePath $targetResetDbSqlRemote
    Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $targetPostImportSqlLocal -RemotePath $targetPostImportSqlRemote
}
Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $websiteDistLocal -RemotePath $targetWebsiteRemote -Recursive
Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $websiteNginxLocal -RemotePath "$targetWebsiteRemote/nginx.conf"

Info "Loading tested release images on $TargetServerHost"
Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "docker load -i '$targetImageTarRemote'"

if (-not $SkipMinioSync) {
    Info 'Mirroring MinIO bucket yudao from the test server to the production server'
    $minioSyncCommand = "docker run --rm --entrypoint /bin/sh minio/mc -c 'mc alias set src http://${SourceServerHost}:9000 $sourceMinioAccessKey $sourceMinioSecretKey && mc alias set dst http://${TargetServerHost}:9000 $targetMinioAccessKey $targetMinioSecretKey && mc mb --ignore-existing dst/yudao && mc mirror --overwrite src/yudao dst/yudao && mc anonymous set download dst/yudao'"
    Invoke-CheckedShell -Command $minioSyncCommand
}

if (-not $SkipDatabaseSync) {
    Info "Resetting target MySQL container and data directory on $TargetServerHost"
    Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command 'docker rm -f intruoyi-mysql 2>/dev/null || true'
    Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "rm -rf '$TargetRemoteAppDir/data/mysql' && mkdir -p '$TargetRemoteAppDir/data/mysql'"

    Info "Starting target MySQL and Redis on $TargetServerHost"
    Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "cd '$TargetRemoteAppDir' && docker compose up -d mysql redis"
    Wait-RemoteContainerHealth -ServerHost $TargetServerHost -ServerUser $TargetServerUser -ContainerName 'intruoyi-mysql' -TimeoutSeconds 180
    Wait-RemoteMySqlReady -ServerHost $TargetServerHost -ServerUser $TargetServerUser -MySqlRootPassword $mySqlRootPassword -ContainerName 'intruoyi-mysql' -TimeoutSeconds 180

    Info "Importing tested database into $TargetServerHost"
    Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "cat '$targetResetDbSqlRemote' | docker exec -i intruoyi-mysql mysql -uroot -p$mySqlRootPassword"
    Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "cat '$targetDbDumpRemote' | docker exec -i intruoyi-mysql mysql -uroot -p$mySqlRootPassword"
    Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "cat '$targetPostImportSqlRemote' | docker exec -i intruoyi-mysql mysql -uroot -p$mySqlRootPassword -D $mySqlDatabase"
}

Info "Starting backend and frontend on $TargetServerHost"
Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "cd '$TargetRemoteAppDir' && docker compose up -d backend frontend"

Info "Recreating Website container on $TargetServerHost so the replaced bind-mounted dist directory is visible"
Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "cd '$TargetRemoteAppDir' && docker compose up -d --force-recreate website"
Wait-RemoteHttpOk -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Url "http://127.0.0.1:$TargetBackendPort/actuator/health" -TimeoutSeconds 180
Wait-RemoteHttpOk -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Url "http://127.0.0.1:$TargetFrontendPort/" -TimeoutSeconds 180
Wait-RemoteHttpOk -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Url "http://127.0.0.1:$TargetWebsitePort/showroom" -TimeoutSeconds 180
Wait-HttpOk -Url "http://${TargetServerHost}:$TargetBackendPort/actuator/health" -TimeoutSeconds 180
Wait-HttpOk -Url "http://${TargetServerHost}:$TargetFrontendPort/" -TimeoutSeconds 180
Wait-HttpOk -Url "http://${TargetServerHost}:$TargetWebsitePort/" -TimeoutSeconds 180
Wait-HttpOk -Url "http://${TargetServerHost}:$TargetWebsitePort/showroom" -TimeoutSeconds 180

Info 'Cleaning remote promotion bundle files'
if (-not $SkipDatabaseSync) {
    Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "rm -f '$targetImageTarRemote' '$targetDbDumpRemote' '$targetResetDbSqlRemote' '$targetPostImportSqlRemote'"
    Invoke-SshCommand -ServerHost $SourceServerHost -ServerUser $SourceServerUser -Command "rm -f '$sourceImageTarRemote' '$sourceDbDumpRemote'"
} else {
    Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command "rm -f '$targetImageTarRemote'"
    Invoke-SshCommand -ServerHost $SourceServerHost -ServerUser $SourceServerUser -Command "rm -f '$sourceImageTarRemote'"
}

Write-Host ''
Write-Host 'Promotion completed.'
Write-Host "Test source frontend: http://${SourceServerHost}:$SourceFrontendPort"
Write-Host "Test source website: http://${SourceServerHost}:$SourceWebsitePort/"
Write-Host "Test source website showroom: http://${SourceServerHost}:$SourceWebsitePort/showroom"
Write-Host "Production frontend: http://${TargetServerHost}:$TargetFrontendPort"
Write-Host "Production website: http://${TargetServerHost}:$TargetWebsitePort/"
Write-Host "Production website showroom: http://${TargetServerHost}:$TargetWebsitePort/showroom"
Write-Host "Production backend health: http://${TargetServerHost}:$TargetBackendPort/actuator/health"
