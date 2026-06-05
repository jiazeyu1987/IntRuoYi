# PRD：Smart Release 长期构建/发布/部署方案

## Goal

建立长期可维护的 Smart Release 方案，让 IntRuoyi 的发布从“脚本按当前参数自行决定怎么构建和部署”演进为“Manifest 驱动、变更可见、产物可复用、部署前可阻断、失败可解释、回滚可验证”的发布平台能力。

本 PRD 的目标不是声明当前系统已经实现，而是定义后续分阶段实现必须达到的行为契约和验收标准。

核心目标：

- 更快打包：对后端、管理前端、Website、基础镜像、数据库计划、资源计划建立可验证 cache key；未变化模块或产物复用不可变 artifact cache；普通发布包构建不访问外网构建基础镜像。
- 更稳发布：schema、required-data、resource reference 变化在 `build-release` 阶段被 release-intake 捕获并进入 Manifest；缺声明则 fail fast 或在 report-only 阶段记录未放行 blocker。
- 更稳部署：`deploy-release` 在任何远程变更前读取 target config，校验目标环境、Manifest、artifact、schema/data/resource gate、rollback/restore 计划；不满足则阻断部署。
- 更安全的数据与资源处理：数据库只通过 schema migration 和 required-data 契约变更；资源大文件通过 MinIO/NAS snapshot/delta 和引用校验处理；禁止静默覆盖业务数据和目标资源。
- 更清晰的工程过程：所有实施任务使用 BDD + Strict TDD + Subagent Driven，并由独立验收确认 AC 覆盖。

## Scope

本 PRD 覆盖以下长期能力：

- `build-release` 行为：
  - release-intake。
  - Manifest v1 生成与校验。
  - schema migration 计划。
  - required-data 计划。
  - resource reference、snapshot/delta 证明。
  - artifact cache key、复用和 build-decisions。
  - 离线基础镜像制品校验。

- `deploy-release` 行为：
  - target config 读取。
  - `test`、`prod`、`backup` 逻辑环境兼容校验。
  - 部署前 blocking gates。
  - Manifest Executor 执行。
  - post-verify。
  - rollback/restore。

- 数据库：
  - schema migration 幂等执行和历史。
  - required-data ownership registry。
  - 自然键和租户范围。
  - forbidden fields 保护。
  - rollback SQL 或补偿 SQL。

- 资源：
  - ResourceReference。
  - ResourceSnapshot。
  - ResourceDelta。
  - MinIO/NAS resource-index。
  - 大文件/多文件增量复制、冲突检测、恢复校验。

- 工程实施：
  - BDD 场景。
  - RED/GREEN/REGRESSION 证据。
  - 子 agent 拆分。
  - 独立 review 和验收。

## Non-Goals

- 不在本 PRD 中实现生产代码、脚本或服务器变更。
- 不用全库 dump/reset 作为长期默认数据库发布方案。
- 不把 DCC/展厅/用户上传等历史大文件默认塞进普通发布包。
- 不在 Manifest、发布包或通用脚本中保存目标服务器 IP、SSH 凭据、数据库密码、MinIO key、token 或私钥。
- 不允许 `smart-release` 因 cache miss 自动降级为 `full-release`。
- 不允许缺 migration、缺 data registry、缺 resource delta、目标不匹配时自动跳过检查。
- 不用 mock 数据、mock 成功、默认成功值或接口绕过真实用户路径作为验收。
- 不把 legacy v0 发布包伪装成 Manifest v1 发布包；旧包兼容只能通过明确标识的 legacy adapter 或迁移阶段处理。

## User or System Scenarios

### BDD-S01：未变化组件复用产物

Given 上一份已验证 baseline manifest 存在，且后端源码、依赖闭包、构建工具链和环境无关构建参数均未变化  
When 发布负责人触发 `build-release` 生成 `smart-release` 包  
Then package-builder 不执行后端 `mvn package` 和 backend image build，Manifest 记录复用的 backend artifact digest，`build-decisions.json` 标记后端为 `reuse`。

