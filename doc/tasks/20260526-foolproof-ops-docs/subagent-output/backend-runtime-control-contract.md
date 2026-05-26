# 子 agent B：后端运行控制台契约设计

## 0. 轻量检查结论

已检查当前后端与脚本证据：

- `RuntimeControlController` 现有接口为 `/infra/runtime-control/overview`、`/restart`、`/actions`、`/operations`、`/operations/{operationId}/log`，权限为 `infra:runtime-control:query`、`restart`、`operate`。
- `RuntimeControlOperationAction` 现有动作包括 `publish-test`、`promote-prod`、`backup-now`、`rollback-app`、`restore-data`，其中回滚与恢复仍从 `selectedImageTag`、`selectedBackupId` 传入。
- `RuntimeControlOperationStore` 当前使用 JSON 文件保存操作记录和日志路径；不依赖数据库事务。
- 站内信已有 `NotifyMessageSendApi#sendSingleMessageToAdmin`、`NotifyMessageController` 的我的站内信分页、未读列表和未读数接口，可作为第一阶段告警通道。
- `backup-ops.config.json` 当前 `notify.enabled=false`、`notify.channel=pending`；本设计不接外部 webhook，不依赖 backup-ops 通知通道伪装成功。
- `backup-ops` 已有 `manifest.json`、`checksums.txt`、备份报告、恢复演练报告、候选扫描能力；但 `Select-BackupOpsImageTag` 和 `Select-BackupOpsRestorePoint` 在传入 `SelectedImageTag` / `SelectedBackupId` 时直接返回，后端必须在调用脚本前做候选白名单校验。

结论：可以在不破坏现有发布、重启、备份、回滚、恢复动作名称和基础接口的前提下扩展后端契约，但高危动作必须新增服务端前置校验。缺责任人、缺候选、缺演练、缺 manifest、缺站内信模板或接收人时必须 fail fast。

## 1. 目标、范围、非目标

### 1.1 目标

- 将运行控制台从“能执行脚本”扩展为“公司 IT 可按向导完成运维”的后端能力。
- 用站内信完成第一阶段告警闭环：告警事件、接收人、发送状态、失败原因、入口链接必须可追溯。
- 服务端生成并校验回滚镜像候选、恢复备份点候选，不允许手填未知值绕过。
- 提供一键巡检、业务健康、探针、日志磁盘、备份演练和事故闭环 API 契约。
- 保持现有运行控制台动作兼容，现有接口字段不删除，新增字段或接口独立扩展。

### 1.2 范围

- 后端 API、DTO、枚举、错误码、权限、事务边界和只读查询约束。
- 站内信告警发送结果、责任人矩阵、决策向导、候选约束、一键巡检、业务健康、外部探针、日志磁盘、备份演练、事故记录。
- 后续 worker 的 BDD、严格 TDD、Subagent-driven 实现拆分。

### 1.3 非目标

- 不接 webhook、短信、邮件、电话、钉钉、企业微信等外部实时告警。
- 不实现自动修复、自动恢复、自动发布。
- 不修改正式业务数据作为测试手段。
- 不用 mock 成功、默认成功、静默降级或 fallback 掩盖缺前置条件。
- 不删除现有 `/actions`、`selectedImageTag`、`selectedBackupId` 字段；但必须让它们只能匹配服务端候选。

## 2. 总体后端边界

### 2.1 推荐模块

- `runtimecontrol.owner`：责任人矩阵。
- `runtimecontrol.alert`：运维告警事件与站内信发送结果。
- `runtimecontrol.wizard`：决策向导推荐。
- `runtimecontrol.candidate`：回滚镜像候选与恢复备份点候选。
- `runtimecontrol.inspection`：一键巡检、发布前检查、发布后观察。
- `runtimecontrol.health`：业务健康聚合。
- `runtimecontrol.probe`：backend/frontend/website 外部探针。
- `runtimecontrol.capacity`：日志与磁盘容量。
- `runtimecontrol.backup`：备份点、演练报告、可恢复性。
- `runtimecontrol.incident`：事故记录、处置、验证、关闭。

### 2.2 存储建议

后续实现应新增数据库表，而不是继续把所有新能力塞进现有 JSON 操作记录：

- `infra_runtime_ops_owner_matrix`
- `infra_runtime_ops_alert_event`
- `infra_runtime_ops_alert_recipient`
- `infra_runtime_ops_probe_result`
- `infra_runtime_ops_inspection_run`
- `infra_runtime_ops_inspection_item`
- `infra_runtime_ops_backup_point_snapshot`
- `infra_runtime_ops_incident`
- `infra_runtime_ops_incident_action`

现有 `RuntimeControlOperationStore` 可继续保存脚本操作记录；新增表通过 `operationId` 关联，不迁移旧 JSON。

## 3. API 契约

所有接口默认路径前缀：`/infra/runtime-control`。

