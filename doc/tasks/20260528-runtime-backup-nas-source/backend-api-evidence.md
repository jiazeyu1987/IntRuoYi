# Backend API Evidence：运行控制台备份点改用 NAS 备份目录

## Scope

- Service scope: `RuntimeBackupDrillServiceImpl` and `RuntimeOpsCandidateServiceImpl` in `yudao-module-infra`.
- Endpoint scope: runtime control backup point and restore/rollback candidate read APIs.

## API Contract And Data Contract

- Existing response contracts remain unchanged.
- Backup root comes from runtime-control config `yudao.runtime-control.backup-ops.nas-backup-points-root` and is interpreted as a NAS relative directory under the NAS share configured by NAS 管理.
- Backup points are directories containing expected backup artifacts such as `manifest/manifest.json`, `deploy/image-tag.txt`, `deploy/docker-compose.yml`, `mysql/`, and `objects/`.

## Auth, Permissions, Validation, Error Behavior

- Existing controller permissions remain unchanged: query APIs require `infra:runtime-control:query`.
- NAS configuration must exist and be readable through `NasBrowserService`.
- Missing NAS config, missing backup folder, denied NAS path, or missing required backup artifacts must fail fast with existing runtime-control error mapping; no local filesystem fallback is allowed.

## Required Config, Services, Fixtures, Migrations

- Requires NAS 管理 configuration and the existing `NasBrowserService`.
- No database migration expected.
- Unit tests will use mocked `NasBrowserService`.

## BDD Scenarios

- BDD: NAS 备份目录列出备份点 -> Given NAS 管理配置可访问且备份文件夹下存在完整备份点 / When 用户打开运行控制台备份演练 / Then 后端通过 NAS 服务列出备份点并返回 manifest 摘要。
- BDD: NAS 备份目录生成恢复候选 -> Given NAS 备份文件夹下存在带 deploy/image-tag.txt 的备份点 / When 用户请求恢复或回滚候选 / Then 后端从 NAS 目录读取候选数据，不读取本机路径。
- BDD: NAS 前置条件缺失 fail fast -> Given NAS 管理配置缺失或 NAS 备份文件夹不可访问 / When 用户请求备份点或候选 / Then 接口返回明确阻塞错误，不得切换到本地 `/mnt/nas/备份`。

## RED

- RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest#listBackupPointsShouldReadBackupFolderThroughNasBrowserService" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, 缺少 `BackupOps.setNasBackupPointsRoot(...)` 与 `RuntimeBackupDrillServiceImpl(RuntimeControlProperties, NasBrowserService)`。

## GREEN

- GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest#listBackupPointsShouldReadBackupFolderThroughNasBrowserService" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS。
- GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest,RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest,RuntimeOpsGuideServiceImplTest,RuntimeControlServiceImplTest,RuntimeControlHighRiskActionContractTest,RuntimeOpsResponsibilityServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 49 tests。
- GREEN: `python -m pytest script\tests\test_runtime_control_nas_backup_root.py -q` -> PASS。

## Contract Or Integration Verification

- Runtime backup drill, rollback candidate, restore candidate, guide, high-risk action, responsibility gate, and NAS backup root config tests passed.

## Observability

- Existing runtime-control and NAS error codes continue to surface blocked NAS reads.

## Blockers

- `python -m pytest script\tests\test_runtime_control_ops_scripts.py -q` has an unrelated pre-existing failure expecting `build-release` in `RuntimeControlOperationAction.java`; this task did not modify that file or include the failing assertion in the task verification gate.
