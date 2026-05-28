param(
    [string]$ServerHost = '172.30.30.58',
    [string]$ServerUser = 'root',
    [string]$RemoteAppDir = '/opt/intruoyi/runtime',
    [int]$FrontendPort = 8081,
    [int]$BackendPort = 48081,
    [int]$WebsiteHostPort = 8083,
    [string]$LocalMySqlContainer = 'int-ruoyi-mysql',
    [string]$LocalMinioContainer = 'docker-minio-1',
    [string]$RemoteMinioContainer = 'ragflow_compose-minio-1',
    [string]$Tag = '',
    [string]$DccSignatureEvidenceHmacSecret = $env:DCC_SIGNATURE_EVIDENCE_HMAC_SECRET,
    [string]$DccSignatureEvidenceKeyVersion = $env:DCC_SIGNATURE_EVIDENCE_KEY_VERSION,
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

    $tempDir = Join-Path ([System.IO.Path]::GetTempPath()) ("publish-int-ruoyi-" + [System.Guid]::NewGuid().ToString("N"))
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

function Invoke-SshCommand {
    param(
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

function Get-LocalContainerEnvValue {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ContainerName,
        [Parameter(Mandatory = $true)]
        [string]$Key
    )

    $output = & docker inspect --format '{{range .Config.Env}}{{println .}}{{end}}' $ContainerName 2>&1
    if ($LASTEXITCODE -ne 0) {
        Fail "Unable to inspect local container env: $ContainerName`n$($output | Out-String)"
    }
    foreach ($line in $output) {
        if ($line -like "$Key=*") {
            return $line.Substring($Key.Length + 1)
        }
    }
    return ''
}

function Get-RemoteContainerEnvValue {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ContainerName,
        [Parameter(Mandatory = $true)]
        [string]$Key
    )

    $result = Invoke-SshCapture -Command "docker inspect --format '{{range .Config.Env}}{{println .}}{{end}}' $ContainerName"
    foreach ($line in ($result.Output -split "`r?`n")) {
        if ($line -like "$Key=*") {
            return $line.Substring($Key.Length + 1)
        }
    }
    return ''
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

    Info 'Verifying eDHR protected storage/Object Lock target before publish'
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
VALUES (28, 'eDHR protected S3 storage', 20, 'Managed by publish script after verifier PASS', b'1', CAST(@edhr_s3_config AS CHAR), 'deploy', NOW(), 'deploy', NOW(), b'0')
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

function Copy-ToServer {
    param(
        [Parameter(Mandatory = $true)]
        [string]$LocalPath,
        [Parameter(Mandatory = $true)]
        [string]$RemotePath,
        [switch]$Recursive
    )

    $args = @('-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no')
    if ($Recursive) {
        $args += '-r'
    }
    $args += @($LocalPath, "${ServerUser}@${ServerHost}:${RemotePath}")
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
        [string]$ContainerName,
        [int]$TimeoutSeconds = 180
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $lastStatus = ''
    do {
        $result = Invoke-SshCapture -Command "docker inspect -f '{{.State.Health.Status}}' $ContainerName" -IgnoreExitCode
        if ($result.Ok -and $result.Output -eq 'healthy') {
            Info "Remote container $ContainerName is healthy"
            return
        }
        $lastStatus = $result.Output
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)

    Fail "Remote container $ContainerName did not become healthy within $TimeoutSeconds seconds. Last status: $lastStatus"
}

function Wait-RemoteMySqlReady {
    param(
        [int]$TimeoutSeconds = 180
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $lastStatus = ''
    do {
        $result = Invoke-SshCapture -Command "docker exec intruoyi-mysql mysqladmin -uroot -p$mySqlRootPassword ping --silent" -IgnoreExitCode
        if ($result.Ok) {
            Info 'Remote MySQL accepts client connections'
            return
        }
        $lastStatus = $result.Output
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)

    Fail "Remote MySQL did not accept client connections within $TimeoutSeconds seconds. Last status: $lastStatus"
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
        $result = Invoke-SshCapture -Command "curl -fsS '$Url' >/dev/null && echo OK" -IgnoreExitCode
        if ($result.Ok -and $result.Output -match 'OK') {
            Info "Remote URL ready: $Url"
            return
        }
        $lastStatus = $result.Output
        Start-Sleep -Seconds 3
    } while ((Get-Date) -lt $deadline)

    Fail "Remote URL did not become ready within $TimeoutSeconds seconds: $Url`n$lastStatus"
}

if ([string]::IsNullOrWhiteSpace($Tag)) {
    $Tag = Get-Date -Format 'yyyyMMdd_HHmmss'
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendRepo = (Resolve-Path (Join-Path $scriptDir '..\..')).Path
$workspaceRoot = (Resolve-Path (Join-Path $backendRepo '..')).Path
$frontendDir = Join-Path $workspaceRoot 'yudao-ui-admin-vue3'
$websiteRepo = (Resolve-Path (Join-Path $workspaceRoot '..\..\Website')).Path
$backendDockerfile = Join-Path $backendRepo 'script\deploy\int-ruoyi-test\Dockerfile.backend'
$frontendDockerfile = Join-Path $backendRepo 'script\deploy\int-ruoyi-test\Dockerfile.frontend'
$composeTemplate = Join-Path $backendRepo 'script\deploy\int-ruoyi-test\docker-compose.yml'
$websiteNginxTemplate = Join-Path $backendRepo 'script\deploy\int-ruoyi-test\website.nginx.conf'
$localTempRoot = Join-Path $backendRepo 'tmp\publish-int-ruoyi-to-test'
$releaseDir = Join-Path $localTempRoot $Tag
$imageTar = Join-Path $releaseDir "intruoyi-images_$Tag.tar"
$dbDump = Join-Path $releaseDir 'ruoyi-vue-pro-current.sql'
$resetDbSqlLocal = Join-Path $releaseDir 'reset-db.sql'
$postImportSqlLocal = Join-Path $releaseDir 'post-import.sql'
$websiteRuntimeLocal = Join-Path $releaseDir 'website'
$websiteNginxLocal = Join-Path $websiteRuntimeLocal 'nginx.conf'
$remoteReleaseDir = "/opt/intruoyi/releases/$Tag"
$remoteImageTar = "$remoteReleaseDir/intruoyi-images_$Tag.tar"
$remoteDbDump = "$remoteReleaseDir/ruoyi-vue-pro-current.sql"
$remoteResetDbSql = "$remoteReleaseDir/reset-db.sql"
$remotePostImportSql = "$remoteReleaseDir/post-import.sql"
$remoteCompose = "$RemoteAppDir/docker-compose.yml"
$remoteEnv = "$RemoteAppDir/.env"
$remoteWebsiteDir = "$RemoteAppDir/website"

Require-Command 'docker'
Require-Command 'ssh'
Require-Command 'scp'
Require-Command 'mvn'
Require-Command 'node'
Require-Command 'npm'
Require-Command 'python'

if ([string]::IsNullOrWhiteSpace($DccSignatureEvidenceHmacSecret)) {
    Fail 'Missing DCC_SIGNATURE_EVIDENCE_HMAC_SECRET; DCC electronic signature evidence is fail-fast and requires an explicit HMAC secret.'
}

if ([string]::IsNullOrWhiteSpace($DccSignatureEvidenceKeyVersion)) {
    Fail 'Missing DCC_SIGNATURE_EVIDENCE_KEY_VERSION; DCC electronic signature evidence is fail-fast and requires an explicit key version.'
}

$edhrProtectedStorageSettings = Get-EdhrProtectedStorageSettings
Assert-EdhrProtectedStorageConfig -Context 'target publish environment' -Settings $edhrProtectedStorageSettings
Set-EdhrStorageVerifierEnvironment -Settings $edhrProtectedStorageSettings
Invoke-EdhrStorageRetentionVerifier -BackendRepo $backendRepo

$mySqlRootPassword = Get-LocalContainerEnvValue -ContainerName $LocalMySqlContainer -Key 'MYSQL_ROOT_PASSWORD'
if ([string]::IsNullOrWhiteSpace($mySqlRootPassword)) {
    Fail "Missing MYSQL_ROOT_PASSWORD in local container $LocalMySqlContainer"
}

$localMinioAccessKey = Get-LocalContainerEnvValue -ContainerName $LocalMinioContainer -Key 'MINIO_ROOT_USER'
if ([string]::IsNullOrWhiteSpace($localMinioAccessKey)) {
    $localMinioAccessKey = Get-LocalContainerEnvValue -ContainerName $LocalMinioContainer -Key 'MINIO_USER'
}
$localMinioSecretKey = Get-LocalContainerEnvValue -ContainerName $LocalMinioContainer -Key 'MINIO_ROOT_PASSWORD'
if ([string]::IsNullOrWhiteSpace($localMinioSecretKey)) {
    $localMinioSecretKey = Get-LocalContainerEnvValue -ContainerName $LocalMinioContainer -Key 'MINIO_PASSWORD'
}

$remoteMinioAccessKey = Get-RemoteContainerEnvValue -ContainerName $RemoteMinioContainer -Key 'MINIO_ROOT_USER'
if ([string]::IsNullOrWhiteSpace($remoteMinioAccessKey)) {
    $remoteMinioAccessKey = Get-RemoteContainerEnvValue -ContainerName $RemoteMinioContainer -Key 'MINIO_USER'
}
$remoteMinioSecretKey = Get-RemoteContainerEnvValue -ContainerName $RemoteMinioContainer -Key 'MINIO_ROOT_PASSWORD'
if ([string]::IsNullOrWhiteSpace($remoteMinioSecretKey)) {
    $remoteMinioSecretKey = Get-RemoteContainerEnvValue -ContainerName $RemoteMinioContainer -Key 'MINIO_PASSWORD'
}

if (-not $SkipMinioSync -and (
    [string]::IsNullOrWhiteSpace($localMinioAccessKey) -or
    [string]::IsNullOrWhiteSpace($localMinioSecretKey) -or
    [string]::IsNullOrWhiteSpace($remoteMinioAccessKey) -or
    [string]::IsNullOrWhiteSpace($remoteMinioSecretKey)
)) {
    Fail 'Missing local or remote MinIO credentials from running containers'
}

Info 'Checking local Docker daemon'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('info')

Info "Checking SSH access to $ServerHost"
Invoke-CheckedCommand -FilePath 'ssh' -ArgumentList @(
    '-o', 'BatchMode=yes',
    '-o', 'StrictHostKeyChecking=no',
    "$ServerUser@$ServerHost",
    'echo SSH_OK'
)

Info "Checking docker compose on $ServerHost"
Invoke-SshCommand 'docker compose version'

New-Item -ItemType Directory -Force -Path $releaseDir | Out-Null

Info 'Building backend jar'
Invoke-CheckedCommand -FilePath 'mvn' -ArgumentList @(
    '-f', (Join-Path $backendRepo 'pom.xml'),
    '-pl', 'yudao-server',
    '-am',
    '-DskipTests',
    'package'
)

Info 'Building frontend static assets for the test server'
$oldNodeOptions = $env:NODE_OPTIONS
$oldBaseUrl = $env:VITE_BASE_URL
$oldBasePath = $env:VITE_BASE_PATH
$oldOutDir = $env:VITE_OUT_DIR
$viteCacheDir = Join-Path $frontendDir 'node_modules\.vite'
try {
    $env:NODE_OPTIONS = '--max-old-space-size=8192'
    $env:VITE_BASE_URL = "http://${ServerHost}:$BackendPort"
    $env:VITE_BASE_PATH = '/'
    $env:VITE_OUT_DIR = 'dist-intruoyi-test'
    if (Test-Path -LiteralPath $viteCacheDir) {
        Info "Clearing frontend Vite cache: $viteCacheDir"
        Remove-Item -LiteralPath $viteCacheDir -Recurse -Force
    }
    Invoke-FrontendViteBuild -FrontendDir $frontendDir
} finally {
    $env:NODE_OPTIONS = $oldNodeOptions
    $env:VITE_BASE_URL = $oldBaseUrl
    $env:VITE_BASE_PATH = $oldBasePath
    $env:VITE_OUT_DIR = $oldOutDir
}

Info 'Building Website static assets'
Invoke-CheckedCommand -FilePath 'npm' -ArgumentList @('run', 'build') -WorkingDirectory $websiteRepo
$websiteDistSource = Join-Path $websiteRepo 'dist'
if (-not (Test-Path -LiteralPath $websiteDistSource)) {
    Fail "Website build output missing: $websiteDistSource"
}

New-Item -ItemType Directory -Force -Path $websiteRuntimeLocal | Out-Null
Copy-Item -LiteralPath $websiteDistSource -Destination $websiteRuntimeLocal -Recurse -Force

$websiteNginxTemplateText = [System.IO.File]::ReadAllText($websiteNginxTemplate, [System.Text.UTF8Encoding]::new($false))
$websiteNginxText = $websiteNginxTemplateText.Replace('__BACKEND_ORIGIN__', "${ServerHost}:$BackendPort")
[System.IO.File]::WriteAllText($websiteNginxLocal, $websiteNginxText, [System.Text.UTF8Encoding]::new($false))

Info 'Building backend image'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @(
    'build',
    '-t', "intruoyi-backend:$Tag",
    '-f', $backendDockerfile,
    $workspaceRoot
)

Info 'Building frontend image'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @(
    'build',
    '-t', "intruoyi-frontend:$Tag",
    '-f', $frontendDockerfile,
    $workspaceRoot
)

Info 'Exporting release images'
Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @(
    'save',
    '-o', $imageTar,
    "intruoyi-backend:$Tag",
    "intruoyi-frontend:$Tag"
)

if (-not $SkipDatabaseSync) {
    Info 'Dumping current local MySQL database'
    $dumpErr = Join-Path $releaseDir 'mysqldump.err.log'
    $dumpProcess = Start-Process -FilePath 'docker' -ArgumentList @(
        'exec',
        'int-ruoyi-mysql',
        'mysqldump',
        '--single-transaction',
        '--routines',
        '--triggers',
        '--hex-blob',
        '--default-character-set=utf8mb4',
        '-uroot',
        "-p$mySqlRootPassword",
        '--databases',
        'ruoyi-vue-pro'
    ) -RedirectStandardOutput $dbDump -RedirectStandardError $dumpErr -NoNewWindow -Wait -PassThru
    if ($dumpProcess.ExitCode -ne 0) {
        $stderr = Get-Content -LiteralPath $dumpErr -Raw -ErrorAction SilentlyContinue
        Fail "mysqldump failed: $stderr"
    }

    $resetDbSql = @'
DROP DATABASE IF EXISTS `ruoyi-vue-pro`;
CREATE DATABASE `ruoyi-vue-pro` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
'@
    $edhrProtectedStorageSql = Update-EdhrProtectedStorageSql
$postImportSql = @"
UPDATE infra_file
SET url = REPLACE(url, 'http://127.0.0.1:9000', 'http://${ServerHost}:9000')
WHERE config_id = 28;

UPDATE infra_file_config
SET config = REPLACE(
    REPLACE(config, 'http://127.0.0.1:9000/yudao', 'http://${ServerHost}:9000/yudao'),
    'http://127.0.0.1:9000',
    'http://host.docker.internal:9000'
)
WHERE id = 28;

$edhrProtectedStorageSql
"@
    [System.IO.File]::WriteAllText($resetDbSqlLocal, $resetDbSql, [System.Text.UTF8Encoding]::new($false))
    [System.IO.File]::WriteAllText($postImportSqlLocal, $postImportSql, [System.Text.UTF8Encoding]::new($false))
}

Info 'Preparing remote release directories'
Invoke-SshCommand "mkdir -p '$RemoteAppDir' '$remoteReleaseDir' '$RemoteAppDir/data/mysql' '$RemoteAppDir/data/redis' '$RemoteAppDir/data/backend-logs'"
Invoke-SshCommand "rm -rf '$remoteWebsiteDir'"
Invoke-SshCommand "mkdir -p '$remoteWebsiteDir'"

Info 'Writing remote compose environment file locally'
$remoteEnvContent = @"
IMAGE_TAG=$Tag
SERVER_HOST=$ServerHost
FRONTEND_HOST_PORT=$FrontendPort
BACKEND_HOST_PORT=$BackendPort
WEBSITE_HOST_PORT=$WebsiteHostPort
MYSQL_DATABASE=ruoyi-vue-pro
MYSQL_ROOT_PASSWORD=$mySqlRootPassword
JAVA_OPTS=-Xms1g -Xmx2g -Djava.security.egd=file:/dev/./urandom
DCC_SIGNATURE_EVIDENCE_HMAC_SECRET=$DccSignatureEvidenceHmacSecret
DCC_SIGNATURE_EVIDENCE_KEY_VERSION=$DccSignatureEvidenceKeyVersion
EDHR_S3_ENDPOINT=$EdhrS3Endpoint
EDHR_S3_BUCKET=$EdhrS3Bucket
EDHR_S3_REGION=$EdhrS3Region
EDHR_S3_ACCESS_KEY=$EdhrS3AccessKey
EDHR_S3_SECRET_KEY=$EdhrS3SecretKey
EDHR_S3_RETENTION_MODE=$EdhrS3RetentionMode
EDHR_S3_RETAIN_UNTIL_DAYS=$EdhrS3RetainUntilDays
EDHR_S3_REQUIRE_LEGAL_HOLD=$EdhrS3RequireLegalHold
"@
$remoteEnvLocal = Join-Path $releaseDir '.env'
[System.IO.File]::WriteAllText($remoteEnvLocal, $remoteEnvContent, [System.Text.UTF8Encoding]::new($false))

Info 'Copying compose and environment files to the test server'
Copy-ToServer -LocalPath $composeTemplate -RemotePath $remoteCompose
Copy-ToServer -LocalPath $remoteEnvLocal -RemotePath $remoteEnv
Copy-ToServer -LocalPath $imageTar -RemotePath $remoteImageTar
Copy-ToServer -LocalPath $websiteRuntimeLocal -RemotePath $RemoteAppDir -Recursive

if (-not $SkipDatabaseSync) {
    Copy-ToServer -LocalPath $dbDump -RemotePath $remoteDbDump
    Copy-ToServer -LocalPath $resetDbSqlLocal -RemotePath $remoteResetDbSql
    Copy-ToServer -LocalPath $postImportSqlLocal -RemotePath $remotePostImportSql
}

Info 'Loading release images on the test server'
Invoke-SshCommand "docker load -i '$remoteImageTar'"

if (-not $SkipMinioSync) {
    Info 'Syncing MinIO bucket yudao from local host to the test server'
    $minioSyncCommand = "docker run --rm --add-host host.docker.internal:host-gateway --entrypoint /bin/sh minio/mc -c 'mc alias set src http://host.docker.internal:9000 $localMinioAccessKey $localMinioSecretKey && mc alias set dst http://${ServerHost}:9000 $remoteMinioAccessKey $remoteMinioSecretKey && mc mb --ignore-existing dst/yudao && mc mirror --overwrite src/yudao dst/yudao && mc anonymous set download dst/yudao'"
    Invoke-CheckedShell -Command $minioSyncCommand
}

if (-not $SkipDatabaseSync) {
    Info 'Resetting remote MySQL container and data directory before import'
    Invoke-SshCommand "docker rm -f intruoyi-mysql 2>/dev/null || true"
    Invoke-SshCommand "rm -rf '$RemoteAppDir/data/mysql' && mkdir -p '$RemoteAppDir/data/mysql'"
}

Info 'Starting MySQL and Redis on the test server'
Invoke-SshCommand "cd '$RemoteAppDir' && docker compose up -d mysql redis"

Info 'Waiting for remote MySQL health'
Wait-RemoteContainerHealth -ContainerName 'intruoyi-mysql' -TimeoutSeconds 180
Wait-RemoteMySqlReady -TimeoutSeconds 180

if (-not $SkipDatabaseSync) {
    Info 'Replacing remote MySQL database with the current local dump'
    Invoke-SshCommand "cat '$remoteResetDbSql' | docker exec -i intruoyi-mysql mysql -uroot -p$mySqlRootPassword"
    Invoke-SshCommand "cat '$remoteDbDump' | docker exec -i intruoyi-mysql mysql -uroot -p$mySqlRootPassword"
    Invoke-SshCommand "cat '$remotePostImportSql' | docker exec -i intruoyi-mysql mysql -uroot -p$mySqlRootPassword -D ruoyi-vue-pro"
}

Info 'Starting backend, frontend, and Website on the test server'
Invoke-SshCommand "cd '$RemoteAppDir' && docker compose up -d backend frontend website"

Info 'Waiting for remote HTTP readiness'
Wait-RemoteHttpOk -Url "http://127.0.0.1:$BackendPort/actuator/health" -TimeoutSeconds 180
Wait-RemoteHttpOk -Url "http://127.0.0.1:$FrontendPort/" -TimeoutSeconds 180
Wait-RemoteHttpOk -Url "http://127.0.0.1:$WebsiteHostPort/showroom" -TimeoutSeconds 180

Wait-HttpOk -Url "http://${ServerHost}:$BackendPort/actuator/health" -TimeoutSeconds 180
Wait-HttpOk -Url "http://${ServerHost}:$FrontendPort/" -TimeoutSeconds 180
Wait-HttpOk -Url "http://${ServerHost}:$WebsiteHostPort/" -TimeoutSeconds 180
Wait-HttpOk -Url "http://${ServerHost}:$WebsiteHostPort/showroom" -TimeoutSeconds 180

Info 'Cleaning remote release temp files'
Invoke-SshCommand "rm -f '$remoteImageTar' '$remoteDbDump' '$remoteResetDbSql' '$remotePostImportSql'"

Write-Host ''
Write-Host 'Publish completed.'
Write-Host "IntRuoyi frontend: http://${ServerHost}:$FrontendPort"
Write-Host "Backend health: http://${ServerHost}:$BackendPort/actuator/health"
Write-Host "Website root: http://${ServerHost}:$WebsiteHostPort/"
Write-Host "Website showroom: http://${ServerHost}:$WebsiteHostPort/showroom"
