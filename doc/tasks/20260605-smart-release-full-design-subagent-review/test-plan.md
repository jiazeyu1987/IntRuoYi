# Smart Release 长期方案测试计划

## 目的与范围

本测试计划为后续实现任务提供 BDD、RED/GREEN/REGRESSION 和独立验收矩阵。它不声称当前仓库已经实现测试，也不允许通过 fallback、mock success、静默降级、接口绕过真实路径或默认成功值放行。

## 通用证据模板

- BDD evidence: `BDD: <scenario> -> Given ... When ... Then ...`
- RED evidence: `RED: <command or review step> -> FAIL, <expected reason>`
- GREEN evidence: `GREEN: <command or review step> -> PASS`
- REGRESSION evidence: `REGRESSION: <command or review step> -> PASS`
- E2E evidence: Playwright 视频/trace、截图、操作日志、真实测试租户账号、目标环境、operationId、packageId、manifest checksum。
- Blocker evidence: 缺少真实测试租户、target config、离线基础镜像、schema/data/resource 测试数据、只读探测授权时记录 blocker，不得 mock 成功。

## BDD 场景映射

| PRD BDD | Test case |
|---|---|
| BDD-S01 未变化组件复用产物 | TC-SR-03 |
| BDD-S02 基础镜像必须离线可校验 | TC-SR-05 |
| BDD-S03 schema 变化缺 migration | TC-SR-02, TC-SR-06 |
| BDD-S04 required-data 未声明归属 | TC-SR-02, TC-SR-07 |
| BDD-S05 资源引用新增但 delta 未验证 | TC-SR-08, TC-SR-11 |
| BDD-S06 目标环境不匹配 | TC-SR-11 |
| BDD-S07 数据库幂等执行 | TC-SR-06 |
| BDD-S08 禁止覆盖目标业务数据 | TC-SR-07 |
| BDD-S09 大文件增量 | TC-SR-09, TC-SR-10 |
| BDD-S10 恢复校验 | TC-SR-14 |
| BDD-S11 Subagent Driven 实施 | TC-SR-17 |

## 测试用例

### TC-SR-01

- test_case_id: TC-SR-01
- mapped_task_ids: [SR-D01]
- mapped_acceptance_ids: [AC-01, AC-05, AC-12, AC-17, AC-24, AC-26, AC-30]
- environment or setup: Manifest validator 单元测试；fixtures 覆盖缺 artifact key 字段、未声明文件、声明文件缺失、sha256 mismatch、IPv4/endpoint/secret/token、本地绝对临时路径、legacy v0 package。
- steps:
  - Given Manifest fixture 缺少 `sourceHash`、`dependencyClosureHash`、`buildToolchainHash`、`environmentIndependentBuildArgsHash` 或 `buildCacheKey`
  - When 执行 Manifest validation
  - Then validator 返回失败并包含 errorCode、scope、impact、nextStep
  - Given 包目录存在未声明文件或 legacy v0 冒充 v1
  - When 执行 package validation
  - Then validation 失败，legacy 只进入 legacy adapter 分流
- expected_result: 所有 v1 必填字段、包内文件完整性、禁止项扫描、v0/v1 分流均被强校验；失败报告字段完整。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=SmartReleaseManifestValidatorTest test` -> FAIL, validator 尚未拒绝缺字段/secret/legacy fixture
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=SmartReleaseManifestValidatorTest,SmartReleasePackageValidatorTest test` -> PASS

### TC-SR-02

- test_case_id: TC-SR-02
- mapped_task_ids: [SR-D02, SR-D04]
- mapped_acceptance_ids: [AC-06, AC-07, AC-09, AC-12, AC-25]
- environment or setup: build-release intake 测试 profile；baseline manifest fixture；local schema/data/resource 变化 fixtures；report-only 和 blocking 两种模式。
- steps:
  - Given local schema 比 baseline 多字段但无 migration
  - When release-intake 以 report-only 运行
  - Then 输出 `schema-change-report.json` 和 `intake-result.json`，包含 `mode=report-only`、`changesBuildExitCode=false`、`INTAKE_SCHEMA_DRIFT_UNDECLARED`
  - Given 同一输入切换到 blocking
  - When release-intake 运行
  - Then build-release 停止生成可部署包
  - Given required-data 不在 registry 或 resource reference 缺必要字段
  - When blocking intake 运行
  - Then 输出对应 blocker 并停止