### BDD-S02：基础镜像必须离线可校验

Given 普通发布包构建需要 backend runtime base image  
When `build-release` 校验基础镜像输入  
Then 只能加载受控离线 tar 或内部制品库产物，并校验 tar sha256、image digest、version；缺失或不匹配时构建失败，不访问外网重建基础镜像。

### BDD-S03：schema 变化缺 migration

Given 本地数据库比 baseline 新增字段  
When `build-release` 执行 release-intake blocking  
Then `schema-change-report.json` 标出差异，`intake-result.json` 记录 `INTAKE_SCHEMA_DRIFT_UNDECLARED`，不生成可部署发布包。

### BDD-S04：required-data 未声明归属

Given 本地新增菜单、字典或配置数据，但对应表字段未进入 data ownership registry  
When `build-release` 抽取 required-data  
Then 该变化不能进入 required-data 包，构建记录 `INTAKE_DATA_UNOWNED` 并阻断 blocking 阶段。

### BDD-S05：资源引用新增但 delta 未验证

Given 本次 required-data 或业务配置新增文件引用  
When Manifest 未绑定 `resourceSnapshotId` 或 `resourceDeltaId` 且目标要求 `requiresResourceDeltaProof=true`  
Then `deploy-release` precheck 记录 `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED` 并在远程变更前阻断。

### BDD-S06：目标环境不匹配

Given Manifest 的 `targetRequirements.environmentCodes` 只允许 `test`  
When 操作员选择部署到 `backup`  
Then deploy-precheck 输出 `DEPLOY_TARGET_REQUIREMENT_MISMATCH`，显示允许值与当前选择值，不执行复制、数据库、Docker 或 MinIO 操作。

### BDD-S07：数据库幂等执行

Given 某 schema migration 已在目标环境执行且 checksum 与 Manifest 一致  
When 重新部署同一发布包  
Then migration executor 记录 `already_applied` 并执行 verifySql；如果 checksum 不一致则失败。

### BDD-S08：禁止覆盖目标业务数据

Given required-data 文件试图覆盖 registry 未声明拥有的目标字段  
When required-data executor 执行 precheck  
Then 执行器报告 forbidden field conflict，阻断部署，不修改目标数据。

### BDD-S09：大文件增量

Given resource-index 已覆盖目标 MinIO/NAS 中 10000 个对象，本次只新增 3 个对象  
When resource-delta-service 生成并执行 delta  
Then 只复制 3 个新增对象，验证 size/sha256，记录 `completed_verified`；不全量 mirror 所有对象。

### BDD-S10：恢复校验

Given deploy 后需要回滚应用并恢复资源引用  
When rollback-coordinator 执行 Manifest 声明的 rollback/restore plan  
Then 应用恢复到上一 image digest，schema/data 执行声明的 rollback 或 compensation，资源引用 readback 与 snapshot/delta 证明一致。

### BDD-S11：Subagent Driven 实施

Given 后续某 milestone 要实现 artifact cache  
When worker agent 开始生产代码变更  
Then 必须先由 planner 写 BDD 与测试计划，tester 记录 RED 失败证据，worker 最小实现，reviewer 独立验收 AC 覆盖和回归证据。

## Functional Requirements

### FR-01 Manifest v1 作为唯一可信入口

- 发布包必须包含 Manifest v1，除明确标记的 legacy adapter 阶段外，部署端不得从脚本默认值、目标残留文件或人工约定推断发布内容。
- Manifest 必须声明 packageId、packageType、baselineManifestId、sourceRepos、changeSet、artifacts、database、resources、targetRequirements、precheckPlan、verifyPlan、rollbackPlan、manifestChecksum。
- Manifest 和子 manifest 必须覆盖随包文件、artifact、schema migration、required-data、resource reference、resource delta proof、target requirements。
- Manifest 不得包含密钥、明文目标 IP、SSH 用户密码、数据库密码、MinIO 凭据或本地绝对临时路径作为目标执行依据。

### FR-02 build-release release-intake