### 3.1 责任人矩阵 AC-02

#### GET `/owner-matrix`

- 权限：`infra:runtime-control:query`
- 事务：`@Transactional(readOnly = true)`
- 说明：查询当前环境、动作、严重级别对应责任人。

响应 `RuntimeControlOwnerMatrixRespVO`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| id | Long | 是 | 矩阵编号 |
| environment | String | 是 | `local` / `test` / `prod` |
| operationType | String | 是 | `promote-prod` / `rollback-app` / `restore-data` / `alert-close` / `inspection` |
| primaryUserId | Long | 是 | 主责任人，Admin 用户 |
| backupUserId | Long | 否 | 备责任人 |
| approverUserId | Long | 高危必填 | 审批人 |
| reviewerUserId | Long | 高危和关闭必填 | 复核/关闭人 |
| escalationUserIds | List<Long> | 否 | 升级接收人 |
| enabled | Boolean | 是 | 是否启用 |
| updatedAt | LocalDateTime | 是 | 更新时间 |

#### PUT `/owner-matrix/{id}` 或 POST `/owner-matrix`

- 权限：`infra:runtime-control:config`
- 事务：单事务保存矩阵。
- 约束：`prod + promote-prod/rollback-app/restore-data/alert-close` 必须有 `primaryUserId`、`approverUserId`、`reviewerUserId`。

缺矩阵或缺必填责任人时，高危动作必须抛 `RUNTIME_CONTROL_OWNER_MATRIX_MISSING`，不能继续执行脚本。

### 3.2 站内信告警读取与发送结果 AC-01 / AC-08 / AC-09 / AC-11

#### GET `/alerts/page`

- 权限：`infra:runtime-control:query`
- 事务：只读。
- 参数：`environment`、`severity`、`status`、`sourceType`、`pageNo`、`pageSize`。

响应 `RuntimeControlAlertRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 告警编号 |
| alertNo | String | 可读编号 |
| sourceType | String | `backup` / `rehearsal` / `probe` / `disk` / `log` / `business-health` / `operation` |
| environment | String | 环境 |
| component | String | 组件 |
| severity | String | `info` / `warning` / `critical` |
| status | String | `new` / `acknowledged` / `linked-incident` / `closed` / `blocked` |
| healthStatus | String | `PASS` / `WARN` / `FAIL` / `BLOCKED` / `NO_GO` |
| title | String | 标题 |
| summary | String | 摘要 |
| metricName | String | 指标名 |
| observedValue | String | 观察值 |
| thresholdValue | String | 阈值 |
| runbookUrl | String | 处理入口或文档 |
| operationId | String | 关联运行控制台操作 |
| incidentId | Long | 关联事故 |
| notifyStatus | String | `pending` / `sent` / `failed` / `blocked` |
| notifyMessageIds | List<Long> | 站内信消息 ID |
| notifyError | String | 发送失败原因 |
| ownerMatrixId | Long | 责任矩阵 |
| createdAt | LocalDateTime | 创建时间 |

#### POST `/alerts`

- 权限：内部服务调用或 `infra:runtime-control:alert`
- 事务边界：
  1. 事务 A 创建 `alert_event` 和 `alert_recipient`，状态为 `pending`。
  2. 事务提交后逐个调用 `NotifyMessageSendApi#sendSingleMessageToAdmin`。
  3. 每个发送结果用 `REQUIRES_NEW` 更新为 `sent` 或 `failed`。
- 失败规则：
  - 缺站内信模板：`blocked`，抛 `RUNTIME_CONTROL_SITE_MESSAGE_TEMPLATE_MISSING`。
  - 缺接收人：`blocked`，抛 `RUNTIME_CONTROL_ALERT_RECIPIENT_MISSING`。
  - 站内信 API 异常：记录 `failed`，抛 `RUNTIME_CONTROL_SITE_MESSAGE_SEND_FAILED`。

请求 `RuntimeControlAlertCreateReqVO`：

| 字段 | 类型 | 必填 |
| --- | --- | --- |
| sourceType | String | 是 |
| environment | String | 是 |
| component | String | 是 |
| severity | String | 是 |
| healthStatus | String | 是 |
| title | String | 是 |
| summary | String | 是 |
| metricName | String | 否 |
| observedValue | String | 否 |
| thresholdValue | String | 否 |
| runbookUrl | String | 否 |
| operationId | String | 否 |
| dedupeKey | String | 是 |
| recipientUserIds | List<Long> | 否，缺时按责任人矩阵解析 |

#### POST `/alerts/{id}/resend-site-message`

- 权限：`infra:runtime-control:alert`
- 事务：读取告警与接收人后，按同样发送事务边界更新发送结果。
- 约束：已关闭告警不允许重发，除非 incident 处于非关闭状态。

#### POST `/alerts/{id}/acknowledge`

- 权限：`infra:runtime-control:alert`
- 写入：确认人、确认时间、备注。

