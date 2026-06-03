# Bug Regression Evidence：运行控制台混滚版本默认发布责任人

## Bug Summary and Expected Behavior

运行控制台点击“混滚版本/回滚版本”时，前端和后端责任人门禁都依赖 `prod + rollback-app + release-owner` 责任矩阵。旧实现中空责任矩阵会被视为“缺少必填责任人矩阵”，用户看到“缺少发布责任人，禁止提交”。期望行为是发布责任人默认使用 `admin`，也就是用户 ID `1`、责任人姓名 `admin`；显式配置的发布责任人仍优先生效。

## Reproduction Command or Path

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsResponsibilityServiceImplTest#defaultReleaseOwnerShouldBeVisibleForProductionReleaseActions+executeRollbackWithDefaultReleaseOwnerShouldReachCandidateValidation+missingRequiredDataOwnerShouldBlockRestoreDataBeforeDispatch" test` -> FAIL，旧实现返回 0 条 `prod/rollback-app/release-owner` 矩阵，并且执行 `rollback-app` 先被“责任人”门禁阻断。

## Root Cause

`RuntimeOpsResponsibilityServiceImpl#getOwnerMatrix()` 只读取 `owner-matrix.json` 中的显式配置；当运行控制台尚未保存 `release-owner` 行时，`findMissingRequiredOwnerReason()` 直接返回“缺少必填责任人矩阵”。前端的 `operationOwnerBlockReason` 也使用同一矩阵结果，因此空矩阵会在提交前显示“缺少发布责任人，禁止提交”。

## Regression Test Added or Updated

- 新增 `RuntimeOpsResponsibilityServiceImplTest#defaultReleaseOwnerShouldBeVisibleForProductionReleaseActions`，覆盖空矩阵时 `prod + rollback-app + release-owner` 默认返回 `ownerUserId=1`、`ownerName=admin`。
- 新增 `RuntimeOpsResponsibilityServiceImplTest#executeRollbackWithDefaultReleaseOwnerShouldReachCandidateValidation`，覆盖“混滚版本/回滚版本”不再被发布责任人门禁阻断，而是继续进入服务端候选校验。
- 更新 `RuntimeOpsResponsibilityServiceImplTest#missingRequiredDataOwnerShouldBlockRestoreDataBeforeDispatch`，确认没有默认放开数据责任人。
- 更新 `RuntimeControlServiceImplTest#executePromoteBackupWithDefaultReleaseOwnerShouldReachReleasePackageValidation`，确认默认发布责任人通过后仍会被发布包测试标记门禁阻断。

## RED Command and Expected Failure

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsResponsibilityServiceImplTest#defaultReleaseOwnerShouldBeVisibleForProductionReleaseActions+executeRollbackWithDefaultReleaseOwnerShouldReachCandidateValidation+missingRequiredDataOwnerShouldBlockRestoreDataBeforeDispatch" test` -> FAIL，`defaultReleaseOwnerShouldBeVisibleForProductionReleaseActions` 期望 1 条默认矩阵实际 0 条；`executeRollbackWithDefaultReleaseOwnerShouldReachCandidateValidation` 期望进入候选校验，实际异常仍来自责任人门禁。

## GREEN Command and Passing Result

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsResponsibilityServiceImplTest#defaultReleaseOwnerShouldBeVisibleForProductionReleaseActions+executeRollbackWithDefaultReleaseOwnerShouldReachCandidateValidation+missingRequiredDataOwnerShouldBlockRestoreDataBeforeDispatch" test` -> PASS，3 tests passed。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsResponsibilityServiceImplTest,RuntimeControlServiceImplTest" test` -> PASS，37 tests passed。

## Verification

`RuntimeOpsResponsibilityServiceImplTest` 验证默认发布责任人、回滚动作责任门禁和数据责任人仍需显式配置；`RuntimeControlServiceImplTest` 验证发布/回滚/恢复相关执行门禁未被默认发布责任人放开，发布包测试标记、候选校验和生产确认仍按原规则失败快返回。

## Risk and Regression Scope

风险集中在运行控制台高风险动作责任门禁。修复只为发布责任人角色提供默认 `admin`，覆盖 `prod/promote-prod`、`backup/promote-backup`、`prod/rollback-app`；`restore-data` 的 `data-owner` 仍必须显式配置。发布包完整性、测试通过标记、候选可用性和生产确认 `PROD` 门禁保持原有失败快路径。

## Blockers and Follow-up Actions

当前无阻塞。后续如需要把默认发布责任人改为其他账号，应通过正式配置扩展默认矩阵契约，而不是在提交路径中增加异常兜底。