- `build-release` 在构建或复用产物前必须执行 release-intake。
- release-intake 必须生成 `change-set.json`、`local-schema-fingerprint.json`、`schema-change-report.json`、`data-change-manifest.json`、`resource-reference-manifest.json`、`intake-result.json`。
- blocking 阶段发现未声明 schema drift、未归属 required-data、资源引用缺 snapshot/delta、runtime config contract 不匹配时，不得生成可部署发布包。
- report-only 阶段可以不改变现有返回码，但报告必须明确 `mode=report-only`、未放行 blocker、影响范围和下一步动作；report-only 结果不得被当作通过 gate。

### FR-03 Artifact Cache 和 Smart Build

- 每个可复用产物必须有稳定 cache key：`componentName + sourceHash + dependencyClosureHash + buildToolchainHash + environmentIndependentBuildArgsHash`。
- 后端、管理前端、Website、backend image tar、frontend image tar、Website dist、基础镜像 tar 都必须作为 Artifact 记录 sha256、digest、size、artifactCacheUri、includedInPackage、buildCacheKey。
- 未变化组件必须从 immutable artifact cache 复用，不能依赖目标服务器残留文件。
- cache miss、digest mismatch、同 digest 路径内容变化必须使 `smart-release` 失败，并提示显式执行 `full-release` 重建基线；不得自动 full-release。
- 后端模块级增量用于减少 Maven 编译、测试和影响分析范围，但当前部署单位仍是 `yudao-server.jar` 和 backend image。

### FR-04 基础镜像离线制品

- 普通 `build-release` 不得执行外网 `docker pull`、`apt-get` 或构建 `Dockerfile.backend-base`。
- backend runtime base image 必须作为受控离线 tar 或内部制品库 artifact 输入，记录 tar sha256、image digest、version 和生成来源。
- `Dockerfile.backend` 只能消费已验证的 `BACKEND_RUNTIME_BASE_IMAGE` 并复制应用产物。
- 基础镜像升级必须作为独立 `full-release` 或 base-image milestone，具备独立 BDD/TDD 和制品签名/校验证据。

### FR-05 Schema Migration

- schema 变化必须绑定版本化 migration，包含 version、file、sha256、order、idempotencyMode、precheckSql、verifySql、rollbackFile、irreversible、affectedObjects。
- 同一 version 的 checksum 改变必须失败。
- migration 必须先于 required-data 执行。
- 删除字段、改类型、删除索引等风险操作必须声明风险和 rollback/restore 边界；不可逆且未批准时阻断。
- schema 执行历史必须写入 `release_schema_history` 或等价历史，并支持 readback verify。

### FR-06 Required Data

- required-data 必须由 data ownership registry 声明 moduleName、tableName、naturalKey、tenantScope、ownedFields、forbiddenOverwriteFields、extractSql、verifySql、rollbackFile 或 compensation。
- required-data 不得按跨环境主键覆盖；必须使用自然键和租户范围匹配。
- executor 只能写 registry 声明 ownedFields；目标字段属于 forbiddenOverwriteFields、人工维护字段、业务状态、审批结果、用户上传内容或文件 URL 时必须阻断，除非 registry 明确声明发布系统拥有。
- required-data 执行历史必须写入 `release_data_history` 或等价历史，并支持重复执行 verify。

### FR-07 Resource Reference、Snapshot 和 Delta

- resource reference manifest 必须记录来源表、字段、业务自然键、租户、fileConfigIdReadback、storageProfileId、bucket、objectKey、objectVersion、urlDomain、expectedDomainPolicy、size、sha256、contentType、lastModified、requiredForRelease。
- 普通发布默认 `resourcePayloadMode=reference-check-only`，不全量搬运真实大文件。
- 新增或变化资源引用必须绑定 `resourceSnapshotId` 或 `resourceDeltaId`，目标端必须能 readback 该 delta/snapshot 为 `completed_verified`。
- resource-index 必须支持 MinIO/NAS 大文件分批索引、断点继续、对象 metadata 快速判定和候选变化对象 sha256 重算。
- 相同 objectKey 但 sha256 不同必须进入 conflict 并阻断；删除只记录 tombstone/orphaned，不物理删除对象。

