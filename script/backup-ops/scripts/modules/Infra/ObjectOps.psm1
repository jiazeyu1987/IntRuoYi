Set-StrictMode -Version Latest

$script:BackupOpsUtf8NoBom = [System.Text.UTF8Encoding]::new($false)

function New-BackupOpsObjectException {
    param(
        [Parameter(Mandatory)]
        [string]$Code,
        [Parameter(Mandatory)]
        [string]$Message
    )

    $exception = [System.InvalidOperationException]::new($Message)
    $exception.Data['BackupOpsCode'] = $Code
    $exception.Data['BackupOpsStatus'] = 'blocked'
    return $exception
}

function New-BackupOpsOperatorBlockedMessage {
    param(
        [Parameter(Mandatory)]
        [string]$Reason,
        [Parameter(Mandatory)]
        [string]$Action
    )

    return "原因：$Reason`n建议动作：$Action"
}

function Get-BackupObjectFieldValue {
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [Parameter(Mandatory)]
        [string]$Name
    )

    if (-not $Request.ContainsKey($Name)) {
        throw [System.ArgumentException]::new("INTBK-4001: missing object request field '$Name'.")
    }

    $value = $Request[$Name]
    if ($null -eq $value -or [string]::IsNullOrWhiteSpace([string]$value)) {
        throw [System.ArgumentException]::new("INTBK-4001: object request field '$Name' cannot be empty.")
    }

    return $value
}

function New-BackupObjectBlockedPlan {
    param(
        [Parameter(Mandatory)]
        [string]$Operation,
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [Parameter(Mandatory)]
        [string]$Code,
        [Parameter(Mandatory)]
        [string]$Message
    )

    return [pscustomobject]([ordered]@{
            operation = $Operation
            status    = 'blocked'
            code      = $Code
            message   = $Message
            bucket    = $Request['Bucket']
            target    = $Request['TargetPath']
            phase     = 'phase-1'
        })
}

function Import-BackupOpsSshDependency {
    if (Get-Command -Name 'Invoke-BackupSshCommand' -ErrorAction SilentlyContinue) {
        return
    }

    $sshModulePath = Join-Path $PSScriptRoot 'SshOps.psm1'
    if (-not (Test-Path -LiteralPath $sshModulePath)) {
        throw "SSH module not found: $sshModulePath"
    }

    Import-Module $sshModulePath -Force -DisableNameChecking -ErrorAction Stop | Out-Null
}

function Get-BackupOpsObjectConfigValueSafe {
    param(
        [Parameter(Mandatory)]
        [object]$InputObject,
        [Parameter(Mandatory)]
        [string[]]$Path
    )

    $current = $InputObject
    foreach ($segment in $Path) {
        if ($null -eq $current) {
            return $null
        }

        if ($current -is [System.Collections.IDictionary]) {
            if (-not $current.Contains($segment)) {
                return $null
            }
            $current = $current[$segment]
            continue
        }

        $property = $current.PSObject.Properties[$segment]
        if ($null -eq $property) {
            return $null
        }
        $current = $property.Value
    }

    return $current
}

function Get-BackupOpsRequiredObjectConfigValue {
    param(
        [Parameter(Mandatory)]
        [object]$Config,
        [Parameter(Mandatory)]
        [string[]]$Path,
        [Parameter(Mandatory)]
        [string]$Code,
        [Parameter(Mandatory)]
        [string]$Reason,
        [Parameter(Mandatory)]
        [string]$Action
    )

    $value = Get-BackupOpsObjectConfigValueSafe -InputObject $Config -Path $Path
    if ($null -eq $value -or ($value -is [string] -and [string]::IsNullOrWhiteSpace($value))) {
        throw (New-BackupOpsObjectException -Code $Code -Message (New-BackupOpsOperatorBlockedMessage -Reason $Reason -Action $Action))
    }

    return $value
}

