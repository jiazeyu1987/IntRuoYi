# 签名周期性审阅设计

## 1. 目标与原则

本文定义电子签名治理增强中的“签名周期性审阅”能力。目标不是新增一个只读签名列表，而是形成质量人员可执行、可签字、可整改、可关闭、可升级的周期性审阅闭环，覆盖 DCC、eDHR、Showroom 与 IntAuth 相关签名策略例外。

设计原则：

- 审阅必须以批次为载体。每个批次固定审阅范围、周期、owner、数据快照、异常规则、审阅签字、整改项和关闭证据。
- 缺少审阅 owner、审阅周期、数据源、权限、异常判定规则、签名策略来源或测试租户数据时，必须记录 `BLOCKED` 并失败关闭，不得默认通过。
- 所有异常必须可追溯到来源记录。禁止用“已查看”“无异常”代替逐项判定。
- 生产数据只读汇总和只读证据查看为默认边界；整改动作只产生治理整改记录，不直接修改 DCC/eDHR/Showroom/IntAuth 业务签名事实。
- 后续代码实施必须按 BDD + 严格 TDD：先写 RED 测试，再做最小实现，再运行 GREEN 和 REGRESSION。

## 2. 当前证据

已通过 `rg` 检查当前后端、前端主仓和 IntAuth 参考实现，周期性审阅应复用并汇聚以下现有能力：

| 领域 | 现有证据 | 对审阅设计的影响 |
| --- | --- | --- |
| DCC 签名记录 | `DccControlledFileSignatureDO` 持有 `controlledFileId/revisionId/versionNo/taskId/actorId/actionType/meaningCode/sourceFileHash/controlledCopyHash/evidenceHash/evidenceStatus/signedAt`。 | 可作为 DCC 签名事实和证据状态的主数据源。 |
| DCC 签名授权 | `DccElectronicSignatureAuthorizationDO` 持有 `userId/electronicSignatureEnabled/authorizationState/lockedUntil/lockReason/lastFailureAt/failureCount`。 | 可作为质量人员复核权限、锁定和失败累计的主数据源。 |
| DCC 授权变更审计 | `DccElectronicSignatureAuthorizationAuditDO` 持有 `targetUserId/operatorId/beforeState/afterState/beforeEnabled/afterEnabled/reason/operatedAt`。 | 可支撑授权启停、解锁、原因和操作人审阅。 |
| DCC 失败审计 | `DccElectronicSignatureFailureAuditDO` 持有 `targetUserId/controlledFileId/revisionId/taskId/actionType/meaningCode/failureType/failureMessage/failedAt/remoteIp/userAgent`。 | 可支撑失败趋势、锁定触发和异常 IP/UA 审阅。 |
| DCC 管理接口 | `/dcc/electronic-signatures/page`、`/{id}/evidence`、`/{id}/verify`、`/dcc/electronic-signature-authorizations/page`、`/{userId}/audits/page`、`/{userId}/unlock` 均要求 `dcc:controlled-file:signature:manage`。 | 周期性审阅应新增治理权限，不应扩大现有签名管理权限副作用。 |
| DCC 前端页面 | `src/views/dcc/controlled-file/signatures/index.vue` 已提供 `签名记录`、`签名授权`、查看证据、导出证据、授权审计、解锁入口。 | 后续可新增“周期审阅”页，复用筛选和详情组件，但不能把管理页当成审阅闭环。 |
| eDHR 签名记录 | `MesProBatchRecordExecutionSignatureDO` 持有 `executionId/actorId/actionType/signatureMode/passwordVerified/processInstanceId/bpmTaskId/approvalResult/reason/actorName/auditBatchId/fieldAuditRevision/fieldAuditHeadHash/cellValuesHash`。 | 可作为 eDHR 提交、审批、字段变更签名事实的数据源。 |
| eDHR 签名查询 | `/mes/pro/batch-record-execution/signature-page` 要求 `mes:pro-batch-record-execution:signature-query`。 | 审阅汇聚必须有独立权限，且查询 eDHR 时不得绕过现有 MES 权限模型。 |
| eDHR 字段审计 | `MesProBatchRecordExecutionFieldAuditBatchDO` 持有 `signatureId/signatureChallengeHash/signatureProjectionHash/base/after hash/revision/hashVerificationJson/clientIp/userAgent`。 | 可作为异常签名证据和字段变更审计链校验来源。 |
| Showroom 签名 | `ShowroomApprovalSignatureService` 复用 `DccElectronicSignatureAuthorizationService` 做授权和密码校验，写入 `showroom_change_request_signature`。 | Showroom 是策略复用例外：授权依赖 DCC，但签名事实在 Showroom 自有表，必须显式纳入审阅。 |
| IntAuth 策略 | IntAuth `ElectronicSignatureService` 使用 challenge token、签名 hash、`electronic_signature_enabled` 和账号凭据锁定；表 `electronic_signatures` 存 `target_record_* / action / meaning / reason / signature_hash`。 | IntAuth 是独立签名策略源，不能默认等同 DCC。审阅只记录跨系统策略差异和例外批准。 |