### FR-08 deploy-release Target Config 和 Blocking Gates

- `deploy-release` 必须在远程变更前读取受控 target config，使用逻辑环境 `test`、`prod`、`backup` 解析 serverConfigId、storageProfileId、dockerProfileId、releaseRoot、dataRoot、MinIO 容器、磁盘挂载等。
- Manifest `targetRequirements` 必须与 target config 双向校验，包括 environmentCodes、server config schema、storage profile、docker profile、artifact cache profile、resource delta proof 要求。
- precheck 必须校验 Manifest、包完整性、artifact cache、schema/data history、resource reference/delta、target config、磁盘/Docker/MinIO 只读状态和禁止项扫描。
- precheck failed 时不得执行 scp、docker load、docker compose、SQL、MinIO mirror、文件切换或任何远程写操作。

### FR-09 Manifest Executor 与现有脚本迁移

- 长期执行器必须读取 Manifest 声明步骤并记录每步 OperationEvidence。
- 过渡阶段现有 PowerShell 脚本只能作为 legacy adapter 或低层 executor，被 Manifest 驱动；不得继续自行决定发布内容、数据范围或资源同步范围。
- v0 legacy 包必须显式标识，不能被 v1 路径当作通过 Manifest gate。
- Runtime Control 应展示 changeSet、build/reuse 决策、schema/data/resource gate、precheck、verify、rollback plan 和 blocker nextStep。

### FR-10 Rollback 和 Restore

- 每个发布包必须包含 rollbackPlan，至少覆盖应用 image digest/slot、schema rollback 或 irreversible 标记、required-data compensation、资源引用恢复或 resource snapshot/delta 恢复。
- rollback 前必须校验恢复所需 artifact、数据库恢复点、rollback SQL、compensation SQL、resource snapshot/delta 仍可用。
- rollback 后必须执行 post-verify；verify failed 时状态为 `rollback_not_verified`，不得标记恢复成功。

### FR-11 Observability 和错误模型

- 每个失败必须包含 errorCode、缺失或冲突对象、影响范围、阶段、下一步人工动作。
- 每次操作必须记录 operationId、packageId、manifest checksum、environmentCode、requestedBy、step status、log path、startedAt、finishedAt、result summary。
- 系统必须能回答：为什么重建了某组件、哪些模块复用、哪些 SQL 执行、哪些 required-data 更新、哪些资源检查、为什么部署前阻塞。

### FR-12 BDD + Strict TDD + Subagent Driven

- 每个后续功能、修复、重构和行为变更必须先写 BDD 场景，再写失败测试，再最小实现，再回归验证。
- 执行证据必须记录 `BDD:`、`RED:`、`GREEN:`、`REGRESSION:` 标记。
- 子 agent 分工至少包含 planner、worker、tester/reviewer；tester/reviewer 必须独立验证 AC 覆盖，不接受 worker 自证完成。

## Non-Functional Requirements

- 性能：未变化组件不得重新执行对应重型构建命令；大文件日常发布不得全量 hash、全量复制或全量下载。
- 可靠性：所有 gate 必须 fail fast；不得吞异常、默认成功、静默跳过或自动降级。
- 可追溯性：Manifest、artifact、schema/data/resource 计划、执行历史和验证证据必须可关联到 packageId 和 operationId。
- 安全性：发布包不得携带密钥和明文目标 IP；target config 与凭据必须由受控环境管理。
- 幂等性：schema migration、required-data、resource delta 和 deploy-precheck 必须支持重复执行的可解释结果。
- 可维护性：构建决策、发布契约、部署执行、资源 delta、rollback/restore 必须分层，避免继续扩大单个 PowerShell 脚本职责。
- 可扩展性：后端模块影响分析、前端/Website 构建、资源索引、target profile 都必须允许后续新增组件或环境。
- 审计性：所有阻断、人工批准、不可逆操作和 rollback/restore 结果必须可审计。
- 编码：中文文档、JSON、SQL、脚本输出必须显式 UTF-8 读写，避免 Windows 默认编码造成乱码或契约损坏。

