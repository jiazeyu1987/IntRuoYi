Set-StrictMode -Version Latest

$script:BackupOpsUtf8NoBom = [System.Text.UTF8Encoding]::new($false)
$script:BackupMySqlDumpArguments = @(
    '--single-transaction',
    '--routines',
    '--triggers',
    '--hex-blob',
    '--default-character-set=utf8mb4'
)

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

function Merge-BackupOpsRequest {
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [Parameter(Mandatory)]
        [hashtable]$Extra
    )

    $merged = @{}
    foreach ($key in $Request.Keys) {
        $merged[$key] = $Request[$key]
    }
    foreach ($key in $Extra.Keys) {
        $merged[$key] = $Extra[$key]
    }

    return $merged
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

function New-BackupOpsMySqlException {
    param(
        [Parameter(Mandatory)]
        [ValidateSet('INTBK-3001', 'INTBK-3002', 'INTBK-3003')]
        [string]$Code,
        [Parameter(Mandatory)]
        [string]$Message,
        [ValidateSet('blocked', 'fail')]
        [string]$Status = 'fail'
    )

    $exception = [System.InvalidOperationException]::new($Message)
    $exception.Data['BackupOpsCode'] = $Code
    $exception.Data['BackupOpsStatus'] = $Status
    return $exception
}

function Get-BackupMySqlFieldValue {
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [Parameter(Mandatory)]
        [string]$Name,
        [ValidateSet('INTBK-3001', 'INTBK-3002', 'INTBK-3003')]
        [string]$Code = 'INTBK-3001'
    )

    if (-not $Request.ContainsKey($Name)) {
        throw (New-BackupOpsMySqlException -Code $Code -Status 'blocked' -Message "Missing MySQL request field '$Name'.")
    }

    $value = $Request[$Name]
    if ($null -eq $value -or [string]::IsNullOrWhiteSpace([string]$value)) {
        throw (New-BackupOpsMySqlException -Code $Code -Status 'blocked' -Message "MySQL request field '$Name' cannot be empty.")
    }

    return [string]$value
}

function Get-BackupOpsConfigValueSafe {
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

function Get-BackupOpsRequiredConfigValue {
    param(
        [Parameter(Mandatory)]
        [object]$Config,
        [Parameter(Mandatory)]
        [string[]]$Path,
        [ValidateSet('INTBK-3001', 'INTBK-3002', 'INTBK-3003')]
        [string]$Code,
        [Parameter(Mandatory)]
        [string]$Reason,
        [Parameter(Mandatory)]
        [string]$Action
    )

    $value = Get-BackupOpsConfigValueSafe -InputObject $Config -Path $Path
    if ($null -eq $value -or ($value -is [string] -and [string]::IsNullOrWhiteSpace($value))) {
        throw (New-BackupOpsMySqlException -Code $Code -Status 'blocked' -Message (New-BackupOpsOperatorBlockedMessage -Reason $Reason -Action $Action))
    }

    return $value
}

function ConvertTo-BackupBashSingleQuotedString {
    param(
        [Parameter(Mandatory)]
        [string]$Value
    )

    return "'" + ($Value -replace "'", "'""'""'") + "'"
}

function Get-BackupOpsRootPath {
    return (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path
}

function Get-BackupOpsRestoreStageRoot {
    param(
        [Parameter(Mandatory)]
        [string]$BackupId
    )

    $root = Get-BackupOpsRootPath
    return Join-Path $root ("tmp\restore-data\" + $BackupId + "\mysql")
}

function Get-BackupOpsDotEnvValue {
    param(
        [Parameter(Mandatory)]
        [string[]]$Lines,
        [Parameter(Mandatory)]
        [string]$Key
    )

    foreach ($line in $Lines) {
        if ($line -like "$Key=*") {
            return $line.Substring($Key.Length + 1)
        }
    }

    return ''
}

function Get-BackupOpsProductionSshRequest {
    param(
        [Parameter(Mandatory)]
        [object]$Config
    )

    return @{
        Host = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('servers', 'production', 'host') -Code 'INTBK-3001' -Reason '缺少正式服务器地址配置。' -Action '请在 runtime 配置中补齐 servers.production.host 后再执行 MySQL 备份或恢复。')
        User = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('ssh', 'user') -Code 'INTBK-3001' -Reason '缺少 SSH 操作用户配置。' -Action '请在 secrets 描述文件中补齐 ssh.user 后再重试。')
        KeyPath = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('auth', 'sshKeyPath') -Code 'INTBK-3001' -Reason '缺少 SSH 私钥路径配置。' -Action '请在操作机 secrets 文件中配置 auth.sshKeyPath，并确保私钥文件存在。')
        Port = if ($Config.ssh.PSObject.Properties['port']) { [int]$Config.ssh.port } else { 22 }
        KnownHostsPath = if ($Config.auth.PSObject.Properties['knownHostsPath']) { [string]$Config.auth.knownHostsPath } else { '' }
    }
}

