# Smart Release 长期方案开发拆解图

## 目的与边界

本文件把 `request-analysis.md`、`prd.md`、`subagent-build-deploy-strategy.md`、`subagent-data-resource-strategy.md` 拆成后续可执行的开发依赖图。它不声明当前系统已实现这些能力，不修改生产代码，不提供 fallback、mock success、静默降级或自动全量重建路径。

## 阶段策略

- Phase 0 - Contract foundation：先固化 Manifest v1、错误码、history、resource、target config、OperationEvidence 的契约。未放行契约不得进入实现。
- Phase 1 - report-only：`release-intake` 和 `deploy-precheck` 只生成结构化报告，必须标记 `mode=report-only` 与 `changesBuildExitCode=false` 或 `changesDeployExitCode=false`。report-only 证据不能作为 gate 通过。
- Phase 2 - blocking：同一 blocker 必须改变 build/deploy 结果并停止生成可部署包或停止远程变更。cache miss、schema drift、data unowned、resource delta 未 verified、target config 不匹配均 fail fast。
- Phase 3 - executor takeover：只有 passed blocking precheck 可以交给 Manifest Executor。现有 PowerShell 只能作为被 Manifest 驱动的 legacy adapter 或低层 executor，不能继续自行决定发布内容。
- Legacy rule：v0 legacy 仅用于明确标识的兼容或迁移验证；v0 包不能作为 v1 Smart Release 成功条件，不能冒充 Manifest v1 通过。

## 依赖图

```mermaid
graph TD
  D01["SR-D01 Manifest/schema 契约"]
  D02["SR-D02 release-intake"]
  D03["SR-D03 artifact cache / smart build"]
  D04["SR-D04 schema/data history"]
  D05["SR-D05 resource-index / delta"]
  D06["SR-D06 deploy-precheck blocking"]
  D07["SR-D07 manifest-executor"]
  D08["SR-D08 post-verify / rollback"]
  D09["SR-D09 Runtime Control 状态机"]
  D10["SR-D10 legacy migration"]
  D11["SR-D11 BDD/TDD/Subagent gate"]

  D01 --> D02
  D01 --> D03
  D01 --> D04
  D01 --> D05
  D01 --> D06
  D02 --> D03
  D02 --> D04
  D02 --> D05
  D03 --> D06
  D04 --> D06
  D05 --> D06
  D06 --> D07
  D07 --> D08
  D06 --> D09
  D07 --> D09
  D08 --> D09
  D01 --> D10
  D06 --> D10
  D07 --> D10
  D11 --> D01
  D11 --> D02
  D11 --> D03
  D11 --> D04
  D11 --> D05
  D11 --> D06
  D11 --> D07
  D11 --> D08
  D11 --> D09
  D11 --> D10
```

## 任务节点

### SR-D01

