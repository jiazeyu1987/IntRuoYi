# PRD: DCC 电子签名强化

## Purpose and Scope

本 PRD 定义 DCC 电子签名强化的一期产品范围。目标是把当前“能签、能查”的电子签名能力提升为“签名内容可证明、授权可追溯、证据可校验、失败可管控”的 DCC 合规签名流程。

范围覆盖 DCC 受控文件审批、签名管理、签名授权、签名留痕、导出/归档证据和失败审计。不覆盖非 DCC 流程的签名改造，除非该流程已经明确复用 DCC 电子签名授权。

## Evidence Reviewed

- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccSignatureVerificationServiceImpl.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccElectronicSignatureAuthorizationServiceImpl.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject/file/DccControlledFileSignatureDO.java`
- `yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/service/task/BpmTaskExternalSignatureGuard.java`
- `yudao-ui-admin-vue3/src/views/dcc/controlled-file/detail/index.vue`
- `yudao-ui-admin-vue3/src/views/dcc/controlled-file/signatures/index.vue`
- `sql/mysql/20260513_dcc_base_schema.sql`
- `sql/mysql/20260520_dcc_signature_menu_restore.sql`
- `doc/tasks/20260516-dcc-electronic-signature-management/task.md`
- `doc/tasks/20260520-dcc-electronic-signature-invisible/bug-regression-evidence.md`
- `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`

## Product Summary

当前 DCC 电子签名已经支持密码二次确认、签名记录、签名授权页面和 BPM 绕过拦截。强化后，签名记录需要绑定签名时的文件版本、文件内容摘要、签名含义和证据摘要；授权管理需要改为明确授权并记录授权变更；签名失败需要可审计、可锁定、可告警；导出或归档材料需要携带签名证据。

## Target Users

- DCC 审核人：对受控文件进行审核签名。
- DCC 批准人：对受控文件进行批准发布签名。
- DCC 管理员：管理签名授权、查看签名记录和授权审计。
- QA/审计人员：核验某次签名对应的文件版本、内容和操作者。
- 系统管理员：配置签名策略、失败锁定策略和证据摘要密钥。

## First Version Scope

1. T-001：签名记录绑定 DCC 文件版本、版本号、签名时源文件摘要和适用时的受控副本摘要。
2. T-002：新增签名证据摘要，支持在详情页和签名管理页校验签名证据是否一致。
3. T-003：签名授权改为明确授权，没有授权记录或授权停用时禁止签名。
4. T-004：授权启用、停用、解锁必须填写原因并生成授权变更审计记录。
5. T-005：签名动作增加标准签名含义，例如 `REVIEW_APPROVE`、`RELEASE_APPROVE`、`REJECT`、`ARCHIVE_SEAL`、`OBSOLETE_CONFIRM`。
6. T-006：DCC 文件详情、签名管理页、导出/归档证据显示签名人、签名时间、签名含义、文件版本、摘要和校验结果。
7. T-007：记录密码签名失败事件，并支持连续失败锁定和管理员查看。

## Non-Goals

- 不实现第三方 CA、USB Key、短信验证码或生物识别签名。
- 不替换当前登录密码二次验证机制。
- 不改变 DCC 审核矩阵和审批路线算法。
- 不修改 live 审核矩阵内容。
- 不把普通 BPM 审批改造成 DCC 电子签名。
- 不用 mock 数据代替真实测试租户和真实文件。

## First Version Default Decisions

以下默认方案是一期开工前置口径。业务方仍可在上线前调整可选项，但未调整时按本节执行，不再作为一期开发阻塞。

- 历史授权初始化：切换为明确授权前，迁移任务按租户初始化 `ENABLED` 授权记录。初始化范围为当前有效 DCC 审批路线/路线快照可解析出的审核人、批准人，当前未完成 DCC BPM 任务的处理人，以及已有 `dcc_electronic_signature_authorization.electronic_signature_enabled = 1` 的用户。已有停用记录保留为 `DISABLED`。每条初始化和保留状态都必须写授权审计，原因固定为 `PHASE1_FAIL_CLOSED_INITIALIZATION`。初始化完成后，没有授权记录的用户一律为 `UNAUTHORIZED`，运行时不得按旧逻辑默认放行。
- 修订版本来源：一期以 `dcc_controlled_file.id` 作为签名的 `revision_id`，以同一行 `version_no` 作为签名版本号。不得使用 `dcc_controlled_file_master.id`、`current_active_controlled_file_id` 或 BPM 任务 ID 推导版本。签名前无法读取该修订行或版本号时必须失败。
- 源文件摘要来源：一期源文件摘要固定从签名修订行的 `source_file_id` 关联 `infra_file` 后读取实际文件字节并计算 SHA-256。新签名必须保存源文件 ID、源文件 SHA-256 和算法。`source_file_id` 为空、文件记录缺失、文件内容读取失败或摘要计算失败时，签名失败；不得静默改用 `original_file_id`、文件名、URL 或前端上传值。
- 受控副本摘要范围：`controlled_copy_hash` 只在签名动作面向已经生成的受控副本、盖章 PDF 或归档封存件时必填，例如 `ARCHIVE_SEAL`、`OBSOLETE_CONFIRM`，以及发布后对受控副本作证的导出/归档动作。普通审核、批准签名发生在发布副本生成前时，受控副本摘要状态必须写为 `NOT_APPLICABLE`，摘要值保持空；不得把空值解释为可忽略错误。
- 证据摘要算法：文件内容摘要使用 SHA-256；签名证据摘要一期使用 HMAC-SHA256，输入为后端规范化证据载荷。证据密钥配置缺失、载荷字段缺失或摘要生成失败时，签名失败。
- 失败锁定策略：一期默认 15 分钟窗口内连续 5 次密码错误锁定 DCC 电子签名 30 分钟；管理员可带原因手动解锁。阈值、窗口和锁定时长可在上线前由业务方调整，但未调整时按本默认值验收。
- 导出格式范围：一期默认交付后端生成的签名证据清单 JSON 和签名管理页 `.xlsx` 导出；归档包必须附带同一份证据清单。该清单来自已落库签名记录和摘要字段。PDF 正文内嵌可视签名块属于后续可选增强，不阻塞一期。

## Functional Requirements

- FR-001：审批人签名时，系统必须保存受控文件 ID、修订版本 ID、版本号、任务 ID、签名人、签名动作、签名含义、签名方式、签名意见、签名时间。
- FR-002：审批人签名时，系统必须保存签名时源文件内容摘要。签名动作面向已生成受控副本、盖章 PDF 或归档封存件时，系统还必须保存受控副本摘要；不适用时必须保存明确的不适用状态。
- FR-003：系统必须生成签名证据摘要，用于后续校验签名记录是否被篡改。
- FR-004：签名前若文件摘要、版本信息、当前用户、授权状态或密码校验任一前置条件缺失，签名必须失败。
- FR-005：用户无授权记录时，签名必须失败；只有明确启用授权的用户可以签名。
- FR-006：授权启用或停用必须记录审计，包括操作人、目标用户、变更前状态、变更后状态、原因、时间。
- FR-007：签名管理页必须支持按签名人、签名动作、签名含义、文件编号、版本号、签名时间、校验状态筛选。
- FR-008：授权管理页必须显示用户授权状态、最近授权变更、变更原因，并提供授权审计查看入口。
- FR-009：文件详情页必须在签名留痕中展示版本、签名含义、摘要短码和证据校验结果。
- FR-010：导出、归档或受控副本证据必须包含签名记录和摘要信息。
- FR-011：密码错误签名尝试必须记录失败审计，不得创建成功签名记录。
- FR-012：连续失败达到策略阈值时，系统必须锁定该用户的 DCC 电子签名能力，并要求管理员解除或等待策略到期。
- FR-013：普通 BPM 审批入口必须继续阻止 DCC 受控文件绕过 DCC 签名流程。

## Business Rules

- BR-001：电子签名授权采用明确授权模式，默认未授权。
- BR-002：签名证据必须与签名时的文件版本绑定，不能只绑定文件主记录。
- BR-003：签名成功后不得允许编辑签名人、动作、含义、摘要、时间和密码验签结果。
- BR-004：签名意见可以为空，但驳回动作必须有驳回原因。
- BR-005：授权停用不影响历史签名记录的查询和校验。
- BR-006：新签名必需摘要不可生成时，审批签名不得继续；历史签名缺少摘要只能展示为历史未绑定，不得补造默认成功证据。
- BR-007：导出材料中的签名证据应来自已落库签名记录，不得由前端临时拼接。
- BR-008：签名失败审计不记录明文密码。
- BR-009：管理员不得通过授权页面直接修改历史签名记录。
- BR-010：所有失败路径必须返回明确错误，不允许静默降级为普通审批。
- BR-011：一期运行时不得保留“无授权记录默认可签”的兼容分支；历史初始化必须在切换前完成并可审计。
- BR-012：受控副本摘要为空只有 `NOT_APPLICABLE` 或 `HISTORICAL_UNBOUND` 两种合法解释；新签名处于必填场景时空摘要必须失败。

## States and Transitions

电子签名授权状态：

- `UNAUTHORIZED`：没有授权记录，不能签名。
- `ENABLED`：已授权，可以在密码校验通过后签名。
- `DISABLED`：授权停用，不能签名。
- `LOCKED`：连续失败触发锁定，不能签名，需解除锁定或等待策略到期。

签名尝试结果：

- `VALIDATING` -> `SIGNED`：授权、密码、文件版本、摘要和证据摘要均成功。
- `VALIDATING` -> `FAILED_PASSWORD`：密码校验失败。
- `VALIDATING` -> `FAILED_AUTHORIZATION`：未授权、停用或锁定。
- `VALIDATING` -> `FAILED_EVIDENCE`：文件摘要或证据摘要生成失败。
- `VALIDATING` -> `FAILED_PERSISTENCE`：签名记录或审计记录落库失败。

## Edge Cases

- 文件存在主记录但没有可签名修订版本。
- 修订版本存在但源文件缺失或摘要无法读取。
- 发布 PDF 尚未生成但审批阶段要求绑定受控副本摘要。
- 用户在打开签名弹窗后被管理员停用授权。
- 用户连续输错密码并触发锁定。
- 授权管理员尝试停用自己的签名授权。
- 历史签名记录缺少新字段，需要迁移或标记为历史证据。
- 导出时签名证据校验失败。
- 普通 BPM 页面尝试审批 DCC 任务。

## Target Traceability Summary

完整目标追踪矩阵见 `docs/product/acceptance-criteria.md`。一期 7 个目标能力分别映射到 FR-001 至 FR-013、数据模型签名/授权/审计/失败审计字段，以及 AC-001 至 AC-018。

## Acceptance Criteria

- AC-001：未明确授权用户无法完成 DCC 审批签名。
- AC-002：授权用户密码正确且签名证据前置条件完整时，签名记录包含文件修订版本、版本号、源文件摘要、适用场景的受控副本摘要、签名含义和证据摘要。
- AC-003：密码错误不会创建成功签名记录，但会创建失败审计记录。
- AC-004：连续失败达到策略阈值后，用户被锁定并无法继续签名。
- AC-005：授权启用、停用均生成授权变更审计记录。
- AC-006：签名管理页可以查询并查看签名证据详情。
- AC-007：文件详情页签名留痕展示签名版本、摘要短码和校验状态。
- AC-008：导出或归档材料包含签名证据清单。
- AC-009：普通 BPM 审批入口继续拒绝 DCC 受控文件审批。
- AC-010：任何签名证据前置条件缺失时，系统失败并给出明确错误。
- AC-011：历史签名缺少新增证据字段时展示为历史未绑定，不参与新证据成功校验。
- AC-012：一期默认授权初始化、失败锁定策略和导出格式范围均有真实数据验收证据。

## Open Questions

- OQ-001：业务方是否在生产上线前提供更窄的授权初始化白名单；未提供时按一期默认初始化策略执行。
- OQ-002：连续密码错误阈值、统计窗口和锁定时长是否需要按质量体系调整；未调整时按 15 分钟 5 次、锁定 30 分钟执行。
- OQ-003：后续是否需要在 PDF 正文中嵌入可视签名块；一期只要求证据清单 JSON、签名管理 `.xlsx` 和归档包清单。
- OQ-004：历史签名记录是否允许后续通过经批准的修复任务补算摘要；一期默认展示为 `HISTORICAL_UNBOUND`。

## Product Blockers

- 暂无阻塞一期开发的产品决策。上述开放问题均已有一期默认方案，不得作为实现阻塞；若上线前业务方确认更严格口径，再按变更评审更新文档和测试。