- expected_result: 六个 intake 必需输出齐全；report-only 不代表 gate passed；blocking 对同一 blocker 改变结果。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=ReleaseIntakeModeTest test` -> FAIL, report-only/blocking 行为尚不区分
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=ReleaseIntakeOutputContractTest,ReleaseIntakeBlockingTest test` -> PASS

### TC-SR-03

- test_case_id: TC-SR-03
- mapped_task_ids: [SR-D03]
- mapped_acceptance_ids: [AC-01, AC-02, AC-03, AC-24, AC-30]
- environment or setup: artifact cache integration fixture；baseline manifest 已验证；仅 Website 源码变化；命令执行器需记录实际命令 ledger。
- steps:
  - Given backend 和管理前端 source/dependency/toolchain/build args 均未变化且 cache hit
  - When 执行 `build-release smart-release`
  - Then 后端和管理前端 build decision 为 `reuse`
  - And Website decision 为 `build`
  - And command ledger 不包含 `mvn package`、backend image build、管理前端 build
- expected_result: 未变化组件复用不可变 artifact cache；Manifest 和 `build-decisions.json` 记录完整 cache key 与 digest/sha256/size。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=SmartBuildReuseDecisionTest test` -> FAIL, Website-only change 仍触发无关构建
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=SmartBuildReuseDecisionTest,BuildDecisionManifestBindingTest test` -> PASS

### TC-SR-04

- test_case_id: TC-SR-04
- mapped_task_ids: [SR-D03]
- mapped_acceptance_ids: [AC-03, AC-24, AC-30]
- environment or setup: artifact cache fixture 覆盖 HIT、MISS、DIGEST_MISMATCH、MUTATED；smart-release 显式模式。
- steps:
  - Given manifest 决定复用 backend image tar
  - When artifact cache 返回 MISS
  - Then package-builder 返回 `ARTIFACT_CACHE_MISS`
  - And 不执行 Maven、Docker build 或 full-release
  - Given cache digest 不匹配或同 digest 路径内容变化
  - When artifact verify 运行
  - Then 返回失败并包含 impact 和 nextStep
- expected_result: `smart-release` cache miss/digest mismatch fail fast，不自动切换 full-release，不重新计算后接受新 digest。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=ArtifactCacheFailFastTest test` -> FAIL, cache miss 仍触发 build fallback
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=ArtifactCacheResolveMatrixTest test` -> PASS

### TC-SR-05

- test_case_id: TC-SR-05
- mapped_task_ids: [SR-D03]
- mapped_acceptance_ids: [AC-04, AC-24, AC-30]
- environment or setup: 普通 build-release 离线网络或 CI deny-network 环境；backend runtime base image tar、tar sha256、image digest、version fixtures；命令 ledger 扫描外网命令。
- steps:
  - Given 普通发布包构建需要 backend runtime base image 且离线 tar 缺失
  - When build-release 校验基础镜像输入
  - Then 构建失败并输出缺失前置条件
  - Given 离线 tar、tar sha256、image digest、version 齐全且匹配
  - When build-release 运行
  - Then 只加载和校验受控制品，不出现 `docker pull`、`apt-get` 或构建 `Dockerfile.backend-base`
- expected_result: 普通发布不访问外网；基础镜像缺失或 digest 不匹配失败，不 fallback 到外网重建。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=BaseImageOfflineContractTest test` -> FAIL, 缺 tar 时仍尝试外网或默认成功
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=BaseImageOfflineContractTest,BuildCommandLedgerForbiddenCommandTest test` -> PASS

### TC-SR-06

- test_case_id: TC-SR-06
- mapped_task_ids: [SR-D04, SR-D08]
- mapped_acceptance_ids: [AC-07, AC-08, AC-20, AC-21, AC-22, AC-24]
- environment or setup: 本地测试数据库或专用测试租户数据库；`release_schema_history` fixture；migration SQL、rollback SQL、precheckSql、verifySql fixtures。
- steps:
  - Given 目标 history 已存在 version A 且 checksum 一致
  - When deploy executor 处理同一 migration
  - Then 记录 `already_applied` 并执行 verifySql
  - Given 同 version checksum 改变
  - When deploy-precheck 运行
  - Then 输出 `MIGRATION_CHECKSUM_CHANGED` 并阻断
  - Given rollbackPlan 缺 schema rollback 或 irreversible 标记
  - When deploy-precheck 运行
  - Then 阻断部署
  - Given rollback 已执行
  - When rollback verify 运行
  - Then schema/data readback 失败时状态为 `rollback_not_verified`
