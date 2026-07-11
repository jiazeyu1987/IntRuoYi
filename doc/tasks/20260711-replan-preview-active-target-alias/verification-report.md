# Verification Report

## Status
Completed

## Evidence
- RED：`mvn -pl yudao-module-mes -Dtest=MesProRouteProcessServiceImplTest#getProcessIdentityMap_shouldMapExternalAliasToOnlyActiveTargetWhenDuplicateCodeContainsDeletedSnapshot test` 失败，复现 `routeId=null，sourceProcessId=900400，processCode=Z3710，candidateRouteProcessIds=[922864, 922895]`。
- GREEN：同一定向测试通过，外部旧工序别名归属到唯一当前有效目标，显式目标自身身份不变。
- REGRESSION：`mvn -pl yudao-module-mes -Dtest=MesProRouteProcessServiceImplTest test` 通过，12 tests。
- REGRESSION：`python -X utf8 -m pytest script/tests/test_mes_scheduling_identity_keys.py script/tests/test_mes_scheduling_domain_contracts.py` 通过，5 passed。
- RUNTIME：`script\deploy\restart-int-ruoyi-local.ps1 -Component backend -WorktreeName int_main` 构建重启通过，最新运行 jar 为 `D:\ProjectPackage\Int\IntRuoyi\output\runtime\int_main\backend-runtime-control-20260711-202016.jar`。
- RUNTIME：`http://127.0.0.1:48081/actuator/health` 返回 `{"status":"UP"}`。
- RUNTIME：运行 jar 内 `MesProRouteProcessServiceImpl.class` 与本地编译 class SHA256 一致：`18B1C40263C088662E5091DF2E0805C6565471AAB75494F32D1416BAE6E83E63`。
- RUNTIME：最新运行日志已启动成功，未发现新增 `sourceProcessId=900400`、`processCode=Z3710`、`candidateRouteProcessIds=[922864, 922895]` 歧义标记。
- COMMIT：实现变更已提交为 `2de996340c 任务: 修复预览重排快照工序别名归属`。
- CLOSEOUT：`task-closeout-cleanup` preview/apply 均通过；当前仓库为主 worktree，未执行融合或 worktree 删除，未删除任何文件。
- 风险：本次不引入 fallback；如果同编码目标中存在多个当前有效目标，仍按歧义 fail fast。
