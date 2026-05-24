# Worker B G8/G9 confirmation validation evidence

## 任务目标

- 创建 `script/release-readiness/validate-g8-g9-confirmations.ps1`，只验证 G8/G9 确认 JSON，不执行 `rollback-app` 或 `restore-data`。
- 确认输入缺少触发条件、目标选择规则、责任人批准、影响范围、pre-restore 快照或验证证据时 fail-closed 输出 `BLOCKED`。
- 强制 `SelectedImageTag` 不得等于当前故障 tag，`restore-data` 必须 same `backupId` 且含同一 `preRestoreSnapshotId`。

## 里程碑

1. RED：新增 G8/G9 合同测试，验证缺字段、故障 tag、restore-data backup/pre-snapshot 不一致和完整确认。
2. GREEN：实现 PowerShell 验证工具与 fail-closed 输出。
3. REGRESSION：运行 Worker B 测试并记录剩余 BLOCKED 前置条件。

## BDD

- BDD: G8/G9 confirmation input fails closed -> Given rollback-app 或 restore-data 缺触发条件、目标选择规则、责任人批准、影响范围、same backupId 或 preRestoreSnapshotId / When reviewer 校验确认输入 / Then G8/G9 必须输出 `BLOCKED`，不得执行实际回滚或恢复。

## TDD Evidence

- RED: `python -X utf8 -m pytest script\tests\test_release_readiness_g8_g9_contracts.py -q` -> FAIL, 5 failed，预期原因：`validate-g8-g9-confirmations.ps1` 仍为未实现占位脚本，未输出合同要求的 JSON 决策。
- GREEN: `python -X utf8 -m pytest script\tests\test_release_readiness_g8_g9_contracts.py -q` -> PASS, 5 passed in 1.97s。
- REVIEW RED: `python -X utf8 -m pytest script\tests\test_release_readiness_g8_g9_contracts.py -q` -> FAIL, 2 failed，复现 reviewer 问题：`g8.rollbackValidationEvidence.status=failed/code=INTBK-9999` 与 `g9.restoreValidationEvidence.status=failed/code=INTBK-9999` 被旧 validator 错误输出 `GO`。
- REVIEW GREEN: `python -X utf8 -m pytest script\tests\test_release_readiness_g8_g9_contracts.py -q` -> PASS, 7 passed in 2.70s。

## Reviewer Fix

- Bug summary：G8/G9 validator 仅要求 `status` 与 `code` 非空，可能接受失败报告或错误业务码。
- Expected behavior：`g8.rollbackValidationEvidence.status` 与 `g9.restoreValidationEvidence.status` 必须等于 `success`；`g8.rollbackValidationEvidence.code` 与 `g9.restoreValidationEvidence.code` 必须等于 `INTBK-0000`。
- Root cause：原实现只对 `action`、`SelectedImageTag`、`backupId`、`restorePoint`、`preRestoreSnapshotId` 做精确等值校验，遗漏 runbook 对结果状态和业务码的成功约束。
- Regression scope：新增 G8 rollback failed status/code 与 G9 restore failed status/code 两个 fail-closed 测试。

## Reproduction

- Command: `python -X utf8 -m pytest script\tests\test_release_readiness_g8_g9_contracts.py -q`
- Symptom: validator accepted `status=failed` and `code=INTBK-9999` as `GO` before the fix.

## Root Cause

- `validate-g8-g9-confirmations.ps1` treated `g8.rollbackValidationEvidence.status`、`g8.rollbackValidationEvidence.code`、`g9.restoreValidationEvidence.status`、`g9.restoreValidationEvidence.code` as generic required fields only.
- It did not enforce the rollback/restore runbook success contract: `status=success` and `code=INTBK-0000`.

## Verification

- RED: `python -X utf8 -m pytest script\tests\test_release_readiness_g8_g9_contracts.py -q` -> FAIL, 2 failed.
- GREEN: `python -X utf8 -m pytest script\tests\test_release_readiness_g8_g9_contracts.py -q` -> PASS, 7 passed in 2.70s.

## Blockers

- No tooling blocker remains for Worker B validator behavior.
- Real G8/G9 gate remains `BLOCKED` until real owners provide approval fields and validation evidence.

## 完成工作

- 新增 G8/G9 确认 JSON 样例，默认保留 `未指定（BLOCKED）` 占位，验证结果必须保持 `BLOCKED`。
- 新增 PowerShell 验证工具，只读取确认文件并输出 `decision` 与 `blockedReasons`，不执行 `rollback-app` 或 `restore-data`。
- 校验 `rollbackTriggerCondition`、`SelectedImageTag`、`imageTagSelectionRule`、`releaseOwnerApproval`、`backupRecoveryOperatorApproval`、`restoreTriggerCondition`、`SelectedBackupId`、`backupIdSelectionRule`、`preRestoreSnapshotId`、`dataOwnerApproval`、`businessImpactScope`、`restoreValidationEvidence` 等必填输入。
- 校验 `g8.SelectedImageTag` 不得等于 `currentFaultImageTag`。
- 校验 `g8.rollbackValidationEvidence.status=success` 且 `code=INTBK-0000`。
- 校验 `restore-data` 证据中的 `context.backupId` 与 `context.restorePoint` 必须等于 `g9.SelectedBackupId`，且 `context.preRestoreSnapshotId` 必须等于 `g9.preRestoreSnapshotId`。
- 校验 `g9.restoreValidationEvidence.status=success` 且 `code=INTBK-0000`。

## 剩余 BLOCKED 前置条件

- 真实 `rollbackTriggerCondition`、`SelectedImageTag`、`imageTagSelectionRule`、发布负责人批准、备份恢复执行人批准和 `rollbackValidationEvidence` 尚未由 owner 填写。
- 真实 `restoreTriggerCondition`、`SelectedBackupId`、`backupIdSelectionRule`、`preRestoreSnapshotId`、数据责任人批准、业务影响范围和 `restoreValidationEvidence` 尚未由 owner 填写。
- 本工具只验证确认输入；不会也不得代替 `rollback-app` 或 `restore-data` 的实际执行证据。

## 当前状态

- 状态：completed
- 阻塞：真实发布负责人、备份恢复执行人、数据责任人的批准与验证证据尚未提供，样例确认文件预期保持 `BLOCKED`。
