# Request Analysis

## User Goal

用户要求在新的成对 worktree 中进行电子签名治理增强文档编写，由主 agent 作为 reviewer，启动 4 个子 agent 分别输出长期防篡改留存、签名周期性审阅、CSV/质量体系材料、跨模块统一策略文档。主 reviewer 必须确认文档可实现目标、遵循 BDD + 严格 TDD + subagent-driven、逻辑自洽且接口清晰后才可放行。

## Current System

- DCC 已具备电子签名授权、授权审计、密码校验、失败审计、失败锁定、签名证据 hash、签名证据校验和导出能力。
- eDHR 已具备 `FIELD_CHANGE`、`SUBMIT`、`APPROVE`、`REJECT`、`ARCHIVE_SEAL` 签名动作，字段审计 hash 链、审批追踪、关闭后归档和归档下载 SHA-256 校验已经进入主线。
- Showroom 存在审批签名业务链路，历史盘点显示其复用 DCC 授权/验签能力。
- IntAuth 存在平台级电子签名接口和路由，IntKB/IntBatchRecord 历史盘点显示存在电子签名调用。
- 当前仍缺正式的长期防篡改留存证据、周期性审阅闭环、CSV/质量体系包和跨模块统一策略源。

## Constraints

- 必须使用独立 worktree；前后端同名分支。
- 必须先有任务文档，再进入任何生产代码或正式文档修改。
- 不得引入 fallback、mock success、静默降级或默认成功。
- 不得修改正式租户数据或 live 审核矩阵。
- 所有中文文档按 UTF-8 写入和验证。
- 本轮只交付文档和后续代码实施计划，不实际修改生产配置、存储桶或正式数据。

## Unknowns

- 正式 MinIO 是否已经开启或允许开启 Object Lock、Versioning、Retention。
- 质量体系 owner、审阅周期、签字角色和培训记录存放方式尚未由业务确认。
- IntAuth 是否作为最终统一策略源，还是 DCC 现有策略先作为临时权威源，需要业务/架构确认。
- CSV 质量包的模板、审批人和归档位置尚未确认。

## Risks

- 把工程控制文档误写成法规认证结论，会形成合规误导。
- 跨模块统一策略如果不定义迁移边界，可能破坏现有 DCC/eDHR 已通过链路。
- 存储侧 WORM/Retention 若直接执行，可能对正式文件生命周期产生不可逆影响。
- 周期性审阅若缺责任人和签字确认，容易变成只读列表而非闭环。

## Validation Surface

- 文档结构校验：产品需求、系统设计、BDD/TDD 验收计划。
- 静态一致性校验：验收 ID、任务 ID、接口名、状态名、签名动作名跨文档一致。
- Reviewer gate：按用户 3 条放行标准审查目标可实现性、副作用、TDD/BDD、subagent-driven、接口清晰度。
- 后续实现验证入口：后端单元/集成测试、前端契约测试、Playwright 真实路径、恢复演练报告、CSV 追溯矩阵。

## Blocking Prerequisites

- 当前文档任务无阻塞。
- 后续代码实现前，必须确认 MinIO/Object Lock 可用性、质量体系 owner、跨模块统一策略权威源和测试环境恢复演练权限。