## Dependencies and Constraints

- 需要主 agent 放行 Manifest v1 schema、错误码、package type 和 targetRequirements 契约。
- 需要确定 artifact cache 存储方案、不可变写入策略、权限和保留策略。
- 需要确定 backend runtime base image 离线制品或内部制品库流程。
- 需要确定 schema migration 工具或自定义历史表方案。
- 需要业务确认第一批 data ownership registry。
- 需要建立 ResourceReference 抽取规则、resource-index、ResourceSnapshot、ResourceDelta 和 completed_verified 判定。
- 需要 target config schema 和 Runtime Control 配置来源。
- 需要明确 prod/backup 发布的审批、回滚、恢复和只读探测授权。
- 需要真实测试租户、真实数据路径和 Playwright 登录方式支持验收。
- 约束：不得引入 fallback、mock success、静默降级；不得用全量 DB 覆盖、全量 MinIO mirror 或自动 URL 改写掩盖契约缺失。

## Acceptance Criteria

- AC-01：当后端、管理前端、Website 任一组件生成 artifact 时，Manifest 必须记录 `componentName`、`sourceHash`、`dependencyClosureHash`、`buildToolchainHash`、`environmentIndependentBuildArgsHash` 和最终 `buildCacheKey`；任一字段缺失时 Manifest 校验失败。
- AC-02：当仅 Website 源码变化时，`build-release` 不得执行后端 `mvn package`、backend image build 或管理前端 build；`build-decisions.json` 必须将后端和管理前端标记为 `reuse`，Website 标记为 `build`。
- AC-03：当未变化组件的 artifact cache 条目存在且 digest/sha256/size 匹配时，`smart-release` 必须复用该 artifact；当 cache miss 或 digest 不匹配时，`smart-release` 必须失败，且不得自动切换为 `full-release`。
- AC-04：普通 `build-release` 不得执行外网 `docker pull`、`apt-get` 或构建 `Dockerfile.backend-base`；缺少 backend runtime base 离线 tar、tar sha256、image digest 或 version 时必须失败。
- AC-05：`build-release` 产出的 Manifest v1 必须声明所有随包文件；包内存在未声明文件、声明文件缺失、sha256 不匹配、硬编码目标 IP 或密钥样式字符串时 Manifest validation 必须失败。
- AC-06：`build-release` 必须生成 release-intake 输出：`change-set.json`、`local-schema-fingerprint.json`、`schema-change-report.json`、`data-change-manifest.json`、`resource-reference-manifest.json`、`intake-result.json`；任一必需输出缺失时 blocking 阶段不得生成可部署包。
- AC-07：当本地 schema 与 baseline 存在差异但 Manifest 未声明对应 schema migration 时，blocking intake 必须输出 `INTAKE_SCHEMA_DRIFT_UNDECLARED` 并停止生成可部署包。
- AC-08：当 schema migration version 已在目标执行且 checksum 一致时，deploy executor 必须记录 `already_applied` 并执行 verifySql；当同 version checksum 不一致时必须输出 `MIGRATION_CHECKSUM_CHANGED` 并阻断。
- AC-09：当 required-data 变化不在 data ownership registry 中，或缺少 naturalKey、tenantScope、ownedFields、verifySql 时，`build-release` 必须输出 `INTAKE_DATA_UNOWNED` 或等价错误并阻断 blocking 阶段。
- AC-10：required-data executor 只能写 registry 声明的 ownedFields；试图覆盖 forbiddenOverwriteFields、审批结果、业务状态、用户上传字段或目标环境文件 URL 时必须阻断且目标数据保持不变。
- AC-11：required-data 必须按 naturalKey 和 tenantScope 匹配目标数据；测试用例中若 required-data 试图按跨环境主键覆盖，precheck 必须失败。
- AC-12：当新增资源引用缺少 `resource-reference-manifest.json`，或引用记录缺 table/column/business key/tenant/fileConfig/storageProfile/bucket/objectKey/size/sha256/domain 任一必要字段时，Manifest validation 必须失败。
- AC-13：当 Manifest 要求 `requiresResourceDeltaProof=true`，但缺少 `resourceSnapshotId` 或 `resourceDeltaId`，或目标历史中该 delta 不是 `completed_verified` 时，deploy-precheck 必须输出 `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED` 并阻断远程变更。
- AC-14：在包含 10000 个已索引资源对象且本次只新增 3 个对象的测试数据下，resource-delta-service 必须只计划复制 3 个新增对象，并在执行后记录 size/sha256 校验通过；不得全量 mirror 全部对象。
- AC-15：当目标 MinIO/NAS 中相同 objectKey 的 sha256 与源 snapshot 不一致时，resource delta 必须标记 conflict 并失败；不得覆盖目标对象。
- AC-16：资源删除在 delta 中必须记录 tombstone/orphaned；验收必须证明流程不物理删除 MinIO/NAS 对象。
- AC-17：deploy-precheck 必须只接受 `test`、`prod`、`backup` 逻辑环境；Manifest 或通用发布逻辑中出现具体目标 IP、SSH 凭据或明文 endpoint secret 时必须失败。
- AC-18：当 target config 缺失、schemaVersion 不支持、environmentCode 与用户选择不一致、storageProfileId 或 dockerProfileId 不匹配时，deploy-precheck 必须失败并在任何 scp、docker、SQL、MinIO 写操作前停止。
- AC-19：deploy-precheck 必须校验 Manifest checksum、artifact sha256、artifact cache 可访问性、schema/data history、resource delta proof、磁盘/Docker/MinIO 只读状态；任一 blocking gate 失败时不得执行部署。
- AC-20：`deploy-release` 成功前必须执行 post-verify，至少验证后端健康、前端/Website 静态资源 readback、schema/data history readback、required-data verifySql、file config/domain/resource reference readback；verify 失败时状态必须为 `deployed_not_verified`。
- AC-21：每个发布包必须包含 rollbackPlan；缺少上一应用 image digest/slot、schema rollback 或 irreversible 标记、required-data compensation、资源恢复证明任一必要项时，deploy-precheck 必须阻断。
- AC-22：执行 rollback 后必须验证应用 digest、schema/data readback 和资源引用 readback；任一失败时状态必须为 `rollback_not_verified`，不得标记恢复成功。
- AC-23：Manifest Executor 执行每个步骤时必须写入 OperationEvidence，包含 operationId、packageId、environmentCode、step、status、startedAt、finishedAt、logPath、errorCode；缺证据时独立验收不放行。
- AC-24：所有失败结果必须包含错误码、缺失或冲突对象、影响范围、当前阶段和下一步动作；测试必须断言这些字段存在。
- AC-25：report-only 阶段的工具必须在输出中标记 `mode=report-only` 和 `changesBuildExitCode=false` 或 `changesDeployExitCode=false`；blocking 阶段相同 blocker 必须改变结果并停止对应 build/deploy。
- AC-26：legacy v0 包进入 v1-only deploy path 时必须失败；若使用 legacy adapter，报告必须明确 `legacyPackage=true`，且不得把 legacy 包视为 Manifest v1 校验通过。
- AC-27：后续每个实现 milestone 必须先在执行日志记录 BDD 场景，再提交 RED 失败测试证据，再最小实现 GREEN，再运行 REGRESSION；缺少任一证据时主 agent 不得标记完成。
- AC-28：涉及前端或 Runtime Control 用户路径的验收必须使用 Playwright 登录真实测试租户并执行真实路径；不得用接口绕过或 mock 数据替代。
- AC-29：子 agent worker 完成实现后，独立 tester/reviewer 必须按本 PRD 的 AC 编号逐项映射验证；未映射 AC 或未验证 AC 必须作为不放行项记录。
- AC-30：最终方案评审必须确认没有新增 fallback、mock success、静默降级、自动全量重建、自动 URL 改写、全库覆盖或全量大文件 mirror 作为默认路径；发现任一项必须退回修改。