## 3. 审阅对象与异常判定

审阅批次必须覆盖以下对象：

| 对象 | 来源 | 正常判定 | 异常判定 |
| --- | --- | --- | --- |
| 签名权限 | DCC 授权表、IntAuth 用户签名开关、Showroom 对 DCC 授权的复用关系 | 用户岗位/职责仍需电子签名，授权状态为启用且未锁定 | 离岗、停用、禁用账号仍启用；授权无审计原因；Showroom 复用 DCC 授权但未声明例外 owner |
| 授权变更 | DCC 授权审计、IntAuth 用户变更审计 | 启用、停用、解锁均有操作人、时间、原因 | 变更原因为空；操作人缺失；同一周期内反复启停；变更发生在审阅周期外但未进入上期批次 |
| 锁定状态 | DCC 授权锁定字段、IntAuth 凭据锁定 | 锁定触发符合政策，解锁有授权人和原因 | 锁定仍未处理；解锁原因为空；未授权用户持续尝试签名；锁定策略缺失 |
| 失败记录 | DCC 失败审计、IntAuth challenge 失败/凭据锁定 | 失败原因、IP、UA、目标业务对象可追溯 | 同用户高频失败；多用户同 IP 失败；失败后仍有成功签名；失败记录缺少业务上下文 |
| 异常签名证据 | DCC 证据 hash/status/export 校验、eDHR 字段审计 hashVerification、IntAuth signature_hash 校验 | 证据状态 `VALID`，hash 可重算，签名绑定业务对象 | `evidenceStatus != VALID`；`HISTORICAL_UNBOUND` 未标识；hash 缺失/不匹配；签名记录缺少任务、版本或 hash |
| 历史未绑定证据 | DCC `HISTORICAL_UNBOUND` 行、IntAuth legacy import、eDHR 旧签名记录 | 标记为历史，纳入复核并有风险说明 | 被误判为新有效证据；无法定位来源；未进入整改或例外批准 |
| 策略例外 | DCC/eDHR/Showroom/IntAuth 策略差异 | 每个例外有 owner、有效期、批准签字、复核周期和移除策略 | 例外无 owner、无有效期、无批准、无到期复核，或被实现为默认分支 |

缺失任一异常判定规则时，批次创建必须失败，错误码建议为 `SIGNATURE_REVIEW_RULE_MISSING`。

## 4. 页面与报表设计

### 4.1 页面入口

新增后台页面建议为“质量管理 / 电子签名治理 / 周期性审阅”，只对质量审阅角色开放。

页面包含四个工作区：

1. 审阅批次：创建、开始、汇总、签字、关闭、升级。
2. 审阅明细：按对象、模块、异常级别、责任人和状态逐项判定。
3. 整改项：对异常生成 CAPA/整改记录，跟踪责任人、期限、关闭证据和复核签字。
4. 策略例外：展示 DCC/eDHR/Showroom/IntAuth 差异，记录例外批准、有效期和下次复核。

### 4.2 批次查询条件

批次页查询条件：

- `reviewCycleType`：`MONTHLY`、`QUARTERLY`、`ANNUAL`、`AD_HOC`
- `reviewPeriodStart`、`reviewPeriodEnd`
- `ownerUserId`
- `reviewScopeModule`：`DCC`、`EDHR`、`SHOWROOM`、`INTAUTH`
- `batchStatus`
- `riskLevel`
- `hasOpenRemediation`
- `signatureStatus`：审阅签字状态
- `createdAt` 范围