### 3.3 决策向导 AC-03

#### GET `/wizard/scenarios`

- 权限：`infra:runtime-control:query`
- 事务：只读。

返回 `RuntimeControlWizardScenarioRespVO` 列表：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| scenarioType | String | `application-abnormal` / `data-abnormal` / `pre-publish-check` / `post-publish-observe` / `backup-rehearsal` / `disk-risk` |
| label | String | 中文名称 |
| riskLevel | String | `low` / `medium` / `high` |
| requiredPermissions | List<String> | 所需权限 |

#### POST `/wizard/recommendation`

- 权限：`infra:runtime-control:query`
- 事务：只读。
- 不执行任何动作。

请求 `RuntimeControlWizardRecommendReqVO`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| scenarioType | String | 是 | 场景 |
| environment | String | 是 | 目标环境 |
| symptoms | List<String> | 否 | 用户选择的现象 |
| includeCandidates | Boolean | 否 | 是否附带候选摘要 |

响应 `RuntimeControlWizardRecommendationRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| recommendationId | String | 只读推荐编号 |
| scenarioType | String | 场景 |
| recommendedAction | String | `inspect` / `rollback-app` / `restore-data` / `backup-now` / `open-incident` |
| explanation | String | 推荐理由 |
| requiredOwnerRoles | List<String> | 需要责任角色 |
| requiredEvidenceTypes | List<String> | 需要证据 |
| blockers | List<RuntimeControlBlockerVO> | 阻断项 |
| nextApi | String | 下一步 API |

若缺责任人、候选、探针或演练证据，`blockers` 必须明确；不得把缺证据场景推荐为可执行。

### 3.4 可回滚镜像候选 AC-04 / AC-10

#### GET `/rollback-candidates`

- 权限：`infra:runtime-control:query`
- 事务：只读；只读取 backup manifest、当前 IMAGE_TAG 和快照表，不修改运行环境。
- 参数：`environment=prod`，第一阶段仅允许生产回滚候选。

响应 `RuntimeControlRollbackCandidateRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| candidateId | String | 服务端生成，建议 `sha256(imageTag + sourceBackupIds + manifestDigest)` |
| imageTag | String | 候选镜像标签 |
| currentImageTag | String | 当前生产镜像 |
| sourceBackupIds | List<String> | 来源备份点 |
| backupCompletedAt | LocalDateTime | 备份完成时间 |
| manifestPath | String | manifest 路径 |
| checksumsPath | String | checksum 路径 |
| manifestStatus | String | `success` 才可用 |
| rehearsalStatus | String | `verified` 才可执行 |
| lastRehearsedAt | LocalDateTime | 最近演练时间 |
| eligible | Boolean | 是否可选 |
| blockedReason | String | 不可选原因 |

合格条件：

- `imageTag` 非空且不等于当前生产 `IMAGE_TAG`。
- 来源备份点 `manifest.status=success`。
- `validation.mysqlDumpCreated=true`、`objectBackupCreated=true`、`checksumsGenerated=true`。
- `validation.rehearsalStatus=verified`，`lastRehearsedAt` 非空。
- manifest 可 UTF-8 解析，checksum 文件存在。

### 3.5 可恢复备份点候选 AC-05 / AC-10

#### GET `/restore-candidates`

- 权限：`infra:runtime-control:query`
- 事务：只读。
- 参数：`environment=prod`。

响应 `RuntimeControlRestoreCandidateRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| candidateId | String | 服务端生成 |
| backupId | String | 备份点 |
| backupType | String | `manual` / `scheduled` |
| imageTag | String | 对应镜像 |
| completedAt | LocalDateTime | 完成时间 |
| manifestStatus | String | `success` 才可用 |
| rehearsalStatus | String | `verified` 才可执行 |
| lastRehearsedAt | LocalDateTime | 最近演练 |
| mysqlDumpPath | String | MySQL dump |
| objectSnapshotPath | String | 对象文件快照 |
| manifestPath | String | manifest |
| checksumsPath | String | checksum |
| preRestoreSnapshotRequired | Boolean | 必须为 true |
| eligible | Boolean | 是否可选 |
| blockedReason | String | 不可选原因 |

恢复合格条件同回滚候选，并且必须有 MySQL dump、对象快照、manifest、checksum。恢复执行前必须在事故或操作记录中写入 `preRestoreSnapshotRequired=true`；脚本生成快照后再回填 `preRestoreSnapshotId`。

### 3.6 扩展现有 POST `/actions`

现有接口保持不删除字段：

- `action`
- `reason`
- `prodConfirmText`
- `publishScope`
- `selectedImageTag`
- `selectedBackupId`

新增可选字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| candidateId | String | 回滚或恢复候选编号 |
| ownerMatrixId | Long | 前端展示后回传，后端仍需重查校验 |
| approvalUserId | Long | 审批人 |
| incidentId | Long | 关联事故 |
| evidenceIds | List<Long> | 关联巡检、探针、备份演练证据 |

服务端执行顺序：

1. 校验 `action` 白名单，保留当前 `RuntimeControlOperationAction` 语义。
2. 校验原因和 `PROD` 确认，保留当前逻辑。
3. 对 `promote-prod`、`rollback-app`、`restore-data` 校验责任人矩阵。
4. 对 `rollback-app`：用 `selectedImageTag` 和 `candidateId` 匹配当前 `/rollback-candidates` 中 `eligible=true` 的同一候选；不匹配抛 `RUNTIME_CONTROL_CANDIDATE_NOT_ALLOWED`。
5. 对 `restore-data`：用 `selectedBackupId` 和 `candidateId` 匹配当前 `/restore-candidates` 中 `eligible=true` 的同一候选；不匹配抛 `RUNTIME_CONTROL_CANDIDATE_NOT_ALLOWED`。
6. 持久化操作记录和关联事故/证据。
7. 事务提交后分发脚本，不在数据库事务里等待长脚本。

这会改变“手填任何字符串都能传给脚本”的旧行为，但这是有意的安全收敛，不属于破坏兼容；合法候选仍走原脚本参数。

### 3.7 一键巡检 AC-06

#### POST `/inspection-runs`

- 权限：`infra:runtime-control:inspect`
- 事务边界：
  1. 事务 A 创建 run，状态 `running`。
  2. 外部探针、数据库只读查询、日志磁盘读取在事务外执行，逐项设置超时。
  3. 每个 item 用短事务落库。
  4. 最终短事务汇总为 `PASS` / `WARN` / `FAIL` / `BLOCKED` / `NO_GO`。
- 只读约束：采集器不得写业务表，不得执行修复命令。

请求 `RuntimeControlInspectionRunCreateReqVO`：

| 字段 | 类型 | 必填 |
| --- | --- | --- |
| environment | String | 是 |
| mode | String | 是，`pre-publish` / `post-publish` / `daily` / `on-demand` |
| windowMinutes | Integer | 否，默认 10，最大 60 |
| components | List<String> | 否 |
| reason | String | `pre-publish`、`post-publish` 必填 |

响应 `RuntimeControlInspectionRunRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| runId | Long | 巡检编号 |
| environment | String | 环境 |
| mode | String | 模式 |
| status | String | `running` / `completed` / `failed` |
| conclusion | String | `PASS` / `WARN` / `FAIL` / `BLOCKED` / `NO_GO` |
| startedAt | LocalDateTime | 开始 |
| completedAt | LocalDateTime | 结束 |
| items | List<RuntimeControlInspectionItemRespVO> | 项目 |
| operationId | String | 可选关联操作 |

关键 item 类型：

- `backend-health`
- `frontend-health`
- `website-health`
- `mysql-health`
- `redis-health`
- `api-error-rate`
- `slow-request`
- `job-failure`
- `erp-health`
- `mes-health`
- `file-object-health`
- `disk-usage`
- `log-growth`
- `backup-latest`
- `rehearsal-latest`

### 3.8 业务健康 AC-07

#### GET `/business-health`

- 权限：`infra:runtime-control:query`
- 事务：只读。
- 参数：`environment`、`windowMinutes`。

响应 `RuntimeControlBusinessHealthRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| environment | String | 环境 |
| windowMinutes | Integer | 采样窗口 |
| conclusion | String | 聚合结论 |
| checkedAt | LocalDateTime | 检查时间 |
| items | List<RuntimeControlHealthItemRespVO> | 指标 |

`RuntimeControlHealthItemRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| key | String | `login` / `erp` / `mes` / `file-object` / `api-errors` / `slow-requests` / `job-failures` |
| status | String | `PASS` / `WARN` / `FAIL` / `BLOCKED` |
| observedValue | String | 观察值 |
| thresholdValue | String | 阈值 |
| source | String | 数据来源 |
| message | String | 说明 |

任一数据源不可访问时，该 item 为 `BLOCKED`，聚合结论不得为 `PASS`。

### 3.9 探针 AC-08

#### POST `/probes/run`

- 权限：`infra:runtime-control:inspect`
- 写入：只写探针结果，不改业务系统。

请求 `RuntimeControlProbeRunReqVO`：

| 字段 | 类型 | 必填 |
| --- | --- | --- |
| environment | String | 是 |
| components | List<String> | 是，允许 `intruoyi-backend` / `intruoyi-frontend` / `website-frontend` |
| reason | String | 否 |

响应 `RuntimeControlProbeResultRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| probeId | Long | 结果编号 |
| environment | String | 环境 |
| component | String | 组件 |
| url | String | 探测 URL |
| status | String | `PASS` / `WARN` / `FAIL` / `BLOCKED` |
| httpStatus | Integer | HTTP 状态 |
| latencyMs | Long | 延迟 |
| errorMessage | String | 错误 |
| checkedAt | LocalDateTime | 时间 |
| alertId | Long | 异常时关联告警 |

#### GET `/probes/latest`

- 权限：`infra:runtime-control:query`
- 事务：只读。

### 3.10 日志与磁盘 AC-09

#### GET `/capacity/status`

- 权限：`infra:runtime-control:query`
- 事务：只读。

响应 `RuntimeControlCapacityStatusRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| environment | String | 环境 |
| diskItems | List<DiskItem> | 磁盘 |
| logItems | List<LogItem> | 日志目录 |
| conclusion | String | 结论 |

`DiskItem` 字段：`mountPoint`、`usedPercent`、`freeBytes`、`warnThresholdPercent`、`criticalThresholdPercent`、`status`。

`LogItem` 字段：`path`、`sizeBytes`、`growthBytes24h`、`rotationEnabled`、`retentionDays`、`status`。

阈值异常必须生成 `sourceType=disk` 或 `sourceType=log` 的站内信告警；缺阈值配置为 `BLOCKED`，不得按正常展示。

### 3.11 备份、演练、可恢复点 AC-10

#### GET `/backup-points`

- 权限：`infra:runtime-control:query`
- 事务：只读。

响应 `RuntimeControlBackupPointRespVO`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| backupId | String | 备份点 |
| backupType | String | 类型 |
| environment | String | 来源环境 |
| status | String | manifest 状态 |
| imageTag | String | 镜像 |
| completedAt | LocalDateTime | 完成时间 |
| mysqlDumpCreated | Boolean | MySQL 产物 |
| objectBackupCreated | Boolean | 对象产物 |
| checksumsGenerated | Boolean | checksum |
| rehearsalStatus | String | `unverified` / `pending-review` / `verified` |
| lastRehearsedAt | LocalDateTime | 最近演练 |
| manifestPath | String | manifest |
| reportPath | String | 报告 |
| eligibleForRestore | Boolean | 可恢复 |
| blockedReason | String | 不可恢复原因 |

#### GET `/backup-points/{backupId}`

- 返回 manifest、checksum 摘要、演练报告、恢复/回滚关联操作。
- manifest 解析失败必须返回 `RUNTIME_CONTROL_MANIFEST_INVALID`。

### 3.12 事故记录 AC-11

#### GET `/incidents/page`

- 权限：`infra:runtime-control:query`
- 事务：只读。

#### POST `/incidents`

- 权限：`infra:runtime-control:incident`
- 事务：单事务创建事故和首条动作。

请求 `RuntimeControlIncidentCreateReqVO`：

| 字段 | 类型 | 必填 |
| --- | --- | --- |
| sourceType | String | 是，`alert` / `operation` / `manual` |
| sourceId | String | 否 |
| environment | String | 是 |
| severity | String | 是 |
| title | String | 是 |
| summary | String | 是 |
| ownerUserId | Long | 是 |
| reviewerUserId | Long | 是 |
| relatedAlertIds | List<Long> | 否 |
| relatedOperationIds | List<String> | 否 |

#### POST `/incidents/{id}/actions`

- 权限：`infra:runtime-control:incident`
- 写入处置动作、验证动作、剩余风险。

#### POST `/incidents/{id}/close`

- 权限：`infra:runtime-control:incident-close`
- 事务：单事务关闭事故、回填告警状态。
- 关闭前置：
  - `reviewerUserId` 存在且为当前用户或当前用户具备关闭权限。
  - 至少一条 `verification` 类型动作。
  - `residualRisk` 明确为 `none` 或有后续处理人和截止时间。
  - 关联高危操作不是 `running`。
  - 站内信告警不是 `pending`。

缺任一条件抛 `RUNTIME_CONTROL_INCIDENT_CLOSE_BLOCKED`。

## 4. 枚举与失败码

### 4.1 枚举

- `RuntimeControlHealthStatusEnum`：`PASS`、`WARN`、`FAIL`、`BLOCKED`、`NO_GO`。
- `RuntimeControlAlertSeverityEnum`：`info`、`warning`、`critical`。
- `RuntimeControlNotifyStatusEnum`：`pending`、`sent`、`failed`、`blocked`。
- `RuntimeControlCandidateStatusEnum`：`eligible`、`ineligible`、`blocked`。
- `RuntimeControlInspectionModeEnum`：`pre-publish`、`post-publish`、`daily`、`on-demand`。
- `RuntimeControlIncidentStatusEnum`：`new`、`acknowledged`、`mitigating`、`verifying`、`review-required`、`closed`、`blocked`。
- `RuntimeControlIncidentActionTypeEnum`：`acknowledge`、`mitigation`、`rollback`、`restore`、`verification`、`review`、`close`。
- `RuntimeControlWizardScenarioEnum`：`application-abnormal`、`data-abnormal`、`pre-publish-check`、`post-publish-observe`、`backup-rehearsal`、`disk-risk`。

