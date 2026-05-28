# eDHR 归档业务健康采集测试计划

## Purpose and Scope

本测试计划定义 `edhr-archive-integrity` 健康项的 BDD 场景、strict TDD 命令、真实用户路径 E2E、回归验证和阻塞规则。当前 planner pass 只规划，不运行测试。

## Evidence Reviewed

- PRD: `doc/tasks/20260528-edhr-archive-business-health/prd.md`
- Dev plan: `doc/tasks/20260528-edhr-archive-business-health/dev-plan.md`
- runtime-control backend collector SPI and business health API。
- runtime-control frontend route `/infra/monitors/runtime-control`。
- MES eDHR archive and archive event data objects。
- 前置 storage-retention task-state and test-report。

## Event Responsibility Acceptance

- `ARCHIVE_SEAL` event: required for each evaluated SEALED archive and proves seal evidence only; its `metadataJson` may be null.
- `storageRetention` source event: required separately to prove storage evidence has been persisted in append-only event metadata. The source is the latest or corresponding archive event whose `metadata_json` contains `storageRetention`; the current known source is `GENERATE_SUCCESS.metadataJson`.
- Tests must not require `ARCHIVE_SEAL.metadataJson.storageRetention`, and must fail if implementation treats a storageRetention metadata event as a substitute for the seal event.

## BDD Scenarios

### BDD-01: 健康项通过运行控制台可见

Given 测试租户用户拥有 `infra:runtime-control:query` 权限  
When 用户登录 `http://localhost:8081` 并打开 `/infra/monitors/runtime-control`  
Then 页面调用 `/admin-api/infra/runtime-control/business-health`，业务健康表格展示 `eDHR 归档完整性`，且响应 items 包含 code `edhr-archive-integrity`。

### BDD-02: SEALED 归档缺少 seal 事件时阻断

Given 当前测试租户存在 `archive_status=SEALED` 的 eDHR 归档  
And 该归档没有对应 `ARCHIVE_SEAL` 事件  
When 运行业务健康采集  
Then `edhr-archive-integrity` 返回 `BLOCKED`，原因包含缺失 seal 事件数量和 archiveId 摘要。

### BDD-03: SEALED 归档缺少 storageRetention metadata 时阻断

Given 当前测试租户存在 SEALED eDHR 归档和 `ARCHIVE_SEAL` 事件  
And 同一归档最新或对应的 append-only storageRetention source event 没有 `metadata_json.storageRetention`，或 storageRetention 缺少必需字段  
When 运行业务健康采集  
Then `edhr-archive-integrity` 返回 `BLOCKED`，原因包含缺失事件职责或字段名，不能把 checksum-only 当作通过证据，且不能要求 `ARCHIVE_SEAL.metadataJson.storageRetention`。

### BDD-04: storageRetention 与归档主记录不一致时阻断

Given 当前测试租户存在 SEALED eDHR 归档、`ARCHIVE_SEAL` 事件和包含 storageRetention 的 append-only metadata 事件  
And `storageRetention.fileId` 或 `storageRetention.sha256` 与归档主记录不一致  
When 运行业务健康采集  
Then `edhr-archive-integrity` 返回 `BLOCKED`，原因指出不一致字段。

### BDD-05: seal event 与 storageRetention metadata 职责分离

Given 当前测试租户存在 SEALED eDHR 归档  
And 该归档存在 `ARCHIVE_SEAL` 事件且其 `metadataJson` 为 null  
And 同一归档最新或对应的 `GENERATE_SUCCESS.metadataJson` 包含合法 `storageRetention`  
When 运行业务健康采集  
Then `edhr-archive-integrity` 不因 `ARCHIVE_SEAL.metadataJson` 为 null 而 BLOCKED，并使用包含 storageRetention 的 append-only 事件作为存储证据来源。

### BDD-06: 存在失败归档时给出警告

Given 当前测试租户 SEALED 归档完整性全部通过  
And 存在 `archive_status=FAILED` 的 eDHR 归档  
When 运行业务健康采集  
Then `edhr-archive-integrity` 返回 `WARN`，证据或原因包含 failed count 和最近失败摘要。

### BDD-07: DB 或扫描前置条件缺失时 fail-fast

Given collector 所需 mapper 未注入、DB 查询失败、JSON 解析失败或扫描无法证明覆盖所有 SEALED 归档  
When 运行业务健康采集  
Then `edhr-archive-integrity` 返回 `BLOCKED`，不能返回 PASS、隐藏该项或 silent skip。

## Test Data

- Unit/integration tests: 使用 H2 或项目既有测试 DB 表结构插入当前测试用例专用归档和事件数据。
- E2E positive path: 使用测试租户真实账号，优先使用测试租户中已有真实 eDHR 归档数据；如缺数据，必须通过真实用户路径在测试租户创建，不得写芋道源码租户。
- E2E negative path: 缺 seal 事件、metadata 损坏等异常数据如果没有已批准的测试租户数据准备路径，则对应 E2E 标记 BLOCKED，不得直接改生产或芋道源码租户数据。
- API usage: Playwright E2E 可以读取 API 响应用作最终断言，但不能以 API-only 替代浏览器真实路径。

## RED Commands

### RED-01 Backend Collector Behavior

```powershell
mvn -pl yudao-module-mes -Dtest=MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest test
```

Expected failure: collector class and validation behavior missing; tests fail on absent `edhr-archive-integrity` implementation.
Test naming requirement: the backend collector test class must be `MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest`; do not introduce alternate collector test class names.

