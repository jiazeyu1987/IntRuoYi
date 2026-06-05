# PRD：Manifest v1 + Build Intake + Deploy Precheck Report-only

## Purpose and Scope

本 PRD 定义 Phase 1 的行为目标和边界：Manifest v1 校验器、`build-release` 阶段 release-intake report-only、`deploy-release` 阶段 deploy-precheck report-only。

## 1. 背景

当前发布包可以构建和部署，但表结构、必要数据、资源引用变化仍主要依赖人判断；部署到测试服、备份服或正式服时，也缺少结构化目标兼容性检查。长期目标是 Smart Release，但不能直接一次性接管构建和部署。本阶段先做只读报告和契约校验，让系统在构建和部署两个动作上都能看见变化和问题。

## 2. 用户与角色

- 发布负责人：在 Runtime Control 或命令行触发构建发布包，需要知道发布包是否满足新契约；触发部署时，需要知道目标环境是否匹配发布包要求。
- 开发人员：修改代码、数据库结构、必要数据或资源引用，需要知道哪些变化还没有被 migration/registry/resource manifest 接住。
- 运维人员：部署测试服、备份服或正式服，需要知道发布包里有没有隐藏风险，以及部署目标配置是否匹配。

## 3. 目标

## Requirements

- 让发布包具备 Manifest v1 契约。
- 让 validator 能发现 manifest 缺字段、包内文件不匹配、硬编码 IP、密钥样式字符串等问题。
- 让 `build-release` 的 release-intake report-only 能发现本地 schema、required-data、resource reference 差异。
- 让 `deploy-release` 的 deploy-precheck report-only 能发现目标配置缺失、目标环境不匹配、资源增量未准备、legacy 包风险等问题。
- 报告结果写入发布包或本地 cache，供 Runtime Control 后续展示。

## 4. 非目标

- 不阻断当前 `build-release`。
- 不阻断当前 `deploy-release`。
- 不实现真实 `smart-release`。
- 不复用缓存产物。
- 不执行 SQL。
- 不同步 MinIO 文件。
- 不修改远程服务器。
- 不要求所有业务表马上纳入 registry。

## 5. 用户故事

## BDD Scenarios

### US-1：发布负责人查看 Manifest v1 报告

Given 发布包构建完成  
When validator 扫描发布包  
Then 输出 `manifest-validation-result.json`，列出 pass/warning/failed 项。

### US-2：开发人员发现未声明 schema drift

Given 开发人员手工在本地数据库新增字段  
When 运行 build-release 的 release-intake report-only  
Then `schema-change-report.json` 标出 `added-column`，并提示需要 migration。

### US-3：开发人员发现必要数据未归类

Given 本地数据库中新增一条业务配置数据  
When 该表不在 data ownership registry 中  
Then `data-change-manifest.json` 把变化归入 `unclassified-local-change`，不打包为 required-data。

### US-4：发布负责人看到资源引用风险

Given 本次数据引用新增文件对象  
When release-intake 生成资源引用报告  
Then `resource-reference-manifest.json` 列出 object key、bucket、file config、domain 和 resource prepared 状态。

### US-5：运维人员部署前看到目标配置缺失

Given 发布人员选择部署到逻辑环境 `test`  
When deploy-precheck 找不到服务器侧目标配置  
Then 输出 `deploy-precheck-result.json`，code=`DEPLOY_TARGET_CONFIG_MISSING`，不从发布包或脚本文本中推断 IP。

### US-6：运维人员部署前看到目标环境不匹配

Given 发布包 Manifest v1 声明只允许 `test`  
When 发布人员选择部署到 `backup`  
Then deploy-precheck 输出 `DEPLOY_TARGET_REQUIREMENT_MISMATCH`，并报告 manifest 允许值和当前选择值。

### US-7：大文件资源增量未准备时先报告

Given DCC 或其他模块新增了少量文件，但历史文件总量很大  
When Manifest v1 未声明可验证的 resource delta 或 snapshot  
Then deploy-precheck 输出 `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED`，避免把大文件问题留到部署中途才暴露。