- task_id: SR-D01
- title: Manifest v1/schema/package validation 契约
- objective: 定义 Manifest v1、子 manifest、package 文件清单、artifact 字段、database/resource/target/rollback/verify 契约、错误码和禁止项扫描规则，作为后续 build 和 deploy 的唯一可信入口。
- dependency_ids: []
- affected_paths:
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/manifest-v1-contract.md`
  - `ruoyi-vue-pro/script/deploy/**`
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/smartrelease/**`
  - `ruoyi-vue-pro/yudao-server/src/test/**/smartrelease/**`
- write_scope:
  - owns: Manifest v1 schema、manifest checksum、随包文件声明、错误码枚举、secret/IP/local-path scanner、v0/v1 packageType 分流契约。
  - excludes: release-intake 具体抽取器、artifact cache 存储实现、schema/data/resource executor、Runtime Control UI。
  - conflicts_or_dependencies: SR-D02、SR-D03、SR-D04、SR-D05、SR-D06、SR-D07 只能消费 SR-D01 已放行字段；如需新增 Manifest 字段，必须回到 SR-D01 更新契约和测试。
- acceptance_ids: [AC-01, AC-05, AC-12, AC-17, AC-24, AC-26, AC-30]
- validation_steps:
  - RED: 构造缺少 artifact cache key 字段、包内未声明文件、硬编码 IP、密钥样式字符串、legacy v0 冒充 v1 的 manifest fixtures，validator 测试必须失败。
  - GREEN: 补齐合法 Manifest v1 字段后 validator 通过，并输出包含 errorCode、scope、impact、nextStep 的失败报告。
  - REGRESSION: 对 build-release 和 deploy-release 入口运行 manifest validation 契约测试，确认 v0 legacy 只进入 legacy adapter 分流。
- done_definition: Manifest schema 和错误模型经主 agent review；所有 AC 映射测试存在 RED/GREEN/REGRESSION 证据；任何未声明文件、硬编码目标、密钥样式、legacy v0 冒充 v1 都会失败。

### SR-D02

- task_id: SR-D02
- title: release-intake report-only 到 blocking
- objective: 在 `build-release` 构建或复用产物前捕获 change-set、schema fingerprint、schema-change-report、data-change-manifest、resource-reference-manifest、intake-result，并实现从 report-only 到 blocking 的阶段切换。
- dependency_ids: [SR-D01]
- affected_paths:
  - `ruoyi-vue-pro/script/deploy/**`
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/releaseintake/**`
  - `ruoyi-vue-pro/yudao-server/src/test/**/releaseintake/**`
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/release-intake-spec.md`
- write_scope:
  - owns: intake 输出格式、report-only 标记、blocking 结果转换、schema/data/resource drift 到 Manifest 声明的绑定校验。
  - excludes: artifact build/reuse 执行、history 表执行、resource delta 执行、部署 precheck。
  - conflicts_or_dependencies: 与 SR-D04 在 schema/data 判断上有边界冲突；SR-D02 只负责构建前发现和阻断，SR-D04 负责目标 history 和 executor 行为。与 SR-D05 在资源引用字段上共享契约，字段变更必须先更新 SR-D01。
- acceptance_ids: [AC-06, AC-07, AC-09, AC-12, AC-25]
- validation_steps:
  - RED: 缺少任一 intake 输出、schema drift 未绑定 migration、required-data 未归属、resource reference 缺必要字段时，blocking 测试先失败。
  - GREEN: report-only 输出 `mode=report-only` 和 `changesBuildExitCode=false`；blocking 输出对应 errorCode 并停止生成可部署包。
  - REGRESSION: 同一 fixtures 在 report-only 与 blocking 两种模式下分别验证状态、退出行为和 blocker 字段。
- done_definition: `build-release` 在 Phase 1 能稳定生成报告，在 Phase 2 对同一 blocker 停止可部署包生成；report-only 不能被 Runtime Control 或后续任务标记为 gate passed。

### SR-D03

- task_id: SR-D03
- title: Artifact cache 与 smart build 决策
- objective: 为后端、管理前端、Website、image tar、基础镜像 tar 建立稳定 cache key、immutable artifact cache、build-decisions、artifact-bindings，并确保未变化组件复用、cache miss 或 digest mismatch 不自动 full-release。
- dependency_ids: [SR-D01, SR-D02]
- affected_paths:
  - `ruoyi-vue-pro/script/deploy/**`
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/artifactcache/**`
  - `ruoyi-vue-pro/yudao-server/src/test/**/artifactcache/**`
  - `yudao-ui-admin-vue3/**`
  - `D:/ProjectPackage/Website/**`
- write_scope:
  - owns: cache key 计算、dependency closure hash、toolchain hash、base image hash、immutable cache resolve/put/verify、build/reuse/skip 决策、离线基础镜像校验。
  - excludes: target-bound runtime 渲染、deploy precheck、resource delta copy、schema/data execution。
  - conflicts_or_dependencies: 与 SR-D06 共享 artifact 可访问性校验；SR-D03 负责构建端和 cache 元数据，SR-D06 负责目标端可读取性门禁。前端/Website target-independent 改造与现有构建参数冲突时，必须先作为 blocker 处理，不得把 host/IP 写入 cache key。
- acceptance_ids: [AC-01, AC-02, AC-03, AC-04, AC-24, AC-30]
- validation_steps:
  - RED: Website-only change 仍触发后端 Maven 或管理前端 build、cache miss 后仍调用 build command、普通 build-release 访问外网构建基础镜像时测试失败。
  - GREEN: 未变化组件生成 `reuse` 决策并绑定 digest/sha256/size；变化组件生成 `build` 决策；cache miss 返回失败并建议显式 full-release。
  - REGRESSION: 覆盖 backend jar/image、frontend dist/image、Website dist、docker bundle、base image offline tar 的 cache key 和 digest 验证。
- done_definition: build-decisions 可解释每个组件为什么 build/reuse/skip；未变化组件不执行重型构建；普通发布包构建不会 docker pull、apt-get 或构建 `Dockerfile.backend-base`。

### SR-D04

- task_id: SR-D04
- title: Schema migration 与 required-data history
- objective: 落地 schema migration、release_schema_history、data ownership registry、release_data_history、natural key、tenant scope、owned/forbidden 字段、幂等 precheck/verify/rollback 契约。
- dependency_ids: [SR-D01, SR-D02]
- affected_paths:
  - `ruoyi-vue-pro/sql/mysql/**`
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/database/**`
  - `ruoyi-vue-pro/yudao-server/src/test/**/database/**`
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/schema-data-contract.md`
- write_scope:
  - owns: migration manifest 字段、checksum/history 校验、required-data registry schema、自然键匹配、forbiddenOverwriteFields 保护、schema/data rollback 或 compensation 契约。
  - excludes: resource-index、artifact cache、remote target config、Runtime Control UI。
  - conflicts_or_dependencies: 与 SR-D02 共享 build 阶段 data/schema drift 识别；SR-D04 不改变 intake 输出字段，除非 SR-D01 先更新契约。与 SR-D08 共享 rollback 语义；SR-D04 提供 SQL/data 边界，SR-D08 编排整体回滚。
- acceptance_ids: [AC-07, AC-08, AC-09, AC-10, AC-11, AC-20, AC-21, AC-22, AC-24]
- validation_steps:
  - RED: 同 version checksum 改变、缺 registry entry、跨环境主键覆盖、写 forbidden fields、缺 rollback/irreversible 标记时测试失败。
  - GREEN: 已执行且 checksum 一致的 migration 记录 `already_applied` 并执行 verifySql；required-data 只写 ownedFields 并写入 history。
  - REGRESSION: 复跑同包、checksum 冲突、租户缺失、自然键冲突、rollback SQL verify 全部有覆盖。
- done_definition: schema/data 变更可追溯、可幂等验证、可阻断高风险写入；任何全库覆盖、post-import 补 SQL 或跨环境主键覆盖都不能作为 v1 成功路径。

### SR-D05

- task_id: SR-D05
- title: ResourceReference、resource-index、snapshot/delta
- objective: 建立统一 ResourceReference、ResourceIndex、ResourceSnapshot、ResourceDelta 契约和服务，支持 MinIO/NAS 10000 文件场景下只复制少量变化对象、冲突阻断、tombstone/orphaned 不物理删除。
- dependency_ids: [SR-D01, SR-D02]
- affected_paths:
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/resource/**`
  - `ruoyi-vue-pro/yudao-server/src/test/**/resource/**`
  - `ruoyi-vue-pro/script/deploy/**`
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/resource-delta-contract.md`
- write_scope:
  - owns: resource-reference-manifest、resource-index schema、snapshot/delta plan、completed_verified 判定、conflict/tombstone/orphaned 分类、资源 readback 校验。
  - excludes: deploy executor 顺序、target config 存储、schema/data history。
  - conflicts_or_dependencies: 与 SR-D06 共享 resource delta proof gate；SR-D05 负责生成和验证 delta 证明，SR-D06 负责部署前消费证明并阻断。任何自动上传、自动改 URL、全桶 mirror 需求都与 AC-30 冲突，必须退回主 agent。
- acceptance_ids: [AC-12, AC-13, AC-14, AC-15, AC-16, AC-20, AC-21, AC-22, AC-24, AC-30]
- validation_steps:
  - RED: 资源引用缺必要字段、delta 未 completed_verified、10000 对象场景全量 mirror、同 key 不同 sha256 覆盖、删除对象物理 delete 时测试失败。
  - GREEN: 只计划复制新增/变化对象，冲突进入 conflict 并阻断，删除只记录 tombstone/orphaned，readback 校验 size/sha256/domain/storage profile。
  - REGRESSION: DCC、展厅、通用 `infra_file` 引用抽取和 resource-index 增量更新都纳入覆盖。
- done_definition: 普通发布默认 reference-check-only；新增或变化资源必须有 snapshot/delta proof；缺对象、冲突、domain 漂移不会触发自动补传或自动改写。

### SR-D06

- task_id: SR-D06
- title: deploy-precheck target config 与 blocking gates
- objective: 在任何远程变更前读取受控 target config，双向校验 Manifest targetRequirements、artifact、schema/data history、resource delta proof、磁盘/Docker/MinIO 只读状态，并实现 report-only 到 blocking 的 deploy gate。
- dependency_ids: [SR-D01, SR-D03, SR-D04, SR-D05]
- affected_paths:
  - `ruoyi-vue-pro/script/deploy/**`
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/deployprecheck/**`
  - `ruoyi-vue-pro/yudao-server/src/test/**/deployprecheck/**`
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/target-config-contract.md`
- write_scope:
  - owns: target config schema、environmentCode 限定、profile mismatch、artifact/cache 可访问性、blocking precheck result、远程写操作前阻断规则。
  - excludes: Manifest schema ownership、artifact cache 写入、resource delta copy、executor 执行步骤。
  - conflicts_or_dependencies: 与 SR-D07 有强依赖边界；SR-D07 必须拒绝未绑定 passed precheck 的执行请求。与旧脚本目标参数解析冲突时，v1 路径必须 fail fast，不能从环境变量或远端 `.env` 补默认值。
- acceptance_ids: [AC-13, AC-17, AC-18, AC-19, AC-21, AC-24, AC-25, AC-30]
- validation_steps:
  - RED: target config 缺失、环境不匹配、storage/docker profile 不匹配、manifest 含 IP/secret、resource delta 未 verified、rollbackPlan 缺项时测试失败并断言无 scp/docker/SQL/MinIO 写操作。
  - GREEN: report-only 明确不改变 deploy exit code；blocking 在远程变更前停止并输出 errorCode、scope、impact、nextStep。
  - REGRESSION: `test`、`prod`、`backup` 三个逻辑环境和 unsupported schemaVersion 全部覆盖。
- done_definition: deploy-precheck 是 v1 deploy 的强前置门禁；任何 blocking gate failed 均不会复制包、load image、执行 SQL、mirror MinIO 或切换文件。

### SR-D07

- task_id: SR-D07
- title: Manifest Executor 与 OperationEvidence
- objective: 让长期执行器只消费 Manifest、passed precheck、target config 和人工批准证据，执行声明步骤并记录 OperationEvidence，不再由脚本自行决定发布内容、数据范围或资源同步范围。
- dependency_ids: [SR-D01, SR-D06]
- affected_paths:
  - `ruoyi-vue-pro/script/deploy/**`
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/executor/**`
  - `ruoyi-vue-pro/yudao-server/src/test/**/executor/**`
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/manifest-executor-contract.md`
- write_scope:
  - owns: executor step model、precheck binding、OperationEvidence、runtime target-bound rendering checksum、执行失败状态。
  - excludes: build-release、cache key 计算、resource delta 生成、post-verify 判定。
  - conflicts_or_dependencies: 与 SR-D10 共享旧脚本 adapter 边界；legacy adapter 只能被 SR-D07 调用，不能绕过 passed precheck 或把 legacy 包标记为 v1。
- acceptance_ids: [AC-20, AC-23, AC-24, AC-26, AC-30]
- validation_steps:
  - RED: 未绑定 passed precheck 仍执行、缺 OperationEvidence、legacy v0 走 v1-only deploy path、失败后标记成功时测试失败。
  - GREEN: 每步记录 operationId、packageId、environmentCode、step、status、startedAt、finishedAt、logPath、errorCode；target-bound 文件只在部署工作目录渲染。
  - REGRESSION: backend/frontend/Website/schema/data/resource 步骤失败状态和 evidence 完整性覆盖。
- done_definition: Executor 不推断、不补齐、不降级；所有执行动作来自 Manifest，所有失败可用 OperationEvidence 解释。

### SR-D08

- task_id: SR-D08
- title: post-verify、mark-tested、rollback/restore
- objective: 实现部署后的后端健康、前端/Website readback、schema/data history readback、required-data verifySql、resource reference readback、Playwright 真实路径验证，以及 mark-tested 和 rollback/restore 状态门禁。
- dependency_ids: [SR-D07, SR-D04, SR-D05]
- affected_paths:
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/postverify/**`
  - `ruoyi-vue-pro/yudao-server/src/test/**/postverify/**`
  - `ruoyi-vue-pro/script/deploy/**`
  - `yudao-ui-admin-vue3/tests/e2e/**`
- write_scope:
  - owns: post-verify profile、`deployed_not_verified`、mark-tested gate、rollbackPlan 可用性校验、rollback 后 readback、`rollback_not_verified`。
  - excludes: Manifest schema 定义、precheck target config、Runtime Control UI 展示实现。
  - conflicts_or_dependencies: 与 SR-D04/SR-D05 共享 schema/data/resource rollback 细节；SR-D08 只编排整体状态，不擅自生成缺失 rollback SQL、compensation 或 resource delta。
- acceptance_ids: [AC-20, AC-21, AC-22, AC-24, AC-28]
- validation_steps:
  - RED: verify 失败仍允许 mark-tested、rollback 缺 artifact/db/resource 证据仍执行、rollback 后 readback 失败仍标成功时测试失败。
  - GREEN: verify 失败状态为 `deployed_not_verified`；rollback 后任一 readback 失败状态为 `rollback_not_verified`；Playwright 使用真实测试租户路径。
  - REGRESSION: 后端健康、前端静态资源、Website showroom、schema/data/resource readback、mark-tested、rollback/restore 全链路覆盖。
- done_definition: 未通过 post-verify 不得 mark-tested 或 promotion；rollback/restore 成功必须由应用 digest、schema/data readback、资源 readback 同时证明。

### SR-D09

- task_id: SR-D09
- title: Runtime Control 展示与状态机
- objective: 在 Runtime Control 中展示 changeSet、build/reuse 决策、schema/data/resource gate、precheck、verify、rollback plan、blocker nextStep 和 operation evidence，并约束从 report-only、blocking、executing、verified、rollback 状态的迁移。
- dependency_ids: [SR-D06, SR-D07, SR-D08]
- affected_paths:
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/runtimecontrol/**`
  - `yudao-ui-admin-vue3/src/views/**/runtime-control/**`
  - `yudao-ui-admin-vue3/tests/e2e/**`
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/runtime-control-state-machine.md`
- write_scope:
  - owns: Runtime Control 状态机、API/read model、前端展示、blocker nextStep、真实用户路径 E2E。
  - excludes: build/deploy 核心执行逻辑、target config secret 存储、resource delta 执行。
  - conflicts_or_dependencies: UI 只能展示 SR-D02/SR-D06/SR-D07/SR-D08 的真实证据，不能创建 mock success 或人工切换 gate passed。前端验收必须遵守 IntPP 统一风格。
- acceptance_ids: [AC-23, AC-24, AC-25, AC-28]
- validation_steps:
  - RED: report-only 被当作 passed、缺 evidence 仍显示成功、接口绕过 Playwright 用户路径、状态越级时测试失败。
  - GREEN: UI 显示 blocker errorCode、impact、nextStep、mode、precheck/verify/rollback 状态，并通过真实测试租户 Playwright 路径验证。
  - REGRESSION: 各状态组合、失败详情、mark-tested 禁用、rollback_not_verified 展示全部覆盖。
- done_definition: Runtime Control 只呈现真实操作证据和合法状态转换；前端路径由 Playwright 登录真实测试租户验证。

### SR-D10

- task_id: SR-D10
- title: Legacy v0 migration 与 adapter 边界
- objective: 为现有 v0 发布包和脚本设计显式 legacy adapter、兼容报告和迁移路径，确保 v0 只兼容不达标，不能作为 v1 Smart Release 成功条件。
- dependency_ids: [SR-D01, SR-D06, SR-D07]
- affected_paths:
  - `ruoyi-vue-pro/script/deploy/**`
  - `ruoyi-vue-pro/yudao-server/src/main/java/**/legacy/**`
  - `ruoyi-vue-pro/yudao-server/src/test/**/legacy/**`
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/legacy-migration-plan.md`
- write_scope:
  - owns: v0 package detection、legacyPackage 报告、v1-only path 拒绝 legacy、旧 with-data 全库/全桶风险清单、迁移停止条件。
  - excludes: v1 Manifest schema、v1 executor 核心、resource delta 服务、schema/data 新执行器。
  - conflicts_or_dependencies: legacy adapter 不得修改 SR-D01 的 v1 成功定义；不得在 SR-D06 blocking 失败时自动切到 legacy 或 full-release。
- acceptance_ids: [AC-26, AC-30]
- validation_steps:
  - RED: legacy v0 包进入 v1-only deploy path 仍通过、legacy report 未标记 `legacyPackage=true`、legacy 被当成 resource delta proof 时测试失败。
  - GREEN: v0 只进入 adapter 或兼容报告；v1 path 对 legacy fail fast；报告明确 v0 风险和不满足的 AC。
  - REGRESSION: `code-only`、`with-data`、缺 manifest、legacy inventory 等旧包形态覆盖。
- done_definition: v0 兼容路径存在清晰边界；任何 legacy 成功都不会被计为 AC-01 到 AC-25 的 v1 验收通过。

### SR-D11

- task_id: SR-D11
- title: BDD + Strict TDD + Subagent 独立验收门
- objective: 为每个后续 implementation milestone 建立 planner、tester、worker、reviewer 分工，要求先 BDD、再 RED、再 GREEN、再 REGRESSION，并按 AC 编号独立验收。
- dependency_ids: []
- affected_paths:
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/task.md`
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/execution-log.md`
  - `ruoyi-vue-pro/doc/tasks/<implementation-task>/test-report.md`
  - `ruoyi-vue-pro/**/src/test/**`
  - `yudao-ui-admin-vue3/tests/e2e/**`
- write_scope:
  - owns: 后续任务模板、BDD/TDD evidence markers、AC 覆盖矩阵、独立 tester/reviewer 放行规则、no-fallback checklist。
  - excludes: 业务实现本身、测试数据伪造、生产服务器操作。
  - conflicts_or_dependencies: reviewer 不接受 worker 自证完成；缺真实测试租户、真实数据路径或 Playwright 登录能力时必须记录 blocker，不得用接口绕过或 mock success。
- acceptance_ids: [AC-27, AC-28, AC-29, AC-30]
- validation_steps:
  - RED: 缺 BDD、缺 RED、缺 GREEN、缺 REGRESSION、缺独立 AC 映射、使用 mock success 或接口绕过时验收失败。
  - GREEN: execution-log 含 `BDD:`、`RED:`、`GREEN:`、`REGRESSION:` 标记，test-report 按 AC-01 到 AC-30 逐项映射。
  - REGRESSION: 每个 milestone 完成前由独立 tester/reviewer 复核证据和 no-fallback checklist。
- done_definition: 后续所有实现任务都有可审计 TDD 证据和独立验收结论；发现 fallback、mock success、静默降级、自动全量重建、自动 URL 改写、全库覆盖或全量大文件 mirror 默认路径即退回。

## AC 覆盖矩阵

| AC | 主任务 | 辅助任务 |
|---|---|---|
| AC-01 | SR-D01 | SR-D03 |
| AC-02 | SR-D03 |  |
| AC-03 | SR-D03 |  |
| AC-04 | SR-D03 |  |
| AC-05 | SR-D01 |  |
| AC-06 | SR-D02 |  |
| AC-07 | SR-D02 | SR-D04 |
| AC-08 | SR-D04 |  |
| AC-09 | SR-D04 | SR-D02 |
| AC-10 | SR-D04 |  |
| AC-11 | SR-D04 |  |
| AC-12 | SR-D05 | SR-D01, SR-D02 |
| AC-13 | SR-D06 | SR-D05 |
| AC-14 | SR-D05 |  |
| AC-15 | SR-D05 |  |
| AC-16 | SR-D05 |  |
| AC-17 | SR-D06 | SR-D01 |
| AC-18 | SR-D06 |  |
| AC-19 | SR-D06 |  |
| AC-20 | SR-D08 | SR-D07, SR-D04, SR-D05 |
| AC-21 | SR-D08 | SR-D06, SR-D04, SR-D05 |
| AC-22 | SR-D08 | SR-D04, SR-D05 |
| AC-23 | SR-D07 | SR-D09 |
| AC-24 | SR-D07 | SR-D01, SR-D04, SR-D05, SR-D06, SR-D09 |
| AC-25 | SR-D02 | SR-D06, SR-D09 |
| AC-26 | SR-D10 | SR-D01, SR-D07 |
| AC-27 | SR-D11 |  |
| AC-28 | SR-D09 | SR-D08, SR-D11 |
| AC-29 | SR-D11 |  |
| AC-30 | SR-D11 | SR-D03, SR-D05, SR-D06, SR-D10 |
