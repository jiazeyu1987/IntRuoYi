# Bug Regression Evidence

## Bug Summary

运行控制台“回滚版本/恢复数据”候选列表会把 NAS `Backup` 根目录下的普通目录误当作备份点。截图中 `rollback:reference`、`rollback:26-05-30_00-11-31` 被展示为候选，并因缺少 `manifest.json` 和镜像标签被标记为已阻断，导致候选列表出现误导性阻断。

## Expected Behavior

候选服务应与 backup-ops 脚本的备份点命名合同一致，只暴露 `yyyyMMdd-HHmmss` 格式的真实备份点目录。普通目录不得进入回滚或恢复候选列表。

## Reproduction Command

`mvn -pl yudao-module-infra "-Dtest=RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest" test`

## Root Cause

`RuntimeBackupNasRepository.listBackupPointDirs()` 只判断 NAS 根目录子项是否为目录，没有校验目录名是否符合备份点格式，导致 `reference` 和手工命名目录被后续候选构建逻辑当作备份点处理。

## Regression Test

- `RuntimeRollbackCandidateServiceImplTest.listRollbackCandidatesShouldIgnoreNonBackupPointDirectories`
- `RuntimeRestoreCandidateServiceImplTest.listRestoreCandidatesShouldIgnoreNonBackupPointDirectories`

## RED

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest" test` -> FAIL，两个新增用例均返回 3 个候选而不是 1 个。

## GREEN

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest" test` -> PASS，18 tests。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest,RuntimeBackupDrillServiceImplTest" test` -> PASS，22 tests。

## Verification

Verification: bug-regression evidence covers summary, expected behavior, reproduction command, root cause, regression tests, RED, GREEN, risk, and follow-up blockers.

## Risk And Regression Scope

影响范围为运行控制台 NAS 备份点枚举入口。修复后非备份点目录不再展示为候选；符合 `yyyyMMdd-HHmmss` 的备份点目录继续进入原有 manifest、checksum、演练报告和现场快照校验。

## Blockers And Follow-Up

无阻塞。若现场仍没有符合命名规则的真实备份点，页面将显示服务端未返回候选，需先执行真实备份生成备份点。
