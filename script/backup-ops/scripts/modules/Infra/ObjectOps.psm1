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

function Get-BackupOpsMinioClientImage {
    param(
        [Parameter(Mandatory)]
        [object]$Config,
        [Parameter(Mandatory)]
        [string]$Code
    )

    return [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('tools', 'minioClientImage') -Code $Code -Reason '缺少 MinIO 客户端镜像配置。' -Action '请在配置文件中补齐 tools.minioClientImage 后再执行对象备份或恢复。')
}

function Get-BackupOpsArchiveImage {
    param(
        [Parameter(Mandatory)]
        [object]$Config,
        [Parameter(Mandatory)]
        [string]$Code
    )

    return [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('tools', 'archiveImage') -Code $Code -Reason '缺少对象归档镜像配置。' -Action '请在配置文件中补齐 tools.archiveImage 后再执行对象备份或恢复。')
}

function New-BackupOpsDockerException {
    param(
        [Parameter(Mandatory)]
        [string]$Code,
        [Parameter(Mandatory)]
        [string]$Reason,
        [Parameter(Mandatory)]
        [string]$Action,
        [string]$Detail = ''
    )

    $effectiveReason = $Reason
    if (-not [string]::IsNullOrWhiteSpace($Detail)) {
        $effectiveReason = "$Reason 详细信息：$($Detail.Trim())"
    }
    return New-BackupOpsObjectException -Code $Code -Message (New-BackupOpsOperatorBlockedMessage -Reason $effectiveReason -Action $Action)
}

