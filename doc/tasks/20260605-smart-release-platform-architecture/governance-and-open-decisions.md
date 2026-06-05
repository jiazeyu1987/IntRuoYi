# Smart Release 治理与未决决策

## 治理原则

- 发布契约优先于脚本逻辑。
- 新门禁先 report-only，再 blocking。
- 任何 blocking 门禁都必须有错误码、影响范围和下一步动作。
- 任何缓存复用都必须可追溯到 immutable artifact cache。
- 任何 required-data 都必须可追溯到 data-ownership-registry。
- 任何新增文件引用都必须可追溯到 resourceSnapshot 或 resourceDelta。
- Runtime Control 不允许显示假成功。

## 需要用户或团队确认的决策

### D1：Artifact Cache 存储位置

候选：

- NAS 目录。
- 独立制品库。
- NAS 作为短期缓存，后续迁移制品库。

建议：

- 先用 NAS 作为 immutable artifact cache，路径按 digest 只追加保存；文档和 manifest 保留 `artifactCacheProfile`，后续可迁移制品库。

未决原因：

- 需要确认长期是否有正式制品库预算和运维能力。

### D2：Schema Migration 工具

候选：

- 继续使用版本化 SQL + 自定义 history。
- 引入 Flyway。
- 引入 Liquibase。

建议：

- 第一阶段使用版本化 SQL + 自定义 history，避免一次引入新框架影响现有发布链路。

未决原因：

- 需要评估现有 SQL 目录和多租户数据结构。

### D3：Release Intake 使用哪个数据库作为基准

候选：

- 本机开发库。
- 集成构建库。
- 测试租户专用库。

建议：

- 使用受控集成构建库作为正式 intake 基准；本机只允许做预检查报告。

未决原因：

- 当前本机数据库可能包含手工调试数据，不适合直接作为正式发布来源。

### D4：Required-data Ownership 首批覆盖范围

候选：

- system/infra 菜单、权限、字典、配置。
- DCC 审核矩阵和审批路线。
- 展厅产品基础数据。
- MES/ERP 业务基础数据。

建议：

- 首批只覆盖 system/infra 菜单、权限、字典、配置，再覆盖 DCC 审核矩阵。业务数据后续逐模块评审。

未决原因：

- 业务数据字段 ownership 和禁止覆盖字段需要逐表确认。

### D5：Resource-index 初次建立时机

候选：

- 发布前临时建立。
- 备份/恢复专项任务建立。
- 目标环境定期后台维护。

建议：

- 作为备份/恢复专项任务建立，不混入普通发布。

未决原因：

- 初次索引可能耗时较长，需要运维窗口和失败恢复策略。

### D6：Runtime Control UI 改造范围

候选：

- 只在现有页面增加状态标签。
- 新增发布包详情页。
- 新增完整发布工作台。

建议：

- 先新增发布包详情页，展示 manifest、changeSet、precheck、verify、resourceDelta，再逐步演进工作台。

未决原因：

- 需要结合当前运行控制台页面容量和交互复杂度评估。

## 禁止的治理做法

- 为了赶发布，把 failed gate 改成 warning。
- 为了快，把 cache miss 自动变成 full-release。
- 为了页面显示成功，把 verify_failed 标成 succeeded。
- 为了补文件，在普通发布阶段全量同步 MinIO。
- 为了省事，把本地库全量覆盖测试服或备份服。
- 为了减少字段设计，把 required-data ownership 省略。

## 阶段批准点

每个阶段进入 blocking 前必须确认：

- report-only 至少跑过一个完整发布周期。
- RED/GREEN 测试已覆盖失败和成功路径。
- Runtime Control 能显示阻塞原因。
- 有回退到上一阶段的方式。
- 不会影响 legacy 发布包的必要发布能力。
