# Smart Release 实施路线图

## 原则

- 每阶段都必须能独立验证。
- 每阶段都只增强门禁或可观测性，不破坏当前可用发布链路。
- 不允许在未具备证据时切换默认发布路径。
- 新能力先 `report-only`，再 `blocking`，最后接管执行。

## Phase 0：文档与契约冻结

目标：

- 固化 ADR、系统设计、领域模型、状态机和迁移计划。
- 明确不继续把长期逻辑堆进 `publish-int-ruoyi.ps1`。

交付：

- ADR。
- manifest schema 草案。
- data ownership registry 草案。
- resource manifest 草案。
- Runtime Control 状态机草案。

验收：

- 文档评审通过。
- 禁止项清单明确。
- 后续每个实现任务能从文档引用验收门禁。

## Phase 1：Manifest v1 校验器

目标：

- 先定义发布包契约，不改变执行路径。

交付：

- `manifest.schema.json`
- `manifest-validator`
- 包完整性校验。
- 禁止项扫描：密钥、硬编码 IP、包外文件引用。

验收：

- 缺 manifest 失败。
- manifest 字段缺失失败。
- 包内文件未声明失败。
- manifest 声明文件缺失失败。
- 发布包包含密钥样式字符串失败。
- `smart-release` 无 baseline manifest 失败。

## Phase 2：Release Intake Report-only

目标：

- 在不阻断当前构建的情况下，先生成源码、schema、data、resource 差异报告。

交付：

- `change-set.json`
- `local-schema-fingerprint.json`
- `schema-change-report.json`
- `data-change-manifest.json`
- `resource-reference-manifest.json`
- Runtime Control 展示 intake report。

验收：

- 手工增加本地字段能出现在 schema-change-report。
- 手工新增菜单/字典能通过 registry extractor 出现在 data-change-manifest。
- 未分类数据变化进入 `unclassified-local-change`。
- 报告不改变发布执行结果。

## Phase 3：Release Intake Blocking

目标：

- 将未声明变化从报告升级为构建阻塞。

交付：

- schema drift blocker。
- required-data ownership blocker。
- resource reference prepared blocker。

验收：

- 本地表结构变了但没有 migration，构建失败。
- required-data 变化没有 registry，构建失败。
- 新增文件引用没有 resourceSnapshot/resourceDelta，构建失败或部署前失败。
- 错误信息包含缺失对象、影响范围、下一步动作。

## Phase 4：Schema/Data History

目标：

- 让数据库迁移和必要数据迁移可重复、可追踪、可阻断 checksum drift。

交付：

- `release_schema_history`
- `release_data_history`
- migration executor。
- required-data executor。
- readback verify。

验收：

- 同版本 SQL checksum 改变失败。
- 已执行且 checksum 一致记录 `already_applied`。
- required-data 缺 tenant scope 失败。
- 跨环境主键覆盖失败。

## Phase 5：Immutable Artifact Cache 与组件级 Smart Build

目标：

- 让小改动不再全量构建所有组件。

交付：

- artifact cache 目录规范。
- component hash。
- dependency closure hash。
- build toolchain hash。
- `build-decisions.json`。
- backend/frontend/website 组件级复用。

验收：

- 只改前端，不重新构建后端。
- 只改 Website，不重新构建后端和管理前端。
- 只改 required-data，不重新构建应用。
- 删除缓存或篡改 checksum 时 `smart-release` 失败，不自动 full-release。

## Phase 6：发布阶段 Resource Check

目标：

- 普通发布不搬大文件，但能发现目标缺对象、错 domain、错 bucket、错 config。

交付：

- `resource-reference-manifest.json`
- `storage-profile` 校验。
- MinIO HEAD/stat 校验。
- URL domain policy 校验。
- `resource-check-only` 包类型。

验收：

- 目标 `infra_file_config` 错误时 precheck 失败。
- 数据库 URL 指向错误环境 domain 失败。
- MinIO 缺对象失败。
- sha256/size 不匹配失败。
- 不自动改 URL、不自动上传缺对象。

## Phase 7：备份/恢复 Resource Delta

目标：

- 支持 10000 文件场景下只同步新增或变化对象。

交付：

- `resource-index`
- `resource-manifest`
- `resource-delta`
- `release_resource_delta_history`
- 初次索引报告。
- delta conflict 报告。

验收：

- 初次索引可分批、可恢复。
- 10000 文件新增 3 个，只 copy 3 个。
- 相同 objectKey 不同 sha256 进入 conflict 并失败。
- tombstone 不物理删除对象。
- 恢复后 databaseReferenceSetHash 与 resource-manifest 一致。

## Phase 8：Runtime Control 状态机与 UI

目标：

- Runtime Control 不只显示脚本日志，而是显示发布包状态、门禁证据和下一步动作。

交付：

- 发布包详情页。
- changeSet 展示。
- build/reuse 决策展示。
- intake/precheck/verify 证据展示。
- resourceDelta 状态展示。
- 状态机按钮启停。

验收：

- precheck 失败时按钮不可继续部署。
- verify 失败不能标记测试通过。
- 缺资源 delta 显示明确阻塞原因。
- 每个操作可打开对应日志和 manifest。

## Phase 9：Manifest Executor 接管

目标：

- 将 `publish-int-ruoyi.ps1` 从决策者降级为执行器，逐步抽离复杂逻辑。

交付：

- manifest executor。
- PowerShell legacy adapter。
- 新旧包兼容策略。

验收：

- v0 legacy 包仍可按现有流程发布。
- v1 manifest 包必须走新校验器。
- 新 executor 与旧脚本在相同发布包上产生一致 verify 结果。

## 推荐实施优先级

最先做：

1. Manifest v1 校验器。
2. Release Intake report-only。
3. Release Intake blocking。
4. Schema/Data history。

原因：

- 这些阶段直接解决“本地有、服务器没有”的失败根因。
- 风险低，不急于改变构建和部署执行器。
- 能提前暴露 SQL、数据、资源契约缺口。

后做：

- artifact cache。
- resource delta。
- Runtime Control UI 深度集成。
- manifest executor 接管。