function Get-BackupOpsObjectSshRequest {
    param(
        [Parameter(Mandatory)]
        [object]$Config,
        [Parameter(Mandatory)]
        [ValidateSet('production', 'test')]
        [string]$Environment,
        [Parameter(Mandatory)]
        [string]$Code,
        [Parameter(Mandatory)]
        [string]$Reason,
        [Parameter(Mandatory)]
        [string]$Action
    )

    return @{
        Host = [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('servers', $Environment, 'host') -Code $Code -Reason $Reason -Action $Action)
        User = [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('ssh', 'user') -Code $Code -Reason '缺少 SSH 操作用户配置。' -Action '请先在 secrets 文件中补齐 ssh.user 后再重试。')
        KeyPath = [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('auth', 'sshKeyPath') -Code $Code -Reason '缺少 SSH 私钥路径配置。' -Action '请先在 secrets 文件中补齐 auth.sshKeyPath，并确保私钥文件存在。')
        Port = if ($Config.ssh.PSObject.Properties['port']) { [int]$Config.ssh.port } else { 22 }
        KnownHostsPath = if ($Config.auth.PSObject.Properties['knownHostsPath']) { [string]$Config.auth.knownHostsPath } else { '' }
    }
}

function ConvertTo-BackupBashSingleQuotedString {
    param(
        [Parameter(Mandatory)]
        [string]$Value
    )

    return "'" + ($Value -replace "'", "'""'""'") + "'"
}

function Get-BackupOpsRemoteContainerEnvValue {
    param(
        [Parameter(Mandatory)]
        [object]$Config,
        [Parameter(Mandatory)]
        [ValidateSet('production', 'test')]
        [string]$Environment,
        [Parameter(Mandatory)]
        [string]$ContainerName,
        [Parameter(Mandatory)]
        [string]$Key,
        [Parameter(Mandatory)]
        [string]$Code,
        [Parameter(Mandatory)]
        [string]$Reason,
        [Parameter(Mandatory)]
        [string]$Action
    )

    Import-BackupOpsSshDependency
    $sshRequest = Get-BackupOpsObjectSshRequest -Config $Config -Environment $Environment -Code $Code -Reason $Reason -Action $Action
    $command = "docker inspect --format '{{range .Config.Env}}{{println .}}{{end}}' $ContainerName"
    $result = Invoke-BackupSshCommand -Request ($sshRequest + @{ Command = $command })
    foreach ($line in ($result.output -split "`r?`n")) {
        if ($line -like "$Key=*") {
            return $line.Substring($Key.Length + 1)
        }
    }

    throw (New-BackupOpsObjectException -Code $Code -Message (New-BackupOpsOperatorBlockedMessage -Reason $Reason -Action $Action))
}

function Get-BackupOpsMinioCredentials {
    param(
        [Parameter(Mandatory)]
        [object]$Config,
        [Parameter(Mandatory)]
        [ValidateSet('production', 'test')]
        [string]$Environment,
        [Parameter(Mandatory)]
        [string]$Code
    )

    $containerName = [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('containers', 'minio') -Code $Code -Reason '缺少 MinIO 容器名配置。' -Action '请先在配置文件中补齐 containers.minio 后再重试。')
    $reason = if ($Environment -eq 'production') { '无法读取正式环境 MinIO 凭据。' } else { '无法读取测试环境 MinIO 凭据。' }
    $action = if ($Environment -eq 'production') { '请先确认正式环境 MinIO 容器和凭据来源可读。' } else { '请先确认测试环境 MinIO 容器和凭据来源可读。' }

    $accessKey = Get-BackupOpsRemoteContainerEnvValue -Config $Config -Environment $Environment -ContainerName $containerName -Key 'MINIO_ROOT_USER' -Code $Code -Reason $reason -Action $action
    $secretKey = Get-BackupOpsRemoteContainerEnvValue -Config $Config -Environment $Environment -ContainerName $containerName -Key 'MINIO_ROOT_PASSWORD' -Code $Code -Reason $reason -Action $action

    return [pscustomobject]@{
        ContainerName = $containerName
        AccessKey = $accessKey
        SecretKey = $secretKey
    }
}

function Assert-BackupOpsDockerExecutable {
    if (-not (Get-Command -Name 'docker' -ErrorAction SilentlyContinue)) {
        throw (New-BackupOpsObjectException -Code 'INTBK-4001' -Message (New-BackupOpsOperatorBlockedMessage -Reason '当前操作机缺少 docker 命令。' -Action '请先在操作机安装并验证 Docker CLI 后再执行对象备份或恢复。'))
    }
}

