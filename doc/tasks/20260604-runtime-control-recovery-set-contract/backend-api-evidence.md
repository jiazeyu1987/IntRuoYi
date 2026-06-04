# Backend API Evidence：运行控制恢复集候选契约

## Scope

- Endpoint/service: `infra/runtime-control` 候选查询与高风险动作执行。
- Owned changes: DTO 字段、恢复候选解析、回滚兼容性证据解析、脚本参数投射、后端契约测试。

## API Contract

- `RuntimeControlActionReqVO.selectedRecoverySetCandidateId`：恢复同一恢复集时的必填候选 ID。
- 恢复候选新增：`recoverySetId`、`recoverySetStatus`、`programVersion`、`redisPolicy`、`configurationManifestPath`、`recoverySetManifestHash`、`componentSummary`。
- 回滚候选新增：`compatibilityStatus`、`compatibilityEvidencePath`、`compatibilityCheckedAt`、`compatibilitySummary`。

## Validation And Failure Behavior

- 缺少 `recoverySet`、缺少必需组件、manifest hash 不一致：候选 `BLOCKED`，动作执行阻断。
- 缺少 `rollback-compatibility.json` 或 `status != COMPATIBLE`：候选 `BLOCKED`，动作执行阻断。
- 不引入 fallback、mock success 或静默降级。

## BDD Scenarios

- BDD: 后端屏蔽不完整恢复集 -> Given 备份 manifest 缺少 `recoverySet` 或必需组件 / When 查询恢复候选 / Then 候选状态为 `BLOCKED` 且不可执行。
- BDD: 后端暴露完整恢复集字段 -> Given 备份 manifest 包含完整 `recoverySet` / When 查询恢复候选 / Then 返回恢复集 ID、状态、程序版本、Redis 策略、配置清单、manifest hash 和组件摘要。
- BDD: 后端恢复动作使用恢复集候选 -> Given 操作员提交 `restore-data` 和 `selectedRecoverySetCandidateId` / When 后端校验通过 / Then 脚本参数投射恢复集 ID、hash、imageTag 和 Redis 策略。
- BDD: 后端屏蔽缺少兼容性证据的回滚包 -> Given 发布包没有 `rollback-compatibility.json` 或 `status != COMPATIBLE` / When 查询回滚候选或执行回滚 / Then 候选不可用且动作被阻断。

## Verification

## Evidence

- RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlCanonicalContractTest,RuntimeRestoreCandidateServiceImplTest,RuntimeRollbackCandidateServiceImplTest" test` -> FAIL, expected reason: backend DTOs and candidate parsing did not expose recovery-set or compatibility fields.
- GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlCanonicalContractTest,RuntimeRestoreCandidateServiceImplTest,RuntimeRollbackCandidateServiceImplTest,RuntimeControlServiceImplTest,RuntimeControlHighRiskActionContractTest,RuntimeOpsGuideServiceImplTest,RuntimeOpsResponsibilityServiceImplTest" test` -> PASS, 84 tests.
- GREEN: script contract regression `python -m pytest script/tests/test_backup_ops_tooling.py script/tests/test_backup_ops_linux_runtime_ports.py script/tests/test_backup_ops_manifest_tooling.py script/tests/test_mark_tested_current_release_tooling.py script/tests/test_publish_int_ruoyi_to_test_tooling.py script/tests/test_runtime_control_ops_scripts.py -q` -> PASS, 122 tests.
- GREEN: `git diff --check` -> PASS.

## Blockers

- 暂无。
