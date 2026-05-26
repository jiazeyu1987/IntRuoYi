# 站内信告警 + 责任人矩阵开发文档

## 1. 目标、范围、非目标

### 目标

- 为当前系统第一条运维告警建立“只发站内信”的开发方案。
- 复用已确认存在的后端站内信能力：
  - `NotifyMessageSendApi#sendSingleMessageToAdmin`
  - `system_notify_template`
  - `system_notify_message`
- 复用已确认存在的前端站内信能力：
  - `/system/notify-message/my-page`
  - `get-unread-list`
  - `get-unread-count`
- 建立告警事件模型、责任人矩阵、严重级别、发送状态、失败处理与测试计划。
- 映射验收项 `AC-01`、`AC-02`、`AC-09`、`AC-11`，为后续实现提供可执行边界。

### 范围

- 后端：新增或扩展运维告警事件到站内信发送的应用服务，不新增外部通道。
- 数据：读取通知模板、系统用户、权限或责任人配置；必要时新增业务侧告警发送记录表或配置表，但不得改写芋道原生站内信发送语义。
- 前端：仅使用现有站内信入口查看告警消息；如需展示告警历史，应作为运维告警功能页另行设计，不能替代站内信中心。
- 测试：覆盖责任人解析、模板缺失、接收人缺失、发送成功、发送失败、正式用户误发防护。

### 非目标

- 不设计 webhook、短信、邮件、钉钉、飞书、企业微信或任何外部实时告警。
- 不设计 fallback、降级通道、静默跳过或默认成功。
- 不承诺夜间实时外部唤醒能力；该告警基于系统用户每日登录后查看站内信。
- 不影响已有业务站内信模板、消息、未读数、我的消息列表。
- 不向正式环境非责任人、非测试租户用户或未授权用户发送验证消息。

## 2. 站内信告警事件模型

### 告警事件字段

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `eventKey` | String | 是 | 告警事件唯一业务键，例如 `FOOLPROOF_RULE_CONFIG_MISSING` |
| `sourceModule` | String | 是 | 来源模块，例如防呆配置、审批路线、定时任务 |
| `severity` | Enum | 是 | 严重级别，见下文 |
| `tenantId` | Long | 是 | 告警归属租户；测试验证只能使用测试租户 |
| `businessId` | String | 否 | 关联业务对象 ID |
| `title` | String | 是 | 站内信标题，由模板参数生成 |
| `contentParams` | Map | 是 | 通知模板参数 |
| `occurredAt` | DateTime | 是 | 发生时间 |
| `dedupeKey` | String | 是 | 幂等键，防止同一事件重复刷屏 |
| `receiverRoleCode` | String | 是 | 责任人角色编码 |
| `receiverUserIds` | List<Long> | 是 | 解析后的站内信接收管理员用户 ID |
| `sendStatus` | Enum | 是 | 发送状态，见下文 |
| `failureReason` | String | 否 | 失败原因，失败时必须记录 |

### 严重级别

| 级别 | 含义 | 站内信策略 |
| --- | --- | --- |
| `P1_BLOCKER` | 阻断核心业务、可能导致流程无法继续 | 发送给模块主责人与平台运维负责人 |
| `P2_HIGH` | 影响关键配置或审批正确性，但尚未阻断全部流程 | 发送给模块主责人 |
| `P3_NORMAL` | 需要处理的配置风险、数据缺口或巡检异常 | 发送给模块责任组 |
| `P4_INFO` | 仅用于可追踪通知 | 默认不纳入第一条告警，除非验收项明确要求 |

第一条告警建议仅启用 `P1_BLOCKER` 与 `P2_HIGH`，避免将站内信中心变成低价值噪声源。

### 发送状态