- expected_result: schema migration 有 checksum/history/幂等/readback/rollback 证据；不可逆或缺恢复证据不放行。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=SchemaMigrationHistoryTest test` -> FAIL, checksum 冲突未阻断
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=SchemaMigrationHistoryTest,SchemaRollbackVerifyTest test` -> PASS

### TC-SR-07

- test_case_id: TC-SR-07
- mapped_task_ids: [SR-D04]
- mapped_acceptance_ids: [AC-09, AC-10, AC-11, AC-20, AC-24, AC-30]
- environment or setup: data ownership registry fixtures；目标测试租户数据；自然键冲突、跨环境主键、forbidden fields、owned fields fixtures。
- steps:
  - Given required-data 缺 registry entry 或缺 naturalKey/tenantScope/ownedFields/verifySql
  - When build-release intake 或 deploy-precheck 运行
  - Then 输出 `INTAKE_DATA_UNOWNED` 或 registry 错误并阻断
  - Given required-data 试图按跨环境主键覆盖
  - When precheck 运行
  - Then precheck 失败
  - Given SQL 或 structured data 写 forbiddenOverwriteFields、审批结果、业务状态、用户上传字段或目标文件 URL
  - When executor precheck 运行
  - Then 阻断且目标数据保持不变
- expected_result: required-data 只能按 naturalKey 和 tenantScope 写 ownedFields；forbidden 字段执行前后 hash 不变。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=RequiredDataRegistryTest test` -> FAIL, forbidden 字段仍可写
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=RequiredDataRegistryTest,RequiredDataNaturalKeyTest test` -> PASS

### TC-SR-08

- test_case_id: TC-SR-08
- mapped_task_ids: [SR-D01, SR-D05, SR-D06]
- mapped_acceptance_ids: [AC-12, AC-13, AC-19, AC-24]
- environment or setup: resource-reference-manifest fixtures；target resource history fixtures；`requiresResourceDeltaProof=true`。
- steps:
  - Given 新增资源引用缺 `resource-reference-manifest.json`
  - When Manifest validation 运行
  - Then validation 失败
  - Given 引用记录缺 table/column/business key/tenant/fileConfig/storageProfile/bucket/objectKey/size/sha256/domain 任一必要字段
  - When Manifest validation 运行
  - Then validation 失败
  - Given Manifest 要求 resource delta proof 但目标历史中 delta 不是 `completed_verified`
  - When deploy-precheck 运行
  - Then 输出 `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED` 并阻断远程变更
- expected_result: 资源引用和 delta proof 在构建/部署前被阻断，不通过自动上传或 URL 改写补齐。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=ResourceReferenceManifestValidationTest test` -> FAIL, 缺字段仍通过
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=ResourceReferenceManifestValidationTest,DeployResourceDeltaProofTest test` -> PASS

### TC-SR-09

- test_case_id: TC-SR-09
- mapped_task_ids: [SR-D05]
- mapped_acceptance_ids: [AC-14, AC-16, AC-20, AC-24, AC-30]
- environment or setup: 专用 MinIO/NAS 测试 bucket 或本地 disposable object store；resource-index fixture 含 10000 个对象，其中 9997 个匹配、3 个新增；命令 ledger 禁止全桶 mirror 和 delete。
- steps:
  - Given target resource-index 已覆盖 10000 个对象且本次只新增 3 个对象
  - When resource-delta-service 生成计划
  - Then `copyObjects=3`，其余为 `verifyOnlyObjects`
  - When 执行 delta
  - Then 只复制 3 个新增对象并记录 size/sha256 校验通过
  - Given 源 DB 不再引用旧对象
  - When 生成 delta
  - Then 记录 tombstone/orphaned，不执行物理删除
- expected_result: 大文件日常发布不全量 hash、全量复制、全量下载或物理删除对象。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=ResourceDeltaLargeIndexTest test` -> FAIL, 10000 对象场景仍计划全量 mirror
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=ResourceDeltaLargeIndexTest,ResourceDeltaTombstoneTest test` -> PASS

