# eDHR 归档业务健康采集开发计划

## Current Stage

当前仅完成 planner/decomposer 文档输出，等待 reviewer approval。不得在 reviewer approval 前修改生产代码、测试代码或 E2E。

## Task Graph

```mermaid
graph TD
    T1["T1 RED contract/test"] --> T2["T2 backend collector"]
    T2 --> T3["T3 frontend/E2E"]
    T3 --> T4["T4 independent verification"]
```

## Subagent Ownership

- planner/decomposer: 本轮只写 `doc/tasks/20260528-edhr-archive-business-health/*`。
- reviewer: 审查 PRD、dev-plan、test-plan，确认模块边界和验收口径。
- backend worker: 执行 T1、T2，只在 reviewer 批准后写测试和生产代码。
- frontend/E2E worker: 执行 T3，只在 T2 GREEN 后写前端静态/E2E 测试或必要前端适配。
- independent verifier: 执行 T4，独立跑回归和真实用户路径，不修代码。

## Branch and Commit Hygiene

- 当前后端 worktree 已有前置 `20260528-edhr-storage-retention-gate` 未提交改动，本任务后续暂存和提交必须精确排除这些文件。
- 后续如需提交，只能提交本任务直接产生的文件。
- 若需要前后端成对改动，必须在后端和 `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3` 前端 worktree 使用同名分支或同名独立 worktree，并分别提交。
- 任一阶段发现无法区分本任务改动和前置未提交改动，必须停止并报告，不能混合提交。

## Design Boundary

- 首选实现位置: MES 模块中新增 collector，实现 `RuntimeOpsBusinessHealthCollector` 并由 Spring 注入运行控制台聚合服务。
- 禁止方案: 在 infra 模块直接依赖 MES 表结构或 import MES mapper，除非 reviewer 明确批准新的模块依赖设计。
- 禁止耦合: collector 不得 import 或调用 `FileService` retention API、`StorageRetentionEvidence`、`StorageRetentionPolicy`、S3 retention API 或前置 verifier。
- 只读数据源: `mes_pro_batch_record_execution_archive` 与 `mes_pro_batch_record_execution_archive_event`。

## T1 RED Contract/Test