明细页查询条件：

- `batchId`
- `module`
- `sourceType`：`AUTHORIZATION`、`AUTHORIZATION_AUDIT`、`LOCK`、`FAILURE_AUDIT`、`SIGNATURE_EVIDENCE`、`HISTORICAL_UNBOUND`、`POLICY_EXCEPTION`
- `sourceRecordId`
- `signerUserId`
- `businessRecordType`
- `businessRecordId`
- `exceptionCode`
- `riskLevel`
- `itemStatus`
- `requiresRemediation`

### 4.3 导出报表

导出必须从已生成批次快照导出，不得实时重查覆盖审阅证据。报表建议为 Excel/CSV + JSON evidence manifest：

- 批次摘要：范围、周期、owner、数据源版本、规则版本、统计。
- 异常明细：每条异常的来源、判定规则、风险、责任人、状态。
- 整改清单：整改项、到期日、关闭证据、复核人。
- 策略例外：例外说明、批准人、有效期、下次复核日。
- 审阅签字：签字人、签字时间、签字含义、签名证据 ID。

导出失败条件：

- 批次未签字或未关闭时导出“最终版”。
- 批次存在 `OPEN` 或 `OVERDUE` 整改项。
- 批次快照 hash 与明细 hash 不一致。
- 当前用户缺少导出权限。

## 5. 后端 API 合约

建议新增模块路径：`/admin-api/signature-governance/periodic-reviews`。

| 方法 | 路径 | 权限 | 行为 |
| --- | --- | --- | --- |
| `POST` | `/batches` | `signature-governance:periodic-review:create` | 创建审阅批次并冻结审阅范围。缺 owner、周期、规则、数据源时失败。 |
| `POST` | `/batches/{id}/collect` | `signature-governance:periodic-review:collect` | 从 DCC/eDHR/Showroom/IntAuth 汇聚数据并生成快照。只允许 `DRAFT` 批次。 |
| `GET` | `/batches/page` | `signature-governance:periodic-review:query` | 查询批次。 |
| `GET` | `/batches/{id}` | `signature-governance:periodic-review:query` | 获取批次摘要、统计和签字状态。 |
| `GET` | `/batches/{id}/items/page` | `signature-governance:periodic-review:query` | 查询审阅明细。 |
| `POST` | `/batches/{id}/items/{itemId}/decision` | `signature-governance:periodic-review:decide` | 质量人员逐项判定：接受、标异常、创建整改、申请例外。 |
| `POST` | `/batches/{id}/remediations` | `signature-governance:periodic-review:remediate` | 创建整改项。 |
| `POST` | `/batches/{id}/remediations/{remediationId}/close` | `signature-governance:periodic-review:close-remediation` | 上传关闭证据并请求复核。 |
| `POST` | `/batches/{id}/remediations/{remediationId}/verify` | `signature-governance:periodic-review:verify-remediation` | 质量复核关闭证据。 |
| `POST` | `/batches/{id}/sign` | `signature-governance:periodic-review:sign` | 审阅签字。签字前必须无阻塞整改项。 |
| `POST` | `/batches/{id}/close` | `signature-governance:periodic-review:close` | 关闭批次。必须已签字且所有必需整改关闭。 |
| `POST` | `/batches/{id}/escalate` | `signature-governance:periodic-review:escalate` | 升级给质量负责人、系统 owner 或安全负责人。 |
| `GET` | `/batches/{id}/export` | `signature-governance:periodic-review:export` | 导出审阅包。必须从批次快照导出。 |

### 5.1 请求与响应关键字段

`CreateReviewBatchReqVO`：

- `reviewName`
- `reviewCycleType`
- `reviewPeriodStart`
- `reviewPeriodEnd`
- `ownerUserId`
- `scopeModules`
- `ruleSetId`
- `dueDate`
- `reason`

`ReviewBatchRespVO`：