### 4.2 新增错误码建议

沿用 `1_001_008_xxx` 段：

| 错误码常量 | 编号建议 | 场景 |
| --- | --- | --- |
| `RUNTIME_CONTROL_OWNER_MATRIX_MISSING` | `1_001_008_010` | 高危动作缺责任人矩阵 |
| `RUNTIME_CONTROL_ALERT_RECIPIENT_MISSING` | `1_001_008_011` | 告警缺站内信接收人 |
| `RUNTIME_CONTROL_SITE_MESSAGE_TEMPLATE_MISSING` | `1_001_008_012` | 缺站内信模板 |
| `RUNTIME_CONTROL_SITE_MESSAGE_SEND_FAILED` | `1_001_008_013` | 站内信发送失败 |
| `RUNTIME_CONTROL_CANDIDATE_NOT_FOUND` | `1_001_008_014` | 候选不存在 |
| `RUNTIME_CONTROL_CANDIDATE_NOT_ALLOWED` | `1_001_008_015` | 候选不合格或与请求不匹配 |
| `RUNTIME_CONTROL_MANIFEST_INVALID` | `1_001_008_016` | manifest 缺失或无法解析 |
| `RUNTIME_CONTROL_REHEARSAL_REQUIRED` | `1_001_008_017` | 缺已通过演练 |
| `RUNTIME_CONTROL_INSPECTION_BLOCKED` | `1_001_008_018` | 巡检缺关键前置 |
| `RUNTIME_CONTROL_READONLY_QUERY_TIMEOUT` | `1_001_008_019` | 只读查询超时 |
| `RUNTIME_CONTROL_INCIDENT_CLOSE_BLOCKED` | `1_001_008_020` | 事故关闭前置不足 |
| `RUNTIME_CONTROL_WIZARD_SCENARIO_INVALID` | `1_001_008_021` | 向导场景非法 |

## 5. 权限

现有权限保留：

- `infra:runtime-control:query`
- `infra:runtime-control:restart`
- `infra:runtime-control:operate`

新增权限建议：

- `infra:runtime-control:inspect`：执行巡检、探针。
- `infra:runtime-control:alert`：确认告警、重发站内信。
- `infra:runtime-control:incident`：创建事故、写处置动作。
- `infra:runtime-control:incident-close`：关闭事故。
- `infra:runtime-control:config`：维护责任人矩阵、阈值配置。

生产高危动作必须同时满足：

- 当前用户有 `infra:runtime-control:operate`。
- 动作责任人矩阵完整。
- 当前用户是矩阵责任人、审批人之一，或具备专门的管理员授权。
- `reason` 和 `prodConfirmText=PROD` 仍按现有逻辑校验。

## 6. 事务边界与只读约束

- 查询接口全部 `@Transactional(readOnly = true)`。
- 采集类服务分为两层：`Collector` 只读采集，不写业务表；`Recorder` 写巡检、探针、告警、事故结果。
- 外部 HTTP 探针、SSH 文件读取、manifest 读取不得放在长数据库事务里。
- `/actions` 高危前置校验应在脚本分发前完成；脚本执行不得持有数据库事务。
- 告警事件创建与站内信发送结果记录必须分离事务，确保发送失败也能落库。
- 业务健康查询必须限制窗口和数量：默认 `windowMinutes=10`，最大 60；禁止全表扫描，禁止 `SELECT FOR UPDATE`，禁止写业务表。
- 缺数据源、超时、权限不足、配置缺失时返回 `BLOCKED` 或抛明确错误，不能返回空列表当作 `PASS`。

## 7. 现有接口兼容与副作用控制

- `/overview` 响应字段不删除；新健康摘要应通过新接口或可选字段扩展。
- `/restart` 保持现有语义，只新增责任人检查时应限于生产高危策略，不影响本地/测试重启。
- `/actions` 动作名和旧字段保留；新增候选校验不会改变合法候选执行路径。
- `publish-test`、`promote-prod` 的 `publishScope` 规则保留。
- `backup-now` 不要求候选，但缺站内信接收人时只能影响告警发送结果，不能伪造备份成功。
- `rollback-app` 和 `restore-data` 必须在调用脚本前校验候选，修补当前脚本对 `SelectedImageTag` / `SelectedBackupId` 的信任缺口。
- 站内信只声明“每天登录系统可见”，不得宣称夜间外部实时通知。
- 所有新增后台任务只写运维表，不写正式业务租户数据；E2E 和联调使用测试租户。

## 8. BDD 场景

BDD: AC-02 责任人矩阵阻断生产高危动作 -> Given 生产环境 `restore-data` 缺少数据责任人或 reviewer, When IT 提交数据恢复, Then 后端必须返回 `RUNTIME_CONTROL_OWNER_MATRIX_MISSING`，不创建脚本执行命令，不产生恢复副作用。

