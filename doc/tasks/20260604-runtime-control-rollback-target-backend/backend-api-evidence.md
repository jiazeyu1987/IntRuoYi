# Backend API Evidence：回滚版本目标环境支持

## Endpoint, Service, Job, Or Handler Scope

- Endpoint：运行控制台高风险动作 `/admin-api/infra/runtime-control/actions`
- Action：`rollback-app`
- Service：`RuntimeControlServiceImpl`、`RuntimeControlOperationAction`、`RuntimeOpsResponsibilityServiceImpl`
- Scripts：PowerShell `script/backup-ops/scripts/backup-ops.ps1`，Linux `script/backup-ops/linux/backup_ops_linux.py`

## API Contract And Data Contract

- Request：`action=rollback-app`、`targetEnvironment=test|backup`、`selectedImageCandidateId=<server candidate>`、`reason`、`prodConfirmText`。
- Response / operation record：`environment` 记录为 `test` 或 `backup`，`parameters.targetEnvironment` 保留前端选择。
- Script args：PowerShell 带 `-TargetEnvironment <test|backup>` 与 `-SelectedImageTag <imageTag>`；Linux 带 `--target-environment <test|backup>` 与 `--selected-image-tag <imageTag>`。

## Auth, Permissions, Validation, And Error Behavior

- 权限：沿用运行控制台操作权限和责任人门禁。
- 校验：`rollback-app` 需要 `targetEnvironment`，允许值为 `test|backup`；`prod` 或其它值 fail fast。
- 候选：仍只接受 `selectedImageCandidateId`，拒绝手填 `selectedImageTag`。
- 责任人：默认发布责任人覆盖 `test/rollback-app` 与 `backup/rollback-app`。
- 正式服：本目标不向正式服执行回滚；正式服状态只读查询不启用动作按钮。

## Required Config, Services, Fixtures, And Migrations

- 无数据库迁移。
- 需要现有回滚候选 manifest / `prod-latest.json` 生成服务端候选。
- `backup-ops` 配置需包含 `servers.test` 或 `servers.backup` 的 `host`、`runtimeDir`、`tmpRoot`。

## BDD Scenarios

- BDD: 前端回滚版本可回滚到测试服 -> Given 前端提交 `rollback-app`、`targetEnvironment=test`、回滚候选和原因 / When 后端执行运维动作 / Then 后端记录环境为 `test`，命令参数包含 `-TargetEnvironment test` 或 `--target-environment test`。
- BDD: 前端回滚版本可回滚到备份服务器 -> Given 前端提交 `rollback-app`、`targetEnvironment=backup`、回滚候选和原因 / When 后端执行运维动作 / Then 后端记录环境为 `backup`，命令参数包含 `-TargetEnvironment backup` 或 `--target-environment backup`。
- BDD: 回滚版本禁止正式服目标 -> Given 前端或恶意调用提交 `rollback-app targetEnvironment=prod` / When 后端校验动作 / Then 请求被阻断并记录 blocked 操作，不执行任何脚本。
- BDD: 回滚版本脚本投影目标环境 -> Given 脚本入口收到 `rollback-app` 且目标为 `test|backup` / When 解析目标环境 / Then 脚本把 production runtime 配置投影到对应目标服务器，仍只切换应用版本。

## RED Evidence

- RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest,RuntimeOpsResponsibilityServiceImplTest,RuntimeControlHighRiskActionContractTest" test` -> FAIL，原因：后端仍把 `rollback-app targetEnvironment=test|backup` 判为非法参数，且缺少 test/backup 默认回滚发布责任人。
- RED: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py script/tests/test_backup_ops_linux_runtime_ports.py script/tests/test_runtime_control_ops_scripts.py -q` -> FAIL，原因：PowerShell/Linux backup-ops 目标环境投影仍只允许 `backup-now` 与 `restore-data`，不支持 `rollback-app`。

## GREEN Evidence

- GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest#getOverviewShouldReadProductionStatusWhenWriteAccessIsDisabled" test` -> PASS，正式服写禁用时仍可只读状态查询，动作按钮保持禁用。
- GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest,RuntimeOpsResponsibilityServiceImplTest,RuntimeControlHighRiskActionContractTest" test` -> PASS，53 tests。
- GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py script/tests/test_backup_ops_linux_runtime_ports.py script/tests/test_runtime_control_ops_scripts.py -q` -> PASS，57 passed。

## Contract Or Integration Verification

- 后端操作记录 `environment` 使用 `action.resolveEnvironment(reqVO)`，`rollback-app` 现在从 `targetEnvironment` 解析。
- `safeParameters` 包含 `targetEnvironment`，便于审计。
- PowerShell 和 Linux runner 均接收目标环境参数。

## Observability Touchpoints

- 操作历史记录环境、参数和状态。
- backup-ops 日志仍由原 `rollback-app` use case 输出。
- 目标环境投影只改变运行时目标服务器配置，不恢复数据库或对象文件。

## Blockers And Downstream Skill Needs

- 暂无。