- `id`
- `batchNo`
- `reviewName`
- `reviewCycleType`
- `reviewPeriodStart`
- `reviewPeriodEnd`
- `ownerUserId`
- `ownerName`
- `scopeModules`
- `ruleSetId`
- `ruleSetVersion`
- `batchStatus`
- `snapshotHash`
- `totalItemCount`
- `exceptionItemCount`
- `openRemediationCount`
- `overdueRemediationCount`
- `signedBy`
- `signedAt`
- `closedBy`
- `closedAt`

`ReviewItemRespVO`：

- `id`
- `batchId`
- `module`
- `sourceType`
- `sourceRecordId`
- `sourceTable`
- `sourceRecordHash`
- `businessRecordType`
- `businessRecordId`
- `signerUserId`
- `signerName`
- `actionType`
- `meaningCode`
- `signedAt`
- `evidenceStatus`
- `exceptionCode`
- `riskLevel`
- `itemStatus`
- `decision`
- `decisionReason`
- `remediationId`

`RemediationRespVO`：

- `id`
- `batchId`
- `itemId`
- `ownerUserId`
- `dueDate`
- `remediationStatus`
- `rootCause`
- `actionPlan`
- `closureEvidenceFileId`
- `closureEvidenceHash`
- `closedBy`
- `closedAt`
- `verifiedBy`
- `verifiedAt`
- `escalationLevel`

## 6. 状态机

审阅批次状态：

- `DRAFT`：已创建，尚未汇聚快照。
- `COLLECTING`：正在汇聚数据。失败必须回到 `DRAFT` 并记录失败原因，不创建半批次明细。
- `READY_FOR_REVIEW`：快照完成，待质量人员审阅。
- `IN_REVIEW`：至少一条明细已判定。
- `REMEDIATION_OPEN`：存在待整改或待复核整改。
- `READY_FOR_SIGN`：所有必需明细已判定，必需整改已关闭并复核。
- `SIGNED`：质量人员完成审阅签字。
- `CLOSED`：批次关闭，允许最终导出。
- `ESCALATED`：已升级但未关闭。
- `CANCELLED`：因范围错误或前置条件错误取消，必须有原因和审批。
- `BLOCKED`：缺少 owner、周期、规则、数据源、权限或异常判定规则。

审阅明细状态：

- `PENDING_REVIEW`
- `ACCEPTED`
- `EXCEPTION_CONFIRMED`
- `REMEDIATION_REQUIRED`
- `EXCEPTION_APPROVED`
- `CLOSED`

整改状态：

- `OPEN`
- `IN_PROGRESS`
- `SUBMITTED_FOR_VERIFICATION`
- `VERIFIED_CLOSED`
- `REJECTED`
- `OVERDUE`
- `ESCALATED`

状态约束：

- 批次进入 `READY_FOR_SIGN` 前，所有 `REMEDIATION_REQUIRED` 明细必须有关联整改，且整改状态为 `VERIFIED_CLOSED` 或已批准例外。
- 批次签字后禁止修改明细判定、整改关闭证据和规则版本。
- 已关闭批次只能追加审计事件，不能变更业务字段。

## 7. 数据模型建议

新增表建议：

### 7.1 `signature_review_batch`

- `id`
- `batch_no`
- `review_name`
- `review_cycle_type`
- `review_period_start`
- `review_period_end`
- `owner_user_id`
- `scope_modules_json`
- `rule_set_id`
- `rule_set_version`
- `batch_status`
- `snapshot_hash`
- `due_date`
- `signed_by`
- `signed_at`
- `signature_id`
- `closed_by`
- `closed_at`
- 标准审计字段、租户字段

### 7.2 `signature_review_item`

- `id`
- `batch_id`
- `module`
- `source_type`
- `source_table`
- `source_record_id`
- `source_record_hash`
- `business_record_type`
- `business_record_id`
- `signer_user_id`
- `action_type`
- `meaning_code`
- `signed_at`
- `evidence_status`
- `exception_code`
- `risk_level`
- `item_status`
- `decision`
- `decision_reason`
- `decision_by`
- `decision_at`
- `remediation_id`
- 标准审计字段、租户字段

### 7.3 `signature_review_remediation`

- `id`
- `batch_id`
- `item_id`
- `owner_user_id`
- `due_date`
- `remediation_status`
- `root_cause`
- `action_plan`
- `closure_evidence_file_id`
- `closure_evidence_hash`
- `closure_comment`
- `closed_by`
- `closed_at`
- `verified_by`
- `verified_at`
- `verification_comment`
- `escalation_level`
- 标准审计字段、租户字段

