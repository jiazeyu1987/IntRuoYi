# PRD：Manifest v1 校验器 + Release Intake Report-only

## Purpose and Scope

本 PRD 定义 Phase 1 的行为目标和边界：Manifest v1 校验器与 release-intake report-only。

## 1. 背景

当前发布包可以构建和部署，但表结构、必要数据、资源引用变化仍主要依赖人判断。长期目标是 Smart Release，但不能直接一次性接管构建和部署。本阶段先做只读报告和契约校验，让系统能看见变化和问题。

## 2. 用户与角色

- 发布负责人：在 Runtime Control 或命令行触发构建发布包，需要知道发布包是否满足新契约。
- 开发人员：修改代码、数据库结构、必要数据或资源引用，需要知道哪些变化还没有被 migration/registry/resource manifest 接住。
- 运维人员：部署测试服、备份服，需要知道发布包里有没有隐藏风险。

## 3. 目标

## Requirements

- 让发布包具备 Manifest v1 契约。
- 让 validator 能发现 manifest 缺字段、包内文件不匹配、硬编码 IP、密钥样式字符串等问题。
- 让 release-intake report-only 能发现本地 schema、required-data、resource reference 差异。
- 报告结果写入发布包或本地 cache，供 Runtime Control 后续展示。

## 4. 非目标

- 不阻断当前 `build-release`。
- 不实现真实 `smart-release`。
- 不复用缓存产物。
- 不执行 SQL。
- 不同步 MinIO 文件。
- 不要求所有业务表马上纳入 registry。

## 5. 用户故事

## BDD Scenarios

### US-1：发布负责人查看 Manifest v1 报告

Given 发布包构建完成  
When validator 扫描发布包  
Then 输出 `manifest-validation-result.json`，列出 pass/warning/failed 项。

### US-2：开发人员发现未声明 schema drift

Given 开发人员手工在本地数据库新增字段  
When 运行 release-intake report-only  
Then `schema-change-report.json` 标出 `added-column`，并提示需要 migration。

### US-3：开发人员发现必要数据未归类

Given 本地数据库中新增一条业务配置数据  
When 该表不在 data ownership registry 中  
Then `data-change-manifest.json` 把变化归入 `unclassified-local-change`，不打包为 required-data。

### US-4：发布负责人看到资源引用风险

Given 本次数据引用新增文件对象  
When release-intake 生成资源引用报告  
Then `resource-reference-manifest.json` 列出 object key、bucket、file config、domain 和 resource prepared 状态。

## 6. 业务规则

- Manifest v1 validator 的失败不阻断 legacy 发布执行，但必须在报告中明确 `status=failed`。
- Report-only 阶段所有 blocker candidate 只报告，不改变当前发布脚本返回码。
- Manifest v1 包不得包含密钥、硬编码目标 IP 或未声明包内文件。
- `smart-release` 类型必须有 `baselineManifestId`，即使 report-only 阶段也必须报告缺失为 failed。
- release-intake 只能用只读数据库连接采集 schema/data/resource 信息。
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

## 8. 验收标准

## Acceptance Criteria

- validator 能输出 JSON 结果并覆盖缺字段、未声明文件、硬编码 IP、密钥样式字符串、smart-release 缺 baseline。
- release-intake 能输出 schema、data、resource 三类报告。
- report-only 不改变现有发布执行成功/失败。
- 所有报告包含错误码、影响范围和建议下一步。

## 9. 风险

- 本地数据库可能包含大量历史调试数据，report-only 可能产生噪声。
- schema fingerprint 需要先限定 MySQL 对象范围，否则报告过大。
- data ownership registry 第一批范围不能过大，否则容易误发布业务数据。

## 10. 后续升级

- Phase 1 稳定后，将未声明 schema drift 从 report-only 升级为 blocking。
- 再逐步启用 required-data blocking、resource reference blocking 和 artifact cache。

## Open Questions

- 本地只读数据库连接配置文件路径由 Runtime Control 管理还是由命令行参数指定。
- baseline manifest 第一版选择最近一次成功发布包还是用户显式选择。
- 首批 data ownership registry 的 ownedFields/forbiddenOverwriteFields 需要逐表确认。