function Get-BackupOpsTestSshRequest {
    param(
        [Parameter(Mandatory)]
        [object]$Config
    )

    $request = Get-BackupOpsProductionSshRequest -Config $Config
    $request['Host'] = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('servers', 'test', 'host') -Code 'INTBK-3002' -Reason '缺少测试服务器地址配置。' -Action '请在 runtime 配置中补齐 servers.test.host 后再执行恢复。')
    return $request
}

function Get-BackupOpsRuntimeEnvLines {
    param(
        [Parameter(Mandatory)]
        [object]$Config
    )

    Import-BackupOpsSshDependency
    $sshRequest = Get-BackupOpsProductionSshRequest -Config $Config
    $appDir = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('servers', 'production', 'appDir') -Code 'INTBK-3001' -Reason '缺少正式运行目录配置。' -Action '请在 runtime 配置中补齐 servers.production.appDir 后再执行。')
    $envPath = ($appDir.TrimEnd('/')) + '/.env'
    $command = "cat {0}" -f (ConvertTo-BackupBashSingleQuotedString -Value $envPath)
    $result = Invoke-BackupSshCommand -Request ($sshRequest + @{ Command = $command })
    $lines = @($result.output -split "`r?`n" | Where-Object { -not [string]::IsNullOrWhiteSpace($_) })
    if ($lines.Count -eq 0) {
        throw (New-BackupOpsMySqlException -Code 'INTBK-3001' -Status 'blocked' -Message (New-BackupOpsOperatorBlockedMessage -Reason "正式环境运行时配置为空或无法读取：$envPath" -Action '请确认正式环境 runtime/.env 存在且 SSH 账号具备读取权限后再重试。'))
    }

    return $lines
}

function Get-BackupOpsMySqlRootPassword {
    param(
        [Parameter(Mandatory)]
        [object]$Config
    )

    $envLines = Get-BackupOpsRuntimeEnvLines -Config $Config
    $password = Get-BackupOpsDotEnvValue -Lines $envLines -Key 'MYSQL_ROOT_PASSWORD'
    if ([string]::IsNullOrWhiteSpace($password)) {
        throw (New-BackupOpsMySqlException -Code 'INTBK-3001' -Status 'blocked' -Message (New-BackupOpsOperatorBlockedMessage -Reason '正式环境 runtime/.env 中缺少 MYSQL_ROOT_PASSWORD。' -Action '请先补齐正式环境 MySQL 凭据来源，再执行备份或恢复。'))
    }

    return $password
}

function Get-BackupOpsMySqlDumpFileName {
    param(
        [Parameter(Mandatory)]
        [string]$DatabaseName
    )

    return "$DatabaseName.sql.gz"
}

function New-BackupMySqlDumpCommandSpec {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request
    )

    $containerName = Get-BackupMySqlFieldValue -Request $Request -Name 'ContainerName'
    $databaseName = Get-BackupMySqlFieldValue -Request $Request -Name 'DatabaseName'
    $outputPath = Get-BackupMySqlFieldValue -Request $Request -Name 'OutputPath'
    $rootPassword = Get-BackupMySqlFieldValue -Request $Request -Name 'RootPassword'

    $escapedPassword = ConvertTo-BackupBashSingleQuotedString -Value $rootPassword
    $escapedDatabase = ConvertTo-BackupBashSingleQuotedString -Value $databaseName
    $dumpArgsText = $script:BackupMySqlDumpArguments -join ' '
    $remoteCommand = "docker exec {0} mysqldump {1} -uroot -p{2} --databases {3} | gzip -c" -f $containerName, $dumpArgsText, $escapedPassword, $escapedDatabase

    return [pscustomobject]([ordered]@{
            tool = 'mysqldump'
            databaseName = $databaseName
            container = $containerName
            arguments = @($script:BackupMySqlDumpArguments)
            outputPath = $outputPath
            remoteCommand = $remoteCommand
            commandPreview = "docker exec $containerName mysqldump $dumpArgsText -uroot -p<hidden> --databases $databaseName | gzip -c"
        })
}