| 状态 | 进入条件 | 后续处理 |
| --- | --- | --- |
| `PENDING` | 告警事件创建，尚未调用站内信发送 API | 进入发送流程 |
| `SENT` | `NotifyMessageSendApi#sendSingleMessageToAdmin` 返回成功 | 记录发送时间与接收人 |
| `FAILED_TEMPLATE_MISSING` | 未找到启用的通知模板 | 标记 blocker，不重试，不 fallback |
| `FAILED_RECEIVER_MISSING` | 责任人矩阵无法解析出接收人 | 标记 blocker，不重试，不 fallback |
| `FAILED_SEND_EXCEPTION` | 调用站内信发送 API 抛出异常或返回失败 | 记录原始异常，向调用方抛出，不吞掉 |
| `SKIPPED_DUPLICATE` | 命中 `dedupeKey` 幂等记录 | 仅记录去重结果，不重复发送 |

### 失败处理

- 缺通知模板：必须停止发送并报告 blocker，不能临时拼接消息绕过模板。
- 缺接收人：必须停止发送并报告 blocker，不能发送给默认管理员、当前登录人或全部管理员。
- 发送 API 失败：必须保留异常上下文并向上抛出，不能吞异常、不能写默认成功。
- 重复事件：只允许基于 `dedupeKey` 做显式去重；去重结果应可审计。
- 任何失败都不得切换到短信、邮件、webhook、钉钉等外部通道。

## 3. 接收人 / 责任人矩阵

### 责任人矩阵

| 告警事件 | 严重级别 | 接收人角色 | 责任人来源 | 处理责任 | blocker 条件 |
| --- | --- | --- | --- | --- | --- |
| 防呆规则关键配置缺失 | `P1_BLOCKER` | `FOOLPROOF_OWNER`、`OPS_OWNER` | 系统用户与权限/角色配置 | 防呆模块主责人确认配置，运维负责人跟踪恢复 | 任一角色无可用用户 |
| 审批路线责任人缺失 | `P1_BLOCKER` | `APPROVAL_ROUTE_OWNER`、`OPS_OWNER` | 系统用户与权限/角色配置 | 审批路线主责人修正矩阵，运维负责人跟踪 | 任一角色无可用用户 |
| 巡检发现配置风险 | `P2_HIGH` | `OPS_OWNER` | 系统用户与权限/角色配置 | 运维负责人确认风险并分派 | `OPS_OWNER` 无可用用户 |
| 告警模板配置异常 | `P1_BLOCKER` | `SYSTEM_ADMIN_OWNER` | 系统用户与权限/角色配置 | 系统管理员补齐模板 | `SYSTEM_ADMIN_OWNER` 无可用用户 |

### 接收人解析规则

- 仅允许从系统用户、角色、权限或明确的责任人配置中解析接收人。
- 接收人必须是当前告警租户下有效的管理员用户。
- 发送前必须校验用户状态为启用，且具备查看站内信的基础能力。
- 测试与 E2E 只能使用测试租户责任人，不得向正式用户发送验证告警。
- 不允许使用“全部管理员”“超级管理员兜底”“当前操作人兜底”等隐式 fallback。

## 4. 接口边界

### 与 `NotifyMessageSendApi` 的边界

- 告警发送服务只调用 `NotifyMessageSendApi#sendSingleMessageToAdmin` 发送单个管理员站内信。
- 调用前必须完成：
  - 告警事件合法性校验。
  - 通知模板存在且启用校验。
  - 责任人矩阵解析。
  - 租户与用户有效性校验。
  - 幂等校验。
- 调用后必须记录发送结果；失败必须抛出或返回明确失败，不允许吞异常。

### 与通知模板的边界

- 通知模板应使用独立模板编码，例如 `FOOLPROOF_OPS_ALERT_SITE_MESSAGE`。
- 模板存放在 `system_notify_template`，消息进入 `system_notify_message`。
- 模板参数必须由告警事件模型提供，缺参数应在发送前失败。
- 缺模板、模板禁用、模板参数不匹配均为 blocker。
- 不得复用业务通知模板，避免影响业务站内信文案与统计。

### 与系统用户 / 权限的边界

- 责任人矩阵应绑定角色编码或明确配置项，不直接硬编码用户 ID。
- 用户解析只读取当前租户有效用户。
- 权限不足、用户禁用、角色无人绑定均为 blocker。
- 不得因接收人缺失自动改发给超级管理员或平台默认账号。