### TC-SR-10

- test_case_id: TC-SR-10
- mapped_task_ids: [SR-D05]
- mapped_acceptance_ids: [AC-15, AC-16, AC-24, AC-30]
- environment or setup: resource-index fixtures：源和目标存在相同 objectKey 但 sha256 不同；无 replace policy；MinIO delete/upload command ledger。
- steps:
  - Given 源 snapshot 和目标 index 中 `bucket/objectKey` 相同但 sha256 不同
  - When resource-delta-service 生成计划
  - Then 对象进入 `conflictObjects`，delta 状态为 `conflict`
  - And 不调用 overwrite、upload fallback 或 delete
- expected_result: 同 key 不同内容 fail fast，目标对象保持不变；删除只记录 tombstone。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=ResourceDeltaConflictTest test` -> FAIL, 同 key 不同 sha256 被覆盖
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=ResourceDeltaConflictTest,ResourceDeltaNoPhysicalDeleteTest test` -> PASS

### TC-SR-11

- test_case_id: TC-SR-11
- mapped_task_ids: [SR-D06]
- mapped_acceptance_ids: [AC-13, AC-17, AC-18, AC-19, AC-21, AC-24, AC-25, AC-30]
- environment or setup: target config fixtures 覆盖缺失、不支持 schemaVersion、environment mismatch、storage/docker profile mismatch、artifact cache 不可达；远程写操作使用命令 ledger 和目标 sentinel readback 证明未变更。
- steps:
  - Given Manifest 只允许 `test`，操作者选择 `backup`
  - When deploy-precheck blocking 运行
  - Then 输出 `DEPLOY_TARGET_REQUIREMENT_MISMATCH` 且无 scp/docker/SQL/MinIO 写操作
  - Given target config 缺失或 profile 不匹配
  - When deploy-precheck 运行
  - Then 在远程变更前阻断
  - Given manifest checksum、artifact sha256、schema/data history、resource delta proof、rollbackPlan 任一 gate 失败
  - When deploy-precheck 运行
  - Then 返回 failed，包含 errorCode、scope、impact、nextStep
- expected_result: deploy-precheck 只接受 `test`、`prod`、`backup` 逻辑环境，并在任何远程写操作前阻断风险。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=DeployPrecheckBlockingGateTest test` -> FAIL, failed precheck 仍生成远程写命令
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=DeployPrecheckBlockingGateTest,TargetConfigCompatibilityTest test` -> PASS

### TC-SR-12

- test_case_id: TC-SR-12
- mapped_task_ids: [SR-D07, SR-D10]
- mapped_acceptance_ids: [AC-20, AC-23, AC-24, AC-26, AC-30]
- environment or setup: Manifest Executor integration tests；passed/failed precheck fixtures；legacy v0 package fixtures；OperationEvidence JSON schema。
- steps:
  - Given executor request 未绑定 passed precheck
  - When Manifest Executor 启动
  - Then 返回 `EXECUTOR_PRECHECK_NOT_PASSED`
  - Given passed precheck 和 Manifest deploymentPlan
  - When executor 执行每个 step
  - Then 每步写入 OperationEvidence
  - Given legacy v0 包进入 v1-only path
  - When executor 校验 package type
  - Then fail fast，不标记为 Manifest v1 通过
- expected_result: Executor 不自行决定发布内容；OperationEvidence 完整；legacy v0 不被视为 v1 成功。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=ManifestExecutorEvidenceTest test` -> FAIL, 缺 evidence 或 failed precheck 仍执行
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=ManifestExecutorEvidenceTest,LegacyPackageRoutingTest test` -> PASS

### TC-SR-13

- test_case_id: TC-SR-13
- mapped_task_ids: [SR-D08, SR-D09]
- mapped_acceptance_ids: [AC-20, AC-23, AC-24, AC-28]
- environment or setup: 本地前端入口 `http://localhost:8081`；真实测试租户 `测试租户/aoteman`；后端、前端、Website、schema/data/resource readback 可访问；Playwright trace 开启。
- steps:
  - Given deploy executor 完成但 Website readback 或资源 readback 失败
  - When post-verify 运行
  - Then release 状态为 `deployed_not_verified`
  - And Runtime Control 禁用 mark-tested
  - Given post-verify 涉及前端或 Runtime Control 用户路径
  - When 验收执行
  - Then 必须使用 Playwright 登录真实测试租户并走真实页面，不使用接口绕过