function New-BackupMySqlRestoreCommandSpec {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request
    )

    $containerName = Get-BackupMySqlFieldValue -Request $Request -Name 'ContainerName' -Code 'INTBK-3002'
    $databaseName = Get-BackupMySqlFieldValue -Request $Request -Name 'DatabaseName' -Code 'INTBK-3002'
    $dumpPath = Get-BackupMySqlFieldValue -Request $Request -Name 'DumpPath' -Code 'INTBK-3002'
    $remoteStageDir = Get-BackupMySqlFieldValue -Request $Request -Name 'RemoteStageDir' -Code 'INTBK-3002'
    $rootPassword = Get-BackupMySqlFieldValue -Request $Request -Name 'RootPassword' -Code 'INTBK-3002'

    $dumpFileName = Split-Path -Leaf $dumpPath
    $remoteDumpPath = ($remoteStageDir.TrimEnd('/')) + '/' + $dumpFileName
    $remoteResetSqlPath = ($remoteStageDir.TrimEnd('/')) + '/reset-db.sql'
    $escapedPassword = ConvertTo-BackupBashSingleQuotedString -Value $rootPassword
    $escapedRemoteReset = ConvertTo-BackupBashSingleQuotedString -Value $remoteResetSqlPath
    $escapedRemoteDump = ConvertTo-BackupBashSingleQuotedString -Value $remoteDumpPath
    return [pscustomobject]([ordered]@{
            container = $containerName
            databaseName = $databaseName
            dumpPath = $dumpPath
            remoteStageDir = $remoteStageDir
            remoteDumpPath = $remoteDumpPath
            remoteResetSqlPath = $remoteResetSqlPath
            resetCommand = "cat $escapedRemoteReset | docker exec -i $containerName mysql -uroot -p$escapedPassword"
            importCommand = "gzip -dc $escapedRemoteDump | docker exec -i $containerName mysql -uroot -p$escapedPassword"
            connectivityCommand = "docker exec $containerName mysqladmin -uroot -p$escapedPassword ping --silent"
            commandPreview = @(
                "cat $remoteResetSqlPath | docker exec -i $containerName mysql -uroot -p<hidden>"
                "gzip -dc $remoteDumpPath | docker exec -i $containerName mysql -uroot -p<hidden>"
            )
        })
}

function Test-BackupMySqlConnectivity {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [switch]$PlanOnly
    )

    Import-BackupOpsSshDependency
    $containerName = Get-BackupMySqlFieldValue -Request $Request -Name 'ContainerName' -Code 'INTBK-3003'
    $rootPassword = Get-BackupMySqlFieldValue -Request $Request -Name 'RootPassword' -Code 'INTBK-3003'
    $command = "docker exec {0} mysqladmin -uroot -p{1} ping --silent" -f $containerName, (ConvertTo-BackupBashSingleQuotedString -Value $rootPassword)
    $plan = [pscustomobject]([ordered]@{
            operation = 'mysql-health-check'
            host = $Request['Host']
            user = $Request['User']
            container = $containerName
            command = $command
            commandPreview = "docker exec $containerName mysqladmin -uroot -p<hidden> ping --silent"
        })
    if ($PlanOnly) {
        return $plan
    }

    try {
        $result = Invoke-BackupSshCommand -Request (Merge-BackupOpsRequest -Request $Request -Extra @{ Command = $command })
        return [pscustomobject]([ordered]@{
                operation = 'mysql-health-check'
                status = 'success'
                code = 'INTBK-0000'
                host = $Request['Host']
                user = $Request['User']
                container = $containerName
                output = $result.output
            })
    } catch {
        throw (New-BackupOpsMySqlException -Code 'INTBK-3003' -Status 'fail' -Message "MySQL connectivity check failed for container '$containerName'. $($_.Exception.Message)")
    }
}

function Export-BackupMySqlDump {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [switch]$PlanOnly
    )

    Import-BackupOpsSshDependency
    $commandSpec = New-BackupMySqlDumpCommandSpec -Request $Request
    if ($PlanOnly) {
        return $commandSpec
    }

    $outputParent = Split-Path -Parent $commandSpec.outputPath
    if (-not [string]::IsNullOrWhiteSpace($outputParent)) {
        [void][System.IO.Directory]::CreateDirectory($outputParent)
    }

    try {
        Invoke-BackupSshCommand -Request (Merge-BackupOpsRequest -Request $Request -Extra @{
                Command = $commandSpec.remoteCommand
                OutputPath = $commandSpec.outputPath
            }) | Out-Null
    } catch {
        throw (New-BackupOpsMySqlException -Code 'INTBK-3001' -Status 'fail' -Message "MySQL dump export failed for database '$($commandSpec.databaseName)'. $($_.Exception.Message)")
    }

    return [pscustomobject]([ordered]@{
            operation = 'mysql-dump'
            status = 'success'
            code = 'INTBK-0000'
            databaseName = $commandSpec.databaseName
            container = $commandSpec.container
            outputPath = $commandSpec.outputPath
        })
}

