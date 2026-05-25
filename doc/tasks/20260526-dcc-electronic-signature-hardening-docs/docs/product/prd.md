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

1. 签名记录绑定 DCC 文件版本、版本号、签名时文件摘要和可读文件摘要。
2. 新增签名证据摘要，支持在详情页和签名管理页校验签名证据是否一致。
3. 签名授权改为明确授权，没有授权记录或授权停用时禁止签名。
4. 授权启用、停用必须填写原因并生成授权变更审计记录。
5. 签名动作增加标准签名含义，例如 `REVIEW_APPROVE`、`RELEASE_APPROVE`、`REJECT`、`ARCHIVE_SEAL`、`OBSOLETE_CONFIRM`。
6. DCC 文件详情、签名管理页、导出/归档证据显示签名人、签名时间、签名含义、文件版本、摘要和校验结果。
7. 记录密码签名失败事件，并支持连续失败锁定和管理员查看。

## Non-Goals

- 不实现第三方 CA、USB Key、短信验证码或生物识别签名。
- 不替换当前登录密码二次验证机制。
- 不改变 DCC 审核矩阵和审批路线算法。
- 不修改 live 审核矩阵内容。
- 不把普通 BPM 审批改造成 DCC 电子签名。
- 不用 mock 数据代替真实测试租户和真实文件。

## Functional Requirements

- FR-001：审批人签名时，系统必须保存受控文件 ID、修订版本 ID、版本号、任务 ID、签名人、签名动作、签名含义、签名方式、签名意见、签名时间。
- FR-002：审批人签名时，系统必须保存签名时文件内容摘要。源文件和发布 PDF/受控副本同时存在时，两者摘要都必须保存。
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
- BR-006：文件内容摘要不可生成时，审批签名不得继续。
- BR-007：导出材料中的签名证据应来自已落库签名记录，不得由前端临时拼接。
- BR-008：签名失败审计不记录明文密码。
- BR-009：管理员不得通过授权页面直接修改历史签名记录。
- BR-010：所有失败路径必须返回明确错误，不允许静默降级为普通审批。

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

## Acceptance Criteria

- AC-001：未明确授权用户无法完成 DCC 审批签名。
- AC-002：授权用户密码正确时，签名记录包含文件修订版本、版本号、文件摘要、签名含义和证据摘要。
- AC-003：密码错误不会创建成功签名记录，但会创建失败审计记录。
- AC-004：连续失败达到策略阈值后，用户被锁定并无法继续签名。
- AC-005：授权启用、停用均生成授权变更审计记录。
- AC-006：签名管理页可以查询并查看签名证据详情。
- AC-007：文件详情页签名留痕展示签名版本、摘要短码和校验状态。
- AC-008：导出或归档材料包含签名证据清单。
- AC-009：普通 BPM 审批入口继续拒绝 DCC 受控文件审批。
- AC-010：任何签名证据前置条件缺失时，系统失败并给出明确错误。

## Open Questions

- OQ-001：历史用户是否批量初始化为已授权，还是要求管理员逐个授权后才能签名。
- OQ-002：连续密码错误的阈值、统计窗口、锁定时长和解锁方式由谁确认。
- OQ-003：导出材料一期必须覆盖哪些格式：PDF、Excel、受控副本清单，还是仅归档清单。
- OQ-004：签名证据摘要是否使用普通 SHA-256 还是 HMAC-SHA256。
- OQ-005：历史签名记录缺少版本和摘要时，页面展示为“历史记录未绑定证据”还是要求补算。

## Product Blockers

- PB-001：实现前必须确认授权默认模式切换后的历史用户迁移策略，避免正式用户突然无法审批。
- PB-002：实现前必须确认失败锁定策略，否则无法编写可执行验收标准和 E2E 脚本。