### RED-02 Runtime Health Integration

```powershell
mvn -pl yudao-module-infra -Dtest=RuntimeBusinessHealthServiceImplTest test
```

Expected failure after adding RED assertion: runtime business health aggregation does not yet prove the new collector item is exposed or failure-safe.

### RED-03 Static No-Coupling Contract

```powershell
$env:PYTHONUTF8='1'
python -X utf8 -m pytest script\tests\test_edhr_archive_business_health_contract.py -q
```

Expected failure: static contract cannot find a read-only eDHR archive business health collector and no-import guard for FileService retention APIs.

### RED-04 Frontend Static Contract

```powershell
node tests\e2e\runtime-control-edhr-archive-health-static.spec.js
```

Expected failure: E2E/static contract for `edhr-archive-integrity` visible row does not exist yet.

## GREEN Commands

### GREEN-01 Backend Collector Behavior

```powershell
mvn -pl yudao-module-mes -Dtest=MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest test
```

Expected pass: PASS, WARN, BLOCKED cases are covered for sealed archives, failed archives, missing storageRetention source metadata, inconsistent metadata, query failure, empty archive data, and the case where `ARCHIVE_SEAL.metadataJson` is null but `GENERATE_SUCCESS.metadataJson.storageRetention` is valid.

Implementation note: `RuntimeOpsBusinessHealthCheckResult` currently exposes only `pass(...)` and `blocked(...)`; WARN cases must use direct construction or an explicit factory added by the worker.

### GREEN-02 Runtime Health Integration

```powershell
mvn -pl yudao-module-infra -Dtest=RuntimeBusinessHealthServiceImplTest test
```

Expected pass: runtime business health aggregation keeps existing required items and exposes collector results without swallowing collector failures.

### GREEN-03 Static Contract

```powershell
$env:PYTHONUTF8='1'
python -X utf8 -m pytest script\tests\test_edhr_archive_business_health_contract.py -q
```

Expected pass: collector exists, code `edhr-archive-integrity` exists, implementation is read-only, no forbidden FileService retention API imports are present, and no storage-retention task files are required for the collector contract.

### GREEN-04 Frontend Static Contract

```powershell
node tests\e2e\runtime-control-edhr-archive-health-static.spec.js
```

Expected pass: frontend business health panel and E2E script assert `edhr-archive-integrity` visibility through the runtime-control route.

## E2E Real User Path

### Prerequisites

- 当前代码后端服务运行并可处理 `/admin-api/infra/runtime-control/business-health`。
- 前端 dev server 运行在 `http://localhost:8081`。
- 测试租户账号可登录，并有运行控制台查询权限。
- E2E 不得写芋道源码租户；如需要创建 eDHR 数据，只能在测试租户通过真实用户路径完成。

### Command

```powershell
$env:RUNTIME_CONTROL_E2E_BASE_URL='http://localhost:8081'
node tests\e2e\runtime-control-edhr-archive-health.e2e.js
```

### Browser Steps

1. 打开 `http://localhost:8081/login?redirect=/infra/monitors/runtime-control`。
2. 使用测试租户账号登录。
3. 导航到 `/infra/monitors/runtime-control`。
4. 等待页面标题 `运行控制台` 和业务健康表格出现。
5. 等待 `/admin-api/infra/runtime-control/business-health` 响应。
6. 断言响应 `items` 包含 `edhr-archive-integrity`。
7. 断言页面表格显示 `eDHR 归档完整性`。
8. 断言脚本未向运行控制台写接口发送非 GET 请求。

### BLOCKED Rule

如果 `localhost:8081`、当前代码后端服务、测试租户账号、权限或真实测试数据不可用，E2E 必须记录 `BLOCKED` 和具体缺失前置条件。不得改用 API-only、mock 数据、固定前端假内容或芋道源码租户写入来替代最终 E2E。

## REGRESSION Commands

```powershell
mvn -pl yudao-module-mes -Dtest=MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest,MesProBatchRecordExecutionArchiveServiceImplTest,MesProBatchRecordExecutionArchiveContractTest test
```

```powershell
mvn -pl yudao-module-infra -Dtest=RuntimeBusinessHealthServiceImplTest,RuntimeControlCanonicalContractTest test
```

```powershell
$env:PYTHONUTF8='1'
python -X utf8 -m pytest script\tests\test_edhr_archive_business_health_contract.py -q
```

```powershell
node tests\e2e\runtime-control-edhr-archive-health-static.spec.js
```

```powershell
$env:RUNTIME_CONTROL_E2E_BASE_URL='http://localhost:8081'
node tests\e2e\runtime-control-edhr-archive-health.e2e.js
```

```powershell
git diff --check
```

## Evidence Template

- `BDD: <scenario name> -> Given/When/Then`
- `RED: <command> -> FAIL, <expected reason>`
- `GREEN: <command> -> PASS`
- `REGRESSION: <command> -> PASS`
- `BLOCKED: <command or gate> -> missing <exact prerequisite>, impact <impact>`

## Test Blockers

- reviewer 未批准计划。
- 当前代码后端服务不可用。
- `http://localhost:8081` 前端不可用。
- 测试租户账号、权限或 eDHR 真实路径不可用。
- 不能安全准备负向 E2E 数据时，对应负向 E2E BLOCKED；unit/integration 仍必须覆盖负向行为。
- 无法隔离本任务改动与前置 storage-retention 未提交改动。