function Import-BackupMySqlDump {
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)]
        [hashtable]$Request,
        [switch]$PlanOnly
    )

    Import-BackupOpsSshDependency
    $restoreSpec = New-BackupMySqlRestoreCommandSpec -Request $Request
    if ($PlanOnly) {
        return $restoreSpec
    }

    if (-not (Test-Path -LiteralPath $restoreSpec.dumpPath)) {
        throw (New-BackupOpsMySqlException -Code 'INTBK-3002' -Status 'blocked' -Message (New-BackupOpsOperatorBlockedMessage -Reason "待恢复的 MySQL 备份文件不存在：$($restoreSpec.dumpPath)" -Action '请先确认测试服务器备份点已同步到操作机，再执行数据恢复。'))
    }

    $localStageDir = Split-Path -Parent $restoreSpec.dumpPath
    [void][System.IO.Directory]::CreateDirectory($localStageDir)
    $localResetSqlPath = Join-Path $localStageDir 'reset-db.sql'
    $resetDbSql = @(
        "DROP DATABASE IF EXISTS ``$($restoreSpec.databaseName)``;"
        "CREATE DATABASE ``$($restoreSpec.databaseName)`` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
    ) -join [Environment]::NewLine
    [System.IO.File]::WriteAllText($localResetSqlPath, $resetDbSql + [Environment]::NewLine, $script:BackupOpsUtf8NoBom)

    try {
        Invoke-BackupSshCommand -Request (Merge-BackupOpsRequest -Request $Request -Extra @{ Command = "mkdir -p {0}" -f (ConvertTo-BackupBashSingleQuotedString -Value $restoreSpec.remoteStageDir) }) | Out-Null
        Send-BackupFileOverSsh -Request (Merge-BackupOpsRequest -Request $Request -Extra @{ LocalPath = $restoreSpec.dumpPath; RemotePath = $restoreSpec.remoteDumpPath }) | Out-Null
        Send-BackupFileOverSsh -Request (Merge-BackupOpsRequest -Request $Request -Extra @{ LocalPath = $localResetSqlPath; RemotePath = $restoreSpec.remoteResetSqlPath }) | Out-Null
        Test-BackupMySqlConnectivity -Request $Request | Out-Null
        Invoke-BackupSshCommand -Request (Merge-BackupOpsRequest -Request $Request -Extra @{ Command = $restoreSpec.resetCommand }) | Out-Null
        Invoke-BackupSshCommand -Request (Merge-BackupOpsRequest -Request $Request -Extra @{ Command = $restoreSpec.importCommand }) | Out-Null
    } catch {
        throw (New-BackupOpsMySqlException -Code 'INTBK-3002' -Status 'fail' -Message "MySQL dump import failed for database '$($restoreSpec.databaseName)'. $($_.Exception.Message)")
    }

    return [pscustomobject]([ordered]@{
            operation = 'mysql-restore'
            status = 'success'
            code = 'INTBK-0000'
            databaseName = $restoreSpec.databaseName
            container = $restoreSpec.container
            dumpPath = $restoreSpec.dumpPath
            remoteStageDir = $restoreSpec.remoteStageDir
        })
}

function Export-BackupOpsMySqlDump {
    param(
        [Parameter(Mandatory = $true)]
        [object]$Config,
        [Parameter(Mandatory = $true)]
        [object]$Workspace,
        [Parameter(Mandatory = $true)]
        [object]$LogSession
    )

    Import-BackupOpsSshDependency
    $sshRequest = Get-BackupOpsProductionSshRequest -Config $Config
    $containerName = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('containers', 'mysql') -Code 'INTBK-3001' -Reason '缺少 MySQL 容器名配置。' -Action '请在 runtime 配置中补齐 containers.mysql 后再执行备份。')
    $databaseName = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('backup', 'mysqlDatabase') -Code 'INTBK-3001' -Reason '缺少 MySQL 数据库名配置。' -Action '请在 runtime 配置中补齐 backup.mysqlDatabase 后再执行备份。')
    $rootPassword = Get-BackupOpsMySqlRootPassword -Config $Config
    $dumpFileName = Get-BackupOpsMySqlDumpFileName -DatabaseName $databaseName
    $outputPath = Join-Path $Workspace.MySqlPath $dumpFileName

    Write-BackupOpsLog -Session $LogSession -Message "Checking production MySQL connectivity on $($sshRequest.Host) for container $containerName."
    Test-BackupMySqlConnectivity -Request (Merge-BackupOpsRequest -Request $sshRequest -Extra @{
            ContainerName = $containerName
            DatabaseName = $databaseName
            RootPassword = $rootPassword
        }) | Out-Null

    Write-BackupOpsLog -Session $LogSession -Message "Exporting MySQL dump from $($sshRequest.Host) to $outputPath using docker exec mysqldump."
    $result = Export-BackupMySqlDump -Request (Merge-BackupOpsRequest -Request $sshRequest -Extra @{
            ContainerName = $containerName
            DatabaseName = $databaseName
            RootPassword = $rootPassword
            OutputPath = $outputPath
        })
    Write-BackupOpsLog -Session $LogSession -Message "MySQL dump exported successfully: $outputPath"
    return $result
}