function Invoke-BackupOpsLocalProcessCapture {
    param(
        [Parameter(Mandatory)]
        [string]$FilePath,
        [string[]]$ArgumentList = @(),
        [string]$WorkingDirectory = ''
    )

    $tempDir = Join-Path ([System.IO.Path]::GetTempPath()) ('backup-ops-object-' + [System.Guid]::NewGuid().ToString('N'))
    [void][System.IO.Directory]::CreateDirectory($tempDir)
    $stdoutPath = Join-Path $tempDir 'stdout.log'
    $stderrPath = Join-Path $tempDir 'stderr.log'
    try {
        $process = Start-Process -FilePath $FilePath `
            -ArgumentList $ArgumentList `
            -WorkingDirectory ($(if ([string]::IsNullOrWhiteSpace($WorkingDirectory)) { (Get-Location).Path } else { $WorkingDirectory })) `
            -RedirectStandardOutput $stdoutPath `
            -RedirectStandardError $stderrPath `
            -NoNewWindow `
            -Wait `
            -PassThru

        $stdout = if (Test-Path -LiteralPath $stdoutPath) { [System.IO.File]::ReadAllText($stdoutPath, $script:BackupOpsUtf8NoBom) } else { '' }
        $stderr = if (Test-Path -LiteralPath $stderrPath) { [System.IO.File]::ReadAllText($stderrPath, $script:BackupOpsUtf8NoBom) } else { '' }
        return @{
            ExitCode = $process.ExitCode
            StdOut = $stdout
            StdErr = $stderr
        }
    } finally {
        Remove-Item -LiteralPath $tempDir -Recurse -Force -ErrorAction SilentlyContinue
    }
}

function Invoke-BackupOpsMcShell {
    param(
        [Parameter(Mandatory)]
        [string]$Command,
        [string[]]$VolumeArgs = @()
    )

    Assert-BackupOpsDockerExecutable
    $parts = @('docker run --rm --entrypoint /bin/sh')
    foreach ($volumeArg in $VolumeArgs) {
        $parts += $volumeArg
    }
    $parts += 'minio/mc'
    $parts += ('-c "{0}"' -f ($Command -replace '"', '\"'))
    $shellCommand = $parts -join ' '

    $output = ''
    try {
        $output = Invoke-Expression $shellCommand 2>&1 | Out-String
        if ($LASTEXITCODE -ne 0) {
            throw [System.InvalidOperationException]::new($output.Trim())
        }
    } catch {
        $message = $output
        if ([string]::IsNullOrWhiteSpace($message)) {
            $message = $_.Exception.Message
        }
        throw [System.InvalidOperationException]::new($message.Trim())
    }

    return [pscustomobject]@{
        ExitCode = 0
        Output = $output
        Command = $Command
    }
}

function New-BackupObjectSyncPlan {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request
    )

    [void](Get-BackupObjectFieldValue -Request $Request -Name 'Bucket')
    [void](Get-BackupObjectFieldValue -Request $Request -Name 'TargetPath')

    return [pscustomobject]([ordered]@{
            bucket            = $Request['Bucket']
            targetPath        = $Request['TargetPath']
            sourcePath        = $Request['SourcePath']
            mode              = if ($Request.ContainsKey('Mode')) { $Request['Mode'] } else { 'snapshot' }
            checksumInventory = if ($Request.ContainsKey('ChecksumInventory')) { $Request['ChecksumInventory'] } else { $null }
        })
}

function Test-BackupObjectAccess {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [switch]$PlanOnly
    )

    $bucket = Get-BackupObjectFieldValue -Request $Request -Name 'Bucket'
    $endpoint = Get-BackupObjectFieldValue -Request $Request -Name 'Endpoint'
    $accessKey = Get-BackupObjectFieldValue -Request $Request -Name 'AccessKey'
    $secretKey = Get-BackupObjectFieldValue -Request $Request -Name 'SecretKey'
    $alias = if ($Request.ContainsKey('Alias') -and -not [string]::IsNullOrWhiteSpace([string]$Request['Alias'])) { [string]$Request['Alias'] } else { 'src' }

    $command = "mc alias set $alias $endpoint $accessKey $secretKey && mc ls $alias/$bucket >/dev/null"
    $plan = [pscustomobject]@{
        operation = 'object-health-check'
        status = 'planned'
        code = 'INTBK-0000'
        bucket = $bucket
        endpoint = $endpoint
        command = $command
    }
    if ($PlanOnly) {
        return $plan
    }

    try {
        $result = Invoke-BackupOpsMcShell -Command $command
        return [pscustomobject]@{
            operation = 'object-health-check'
            status = 'success'
            code = 'INTBK-0000'
            bucket = $bucket
            endpoint = $endpoint
            output = $result.Output
        }
    } catch {
        throw (New-BackupOpsObjectException -Code 'INTBK-4001' -Message (New-BackupOpsOperatorBlockedMessage -Reason '无法验证正式对象桶可访问。' -Action '请先确认正式 MinIO 地址、容器凭据和操作机 Docker 可用后再执行对象备份。'))
    }
}

function Export-BackupObjectSnapshot {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [switch]$PlanOnly
    )

    $syncPlan = New-BackupObjectSyncPlan -Request $Request
    $bucket = Get-BackupObjectFieldValue -Request $Request -Name 'Bucket'
    $targetPath = Get-BackupObjectFieldValue -Request $Request -Name 'TargetPath'
    $endpoint = Get-BackupObjectFieldValue -Request $Request -Name 'Endpoint'
    $accessKey = Get-BackupObjectFieldValue -Request $Request -Name 'AccessKey'
    $secretKey = Get-BackupObjectFieldValue -Request $Request -Name 'SecretKey'

    $volumeArgs = @('-v', ($targetPath + ':/backup'))
    $command = "mc alias set src $endpoint $accessKey $secretKey && mc ls src/$bucket >/dev/null && mkdir -p /backup/$bucket && mc mirror --overwrite src/$bucket /backup/$bucket"
    $plan = [pscustomobject]@{
        operation = 'object-backup'
        status = 'planned'
        code = 'INTBK-0000'
        syncPlan = $syncPlan
        command = $command
        volumeArgs = $volumeArgs
    }
    if ($PlanOnly) {
        return $plan
    }

    [void][System.IO.Directory]::CreateDirectory($targetPath)
    try {
        $result = Invoke-BackupOpsMcShell -Command $command -VolumeArgs $volumeArgs
        return [pscustomobject]@{
            operation = 'object-backup'
            status = 'success'
            code = 'INTBK-0000'
            bucket = $bucket
            targetPath = $targetPath
            output = $result.Output
        }
    } catch {
        throw (New-BackupOpsObjectException -Code 'INTBK-4001' -Message (New-BackupOpsOperatorBlockedMessage -Reason '正式对象桶备份执行失败。' -Action '请先确认操作机 Docker、正式 MinIO 访问和目标目录挂载是否正常后再重试。'))
    }
}

function Import-BackupObjectSnapshot {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [switch]$PlanOnly
    )

    $bucket = Get-BackupObjectFieldValue -Request $Request -Name 'Bucket'
    $sourcePath = Get-BackupObjectFieldValue -Request $Request -Name 'SourcePath'
    $endpoint = Get-BackupObjectFieldValue -Request $Request -Name 'Endpoint'
    $accessKey = Get-BackupObjectFieldValue -Request $Request -Name 'AccessKey'
    $secretKey = Get-BackupObjectFieldValue -Request $Request -Name 'SecretKey'
    $bucketSourcePath = Join-Path $sourcePath $bucket
    if (-not (Test-Path -LiteralPath $bucketSourcePath)) {
        throw (New-BackupOpsObjectException -Code 'INTBK-4002' -Message (New-BackupOpsOperatorBlockedMessage -Reason "对象恢复源目录不存在：$bucketSourcePath" -Action '请先确认测试服务器备份点已同步到操作机，再执行对象恢复。'))
    }

    $volumeArgs = @('-v', ($sourcePath + ':/restore'))
    $command = "mc alias set dst $endpoint $accessKey $secretKey && mc mb --ignore-existing dst/$bucket && mc mirror --overwrite /restore/$bucket dst/$bucket"
    $plan = [pscustomobject]@{
        operation = 'object-restore'
        status = 'planned'
        code = 'INTBK-0000'
        bucket = $bucket
        sourcePath = $sourcePath
        command = $command
        volumeArgs = $volumeArgs
    }
    if ($PlanOnly) {
        return $plan
    }

    try {
        $result = Invoke-BackupOpsMcShell -Command $command -VolumeArgs $volumeArgs
        return [pscustomobject]@{
            operation = 'object-restore'
            status = 'success'
            code = 'INTBK-0000'
            bucket = $bucket
            sourcePath = $sourcePath
            output = $result.Output
        }
    } catch {
        throw (New-BackupOpsObjectException -Code 'INTBK-4002' -Message (New-BackupOpsOperatorBlockedMessage -Reason '正式对象桶恢复执行失败。' -Action '请先确认恢复源目录、正式 MinIO 访问和操作机 Docker 挂载是否正常后再重试。'))
    }
}

function Backup-BackupOpsObjectBucket {
    param(
        [Parameter(Mandatory = $true)]
        [object]$Config,
        [Parameter(Mandatory = $true)]
        [object]$Workspace,
        [Parameter(Mandatory = $true)]
        [object]$LogSession
    )

    $bucket = [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('backup', 'objectBucket') -Code 'INTBK-4001' -Reason '缺少对象桶配置。' -Action '请先在运行配置中补齐 backup.objectBucket 后再执行对象备份。')
    $creds = Get-BackupOpsMinioCredentials -Config $Config -Environment 'production' -Code 'INTBK-4001'
    Write-BackupOpsLog -Session $LogSession -Message "Checking production object bucket access for $bucket on $($Config.servers.production.host)."
    Test-BackupObjectAccess -Request @{
        Bucket = $bucket
        Endpoint = "http://$($Config.servers.production.host):9000"
        AccessKey = $creds.AccessKey
        SecretKey = $creds.SecretKey
        Alias = 'src'
    } | Out-Null

    $targetPath = $Workspace.ObjectsPath
    Write-BackupOpsLog -Session $LogSession -Message "Exporting object bucket $bucket from production to $targetPath."
    return Export-BackupObjectSnapshot -Request @{
        Bucket = $bucket
        TargetPath = $targetPath
        SourcePath = 'production'
        Mode = 'snapshot'
        Endpoint = "http://$($Config.servers.production.host):9000"
        AccessKey = $creds.AccessKey
        SecretKey = $creds.SecretKey
    }
}

function Restore-BackupOpsObjectBucket {
    param(
        [Parameter(Mandatory = $true)]
        [object]$Config,
        [Parameter(Mandatory = $true)]
        [string]$BackupId,
        [Parameter(Mandatory = $true)]
        [object]$LogSession
    )

    Import-BackupOpsSshDependency
    $bucket = [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('backup', 'objectBucket') -Code 'INTBK-4002' -Reason '缺少对象桶配置。' -Action '请先在运行配置中补齐 backup.objectBucket 后再执行对象恢复。')
    $backupPointsRoot = [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('servers', 'test', 'backupPointsRoot') -Code 'INTBK-4002' -Reason '缺少测试服务器备份点根目录配置。' -Action '请先在运行配置中补齐 servers.test.backupPointsRoot 后再执行对象恢复。')
    $testSshRequest = Get-BackupOpsObjectSshRequest -Config $Config -Environment 'test' -Code 'INTBK-4002' -Reason '缺少测试服务器 SSH 配置。' -Action '请先补齐测试服务器 SSH 接线后再执行对象恢复。'
    $localStageRoot = Join-Path (Split-Path -Parent ([string]$Config.paths.configPath)) '..\tmp\restore-data'
    [void][System.IO.Directory]::CreateDirectory($localStageRoot)
    $localStageRoot = (Resolve-Path $localStageRoot).Path
    $localBackupRoot = Join-Path $localStageRoot $BackupId
    $localObjectsRoot = Join-Path $localBackupRoot 'objects'
    [void][System.IO.Directory]::CreateDirectory($localObjectsRoot)
    $remoteObjectsPath = ($backupPointsRoot.TrimEnd('/')) + "/$BackupId/objects/$bucket"
    $localTargetPath = Join-Path $localObjectsRoot $bucket

    Write-BackupOpsLog -Session $LogSession -Message "Downloading object backup $remoteObjectsPath from test server $($Config.servers.test.host)."
    Receive-BackupFileOverSsh -Request ($testSshRequest + @{
        RemotePath = $remoteObjectsPath
        LocalPath = $localTargetPath
        Recursive = $true
    }) | Out-Null

    $creds = Get-BackupOpsMinioCredentials -Config $Config -Environment 'production' -Code 'INTBK-4002'
    Write-BackupOpsLog -Session $LogSession -Message "Restoring object bucket $bucket to production from $localObjectsRoot."
    return Import-BackupObjectSnapshot -Request @{
        Bucket = $bucket
        SourcePath = $localObjectsRoot
        TargetPath = 'production'
        Endpoint = "http://$($Config.servers.production.host):9000"
        AccessKey = $creds.AccessKey
        SecretKey = $creds.SecretKey
    }
}

Export-ModuleMember -Function New-BackupObjectSyncPlan, Test-BackupObjectAccess, Export-BackupObjectSnapshot, Import-BackupObjectSnapshot, Backup-BackupOpsObjectBucket, Restore-BackupOpsObjectBucket