function ConvertTo-BackupOpsProcessArgument {
    param(
        [AllowEmptyString()]
        [Parameter(Mandatory)]
        [string]$Argument
    )

    if ($Argument.Length -gt 0 -and $Argument -notmatch '[\s"]') {
        return $Argument
    }

    $builder = [System.Text.StringBuilder]::new()
    [void]$builder.Append('"')
    $backslashCount = 0
    foreach ($char in $Argument.ToCharArray()) {
        if ($char -eq '\') {
            $backslashCount++
            continue
        }
        if ($char -eq '"') {
            if ($backslashCount -gt 0) {
                [void]$builder.Append('\' * ($backslashCount * 2))
                $backslashCount = 0
            }
            [void]$builder.Append('\"')
            continue
        }
        if ($backslashCount -gt 0) {
            [void]$builder.Append('\' * $backslashCount)
            $backslashCount = 0
        }
        [void]$builder.Append($char)
    }
    if ($backslashCount -gt 0) {
        [void]$builder.Append('\' * ($backslashCount * 2))
    }
    [void]$builder.Append('"')
    return $builder.ToString()
}

function Invoke-BackupOpsLocalProcessCapture {
    param(
        [Parameter(Mandatory)]
        [string]$FilePath,
        [string[]]$ArgumentList = @()
    )

    $startInfo = [System.Diagnostics.ProcessStartInfo]::new()
    $startInfo.FileName = $FilePath
    $startInfo.Arguments = (($ArgumentList | ForEach-Object { ConvertTo-BackupOpsProcessArgument -Argument $_ }) -join ' ')
    $startInfo.UseShellExecute = $false
    $startInfo.RedirectStandardOutput = $true
    $startInfo.RedirectStandardError = $true
    $startInfo.CreateNoWindow = $true

    $process = [System.Diagnostics.Process]::new()
    $process.StartInfo = $startInfo
    [void]$process.Start()
    $stdoutTask = $process.StandardOutput.ReadToEndAsync()
    $stderrTask = $process.StandardError.ReadToEndAsync()
    $process.WaitForExit()

    return @{
        ExitCode = $process.ExitCode
        StdOut = $stdoutTask.Result
        StdErr = $stderrTask.Result
    }
}

function Invoke-BackupOpsMcShell {
    param(
        [Parameter(Mandatory)]
        [string]$Command,
        [Parameter(Mandatory)]
        [string]$Image,
        [string[]]$VolumeArgs = @()
    )

    $arguments = @('run', '--rm', '--entrypoint', '/bin/sh')
    $arguments += $VolumeArgs
    $arguments += @($Image, '-c', $Command)
    $result = Invoke-BackupOpsDocker -ArgumentList $arguments -Code 'INTBK-4001' -Reason 'MinIO 客户端容器执行失败。' -Action '请确认 Docker、MinIO 客户端镜像和挂载目录可用后再重试。'

    return [pscustomobject]@{
        ExitCode = 0
        Output = (($result.StdOut + "`n" + $result.StdErr).Trim())
        Command = $Command
    }
}

function Invoke-BackupOpsDocker {
    param(
        [Parameter(Mandatory)]
        [string[]]$ArgumentList,
        [Parameter(Mandatory)]
        [string]$Code,
        [Parameter(Mandatory)]
        [string]$Reason,
        [Parameter(Mandatory)]
        [string]$Action
    )

    Assert-BackupOpsDockerExecutable
    $result = Invoke-BackupOpsLocalProcessCapture -FilePath 'docker' -ArgumentList $ArgumentList
    $output = (($result.StdOut + "`n" + $result.StdErr).Trim())
    if ($result.ExitCode -ne 0) {
        throw (New-BackupOpsDockerException -Code $Code -Reason $Reason -Action $Action -Detail $output)
    }
    return $result
}

function Remove-BackupOpsDockerVolumeBestEffort {
    param(
        [Parameter(Mandatory)]
        [string]$VolumeName
    )

    $cleanup = $null
    for ($attempt = 1; $attempt -le 5; $attempt++) {
        $cleanup = Invoke-BackupOpsLocalProcessCapture -FilePath 'docker' -ArgumentList @('volume', 'rm', '-f', $VolumeName)
        if ($cleanup.ExitCode -eq 0) {
            return
        }
        if ($attempt -lt 5) {
            Start-Sleep -Seconds 2
        }
    }

    $detail = (($cleanup.StdOut + "`n" + $cleanup.StdErr).Trim())
    Write-Warning "Docker volume cleanup failed: $VolumeName $detail"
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
    $clientImage = Get-BackupObjectFieldValue -Request $Request -Name 'ClientImage'
    $environmentLabel = if ($Request.ContainsKey('EnvironmentLabel') -and -not [string]::IsNullOrWhiteSpace([string]$Request['EnvironmentLabel'])) { [string]$Request['EnvironmentLabel'] } else { '正式环境' }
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
        $result = Invoke-BackupOpsMcShell -Command $command -Image $clientImage
        return [pscustomobject]@{
            operation = 'object-health-check'
            status = 'success'
            code = 'INTBK-0000'
            bucket = $bucket
            endpoint = $endpoint
            output = $result.Output
        }
    } catch {
        if ($_.Exception.Data.Contains('BackupOpsCode')) {
            throw
        }
        throw (New-BackupOpsObjectException -Code 'INTBK-4001' -Message (New-BackupOpsOperatorBlockedMessage -Reason "无法验证${environmentLabel}对象桶可访问。" -Action "请先确认${environmentLabel} MinIO 地址、容器凭据和操作机 Docker 可用后再执行对象备份。"))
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
    $archivePath = Get-BackupObjectFieldValue -Request $Request -Name 'ArchivePath'
    $archiveImage = Get-BackupObjectFieldValue -Request $Request -Name 'ArchiveImage'
    $endpoint = Get-BackupObjectFieldValue -Request $Request -Name 'Endpoint'
    $accessKey = Get-BackupObjectFieldValue -Request $Request -Name 'AccessKey'
    $secretKey = Get-BackupObjectFieldValue -Request $Request -Name 'SecretKey'
    $clientImage = Get-BackupObjectFieldValue -Request $Request -Name 'ClientImage'
    $environmentLabel = if ($Request.ContainsKey('EnvironmentLabel') -and -not [string]::IsNullOrWhiteSpace([string]$Request['EnvironmentLabel'])) { [string]$Request['EnvironmentLabel'] } else { '正式环境' }

    $command = "mc alias set src $endpoint $accessKey $secretKey && mc ls src/$bucket >/dev/null"
    $plan = [pscustomobject]@{
        operation = 'object-backup'
        status = 'planned'
        code = 'INTBK-0000'
        syncPlan = $syncPlan
        command = $command
        archivePath = $archivePath
    }
    if ($PlanOnly) {
        return $plan
    }

    [void][System.IO.Directory]::CreateDirectory($targetPath)
    $archiveDir = Split-Path -Parent $archivePath
    $archiveFile = Split-Path -Leaf $archivePath
    [void][System.IO.Directory]::CreateDirectory($archiveDir)
    if (Test-Path -LiteralPath $archivePath) {
        Remove-Item -LiteralPath $archivePath -Force
    }
    $volumeSuffix = [System.Text.RegularExpressions.Regex]::Replace(([System.Guid]::NewGuid().ToString('N')), '[^A-Za-z0-9_.-]', '_')
    $volumeName = "intruoyi_backup_objects_$volumeSuffix"
    try {
        Invoke-BackupOpsDocker -ArgumentList @('volume', 'create', $volumeName) -Code 'INTBK-4001' -Reason '无法创建对象备份临时 Docker volume。' -Action '请确认操作机 Docker volume 可用后再重试。' | Out-Null
        $mirrorCommand = "set -eu; rm -rf /objects/$bucket; mkdir -p /objects; $command && mc mirror --overwrite src/$bucket /objects/$bucket"
        Invoke-BackupOpsMcShell -Command $mirrorCommand -Image $clientImage -VolumeArgs @('-v', "${volumeName}:/objects") | Out-Null
        $archiveCommand = "set -eu; test -d /objects/$bucket; tar -cf /backup-out/$archiveFile -C /objects $bucket"
        Invoke-BackupOpsDocker -ArgumentList @(
            'run',
            '--rm',
            '--entrypoint',
            '/bin/sh',
            '-v',
            "${volumeName}:/objects:ro",
            '-v',
            "${archiveDir}:/backup-out",
            $archiveImage,
            '-c',
            $archiveCommand
        ) -Code 'INTBK-4001' -Reason "${environmentLabel}对象桶归档执行失败。" -Action "请先确认操作机 Docker、对象归档镜像和本地归档目录可用后再重试。" | Out-Null
        if (-not (Test-Path -LiteralPath $archivePath)) {
            throw (New-BackupOpsObjectException -Code 'INTBK-4001' -Message (New-BackupOpsOperatorBlockedMessage -Reason "对象归档文件未生成：$archivePath" -Action '请确认 Docker volume 到本地归档目录的挂载可写后再重试。'))
        }
        return [pscustomobject]@{
            operation = 'object-backup'
            status = 'success'
            code = 'INTBK-0000'
            bucket = $bucket
            targetPath = $targetPath
            archivePath = $archivePath
        }
    } catch {
        if ($_.Exception.Data.Contains('BackupOpsCode')) {
            throw
        }
        throw (New-BackupOpsObjectException -Code 'INTBK-4001' -Message (New-BackupOpsOperatorBlockedMessage -Reason "${environmentLabel}对象桶备份执行失败。" -Action "请先确认操作机 Docker、${environmentLabel} MinIO 访问和目标目录挂载是否正常后再重试。"))
    } finally {
        Remove-BackupOpsDockerVolumeBestEffort -VolumeName $volumeName
    }
}

function Export-BackupObjectSnapshotToRemoteNas {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [switch]$PlanOnly
    )

    $syncPlan = New-BackupObjectSyncPlan -Request $Request
    $bucket = Get-BackupObjectFieldValue -Request $Request -Name 'Bucket'
    $targetPath = Get-BackupObjectFieldValue -Request $Request -Name 'TargetPath'
    $remotePath = Get-BackupObjectFieldValue -Request $Request -Name 'RemotePath'
    $endpoint = Get-BackupObjectFieldValue -Request $Request -Name 'Endpoint'
    $accessKey = Get-BackupObjectFieldValue -Request $Request -Name 'AccessKey'
    $secretKey = Get-BackupObjectFieldValue -Request $Request -Name 'SecretKey'
    $clientImage = Get-BackupObjectFieldValue -Request $Request -Name 'ClientImage'
    if (-not $Request.ContainsKey('SshRequest') -or $null -eq $Request['SshRequest']) {
        throw [System.ArgumentException]::new("INTBK-4001: object request field 'SshRequest' cannot be empty.")
    }
    $sshRequest = [hashtable]$Request['SshRequest']
    $environmentLabel = if ($Request.ContainsKey('EnvironmentLabel') -and -not [string]::IsNullOrWhiteSpace([string]$Request['EnvironmentLabel'])) { [string]$Request['EnvironmentLabel'] } else { '正式环境' }

    $remotePath = $remotePath.TrimEnd('/')
    $remoteBucketPath = $remotePath + '/' + $bucket
    $volumeArg = $remotePath + ':/backup'
    $containerCommand = 'set -eu; mc alias set src "$MC_ENDPOINT" "$MC_ACCESS_KEY" "$MC_SECRET_KEY" && mc ls src/' + $bucket + ' >/dev/null && mkdir -p /backup/' + $bucket + ' && attempt=1; while true; do if mc mirror --retry --max-workers 1 --overwrite src/' + $bucket + ' /backup/' + $bucket + '; then break; fi; if [ $attempt -ge 5 ]; then exit 1; fi; attempt=$((attempt + 1)); sleep 10; done; test -d /backup/' + $bucket
    $command = "set -eu; mkdir -p {0}; docker run --rm --entrypoint /bin/sh -e MC_ENDPOINT={1} -e MC_ACCESS_KEY={2} -e MC_SECRET_KEY={3} -v {4} {5} -c {6}; test -d {7}" -f `
        (ConvertTo-BackupBashSingleQuotedString -Value $remotePath),
        (ConvertTo-BackupBashSingleQuotedString -Value $endpoint),
        (ConvertTo-BackupBashSingleQuotedString -Value $accessKey),
        (ConvertTo-BackupBashSingleQuotedString -Value $secretKey),
        (ConvertTo-BackupBashSingleQuotedString -Value $volumeArg),
        (ConvertTo-BackupBashSingleQuotedString -Value $clientImage),
        (ConvertTo-BackupBashSingleQuotedString -Value $containerCommand),
        (ConvertTo-BackupBashSingleQuotedString -Value $remoteBucketPath)

    $plan = [pscustomobject]@{
        operation = 'object-backup-remote-nas'
        status = 'planned'
        code = 'INTBK-0000'
        syncPlan = $syncPlan
        command = $command
        remotePath = $remotePath
    }
    if ($PlanOnly) {
        return $plan
    }

    Import-BackupOpsSshDependency
    try {
        Invoke-BackupSshCommand -Request ($sshRequest + @{ Command = $command }) | Out-Null
        [void][System.IO.Directory]::CreateDirectory($targetPath)
        $marker = [pscustomobject]([ordered]@{
            mode = 'remote-nas'
            bucket = $bucket
            remotePath = $remotePath
            remoteBucketPath = $remoteBucketPath
            endpoint = $endpoint
            createdAt = [System.DateTimeOffset]::Now.ToString('o')
        })
        $markerPath = Join-Path $targetPath 'remote-object-backup.json'
        [System.IO.File]::WriteAllText($markerPath, ($marker | ConvertTo-Json -Depth 6), $script:BackupOpsUtf8NoBom)
        return [pscustomobject]@{
            operation = 'object-backup-remote-nas'
            status = 'success'
            code = 'INTBK-0000'
            bucket = $bucket
            targetPath = $targetPath
            remotePath = $remotePath
            markerPath = $markerPath
        }
    } catch {
        if ($_.Exception.Data.Contains('BackupOpsCode')) {
            throw
        }
        throw (New-BackupOpsObjectException -Code 'INTBK-4001' -Message (New-BackupOpsOperatorBlockedMessage -Reason "${environmentLabel}对象桶远端 NAS 备份执行失败。" -Action "请先确认测试服务器 Docker、NAS 挂载、${environmentLabel} MinIO 访问和对象桶容量后再重试。"))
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
    $clientImage = Get-BackupObjectFieldValue -Request $Request -Name 'ClientImage'
    $environmentLabel = if ($Request.ContainsKey('EnvironmentLabel') -and -not [string]::IsNullOrWhiteSpace([string]$Request['EnvironmentLabel'])) { [string]$Request['EnvironmentLabel'] } else { '正式环境' }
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
        $result = Invoke-BackupOpsMcShell -Command $command -Image $clientImage -VolumeArgs $volumeArgs
        return [pscustomobject]@{
            operation = 'object-restore'
            status = 'success'
            code = 'INTBK-0000'
            bucket = $bucket
            sourcePath = $sourcePath
            output = $result.Output
        }
    } catch {
        if ($_.Exception.Data.Contains('BackupOpsCode')) {
            throw
        }
        throw (New-BackupOpsObjectException -Code 'INTBK-4002' -Message (New-BackupOpsOperatorBlockedMessage -Reason "${environmentLabel}对象桶恢复执行失败。" -Action "请先确认恢复源目录、${environmentLabel} MinIO 访问和操作机 Docker 挂载是否正常后再重试。"))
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
    $sourceEnvironment = if ([string]$Config.environment -eq 'test') { 'test' } else { 'production' }
    $sourceLabel = if ($sourceEnvironment -eq 'test') { '测试环境' } else { '正式环境' }
    $sourceHost = if ($sourceEnvironment -eq 'test') { [string]$Config.servers.test.host } else { [string]$Config.servers.production.host }
    $clientImage = Get-BackupOpsMinioClientImage -Config $Config -Code 'INTBK-4001'
    $backupPointsRoot = [string](Get-BackupOpsRequiredObjectConfigValue -Config $Config -Path @('servers', 'test', 'backupPointsRoot') -Code 'INTBK-4001' -Reason '缺少测试服务器备份点根目录配置。' -Action '请先在运行配置中补齐 servers.test.backupPointsRoot 后再执行对象备份。')
    $testSshRequest = Get-BackupOpsObjectSshRequest -Config $Config -Environment 'test' -Code 'INTBK-4001' -Reason '缺少测试服务器 SSH 配置。' -Action '请先补齐测试服务器 SSH 接线后再执行对象备份。'
    $creds = Get-BackupOpsMinioCredentials -Config $Config -Environment $sourceEnvironment -Code 'INTBK-4001'

    $targetPath = $Workspace.ObjectsPath
    $remoteObjectRoot = ($backupPointsRoot.TrimEnd('/')) + "/$($Workspace.BackupId)/objects"
    Write-BackupOpsLog -Session $LogSession -Message "Exporting object bucket $bucket from $sourceEnvironment directly to NAS path $remoteObjectRoot; remote command validates bucket access before mirroring."
    return Export-BackupObjectSnapshotToRemoteNas -Request @{
        Bucket = $bucket
        TargetPath = $targetPath
        RemotePath = $remoteObjectRoot
        SourcePath = $sourceEnvironment
        Mode = 'snapshot'
        Endpoint = "http://${sourceHost}:9000"
        AccessKey = $creds.AccessKey
        SecretKey = $creds.SecretKey
        ClientImage = $clientImage
        SshRequest = $testSshRequest
        EnvironmentLabel = $sourceLabel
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

    $clientImage = Get-BackupOpsMinioClientImage -Config $Config -Code 'INTBK-4002'
    $creds = Get-BackupOpsMinioCredentials -Config $Config -Environment 'production' -Code 'INTBK-4002'
    Write-BackupOpsLog -Session $LogSession -Message "Restoring object bucket $bucket to production from $localObjectsRoot."
    return Import-BackupObjectSnapshot -Request @{
        Bucket = $bucket
        SourcePath = $localObjectsRoot
        TargetPath = 'production'
        Endpoint = "http://$($Config.servers.production.host):9000"
        AccessKey = $creds.AccessKey
        SecretKey = $creds.SecretKey
        ClientImage = $clientImage
        EnvironmentLabel = '正式环境'
    }
}

Export-ModuleMember -Function New-BackupObjectSyncPlan, Test-BackupObjectAccess, Export-BackupObjectSnapshot, Export-BackupObjectSnapshotToRemoteNas, Import-BackupObjectSnapshot, Backup-BackupOpsObjectBucket, Restore-BackupOpsObjectBucket
