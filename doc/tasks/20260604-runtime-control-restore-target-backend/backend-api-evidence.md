# Backend API Evidence：restore-data 目标环境

## Endpoint Service Handler Scope

- Endpoint：`POST /admin-api/infra/runtime-control/actions`
- Service：`RuntimeControlServiceImpl.executeAction`
- Action：`restore-data`
- Scripts：PowerShell `script/backup-ops/scripts/backup-ops.ps1`，Linux `script/backup-ops/linux/backup_ops_linux.py`

## API Contract And Data Contract

- `restore-data` request must include `targetEnvironment=test|backup` and `selectedBackupCandidateId`。
- `targetEnvironment=prod` is forbidden for `restore-data`。
- Operation record must persist target `environment` and safe parameter `targetEnvironment`。
- Script command must include `-TargetEnvironment <target>` or `--target-environment <target>`。

## Auth Permissions Validation Error Behavior

- Existing permission remains `infra:runtime-control:operate` at controller level.
- Missing `targetEnvironment` -> parameter required error and blocked operation record.
- Invalid `targetEnvironment` or `prod` -> parameter invalid error and blocked operation record.
- Missing restore candidate or blocked candidate -> existing candidate validation error.
- Missing target config -> script/backend fail fast; no default production target.

## Required Config Services Fixtures Migrations

- No database migration.
- Existing backup candidate fixture under NAS backup points.
- Existing runtime-control environments `test` and `backup` must remain configured.
- Backup-ops configs gain `servers.backup` entries for script projection.

## BDD Scenarios

- BDD: 前端恢复数据可恢复到测试服 -> Given 前端提交 `restore-data`、`targetEnvironment=test`、恢复候选和原因 / When 后端执行运维动作 / Then 后端记录环境为 `test`，命令参数包含 `-TargetEnvironment test` 或 `--target-environment test`，不要求正式服访问启用。
- BDD: 前端恢复数据可恢复到备份服务器 -> Given 前端提交 `restore-data`、`targetEnvironment=backup`、恢复候选和原因 / When 后端执行运维动作 / Then 后端记录环境为 `backup`，命令参数包含 `-TargetEnvironment backup` 或 `--target-environment backup`。
- BDD: 恢复数据禁止正式服目标 -> Given 前端或恶意调用提交 `restore-data targetEnvironment=prod` / When 后端校验动作 / Then 请求被阻断并记录 blocked 操作，不执行任何脚本。
- BDD: 恢复数据脚本禁止正式服目标 -> Given 脚本入口收到 `restore-data` 且目标不是 `test|backup` / When 解析目标环境 / Then 脚本直接阻塞，不能回落到 production。

## RED Command And Expected Failure

- RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest,RuntimeOpsResponsibilityServiceImplTest,RuntimeControlHighRiskActionContractTest" test` -> FAIL，`restore-data` 仍拒绝 `targetEnvironment`，`test/backup` 默认数据责任人不存在。
- RED: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py script/tests/test_backup_ops_linux_runtime_ports.py script/tests/test_backup_ops_linux_runtime_tooling.py -q` -> FAIL，脚本投影尚未支持 `backup`。

## GREEN Command And Passing Result

- GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest,RuntimeOpsResponsibilityServiceImplTest,RuntimeControlHighRiskActionContractTest" test` -> PASS，51 tests，0 failures，0 errors。
- GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py script/tests/test_backup_ops_linux_runtime_ports.py script/tests/test_backup_ops_linux_runtime_tooling.py -q` -> PASS，57 passed。

## Contract Or Integration Verification

- 后端单测验证命令构造、环境记录、责任人门禁与 prod 阻断。
- 脚本测试验证 PowerShell/Linux 目标投影支持 `backup` 且继续禁止 `prod`。
- GREEN: `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc/tasks/20260604-runtime-control-restore-target-backend/backend-api-evidence.md` -> PASS，Backend API evidence is valid。

## Observability Touchpoints

- Operation record stores `environment` and safe parameters.
- Backup-ops report/log continues to record action `restore-data` and selected backup id.

## Blockers And Downstream Skill Needs

- 暂无。