- objective: 先用失败测试固定 `edhr-archive-integrity` 的 contract、只读边界、metadata 规则和前端真实可见性。
- dependencies: reviewer approval。
- owner_agent: backend worker。
- write_scope:
  - `yudao-module-mes/src/test/java/**/MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest.java`
  - `yudao-module-infra/src/test/java/**/RuntimeBusinessHealthServiceImplTest.java` 或等价 Spring collector integration test
  - `script/tests/test_edhr_archive_business_health_contract.py`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\tests\e2e\runtime-control-edhr-archive-health-static.spec.js`
  - `doc/tasks/20260528-edhr-archive-business-health/execution-log.md`
- acceptance_ids: AC-01, AC-02, AC-03, AC-04, AC-05, AC-06, AC-08, AC-09, AC-11, AC-12。
- planned RED commands:
  - `mvn -pl yudao-module-mes -Dtest=MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest test`
  - `mvn -pl yudao-module-infra -Dtest=RuntimeBusinessHealthServiceImplTest test`
  - `$env:PYTHONUTF8='1'; python -X utf8 -m pytest script\tests\test_edhr_archive_business_health_contract.py -q`
  - `node tests\e2e\runtime-control-edhr-archive-health-static.spec.js`
- expected RED reasons:
  - `edhr-archive-integrity` collector class does not exist.
  - Separate `ARCHIVE_SEAL` seal evidence validation and storageRetention source-event validation do not exist.
  - static contract cannot find read-only collector and no-import boundary.
  - frontend static check cannot prove the business health panel or E2E script asserts `edhr-archive-integrity` visibility.
- done_definition: RED failures are from missing expected behavior only, not build environment breakage.

## T2 Backend Collector

- objective: Implement the read-only eDHR archive integrity collector and make it visible through `GET /infra/runtime-control/business-health`.
- dependencies: T1 RED approved。
- owner_agent: backend worker。
- likely_write_scope:
  - `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/batchrecord/**`
  - `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/mysql/pro/batchrecord/**`
  - `yudao-module-mes/src/test/java/cn/iocoder/yudao/module/mes/service/pro/batchrecord/**`
  - `yudao-module-infra/src/test/java/cn/iocoder/yudao/module/infra/service/runtimecontrol/**` only if needed for collector integration contract
  - `doc/tasks/20260528-edhr-archive-business-health/execution-log.md`
- implementation_notes:
  - Add a `RuntimeOpsBusinessHealthCollector` bean with code `edhr-archive-integrity`.
  - Query SEALED and FAILED archives with tenant-aware read-only mapper calls.
  - Fetch `ARCHIVE_SEAL` event per SEALED archive only to prove seal evidence exists; do not require `ARCHIVE_SEAL.metadataJson.storageRetention`.
  - Fetch the latest or corresponding append-only archive event whose `metadataJson` contains `storageRetention`; current known source is `GENERATE_SUCCESS.metadataJson`.
  - Parse the storageRetention source event `metadataJson` as JSON and validate `storageRetention` fields.
  - Return `PASS`, `WARN` or `BLOCKED` using `RuntimeOpsInspectionStatus`.
  - `RuntimeOpsBusinessHealthCheckResult` currently only has `pass(...)` and `blocked(...)` factories; worker must directly construct a WARN result or add a small explicit WARN factory instead of assuming `warn(...)` exists.
  - Test class naming for T1/T2 must stay `MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest`; do not introduce alternate collector test class names.
  - Mark service/collector transaction as read-only where applicable.
  - Do not catch exceptions and return PASS; convert query/parse failures to `BLOCKED` with specific reason.
- planned GREEN commands:
  - `mvn -pl yudao-module-mes -Dtest=MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest test`
  - `mvn -pl yudao-module-infra -Dtest=RuntimeBusinessHealthServiceImplTest test`
  - `$env:PYTHONUTF8='1'; python -X utf8 -m pytest script\tests\test_edhr_archive_business_health_contract.py -q`
- done_definition: backend tests and static contract pass; API returns the new item in a current-code runtime; no FileService retention API coupling appears in collector code.

## T3 Frontend/E2E

- objective: Prove the item is visible through the existing runtime-control frontend route and real user path.
- dependencies: T2 GREEN。
- owner_agent: frontend/E2E worker。
- write_scope:
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\tests\e2e\runtime-control-edhr-archive-health-static.spec.js`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\tests\e2e\runtime-control-edhr-archive-health.e2e.js`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\src\views\infra\runtime-control\**` only if existing generic panel cannot display the item
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\src\api\infra\runtimeControl\**` only if type contract requires it
  - backend task `execution-log.md` and `test-report.md` evidence updates
- e2e_prereqs:
  - frontend current-code dev server at `http://localhost:8081`
  - current-code backend service reachable through frontend proxy for `/admin-api/infra/runtime-control/business-health`
  - test tenant account with `infra:runtime-control:query`
  - test tenant eDHR archive data, or a real user-path data setup approved for test tenant only
- planned commands:
  - `node tests\e2e\runtime-control-edhr-archive-health-static.spec.js`
  - `$env:RUNTIME_CONTROL_E2E_BASE_URL='http://localhost:8081'; node tests\e2e\runtime-control-edhr-archive-health.e2e.js`
- blocked_rule: If frontend or backend service is unavailable, or test tenant credentials/data are unavailable, T3 is `BLOCKED`; do not replace final E2E with API-only verification.
- done_definition: Playwright logs into test tenant, opens `/infra/monitors/runtime-control`, observes `/admin-api/infra/runtime-control/business-health`, and sees `eDHR 归档完整性` in the rendered table.

## T4 Independent Verification

- objective: Independently verify acceptance criteria, regression gates, no-coupling boundary, E2E proof, and scoped git hygiene.
- dependencies: T3 complete or explicitly BLOCKED by missing real E2E prerequisites。
- owner_agent: independent verifier。
- write_scope:
  - `doc/tasks/20260528-edhr-archive-business-health/test-report.md`
  - `doc/tasks/20260528-edhr-archive-business-health/execution-log.md`
  - `doc/tasks/20260528-edhr-archive-business-health/task.md`
  - `doc/tasks/20260528-edhr-archive-business-health/task-state.json`
- planned REGRESSION commands:
  - `mvn -pl yudao-module-mes -Dtest=MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest,MesProBatchRecordExecutionArchiveServiceImplTest,MesProBatchRecordExecutionArchiveContractTest test`
  - `mvn -pl yudao-module-infra -Dtest=RuntimeBusinessHealthServiceImplTest,RuntimeControlCanonicalContractTest test`
  - `$env:PYTHONUTF8='1'; python -X utf8 -m pytest script\tests\test_edhr_archive_business_health_contract.py -q`
  - `node tests\e2e\runtime-control-edhr-archive-health-static.spec.js`
  - `$env:RUNTIME_CONTROL_E2E_BASE_URL='http://localhost:8081'; node tests\e2e\runtime-control-edhr-archive-health.e2e.js`
  - `git diff --check`
- additional_checks:
  - Search collector implementation for forbidden imports: `FileService`, `StorageRetentionEvidence`, `StorageRetentionPolicy`, S3 retention client APIs.
  - Confirm all collector DB interactions are select/read-only.
  - Confirm `git status --short` can isolate this task from the previous storage-retention dirty files.
  - Run task-closeout-cleanup preview before completion.
- done_definition: All non-blocked gates pass; real E2E evidence exists or task is explicitly BLOCKED with missing prerequisite and impact; no unrelated files staged or committed.

## Milestone Status

- T1 RED contract/test: pending reviewer approval.
- T2 backend collector: pending T1.
- T3 frontend/E2E: pending T2.
- T4 independent verification: pending T3.
