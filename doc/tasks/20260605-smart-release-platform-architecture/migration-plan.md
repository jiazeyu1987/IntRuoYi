# Smart Release 迁移计划

## 目标

把当前脚本式发布链路平滑迁移到 manifest 驱动发布平台，同时保留当前测试服/备份服可用发布能力。

## 迁移原则

- 不一次性替换当前发布脚本。
- 新能力先 report-only，再 blocking，再接管执行。
- legacy 发布包继续可识别、可部署、可回滚。
- v1 manifest 包必须执行新门禁。
- 每一步迁移都有回退方案。

## 当前状态

当前链路能力：

- `build-release` 构建发布包。
- `deploy-release` 部署发布包。
- `mark-tested` 标记测试通过。
- Runtime Control 按按钮触发操作。
- 发布包已有 `release-manifest.json`。
- 支持 `code-only` 与 `with-data`。
- 已有基础镜像离线 tar 校验。
- 已有部分 required SQL、MinIO snapshot、DCC inventory 和目标 MinIO 绑定校验。

当前限制：

- manifest 不是完整发布契约。
- 本地 DB 手工改表/改数据不能系统化捕获。
- required-data ownership 不明确。
- resource-index/resource-delta 不完整。
- smart-release 缓存复用尚未实现。
- PowerShell 脚本仍承担过多决策。

## 迁移阶段

### Stage A：识别 legacy 与 v1 包

动作：

- 保留现有 `release-manifest.json` 作为 legacy v0。
- 新增 v1 manifest schema。
- Runtime Control 展示包类型：`legacy` 或 `manifest-driven`。

回退：

- v1 校验器失败时，不影响 legacy 包发布。

### Stage B：新增只读 manifest validator

动作：

- 对新构建包生成 v1 manifest 草案。
- validator 只出报告，不阻断当前发布。

回退：

- 关闭 v1 validator 展示，不影响构建。

### Stage C：release-intake report-only

动作：

- 生成 schema/data/resource 差异报告。
- Runtime Control 展示“未声明变化”。

回退：

- report-only 不改变发布执行。

### Stage D：schema drift blocking

动作：

- 本地 schema drift 未绑定 migration 时阻断 `smart-release`。
- `full-release` 也必须记录 schema drift 结果。

回退：

- 可临时仅对 `smart-release` 启用 blocking，legacy build-release 保持旧路径，但必须记录风险。

### Stage E：required-data blocking

动作：

- 引入 `data-ownership-registry`。
- required-data extractor 只允许 registry 覆盖字段。
- 未拥有数据变化阻断。

回退：

- 可先对 system/infra 菜单权限字典配置启用，DCC/MES/展厅业务数据保持 report-only。

### Stage F：artifact cache smart build

动作：

- `full-release` 写 immutable artifact cache。
- `smart-release` 复用未变化组件。
- Runtime Control 展示 build/reuse 决策。

回退：

- `smart-release` 失败时提示显式执行 `full-release`，但不能自动降级。

### Stage G：resource reference precheck

动作：

- 发布包生成 resource-reference-manifest。
- 部署前检查 domain/file_config/bucket/object。
- 新增资源引用必须有 resourceSnapshot/resourceDelta。

回退：

- 对 `resource-check-only` 先启用 blocking，对普通 code-only 先 report-only；达到稳定后全部 blocking。

### Stage H：resource delta 备份/恢复

动作：

- 建立 resource-index。
- 实现 resource-manifest 和 delta。
- 备份/恢复记录 `completed_verified`。

回退：

- resource-index 不完整时，禁止宣称资源 delta 可用于发布门禁；旧备份恢复路径保留但标记不满足 smart-release 资源门禁。

### Stage I：manifest executor 接管

动作：

- 新 executor 根据 manifest 执行。
- PowerShell 脚本变为 legacy adapter 或底层命令集合。

回退：

- v0 legacy 包仍使用原脚本。
- v1 manifest 包失败不得降级到 legacy 执行。

## 数据迁移

新增表建议分阶段：

1. `release_package_history`
2. `release_operation_history`
3. `release_schema_history`
4. `release_data_history`
5. `release_resource_delta_history`
6. `release_artifact_cache_history`

迁移策略：

- 所有新增表先空表上线。
- legacy 操作逐步回填最小字段。
- v1 操作写完整字段。
- 不修改业务主表含义。

## 兼容策略

legacy 包：

- 继续支持现有测试服/备份服发布。
- 显示为 `legacyPackage=true`。
- 只具备现有门禁。

v1 包：

- 必须通过 manifest validator。
- 必须有 intake evidence。
- 必须有 schema/data/resource/artifact 相关门禁。

## 风险控制

- 第一阶段不改变生产发布路径。
- 任何新门禁上线前先 report-only 至少一个完整发布周期。
- 每个 blocking 门禁必须能给出明确错误码和下一步动作。
- 不允许在部署阶段才发现构建阶段应该发现的问题。

## 完成定义

迁移完成时应满足：

- 日常发布默认 `smart-release`。
- 表结构和 required-data 变化在构建前被捕获。
- 小改动只构建变化组件。
- 新增文件引用必须绑定已验证 resourceDelta。
- Runtime Control 能展示完整状态机和证据。
- legacy 脚本不再拥有发布决策权。
