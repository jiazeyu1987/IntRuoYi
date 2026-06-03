# Backend API Evidence

## Scope

运行控制台恢复数据候选与 Backup 面板备份点可恢复性判断。

## Contract

恢复候选继续要求真实备份点、`manifest/manifest.json`、`manifest/checksums.txt` 和镜像标签；不再要求 `manifest/rehearsal-report.json` 或 `manifest/现场快照.md` 才能变为 `AVAILABLE`。Backup 面板同样不再用演练报告或现场快照决定 `RECOVERABLE`。

## Validation

BDD: 缺少演练证据的真实备份点仍可用于恢复 -> Given 备份点存在 manifest、checksum 和镜像标签 / When 恢复候选缺少演练报告和现场快照 / Then 候选为 `AVAILABLE`。

BDD: 基础恢复证据缺失仍阻断 -> Given 备份点缺少 manifest、checksum 或镜像标签 / When 查询恢复候选 / Then 候选仍为 `BLOCKED`。

BDD: 备份点列表不再把演练证据作为可恢复条件 -> Given 备份点 manifest 与 checksum 有效但未演练 / When 查看 Backup 面板 / Then 备份点为 `RECOVERABLE`。

## RED

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeRestoreCandidateServiceImplTest,RuntimeBackupDrillServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，旧代码仍因缺少恢复演练报告或现场快照阻断恢复候选和备份点可恢复性。

## GREEN

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeRestoreCandidateServiceImplTest,RuntimeBackupDrillServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，13 tests，0 failures，0 errors。

## Verification

- `RuntimeOpsCandidateServiceImpl` 仅保留 manifest、checksum 和 imageTag 作为恢复候选阻断条件。
- `RuntimeBackupDrillServiceImpl` 将演练报告作为可选展示证据，不再作为可恢复性阻断条件。
- 缺失 manifest/checksum 的回归断言仍保留。

## Blockers

本轮未重启本机后端，代码生效需要后续重新构建并重启本机运行控制台后端。