BDD: AC-03 决策向导只推荐有证据动作 -> Given 公司 IT 选择“数据异常”场景, When 系统没有已演练备份点, Then 推荐结果必须包含 BLOCKED 阻断项，不能推荐可执行数据恢复。

BDD: AC-04 回滚镜像不能手填未知值 -> Given 请求体包含 `selectedImageTag=unknown-tag`, When 该标签不在服务端 `/rollback-candidates` 的 `eligible=true` 列表中, Then `/actions` 返回 `RUNTIME_CONTROL_CANDIDATE_NOT_ALLOWED`，不调用 backup-ops 脚本。

BDD: AC-05 恢复备份点必须已校验已演练 -> Given 备份点 manifest 完整但 `rehearsalStatus=unverified`, When IT 提交 `restore-data`, Then 后端阻断并返回 `RUNTIME_CONTROL_REHEARSAL_REQUIRED`，不生成恢复命令。

BDD: AC-06 发布前检查红黄绿报告 -> Given IT 执行 `pre-publish` 巡检, When backend 探针成功但备份演练证据缺失, Then 巡检结论为 `BLOCKED` 或 `NO_GO`，不能显示 `PASS`。

BDD: AC-07 业务健康缺数据源不可通过 -> Given ERP 健康查询超时, When 查询 `/business-health`, Then ERP item 为 `BLOCKED`，聚合结论不得为 `PASS`，并记录明确失败原因。

BDD: AC-08 探针失败进入站内信告警 -> Given website 外部 HTTP 探针失败, When `/probes/run` 记录结果, Then 系统创建 `sourceType=probe` 告警并向责任人发送站内信，发送失败记录为 `failed`。

BDD: AC-09 磁盘容量超阈值告警 -> Given 正式服磁盘使用率超过 critical 阈值, When `/capacity/status` 或定时采集识别异常, Then 生成 critical 告警和站内信发送记录，缺阈值配置则 BLOCKED。

BDD: AC-10 备份演练可视化 -> Given 测试服务器存在多个备份点, When 查询 `/backup-points`, Then 只读解析 manifest、checksum 和演练状态，明确 `eligibleForRestore` 和不可用原因。

BDD: AC-11 事故关闭必须有验证证据 -> Given 事故关联一次数据恢复, When reviewer 尝试关闭但没有 verification 动作, Then 后端返回 `RUNTIME_CONTROL_INCIDENT_CLOSE_BLOCKED`，事故保持未关闭。

## 9. 严格 TDD 计划

所有命令从 `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro` 执行。

### 9.1 RED

- RED: `mvn -pl yudao-module-infra -Dtest=RuntimeControlOwnerMatrixServiceTest test` -> FAIL，预期原因：责任人矩阵 Service、DTO、Mapper 不存在。
- RED: `mvn -pl yudao-module-infra -Dtest=RuntimeControlAlertSiteMessageServiceTest test` -> FAIL，预期原因：告警事件与站内信发送结果服务不存在。
- RED: `mvn -pl yudao-module-infra -Dtest=RuntimeControlWizardServiceTest test` -> FAIL，预期原因：决策向导推荐服务不存在。
- RED: `mvn -pl yudao-module-infra -Dtest=RuntimeControlCandidateServiceTest test` -> FAIL，预期原因：候选读取与 `/actions` 候选校验不存在。
- RED: `mvn -pl yudao-module-infra -Dtest=RuntimeControlInspectionServiceTest test` -> FAIL，预期原因：巡检聚合、探针、业务健康 DTO 和服务不存在。
- RED: `mvn -pl yudao-module-infra -Dtest=RuntimeControlCapacityBackupIncidentServiceTest test` -> FAIL，预期原因：容量、备份演练、事故闭环服务不存在。
- RED: `mvn -pl yudao-module-infra -Dtest=RuntimeControlControllerPermissionTest test` -> FAIL，预期原因：新增权限和 Controller 接口不存在。

### 9.2 GREEN

- GREEN: 实现责任人矩阵表、Mapper、Service、Controller 后，`RuntimeControlOwnerMatrixServiceTest` PASS。
- GREEN: 实现告警事件、站内信模板校验、接收人解析、发送状态记录后，`RuntimeControlAlertSiteMessageServiceTest` PASS。
- GREEN: 实现向导场景和阻断项聚合后，`RuntimeControlWizardServiceTest` PASS。
- GREEN: 实现 manifest 解析、候选服务、`/actions` 前置候选校验后，`RuntimeControlCandidateServiceTest` PASS。
- GREEN: 实现探针、巡检、业务健康只读采集和报告落库后，`RuntimeControlInspectionServiceTest` PASS。
- GREEN: 实现磁盘日志阈值、备份点视图、事故关闭校验后，`RuntimeControlCapacityBackupIncidentServiceTest` PASS。
- GREEN: 实现新增权限 SQL 和接口注解后，`RuntimeControlControllerPermissionTest` PASS。

