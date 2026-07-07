# Execution Log: eDHR Word 导入自动生成工艺路线

BDD: 成功生成路线 -> Given 用户上传 Word 且第一个解析表单为“产品信息”，When 填写批记录名称并执行导入，Then 系统生成批记录表单、启用工艺路线、去除产品信息后的路线工序和工艺批记录路线绑定。

BDD: 缺少产品信息中止 -> Given 用户上传 Word 但解析表单中没有产品信息，When 执行导入，Then 系统报错并回滚批记录表单、路线、路线工序和用途绑定。

BDD: 产品信息不在首位中止 -> Given 用户上传 Word 且产品信息不是第一个解析表单，When 执行导入，Then 系统报错并回滚所有导入落库结果。

BDD: 自动补齐工序主数据 -> Given Word 中包含新的工序名称，When 导入成功，Then 系统自动创建缺失工序主数据并复用已有同名工序。

## Evidence

- RED: `mvn.cmd -pl yudao-module-mes -Dtest=MesProBatchRecordReportServiceImplDbTest test` -> FAIL, expected reason: missing route generation service, new rollback error codes, and route summary fields on import result.
- GREEN: `mvn.cmd -pl yudao-module-mes clean test "-Dtest=MesProBatchRecordReportServiceImplDbTest"` -> PASS, 43 tests / 0 failures / 0 errors.
- REGRESSION: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProBatchRecordReportControllerTest,MesProRouteUseConfigControllerPermissionTest,MesProEdhrBatchExecutionServiceTest,MesProWorkOrderMapperTest,MesProWorkOrderServiceImplTest" test` -> PASS, 75 tests / 0 failures / 0 errors.
- FRONTEND: `pnpm.cmd ts:check` -> FAIL, Node heap out of memory at default 4GB.
- FRONTEND: `$env:NODE_OPTIONS='--max-old-space-size=8192'; pnpm.cmd ts:check` -> PASS.
- CLEANUP: `python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260707-edhr-word-import-route-generation --mode preview` -> READY, keep `task.md` and `execution-log.md`, delete `backend-api-evidence.md`.
- CLEANUP: `python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260707-edhr-word-import-route-generation --mode apply` -> APPLIED, deleted `backend-api-evidence.md`.