- expected_result: post-verify 失败不能 mark-tested；真实用户路径证据完整。
- evidence:
  - RED: `pnpm --dir D:/ProjectPackage/Int/IntRuoyi/yudao-ui-admin-vue3 exec playwright test tests/e2e/runtime-control-post-verify.spec.ts --project=chromium` -> FAIL, verify failed 仍允许 mark-tested
  - GREEN: 同命令 -> PASS
  - REGRESSION: `pnpm --dir D:/ProjectPackage/Int/IntRuoyi/yudao-ui-admin-vue3 exec playwright test tests/e2e/runtime-control-smart-release.spec.ts --project=chromium` -> PASS

### TC-SR-14

- test_case_id: TC-SR-14
- mapped_task_ids: [SR-D08, SR-D04, SR-D05]
- mapped_acceptance_ids: [AC-21, AC-22, AC-24]
- environment or setup: rollback integration fixtures；上一应用 image digest/slot、schema rollback SQL 或 irreversible 标记、required-data compensation、resource snapshot/delta proof；DB/resource readback enabled。
- steps:
  - Given rollbackPlan 缺少上一 image digest、schema rollback/irreversible、data compensation 或 resource proof
  - When deploy-precheck 运行
  - Then 阻断部署
  - Given rollback 执行完成
  - When rollback verify 运行
  - Then 应用 digest、schema/data readback、资源引用 readback 任一失败时状态为 `rollback_not_verified`
- expected_result: rollback/restore 成功必须由应用、数据库、required-data、资源四类证据共同证明。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=RollbackRestoreVerifyTest test` -> FAIL, rollback readback 失败仍标成功
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=RollbackRestoreVerifyTest,RollbackPlanPrecheckTest test` -> PASS

### TC-SR-15

- test_case_id: TC-SR-15
- mapped_task_ids: [SR-D09]
- mapped_acceptance_ids: [AC-23, AC-24, AC-25, AC-28]
- environment or setup: Runtime Control 前后端集成环境；真实测试租户登录；包含 report-only、blocking failed、executing、deployed_not_verified、verified、rollback_not_verified 状态 fixtures 或真实 operation records。
- steps:
  - Given release-intake 或 deploy-precheck 结果为 report-only
  - When 用户打开 Runtime Control
  - Then UI 显示 `mode=report-only` 和未放行 blocker，不显示 gate passed
  - Given OperationEvidence 缺失或错误
  - When UI 状态机加载 operation
  - Then 不允许显示成功
  - Given blocking/precheck/verify/rollback 有 errorCode
  - When 用户查看详情
  - Then 显示 scope、impact、nextStep
- expected_result: Runtime Control 展示真实状态和证据，不能通过 UI 人工制造成功状态。
- evidence:
  - RED: `pnpm --dir D:/ProjectPackage/Int/IntRuoyi/yudao-ui-admin-vue3 exec playwright test tests/e2e/runtime-control-state-machine.spec.ts --project=chromium` -> FAIL, report-only 被显示为通过
  - GREEN: 同命令 -> PASS
  - REGRESSION: `pnpm --dir D:/ProjectPackage/Int/IntRuoyi/yudao-ui-admin-vue3 exec playwright test tests/e2e/runtime-control-state-machine.spec.ts tests/e2e/runtime-control-blocker-details.spec.ts --project=chromium` -> PASS

### TC-SR-16

- test_case_id: TC-SR-16
- mapped_task_ids: [SR-D10]
- mapped_acceptance_ids: [AC-26, AC-30]
- environment or setup: legacy v0 包 fixtures：code-only、with-data、缺 Manifest v1、legacy DCC inventory、MinIO snapshot；v1-only deploy path。
- steps:
  - Given v0 legacy 包进入 v1-only deploy path
  - When deploy-precheck 或 executor 运行
  - Then 失败并标记不满足 v1 Manifest gate
  - Given 使用 legacy adapter
  - When 生成兼容报告
  - Then 报告包含 `legacyPackage=true`，并列出未满足的 v1 AC
  - And legacy MinIO snapshot/DCC inventory 不被视为 resource delta proof
