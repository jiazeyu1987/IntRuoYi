param(
    [ValidateSet('ApplySchema', 'Clean', 'Seed', 'Verify', 'Replay', 'ExerciseApiFlow', 'ReplayAndExercise')]
    [string]$Action = 'Verify',
    [string]$DbContainer = 'int-ruoyi-mysql',
    [string]$DbName = 'ruoyi-vue-pro',
    [string]$DbUser = 'root',
    [string]$DbPassword = '123456',
    [string]$BaseUrl = 'http://127.0.0.1:48080/admin-api',
    [int]$TenantId = 1,
    [string]$AdminUsername = 'admin',
    [string]$AdminPassword = 'admin123',
    [string]$PreviewStartTime = '2026-05-13 10:00:00'
)

$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$schemaScript = Join-Path $repoRoot 'sql\mysql\mes-auto-schedule-first-loop.sql'
$cleanScript = Join-Path $repoRoot 'sql\mysql\mes-auto-schedule-first-loop-demo-clean.sql'
$seedScript = Join-Path $repoRoot 'sql\mysql\mes-auto-schedule-first-loop-demo-data.sql'

function Assert-Exists {
    param(
        [string]$PathValue,
        [string]$Description
    )

    if (-not (Test-Path $PathValue)) {
        throw "$Description not found: $PathValue"
    }
}

function Assert-DockerContainer {
    param([string]$ContainerName)

    $container = docker ps --filter "name=$ContainerName" --format "{{.Names}}"
    if ($LASTEXITCODE -ne 0) {
        throw 'docker ps failed'
    }
    if (-not ($container -split "`r?`n" | Where-Object { $_ -eq $ContainerName })) {
        throw "Docker container is not running: $ContainerName"
    }
}

function Invoke-MySqlScriptFile {
    param(
        [string]$ScriptPath,
        [switch]$Force
    )

    Assert-Exists $ScriptPath 'SQL script'
    $arguments = @('exec', '-i')
    if ($DbPassword) {
        $arguments += @('-e', "MYSQL_PWD=$DbPassword")
    }
    $arguments += $DbContainer
    $arguments += 'mysql'
    if ($Force) {
        $arguments += '--force'
    }
    $arguments += @("-u$DbUser", $DbName)

    Get-Content $ScriptPath -Raw | & docker @arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to execute SQL script: $ScriptPath"
    }
}

function Invoke-MySqlQuery {
    param([string]$Query)

    $arguments = @('exec', '-i')
    if ($DbPassword) {
        $arguments += @('-e', "MYSQL_PWD=$DbPassword")
    }
    $arguments += $DbContainer
    $arguments += 'mysql'
    $arguments += @('-N', "-u$DbUser", $DbName, '-e', $Query)

    $output = & docker @arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to execute query: $Query"
    }
    return $output
}

function Show-VerifySummary {
    $taskCount = (Invoke-MySqlQuery "SELECT COUNT(*) FROM mes_pro_task WHERE work_order_id = 900080;").Trim()
    $quantityScheduled = (Invoke-MySqlQuery "SELECT COALESCE(quantity_scheduled, 0) FROM mes_pro_work_order WHERE id = 900080;").Trim()
    $workOrderLine = Invoke-MySqlQuery "SELECT CONCAT(id, ' | ', code, ' | ', status, ' | ', type, ' | tenant=', tenant_id) FROM mes_pro_work_order WHERE id = 900080;"
    $taskLines = Invoke-MySqlQuery "SELECT CONCAT(id, ' | ', code, ' | ', start_time, ' | ', end_time, ' | ', remark) FROM mes_pro_task WHERE work_order_id = 900080 ORDER BY id;"

    Write-Host 'Demo work order:'
    if ($workOrderLine) {
        $workOrderLine | ForEach-Object { Write-Host "  $_" }
    } else {
        Write-Host '  <missing>'
    }

    Write-Host "Formal task count: $taskCount"
    Write-Host "quantityScheduled: $quantityScheduled"

    if ($taskLines) {
        Write-Host 'Formal tasks:'
        $taskLines | ForEach-Object { Write-Host "  $_" }
    } else {
        Write-Host 'Formal tasks: <none>'
    }
}