## 6. 业务规则

- Manifest v1 validator 的失败不阻断 legacy 发布执行，但必须在报告中明确 `status=failed`。
- Build report-only 阶段所有 blocker candidate 只报告，不改变当前 `build-release` 返回码。
- Deploy report-only 阶段所有 blocker candidate 只报告，不改变当前 `deploy-release` 返回码。
- Manifest v1 包不得包含密钥、硬编码目标 IP 或未声明包内文件。
- `smart-release` 类型必须有 `baselineManifestId`，即使 report-only 阶段也必须报告缺失为 failed。
- release-intake 只能用只读数据库连接采集 schema/data/resource 信息。
- deploy-precheck 只能读取发布包、manifest、目标配置和本地可得元数据；需要远程探测时只能做授权范围内的只读探测。
- 测试服、正式服、备份服地址不得写死到 manifest、发布包或通用脚本；部署目标必须通过逻辑环境和服务器侧配置解析。
- data extractor 只能覆盖第一批 registry 声明的表和字段。
- 未归类数据变化不得进入 required-data。
- resource reference 报告只记录引用和准备状态，不上传文件。

## 7. 第一批 Data Ownership Registry 范围

Phase 1 只定义和验证 registry 结构，建议首批覆盖：

- 菜单：`system_menu`
- 角色菜单绑定：`system_role_menu`
- 字典类型：`system_dict_type`
- 字典项：`system_dict_data`
- 系统配置：`infra_config`
- 文件配置只读检查：`infra_file_config`

不覆盖：

- DCC 业务文件主表。
- MES/ERP 业务数据。
- 展厅产品业务数据。
- 用户上传内容。
- 审批结果和运行时状态。

## 8. 部署目标配置要求

目标配置属于服务器侧发布配置，不属于发布包内容。Phase 1 只定义读取和校验规则：

- 使用逻辑环境：`test`、`prod`、`backup`。
- 配置中可以记录对应 host、NAS、Docker profile、storage profile，但不得复制进 manifest。
- deploy-precheck 必须校验目标配置存在、schema version 支持、storage profile 与 manifest 要求匹配。
- deploy-precheck 不允许在缺少目标配置时继续推断默认服务器。

## 9. 验收标准

## Acceptance Criteria

- validator 能输出 JSON 结果并覆盖缺字段、未声明文件、硬编码 IP、密钥样式字符串、smart-release 缺 baseline。
- build-release intake 能输出 schema、data、resource 三类报告。
- deploy-release precheck 能输出目标配置、目标兼容性、资源增量准备状态、legacy 包风险报告。
- report-only 不改变现有构建和部署执行成功/失败。
- 所有报告包含错误码、影响范围和建议下一步。

## 10. 风险

- 本地数据库可能包含大量历史调试数据，report-only 可能产生噪声。
- schema fingerprint 需要先限定 MySQL 对象范围，否则报告过大。
- data ownership registry 第一批范围不能过大，否则容易误发布业务数据。
- deploy-precheck Phase 1 不阻断实际部署，因此只能降低未知风险，不能替代正式 blocking 门禁。

## 11. 后续升级

- Phase 1 稳定后，将未声明 schema drift 从 report-only 升级为 blocking。
- 再逐步启用 required-data blocking、resource reference blocking、deploy target blocking 和 artifact cache。
- 大文件场景后续进入资源 delta/snapshot 设计，部署只校验增量证明，不重复打包或重复备份全量文件。

## Open Questions

- 本地只读数据库连接配置文件路径由 Runtime Control 管理还是由命令行参数指定。
- baseline manifest 第一版选择最近一次成功发布包还是用户显式选择。
- 首批 data ownership registry 的 ownedFields/forbiddenOverwriteFields 需要逐表确认。
- deploy target config 的 schema 和 Runtime Control 读取路径需要确认。
- 远程只读探测是否进入 Phase 1 实现，取决于部署授权和凭据管理方式。