### 7.4 `signature_review_policy_exception`

- `id`
- `batch_id`
- `module`
- `exception_code`
- `policy_source`
- `expected_policy`
- `actual_policy`
- `owner_user_id`
- `approved_by`
- `approved_at`
- `effective_until`
- `next_review_date`
- `removal_strategy`
- `status`

### 7.5 `signature_review_audit_event`

- `id`
- `batch_id`
- `event_type`
- `actor_user_id`
- `event_at`
- `before_json`
- `after_json`
- `reason`
- `signature_id`
- `request_id`
- `client_ip`
- `user_agent`

索引建议：

- `signature_review_batch(batch_status, review_period_start, review_period_end)`
- `signature_review_item(batch_id, module, source_type, item_status)`
- `signature_review_item(batch_id, signer_user_id, exception_code)`
- `signature_review_remediation(batch_id, remediation_status, due_date)`
- `signature_review_policy_exception(module, status, effective_until)`

## 8. 权限与审计事件

新增权限：

- `signature-governance:periodic-review:create`
- `signature-governance:periodic-review:collect`
- `signature-governance:periodic-review:query`
- `signature-governance:periodic-review:decide`
- `signature-governance:periodic-review:remediate`
- `signature-governance:periodic-review:close-remediation`
- `signature-governance:periodic-review:verify-remediation`
- `signature-governance:periodic-review:sign`
- `signature-governance:periodic-review:close`
- `signature-governance:periodic-review:escalate`
- `signature-governance:periodic-review:export`

审计事件：

- `SIGNATURE_REVIEW_BATCH_CREATED`
- `SIGNATURE_REVIEW_COLLECTION_STARTED`
- `SIGNATURE_REVIEW_COLLECTION_FAILED`
- `SIGNATURE_REVIEW_COLLECTION_COMPLETED`
- `SIGNATURE_REVIEW_ITEM_DECIDED`
- `SIGNATURE_REVIEW_REMEDIATION_CREATED`
- `SIGNATURE_REVIEW_REMEDIATION_SUBMITTED`
- `SIGNATURE_REVIEW_REMEDIATION_VERIFIED`
- `SIGNATURE_REVIEW_EXCEPTION_APPROVED`
- `SIGNATURE_REVIEW_SIGNED`
- `SIGNATURE_REVIEW_CLOSED`
- `SIGNATURE_REVIEW_ESCALATED`
- `SIGNATURE_REVIEW_EXPORT_GENERATED`

审阅签字不得复用普通“查看确认”。签字请求必须包含当前密码或后续统一签名 challenge，并绑定 `batchId/snapshotHash/itemCount/openRemediationCount/decisionSummary`。如果后续决定复用 DCC 密码签名，应显式记录这是治理模块签字，不写入 DCC 业务签名表；如果接 IntAuth challenge，应记录策略例外和 token 验证源。

## 9. 数据汇聚与性能边界

汇聚策略：

- 批次汇聚以时间范围和模块范围为输入，按分页游标读取来源表。
- 汇聚结果写入 `signature_review_item` 快照，后续审阅和导出只读快照。
- 来源记录 hash 使用来源关键字段 canonical JSON 计算，用于证明审阅时看到的事实。
- 证据详情仍通过来源模块查看，不把 DCC/eDHR/Showroom/IntAuth 的全量 payload 复制到治理表。

性能边界：

- 不在 DCC/eDHR 签名写入路径同步生成审阅项。
- 不修改现有 DCC/eDHR 签名页面的分页查询条件。
- 汇聚任务必须限流、分页和可恢复；但恢复只能重试同一批次的 `COLLECTING` 状态，不能静默创建新批次。
- 大批次导出必须异步生成 artifact，并记录生成状态和 hash。

正式数据边界：

- 审阅只能读取正式数据并写入治理审阅记录。
- 整改关闭证据不得直接修改正式签名事实。
- 需要变更授权、账号、锁定、业务签名策略时，必须通过现有模块的正式接口和审批路径执行，审阅批次只引用变更结果。