## 5. BDD 场景

### BDD: P1 告警成功发送站内信

Given 当前租户存在启用的 `FOOLPROOF_OPS_ALERT_SITE_MESSAGE` 通知模板  
And 责任人矩阵中 `FOOLPROOF_OWNER` 与 `OPS_OWNER` 均能解析出启用管理员用户  
When 防呆规则关键配置缺失事件被触发  
Then 系统调用 `NotifyMessageSendApi#sendSingleMessageToAdmin` 给责任人发送站内信  
And 发送记录状态为 `SENT`  
And 责任人可在 `/system/notify-message/my-page` 查看该告警消息

### BDD: 缺少通知模板时阻塞发送

Given 当前租户不存在启用的 `FOOLPROOF_OPS_ALERT_SITE_MESSAGE` 通知模板  
When 防呆规则关键配置缺失事件被触发  
Then 系统不调用 `NotifyMessageSendApi#sendSingleMessageToAdmin`  
And 发送记录状态为 `FAILED_TEMPLATE_MISSING`  
And 调用方收到 blocker 失败原因

### BDD: 缺少责任人时阻塞发送

Given 当前租户存在启用的告警通知模板  
And 责任人矩阵中 `OPS_OWNER` 无任何启用管理员用户  
When 巡检发现配置风险事件被触发  
Then 系统不发送站内信  
And 发送记录状态为 `FAILED_RECEIVER_MISSING`  
And 系统不改发给超级管理员、全部管理员或当前登录人

### BDD: 站内信发送 API 失败时不吞异常

Given 当前租户存在启用模板且责任人完整  
And `NotifyMessageSendApi#sendSingleMessageToAdmin` 调用失败  
When 告警发送服务发送站内信  
Then 发送记录状态为 `FAILED_SEND_EXCEPTION`  
And 原始失败原因被记录  
And 调用方收到明确失败，不返回默认成功

### BDD: 测试验证不得误发正式用户

Given 当前执行环境使用测试租户  
And 正式租户存在同名角色用户  
When E2E 触发站内信告警验证  
Then 只解析测试租户责任人  
And 正式租户用户不新增站内信告警消息

## 6. 严格 TDD 计划

### RED

| 测试目标 | RED 命令 | 预期失败原因 |
| --- | --- | --- |
| 责任人完整时发送成功 | `mvn -pl yudao-module-system/yudao-module-system-biz -Dtest=OpsSiteMessageAlertSendServiceTest#sendP1AlertToMatrixOwners test` | 服务类、事件模型或用例尚不存在 |
| 缺模板必须 blocker | `mvn -pl yudao-module-system/yudao-module-system-biz -Dtest=OpsSiteMessageAlertSendServiceTest#failWhenNotifyTemplateMissing test` | 尚未实现模板校验与失败状态 |
| 缺责任人必须 blocker | `mvn -pl yudao-module-system/yudao-module-system-biz -Dtest=OpsSiteMessageAlertSendServiceTest#failWhenReceiverMissing test` | 尚未实现责任人矩阵解析 |
| 发送 API 失败不吞异常 | `mvn -pl yudao-module-system/yudao-module-system-biz -Dtest=OpsSiteMessageAlertSendServiceTest#propagateSendFailure test` | 尚未记录失败并向上抛出 |
| 租户隔离防误发 | `mvn -pl yudao-module-system/yudao-module-system-biz -Dtest=OpsSiteMessageAlertSendServiceTest#sendOnlyWithinAlertTenant test` | 尚未限制当前告警租户接收人 |

### GREEN 最小实现

- 新增告警事件 DTO / BO，包含 `eventKey`、`severity`、`tenantId`、`dedupeKey`、模板参数、责任人角色编码。
- 新增站内信告警发送服务：
  - 校验模板存在且启用。
  - 根据责任人矩阵解析当前租户启用管理员用户。
  - 校验接收人非空。
  - 调用 `NotifyMessageSendApi#sendSingleMessageToAdmin`。
  - 写入发送状态、失败原因、发送时间与接收人。