### 9.3 REGRESSION

- REGRESSION: `mvn -pl yudao-module-infra -Dtest=RuntimeControlServiceImplTest test` -> PASS，现有 overview、restart、publish、promote、backup、rollback、restore 基础契约不破坏。
- REGRESSION: `python -m pytest script\tests\test_runtime_control_ops_scripts.py -q` -> PASS，现有测试服 Linux runtime-control 参数仍正确。
- REGRESSION: `python -m pytest script\tests\test_runtime_control_scripts.py -q` -> PASS，现有状态/重启脚本契约不破坏。
- REGRESSION: 对非法 `selectedImageTag`、非法 `selectedBackupId` 增加回归断言：后端阻断且 `RuntimeControlCommandExecutor` 未被调用。

## 10. Subagent-driven 后续实现拆分

- Subagent B1 数据模型与迁移：负责新增运维表、错误码、权限 SQL、Mapper 单测。
- Subagent B2 责任人矩阵与站内信：负责 owner matrix、alert event、alert recipient、NotifyMessageSendApi 集成和失败状态测试。
- Subagent B3 候选约束：负责 manifest/checksum/rehearsal 解析、rollback/restore candidate API、`/actions` 候选白名单校验。
- Subagent B4 决策向导：负责 scenario、recommendation、blocker 聚合，不执行动作。
- Subagent B5 巡检与探针：负责 inspection run、probe run、业务健康只读采集、超时和红黄绿聚合。
- Subagent B6 日志磁盘与备份演练视图：负责 capacity、backup-points、rehearsal report 读取和异常告警触发。
- Subagent B7 事故闭环：负责 incident、incident action、close gate、关联 alert/operation。
- Subagent B8 回归与副作用审查：负责运行既有 runtime-control 测试、脚本测试、权限测试和无业务数据写入审查。

每个子任务必须先写 BDD 和 RED 测试，RED 失败原因要写入对应任务 `execution-log.md`，再实现 GREEN，最后跑 REGRESSION。

## 11. AC-02 到 AC-11 映射

| AC | 后端契约 | 关键 DTO/API | 必测点 |
| --- | --- | --- | --- |
| AC-02 | 责任人矩阵 | `/owner-matrix`、`ownerMatrixId` | 缺责任人阻断生产高危动作和事故关闭 |
| AC-03 | 决策向导 | `/wizard/scenarios`、`/wizard/recommendation` | 缺证据时返回 blocker，不推荐可执行危险动作 |
| AC-04 | 回滚候选 | `/rollback-candidates`、`candidateId`、`selectedImageTag` | 未知标签、不合格标签、当前标签均阻断 |
| AC-05 | 恢复候选 | `/restore-candidates`、`candidateId`、`selectedBackupId` | 缺 manifest/checksum/演练/快照要求均阻断 |
| AC-06 | 一键巡检 | `/inspection-runs` | 缺关键证据为 BLOCKED/NO_GO，不得 PASS |
| AC-07 | 业务健康 | `/business-health` | ERP/MES/文件/API/慢请求/任务失败按窗口只读聚合 |
| AC-08 | 外部探针 | `/probes/run`、`/probes/latest` | backend/frontend/website 探针失败生成告警 |
| AC-09 | 日志磁盘 | `/capacity/status` | 超阈值站内信告警，缺阈值配置 BLOCKED |
| AC-10 | 备份演练可视化 | `/backup-points`、`/backup-points/{backupId}` | manifest、checksum、报告、演练状态可见 |
| AC-11 | 事故闭环 | `/incidents`、`/incidents/{id}/actions`、`/incidents/{id}/close` | 关闭必须有 reviewer、验证证据、剩余风险结论 |

补充：AC-01 由 `/alerts`、`/alerts/page`、`/alerts/{id}/resend-site-message` 和 `NotifyMessageSendApi#sendSingleMessageToAdmin` 覆盖。站内信是第一阶段渠道，只保证登录后可见，不承诺外部实时通知。

## 12. Reviewer 放行自查

- 可实现性：API、DTO、枚举、失败码、权限、事务边界和候选校验均已定义，worker 可按此先写 RED 测试再实现。
- 无副作用：现有动作名称、基础字段、脚本路径和操作日志读取不删除；新增危险校验在脚本前执行，阻断非法输入而不改运行环境。
- BDD/TDD：AC-02 到 AC-11 均有 Given/When/Then 和 RED/GREEN/REGRESSION。
- 逻辑自洽：站内信失败记录为 failed，不伪 sent；缺前置条件 fail fast；只读采集和结果落库分层；事故关闭有硬门禁。
- 当前 blocker：无文档编写 blocker。后续代码实现前必须准备站内信模板、责任人矩阵种子数据和测试租户用户，否则对应实现任务应按本契约 fail fast。