## 10. BDD 场景

BDD: 质量人员创建周期审阅批次 -> Given 质量人员具备 `signature-governance:periodic-review:create` 且已选择 owner、周期、模块范围和规则集 / When 创建月度签名审阅批次 / Then 系统生成 `DRAFT` 批次并记录 owner、周期、范围和规则版本。

BDD: 缺少审阅前置条件必须阻塞 -> Given 审阅 owner、周期、数据源、权限或异常判定规则任一缺失 / When 用户创建或汇聚审阅批次 / Then 系统返回明确 blocker，批次进入 `BLOCKED` 或创建失败，不得默认通过或生成空批次。

BDD: 批次汇聚形成快照 -> Given DCC、eDHR、Showroom 和 IntAuth 数据源可访问 / When 执行批次汇聚 / Then 系统按规则生成审阅明细快照、统计异常数量和 `snapshotHash`，后续审阅不被来源数据实时变化覆盖。

BDD: 异常签名证据必须进入整改 -> Given DCC 签名证据状态不是 `VALID` 或 eDHR 字段审计 hash 校验失败 / When 质量人员审阅该明细 / Then 系统必须要求创建整改项或批准带有效期的策略例外，不能把异常直接标为完成。

BDD: 历史未绑定证据必须可见 -> Given DCC 存在 `HISTORICAL_UNBOUND` 历史签名行或 IntAuth legacy import 签名 / When 批次汇聚审阅明细 / Then 系统必须保留该行并标识历史未绑定风险，不得因缺少新证据字段而丢弃或失败整页。

BDD: 审阅签字前必须关闭整改 -> Given 批次存在待整改、逾期整改或待复核整改 / When 质量人员提交审阅签字 / Then 系统拒绝签字并列出阻塞整改项。

BDD: 关闭批次必须有关闭证据 -> Given 所有异常均已接受、整改关闭或例外批准，且质量人员完成审阅签字 / When 用户关闭批次 / Then 系统记录关闭事件、关闭证据 hash 和最终导出快照。

BDD: 逾期整改必须升级 -> Given 整改项超过到期日仍未提交或复核未通过 / When 批次刷新状态或质量负责人打开批次 / Then 系统标记 `OVERDUE` 并允许升级给质量负责人、系统 owner 或安全负责人。

## 11. 严格 TDD 路径

RED:

- `mvn --% -f pom.xml -pl yudao-module-dcc,yudao-module-mes,yudao-module-showroom -Dtest=SignaturePeriodicReviewBatchServiceTest,SignaturePeriodicReviewCollectorServiceTest test` -> FAIL，预期原因：审阅批次服务、汇聚服务、状态机和数据模型尚不存在。
- `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignaturePeriodicReviewFailFastTest test` -> FAIL，预期原因：缺 owner、周期、规则和数据源时尚未失败关闭。
- 前端 `pnpm exec vitest src/views/signature-governance/periodic-review/*.test.ts` -> FAIL，预期原因：周期审阅页面、批次状态和异常明细组件尚不存在。
- Playwright 真实路径 RED：打开 `http://localhost:8081`，质量账号进入周期审阅页面创建批次，预期当前页面不存在或权限/菜单缺失。

GREEN:

- 后端最小实现批次创建、汇聚快照、明细判定、整改、签字、关闭、升级 API 后，运行上述 Maven 定向测试通过。
- 前端实现页面、API 类型、批次状态、明细判定、整改关闭、签字和导出入口后，运行目标 vitest、eslint、`pnpm ts:check` 通过。
- 使用真实测试租户和真实用户路径执行 Playwright：质量账号创建测试周期批次，汇聚真实 DCC/eDHR/Showroom/IntAuth 可用数据，标记异常，创建整改，上传关闭证据，质量复核，签字关闭并导出审阅包。

REGRESSION:

- DCC 回归：`DccControlledFileSignatureServiceTest`、`DccElectronicSignatureManagementServiceTest`、`DccElectronicSignatureFailureAuditServiceTest`、`DccElectronicSignatureAuthorizationAuditServiceTest` 必须通过。
- eDHR 回归：`MesProBatchRecordExecutionSignatureServiceTest`、字段审计相关测试、签名查询测试必须通过。
- Showroom 回归：`ShowroomApprovalSignatureServiceTest` 与审批 workflow 测试必须通过。
- 前端回归：DCC 签名管理页、eDHR 签名记录页、周期审阅页相关 eslint、类型检查和真实 E2E 必须通过。