function Import-BackupOpsMySqlDump {
    param(
        [Parameter(Mandatory = $true)]
        [object]$Config,
        [Parameter(Mandatory = $true)]
        [string]$BackupId,
        [Parameter(Mandatory = $true)]
        [object]$LogSession
    )

    Import-BackupOpsSshDependency
    $databaseName = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('backup', 'mysqlDatabase') -Code 'INTBK-3002' -Reason '缺少 MySQL 数据库名配置。' -Action '请在 runtime 配置中补齐 backup.mysqlDatabase 后再执行恢复。')
    $containerName = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('containers', 'mysql') -Code 'INTBK-3002' -Reason '缺少 MySQL 容器名配置。' -Action '请在 runtime 配置中补齐 containers.mysql 后再执行恢复。')
    $backupPointsRoot = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('servers', 'test', 'backupPointsRoot') -Code 'INTBK-3002' -Reason '缺少测试服务器备份点根目录配置。' -Action '请在 runtime 配置中补齐 servers.test.backupPointsRoot 后再执行恢复。')
    $productionTmpRoot = [string](Get-BackupOpsRequiredConfigValue -Config $Config -Path @('servers', 'production', 'tmpRoot') -Code 'INTBK-3002' -Reason '缺少正式环境临时目录配置。' -Action '请在 runtime 配置中补齐 servers.production.tmpRoot 后再执行恢复。')
    $dumpFileName = Get-BackupOpsMySqlDumpFileName -DatabaseName $databaseName
    $localStageRoot = Get-BackupOpsRestoreStageRoot -BackupId $BackupId
    [void][System.IO.Directory]::CreateDirectory($localStageRoot)
    $localDumpPath = Join-Path $localStageRoot $dumpFileName
    $testDumpPath = ($backupPointsRoot.TrimEnd('/')) + "/$BackupId/mysql/$dumpFileName"
    $remoteStageDir = ($productionTmpRoot.TrimEnd('/')) + "/$BackupId/mysql"
    $testSshRequest = Get-BackupOpsTestSshRequest -Config $Config
    $productionSshRequest = Get-BackupOpsProductionSshRequest -Config $Config
    $rootPassword = Get-BackupOpsMySqlRootPassword -Config $Config

    Write-BackupOpsLog -Session $LogSession -Message "Downloading MySQL restore point $testDumpPath from test server $($testSshRequest.Host) to $localDumpPath."
    Receive-BackupFileOverSsh -Request (Merge-BackupOpsRequest -Request $testSshRequest -Extra @{
            RemotePath = $testDumpPath
            LocalPath = $localDumpPath
        }) | Out-Null

    Write-BackupOpsLog -Session $LogSession -Message "Checking production MySQL connectivity on $($productionSshRequest.Host) before import."
    Test-BackupMySqlConnectivity -Request (Merge-BackupOpsRequest -Request $productionSshRequest -Extra @{
            ContainerName = $containerName
            DatabaseName = $databaseName
            RootPassword = $rootPassword
        }) | Out-Null

    Write-BackupOpsLog -Session $LogSession -Message "Importing MySQL restore point $BackupId into production container $containerName via docker exec mysql."
    $result = Import-BackupMySqlDump -Request (Merge-BackupOpsRequest -Request $productionSshRequest -Extra @{
            ContainerName = $containerName
            DatabaseName = $databaseName
            RootPassword = $rootPassword
            DumpPath = $localDumpPath
            RemoteStageDir = $remoteStageDir
        })
    Write-BackupOpsLog -Session $LogSession -Message "MySQL restore point $BackupId imported successfully from $localDumpPath."
    return $result
}

Export-ModuleMember -Function New-BackupMySqlDumpCommandSpec, Test-BackupMySqlConnectivity, Export-BackupMySqlDump, Import-BackupMySqlDump, Export-BackupOpsMySqlDump, Import-BackupOpsMySqlDump