- expected_result: v0 只能兼容或迁移，不作为 v1 成功条件。
- evidence:
  - RED: `mvn -pl yudao-server -Dtest=LegacyMigrationBoundaryTest test` -> FAIL, v0 被当作 v1 通过
  - GREEN: 同命令 -> PASS
  - REGRESSION: `mvn -pl yudao-server -Dtest=LegacyMigrationBoundaryTest,LegacyWithDataRiskReportTest test` -> PASS

### TC-SR-17

- test_case_id: TC-SR-17
- mapped_task_ids: [SR-D11]
- mapped_acceptance_ids: [AC-27, AC-28, AC-29, AC-30]
- environment or setup: 后续 implementation task 文档、execution-log、test-report；独立 tester/reviewer；真实 Playwright 路径要求；no-fallback checklist。
- steps:
  - Given worker agent 准备修改生产代码
  - When 主 agent 检查任务证据
  - Then execution-log 必须先有 `BDD:`，再有 `RED:`，再有 `GREEN:` 和 `REGRESSION:`
  - Given 实现涉及前端或 Runtime Control
  - When 验收运行
  - Then 使用 Playwright 登录真实测试租户执行真实路径
  - Given tester/reviewer 未按 AC-01 到 AC-30 映射验证或发现 fallback/mock success
  - When 主 agent 放行检查
  - Then 不放行并记录 blocker
- expected_result: 每个 milestone 都有严格 TDD 和独立 AC 覆盖证据；发现 fallback、自动 full-release、自动 URL 改写、全库覆盖、全量 mirror 默认路径立即退回。
- evidence:
  - RED: `review execution-log.md and test-report.md` -> FAIL, 缺 BDD/RED/GREEN/REGRESSION 或 AC 映射
  - GREEN: `review execution-log.md and test-report.md` -> PASS
  - REGRESSION: `independent reviewer AC-01..AC-30 checklist` -> PASS

## AC 覆盖矩阵

| AC | Test cases |
|---|---|
| AC-01 | TC-SR-01, TC-SR-03 |
| AC-02 | TC-SR-03 |
| AC-03 | TC-SR-03, TC-SR-04 |
| AC-04 | TC-SR-05 |
| AC-05 | TC-SR-01 |
| AC-06 | TC-SR-02 |
| AC-07 | TC-SR-02, TC-SR-06 |
| AC-08 | TC-SR-06 |
| AC-09 | TC-SR-02, TC-SR-07 |
| AC-10 | TC-SR-07 |
| AC-11 | TC-SR-07 |
| AC-12 | TC-SR-01, TC-SR-02, TC-SR-08 |
| AC-13 | TC-SR-08, TC-SR-11 |
| AC-14 | TC-SR-09 |
| AC-15 | TC-SR-10 |
| AC-16 | TC-SR-09, TC-SR-10 |
| AC-17 | TC-SR-01, TC-SR-11 |
| AC-18 | TC-SR-11 |
| AC-19 | TC-SR-08, TC-SR-11 |
| AC-20 | TC-SR-06, TC-SR-07, TC-SR-08, TC-SR-09, TC-SR-12, TC-SR-13 |
| AC-21 | TC-SR-06, TC-SR-11, TC-SR-14 |
| AC-22 | TC-SR-06, TC-SR-14 |
| AC-23 | TC-SR-12, TC-SR-13, TC-SR-15 |
| AC-24 | TC-SR-01, TC-SR-02, TC-SR-04, TC-SR-06, TC-SR-07, TC-SR-08, TC-SR-09, TC-SR-10, TC-SR-11, TC-SR-12, TC-SR-14, TC-SR-15 |
| AC-25 | TC-SR-02, TC-SR-11, TC-SR-15 |
| AC-26 | TC-SR-01, TC-SR-12, TC-SR-16 |
| AC-27 | TC-SR-17 |
| AC-28 | TC-SR-13, TC-SR-15, TC-SR-17 |
| AC-29 | TC-SR-17 |
| AC-30 | TC-SR-01, TC-SR-03, TC-SR-04, TC-SR-05, TC-SR-07, TC-SR-09, TC-SR-10, TC-SR-11, TC-SR-12, TC-SR-16, TC-SR-17 |