## 12. Subagent-driven 后续实施拆分

| Worker | 写范围 | 目标 | 独立测试入口 |
| --- | --- | --- | --- |
| Worker A：数据与状态机 | `yudao-module-dcc` 或治理模块下的 DO/Mapper/SQL、状态机服务、规则集定义 | 建表、索引、状态迁移、fail-fast 前置条件 | `SignaturePeriodicReviewSchemaTest`、`SignaturePeriodicReviewBatchStateTest` |
| Worker B：数据汇聚 | DCC/eDHR/Showroom/IntAuth collector adapter、来源 hash、快照生成 | 汇聚四域签名事实、授权、失败、锁定、例外 | `SignaturePeriodicReviewCollectorServiceTest` |
| Worker C：API 与审计 | Controller/VO/API、权限、审计事件、导出 artifact | 提供批次、明细、整改、签字、关闭、升级、导出 API | `SignaturePeriodicReviewControllerTest` |
| Worker D：前端页面 | `yudao-ui-admin-vue3` 新增治理页面、API client、状态/异常/整改/签字 UI | 质量人员真实可操作闭环 | 页面 vitest、eslint、`pnpm ts:check` |
| Worker E：E2E 与验证 | Playwright 脚本、测试租户数据检查、证据归档 | 真实路径验证创建批次到关闭导出 | Playwright 从 `http://localhost:8081` 登录质量测试账号 |
| Reviewer | 只读审查与集成 | 检查 no-fallback、BDD/TDD、权限、副作用、证据完整性 | 集成 Maven、前端类型检查、真实 E2E、cleanup 预览 |

如果任一 worker 发现需要改动不在自己范围内的文件，必须停止并报告，不得跨范围修复。

## 13. 影响边界

DCC：

- 不修改现有签名记录、授权、失败审计、证据导出表的含义。
- 不改变 DCC 审批签名路径、失败锁定策略或签名管理页行为。
- 新增审阅汇聚只读查询 DCC 数据；如需解锁或改授权，仍走 DCC 现有授权接口并留下授权审计。

eDHR：

- 不修改 eDHR 签名记录表、字段审计链和归档签名绑定逻辑。
- 周期审阅只读取签名记录、字段审计 hashVerification 和签名查询结果。
- 不允许因审阅页面存在而绕过 eDHR 字段审计保存或审批签名。

Showroom：

- 不把 Showroom 签名事实迁入 DCC 签名表。
- 审阅必须声明 Showroom 复用 DCC 授权、但写入 `showroom_change_request_signature` 的策略例外。
- 不改变 Showroom 缺主管直接进企宣等既有流程规则；只审阅签名授权和签名事实。

IntAuth：

- 不把 IntAuth challenge token、signature hash 或 SQLite 策略默认同步到 DCC。
- 只记录策略差异、例外批准和必要的只读核对结果。
- 若后续要统一签名策略，必须另立跨系统策略设计任务。

性能与权限：

- 周期审阅新增查询和导出不得拖慢 DCC/eDHR 签名写入路径。
- 页面权限必须独立于现有 `dcc:controlled-file:signature:manage`，避免质量审阅人员自动获得 DCC 授权变更能力。
- 报表导出必须记录审计事件和 artifact hash。

## 14. Blockers

后续实现前必须关闭或显式记录以下 blocker：

- 审阅 owner 角色和质量负责人升级路径未确认。
- 审阅周期和首个上线批次范围未确认。
- DCC/eDHR/Showroom/IntAuth 的异常判定规则版本未确认。
- IntAuth 只读数据访问方式、凭据和部署环境未确认。
- 审阅签字采用 DCC 密码签名、IntAuth challenge 还是新增治理签名策略未确认。
- 整改项是否需要对接既有 CAPA 系统未确认；未确认前只能实现治理模块内整改记录。
- 正式环境导出审阅包的保留期和存储位置未确认。

存在以上任一 blocker 时，不得宣称周期审阅功能可上线。
