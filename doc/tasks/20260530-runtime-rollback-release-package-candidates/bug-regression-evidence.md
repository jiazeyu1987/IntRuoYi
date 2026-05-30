# Bug Regression Evidence: Runtime Rollback Release Package Candidates

## Bug Summary And Expected Behavior

正式运行控制台“回滚版本”把 NAS 标准发布包目录误当作备份点目录，错误检查 `Backup/<release>/manifest/manifest.json` 和备份镜像标签，导致标准发布包全部显示“缺少 manifest.json；缺少镜像标签”。期望行为是：回滚版本候选读取 NAS 发布包目录根部的 `release-manifest.json`，使用 `packageDirectoryName` 作为 `IMAGE_TAG`；恢复数据候选仍读取备份点证据。

## Reproduction

- 用户截图显示正式服候选 `rollback:refference`、`rollback:26-05-30_00-11-31` 等都被按 `Backup/<name>/manifest/manifest.json` 阻断。
- 只读接口核对：正式服 `/infra/runtime-control/release-packages` 返回同一批 NAS 发布包目录，说明这些目录是发布包，不是备份点。

## Root Cause

`RuntimeOpsCandidateServiceImpl#listRollbackCandidates` 复用了 `RuntimeBackupNasRepository#listBackupPointDirs`，只会按备份点结构读取 `manifest/manifest.json` 和 `deploy/image-tag.txt`。标准发布包实际清单是发布包根目录下的 `release-manifest.json`，镜像标签对应 `packageDirectoryName`。

## Regression Test

- 新增/更新 `RuntimeRollbackCandidateServiceImplTest`：覆盖回滚候选读取 NAS 发布包根、缺 `release-manifest.json` 阻断、`packageDirectoryName` 缺失/不一致阻断、忽略备份点目录、执行 `rollback-app` 前解析发布包镜像标签。
- 保留 `RuntimeRestoreCandidateServiceImplTest`：确认恢复数据仍使用备份点目录、checksum、演练报告和现场快照。

## Verification

## RED

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeRollbackCandidateServiceImplTest" test` -> FAIL，新增发布包回滚候选用例先因 `RuntimeControlRollbackCandidateRespVO#getReleaseTag()` 不存在编译失败，证明当前合同还没有表达 NAS 发布包来源。

## GREEN

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest,RuntimeControlSpringWiringTest,RuntimeControlServiceImplTest" test` -> PASS，43 tests。

GREEN: `node --check tests\e2e\runtime-control-rollback-app.e2e.js; node --check tests\e2e\runtime-control-release-package-static.spec.js; node tests\e2e\runtime-control-release-package-static.spec.js` -> PASS。

## Risk And Regression Scope

- 回滚版本候选来源改为 NAS 发布包，候选可用性取决于真实 `release-manifest.json` 与 `packageDirectoryName`。
- 恢复数据候选没有改为发布包，仍按备份点证据阻断，避免把应用回滚和数据恢复混在一起。
- 仍未执行正式服发布或真实生产回滚；正式环境生效需要后续按发布门禁部署。

## Blockers And Follow-Up

- 无代码验证阻塞。
- 正式服当前仍运行旧版本，需单独执行正式发布并输入 `PROD` 后，正式页面才会显示修复后的候选。
