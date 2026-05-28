# BDD Scenarios：电子签名治理增强

## Purpose and Scope

本文定义电子签名治理增强的行为场景，供后续严格 TDD 和 E2E 使用。

## Evidence Reviewed

- `docs/product/prd.md`
- `docs/system/*`
- `docs/quality/csv-quality-system-package.md`

## Feature Scenarios

BDD: 长期留存预检成功 -> Given 测试环境 bucket 已开启 versioning、Object Lock 和 retention 权限, When 系统管理员执行留存预检, Then 系统记录能力矩阵、策略版本和 evidence hash。

BDD: 恢复演练证明签名证据可恢复 -> Given 已存在含 DCC 签名证据和 eDHR 归档的恢复点, When 运维在验证环境恢复并下载样例文件, Then 数据库记录、对象内容和 SHA-256 均匹配。

BDD: 质量人员创建周期审阅批次 -> Given 质量人员具备审阅权限且 owner、周期、规则版本齐备, When 创建并汇聚批次, Then 系统生成冻结快照和 `snapshotHash`。

BDD: 异常签名证据进入整改 -> Given 审阅明细存在 hash mismatch 或 `HISTORICAL_UNBOUND`, When 质量人员审阅该项, Then 系统要求整改或例外批准。

BDD: CSV 包批准进入发布门禁 -> Given URS/FRS/IQ/OQ/PQ、追溯矩阵、SOP、培训、变更控制均批准, When release reviewer 执行门禁, Then 质量包状态可作为 GO 证据之一。

BDD: 跨模块策略源约束签名动作 -> Given 统一策略版本已激活且模块 adapter 已注册, When DCC/eDHR/Showroom/IntAuth 发起签名动作, Then 动作含义、授权、失败行为和证据字段按策略执行。

## Failure Scenarios

BDD: 缺 Object Lock 必须失败 -> Given bucket 未开启 Object Lock, When 执行留存预检, Then 系统返回 blocker，不得降级为普通备份成功。

BDD: 审阅签字前存在开放整改 -> Given 批次仍有 `OPEN` 或 `OVERDUE` 整改, When 质量人员提交签字, Then 系统拒绝并列出阻塞项。

BDD: 策略动作未注册 -> Given 模块提交未定义 actionCode, When 请求签名, Then 系统 fail fast，业务状态不推进。

## Boundary Scenarios

BDD: 正式环境只读验证 -> Given 正式租户数据不得修改, When reviewer 验证治理页面, Then 只能读取证据并不得触发写请求。

BDD: 历史签名保留风险标识 -> Given 历史签名缺少新证据 hash, When 批次汇聚, Then 系统标记历史风险并纳入审阅，不补造成新签名。

## Open Questions

- 首个真实 E2E 使用哪些测试租户记录需确认。
- 审阅签字使用哪种签名服务需确认。

## Test Blockers

- 缺测试租户、签名密码、Object Lock 测试 bucket、恢复演练权限或质量 owner 时，真实 E2E 不能执行。