function Invoke-ApiJson {
    param(
        [string]$Method,
        [string]$Uri,
        [hashtable]$Headers,
        [object]$Body = $null
    )

    $params = @{
        Method = $Method
        Uri = $Uri
        Headers = $Headers
        ContentType = 'application/json'
    }
    if ($null -ne $Body) {
        $params.Body = ($Body | ConvertTo-Json -Depth 10 -Compress)
    }

    return Invoke-RestMethod @params
}

function Get-AccessToken {
    $headers = @{
        'tenant-id' = "$TenantId"
    }
    $body = @{
        username = $AdminUsername
        password = $AdminPassword
    }
    $response = Invoke-ApiJson -Method 'Post' -Uri "$BaseUrl/system/auth/login" -Headers $headers -Body $body
    if ($response.code -ne 0 -or -not $response.data.accessToken) {
        throw "Login failed: $($response | ConvertTo-Json -Depth 10 -Compress)"
    }
    return $response.data.accessToken
}

function Invoke-AutoScheduleApiFlow {
    $token = Get-AccessToken
    $headers = @{
        'tenant-id' = "$TenantId"
        'Authorization' = "Bearer $token"
    }
    $payload = @{
        workOrderIds = @(900080)
        startTime = $PreviewStartTime
        capacityMode = 'PLANNED'
        preserveManualLockedTasks = $true
    }

    $preview = Invoke-ApiJson -Method 'Post' -Uri "$BaseUrl/mes/pro/auto-schedule/preview" -Headers $headers -Body $payload
    if ($preview.code -ne 0) {
        throw "Preview failed: $($preview | ConvertTo-Json -Depth 10 -Compress)"
    }
    if (-not $preview.data.previewOnly) {
        throw 'Preview response did not mark previewOnly=true'
    }
    if ($preview.data.summary.blockingIssueCount -ne 0) {
        throw "Preview returned blocking issues: $($preview.data.summary.blockingIssueCount)"
    }
    $calendarContextToken = [string]$preview.data.calendarContextToken
    if ([string]::IsNullOrWhiteSpace($calendarContextToken)) {
        throw 'Preview response did not include calendarContextToken'
    }

    $applyPayload = @{
        workOrderIds = @(900080)
        startTime = $PreviewStartTime
        capacityMode = 'PLANNED'
        preserveManualLockedTasks = $true
        calendarContextToken = $calendarContextToken
    }

    $apply = Invoke-ApiJson -Method 'Post' -Uri "$BaseUrl/mes/pro/auto-schedule/apply" -Headers $headers -Body $applyPayload
    if ($apply.code -ne 0) {
        throw "Apply failed: $($apply | ConvertTo-Json -Depth 10 -Compress)"
    }
    if (-not $apply.data.applied) {
        throw 'Apply response did not mark applied=true'
    }

    Write-Host 'Preview/apply API flow passed.'
}

Assert-Exists $schemaScript 'Schema SQL'
Assert-Exists $cleanScript 'Demo cleanup SQL'
Assert-Exists $seedScript 'Demo seed SQL'
Assert-DockerContainer $DbContainer

switch ($Action) {
    'ApplySchema' {
        Invoke-MySqlScriptFile -ScriptPath $schemaScript -Force
        Write-Host 'Schema applied.'
    }
    'Clean' {
        Invoke-MySqlScriptFile -ScriptPath $cleanScript
        Write-Host 'Demo data cleaned.'
    }
    'Seed' {
        Invoke-MySqlScriptFile -ScriptPath $seedScript
        Write-Host 'Demo data seeded.'
    }
    'Verify' {
        Show-VerifySummary
    }
    'Replay' {
        Invoke-MySqlScriptFile -ScriptPath $schemaScript -Force
        Invoke-MySqlScriptFile -ScriptPath $cleanScript
        Invoke-MySqlScriptFile -ScriptPath $seedScript
        Show-VerifySummary
    }
    'ExerciseApiFlow' {
        Invoke-AutoScheduleApiFlow
        Show-VerifySummary
    }
    'ReplayAndExercise' {
        Invoke-MySqlScriptFile -ScriptPath $schemaScript -Force
        Invoke-MySqlScriptFile -ScriptPath $cleanScript
        Invoke-MySqlScriptFile -ScriptPath $seedScript
        Invoke-AutoScheduleApiFlow
        Show-VerifySummary
    }
}
