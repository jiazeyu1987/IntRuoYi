# ADR-0001：从脚本式发布升级为 Manifest 驱动发布平台

## 状态

Proposed for implementation planning。

本 ADR 记录长期技术方向，不代表已经开始实现，也不替代后续分阶段实施任务的用户确认。

## 背景

当前 IntRuoyi 发布链路主要由 `publish-int-ruoyi.ps1` 和 Runtime Control 操作按钮驱动。现有链路已经具备发布包构建、部署到测试服/备份服、测试通过标记、基础镜像离线 tar 校验、NAS 发布包和部分 SQL/MinIO 校验能力。

但用户的长期目标已经超过“修一个脚本参数”的范围：

- 打包要更快，未变化组件、模块、镜像、SQL、数据、资源不应重复构建或同步。
- 表结构、必要数据、资源引用发生变化时，测试服/备份服发布不应频繁因为“本地有、服务器没有”失败。
- DCC、展厅等模块可能有大量文件，备份/恢复必须支持资源增量，不能每次全量搬运 10000 个文件。
- 发布目标不能写死 IP，目标配置必须来自受控环境配置。
- 发布失败必须 fail fast，不允许静默降级、吞异常、跳过校验或伪造成功。

如果继续把这些逻辑堆进一个 PowerShell 脚本，长期会出现：

- 发布规则分散，难以审计。
- 缓存复用、schema 差异、required-data ownership、资源快照、目标配置等边界互相缠绕。
- 出错位置晚，发布到一半才发现缺 SQL、缺文件、配置错。
- Runtime Control 只能显示脚本结果，无法解释发布包为什么可发布、为什么复用某个产物、为什么阻塞。

## 决策

采用 Manifest 驱动的发布平台架构。

核心决策：

- 发布包行为由版本化 manifest 和子契约驱动，脚本只执行 manifest 声明的动作，不自行猜测。
- 构建前必须有 `release-intake`，捕获源码、数据库 schema、required-data、资源引用变化。
- `smart-release` 只复用 immutable artifact cache 中已验证的产物；缓存缺失或 digest 不匹配直接失败。
- schema migration、required-data、resource reference、resource delta 都有独立 manifest、history 和 verify。
- 普通发布默认不搬真实大文件；新增文件引用必须绑定已验证的 `resourceSnapshotId` 或 `resourceDeltaId`。
- Runtime Control 从“按钮触发脚本”逐步升级为“发布状态机 + 证据展示 + 门禁解释”的操作台。

## 备选方案

### 方案 A：继续增强 `publish-int-ruoyi.ps1`

优点：

- 初期改动小。
- 可以直接复用现有执行路径。

缺点：

- 发布规则继续集中在脚本里，长期不可维护。
- 难以表达复杂状态机、数据 ownership、资源索引和缓存治理。
- 很容易形成隐藏 fallback 或临时绕过。

结论：拒绝作为长期方案。可以作为过渡执行器保留，但不再让它拥有发布决策权。

### 方案 B：拆成多个独立微服务后分别发布 DCC/MES/展厅

优点：

- 发布粒度最细。
- 单模块变更理论上可以只部署单服务。

缺点：

- 当前后端运行形态仍是 `yudao-server.jar` 和单 backend 镜像。
- 拆服务会引入服务治理、事务、接口稳定性、配置、监控、回滚等大量复杂度。
- 为解决打包慢而直接拆服务，投入和风险不匹配。

结论：暂不采用。后端模块级增量只用于编译和测试影响分析，不改变当前部署单元。

### 方案 C：Manifest 驱动发布平台

优点：

- 发布行为可审计、可验证、可分阶段落地。
- 能同时解决快速构建、schema/data/资源门禁、大文件增量、目标配置和状态追踪。
- 可以保留现有脚本作为过渡执行器，逐步迁移。

缺点：

- 前期设计和契约定义成本高。
- 早期 fail-fast 会暴露大量未声明 SQL、数据和资源问题。
- 需要新增数据模型、历史记录、manifest 校验器、Runtime Control 展示。

结论：采用。

## 影响范围

- 发布脚本：逐步从决策者降级为 manifest executor。
- Runtime Control：新增发布状态机、门禁结果、changeSet、缓存复用、资源 delta 状态展示。
- 数据库：新增发布历史表、schema/data history、资源索引和资源同步历史。
- NAS/制品库：新增 immutable artifact cache 和 manifest 存储。
- 备份/恢复：新增 resource-index、resource-manifest、resource-delta、resourceSnapshot 与 dbSnapshot 绑定。
- 开发流程：表结构、必要数据、资源引用变化必须先进入 release-intake 证据。

## 关键约束

- 不允许 `smart-release` 自动降级为 `full-release`。
- 不允许未声明 schema drift 继续构建。
- 不允许未进入 `data-ownership-registry` 的本地数据变化进入发布包。
- 不允许发布包携带密钥。
- 不允许目标 IP 写死在发布逻辑中。
- 不允许普通发布阶段全量搬运大文件。
- 不允许物理删除 MinIO 对象作为默认删除策略。
- 不允许 verify 失败后标记发布成功。

## 迁移路径

1. 先定义 manifest schema 和只读校验器，不改变现有发布执行。
2. 增加 `release-intake report-only`，只生成差异报告。
3. 将未声明 schema drift 从 warning 升级为 build blocker。
4. 引入 `data-ownership-registry` 和 required-data history。
5. 引入 immutable artifact cache 和组件级 smart-release。
6. 引入 resource reference precheck 和 resource-check-only。
7. 引入 resource-index/resource-delta，接管大文件备份/恢复增量。
8. Runtime Control 展示完整状态机和证据。
9. 逐步拆出 manifest executor，降低 PowerShell 脚本复杂度。

## 回滚与重新评估条件

回滚条件：

- manifest 校验器误判导致正常发布无法进行。
- artifact cache 复用规则出现 digest 错配。
- resource-index 未完成却被错误用于发布门禁。
- Runtime Control 状态机与实际脚本执行状态不一致。

重新评估条件：

- 后端真正拆成多个独立服务。
- 资源存储从 MinIO/NAS 迁移到其他对象存储。
- 引入正式 CI/CD 平台或制品库。
- 发布包需要支持多地区、多机房或蓝绿部署。

## 验证影响

每个实施阶段必须有独立 RED/GREEN：

- 缺 manifest 必须失败。
- 未声明 schema drift 必须失败。
- 缓存缺失不能自动 full-release。
- required-data 缺 ownership 必须失败。
- 新增文件引用缺 resourceDelta 必须失败。
- verify 失败不得标记成功。

## 关联文档

- `final-design.md`
- `system-design.md`
- `domain-model-and-contracts.md`
- `state-machine.md`
- `implementation-roadmap.md`
- `test-plan.md`
- `migration-plan.md`