- 新增独立通知模板编码，不复用业务模板。
- 失败路径直接返回明确错误或抛出业务异常，不实现外部通道 fallback。

### REGRESSION

| 回归范围 | 命令 / 路径 | 验证点 |
| --- | --- | --- |
| 系统模块单元测试 | `mvn -pl yudao-module-system/yudao-module-system-biz test` | 不破坏原有站内信、模板、用户权限测试 |
| 站内信我的消息真实路径 | Playwright 登录测试租户并访问 `/system/notify-message/my-page` | 告警消息出现在责任人消息列表，未读数变化符合预期 |
| 未读接口 | `get-unread-list`、`get-unread-count` | 告警消息不破坏原有未读接口返回结构 |
| 租户隔离 | 测试租户触发告警后检查正式租户用户 | 正式用户无新增测试告警消息 |

## 7. Subagent-driven 后续实现分工

| 子 agent | 职责 | 交付物 | 关键约束 |
| --- | --- | --- | --- |
| A1 后端实现 | 实现告警事件模型、发送服务、状态记录、模板校验、责任人解析 | 后端代码与单元测试 | 不新增外部通道，不吞失败 |
| A2 文档与矩阵 | 维护本文档、责任人矩阵、BDD/TDD 证据映射 | `observability-site-message-alerts.md` | 只描述站内信，不设计 fallback |
| A3 前端验证 | 验证现有站内信入口可查看告警 | Playwright 验证记录 | 不为 E2E 额外加控件 |
| A4 测试与回归 | 补充回归测试、租户隔离测试、失败路径测试 | 测试报告与执行日志 | 必须真实测试租户，不误发正式用户 |
| A5 发布检查 | 检查模板、角色、责任人配置是否齐备 | 上线前 checklist | 缺模板或缺接收人即 blocker |

## 8. 副作用控制

- 业务站内信隔离：使用独立告警模板编码与独立发送记录，不复用订单、审批、通知公告等业务模板。
- 正式用户防误发：测试、E2E、联调只使用测试租户责任人；正式租户只允许在明确上线验证窗口触发真实告警。
- 失败可见：模板缺失、接收人缺失、发送异常均必须记录状态与原因，并向调用方暴露。
- 无外部实时承诺：文案中只描述“系统内站内信告警”，不得描述为短信、邮件、webhook、夜间实时外部告警。
- 无 silent downgrade：不得因站内信失败改用其他通道，不得写入默认成功。
- 无批量误发：责任人解析必须按事件、租户、角色精确限定，不允许全员广播。
- 原生能力保护：不得修改 `system_notify_message` 的通用查询语义，不得影响 `/system/notify-message/my-page`、未读列表和未读数量接口的业务兼容性。

## 9. 验收项映射

| 验收项 | 映射设计 | 验证方式 |
| --- | --- | --- |
| `AC-01` | 第一条告警只使用站内信，通过 `NotifyMessageSendApi#sendSingleMessageToAdmin` 发送 | 单元测试验证只调用站内信 API；文档确认无外部通道 |
| `AC-02` | 建立责任人矩阵，按角色解析当前租户启用管理员用户 | 缺责任人 RED/GREEN 测试；测试租户真实用户验证 |
| `AC-09` | 失败不吞掉，缺模板/缺接收人为 blocker，无 fallback | 缺模板、缺责任人、发送异常测试均断言失败状态与异常 |
| `AC-11` | 不影响业务站内信，不误发正式用户 | 回归站内信接口、未读接口、租户隔离测试 |

## 10. 当前 blocker 判定

当前文档基于已确认事实完成设计；实现前仍必须在目标环境确认以下配置，任一缺失即为 blocker：

- `FOOLPROOF_OPS_ALERT_SITE_MESSAGE` 或最终确定的告警通知模板已存在、启用且参数完整。
- 责任人矩阵角色已创建并绑定当前租户启用管理员用户。
- 测试租户具备可登录、可查看站内信的责任人账号。
- E2E 验证数据不会触发正式租户用户接收测试告警。
