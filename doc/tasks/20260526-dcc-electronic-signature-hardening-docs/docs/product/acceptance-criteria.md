# Acceptance Criteria: DCC 电子签名强化

## Purpose and Scope

本文定义 DCC 电子签名强化功能的可验收行为。所有验收均要求真实用户、真实测试租户、真实 DCC 文件和真实前端路径。

## Evidence Reviewed

- `docs/product/prd.md`
- `docs/product/user-flows.md`
- `doc/tasks/20260516-dcc-electronic-signature-management/backend-api-evidence.md`
- `doc/tasks/20260516-dcc-electronic-signature-management/frontend-feature-evidence.md`
- `doc/tasks/20260520-dcc-electronic-signature-invisible/bug-regression-evidence.md`

## Acceptance Criteria

- AC-001：没有电子签名授权记录的用户提交 DCC 签名时，接口返回未授权错误，BPM 任务状态不变，签名成功表无新增记录；系统不得沿用“无记录默认授权”的旧逻辑。
- AC-002：授权停用用户提交 DCC 签名时，接口返回授权停用错误，BPM 任务状态不变。
- AC-003：授权启用用户提交正确密码且签名证据前置条件完整时，审批通过或驳回成功，签名记录包含 `revision_id = dcc_controlled_file.id`、版本号、源文件 ID、源文件 SHA-256、签名含义、证据摘要和签名时间。
- AC-004：签名记录详情页显示文件编号、版本、签名人、签名动作、签名含义、签名方式、密码验签结果、摘要短码、证据校验状态和签名意见。
- AC-005：授权启用、停用和解锁必须保存变更原因，并能在授权审计中查询。
- AC-006：密码错误时，前端在签名弹窗中显示密码错误，后端生成失败审计，不生成成功签名记录。
- AC-007：同一用户 15 分钟内连续 5 次密码错误后，用户进入 DCC 电子签名锁定状态，30 分钟内继续签名被拒绝；管理员带原因解锁后才可恢复。
- AC-008：文件摘要、版本或证据摘要任一缺失时，签名失败并返回可诊断错误。
- AC-009：导出/归档材料包含后端生成的签名证据清单 JSON；签名管理页 `.xlsx` 导出包含同一证据字段，清单内容来自后端签名记录。
- AC-010：普通 BPM 审批入口继续拒绝 DCC 受控文件任务。
- AC-011：所有新增接口权限均绑定 DCC 电子签名管理或 DCC 审批权限。
- AC-012：E2E 用真实测试租户完成授权、签名、失败、锁定、导出和审计查询。
- AC-013：历史授权初始化迁移完成后，当前有效 DCC 审批路线/路线快照可解析出的审核人、批准人，当前未完成 DCC BPM 任务处理人，以及已有启用授权用户均有 `ENABLED` 授权记录和初始化审计；已有停用授权保持 `DISABLED`。
- AC-014：历史签名记录缺少 `revision_id`、源文件摘要或证据摘要时，页面展示 `HISTORICAL_UNBOUND`，不得返回证据校验成功。
- AC-015：新签名的源文件摘要只从签名修订行 `source_file_id` 对应 `infra_file` 文件字节计算；`source_file_id`、文件记录、文件内容或 SHA-256 计算任一缺失时签名失败。
- AC-016：普通审核/批准签名发生在受控副本生成前时，受控副本摘要状态为 `NOT_APPLICABLE`；`ARCHIVE_SEAL`、`OBSOLETE_CONFIRM` 或发布后受控副本作证场景必须保存受控副本 ID、摘要和算法。
- AC-017：证据摘要使用 HMAC-SHA256 规范化载荷生成；密钥配置或载荷必填字段缺失时签名失败。
- AC-018：所有失败路径返回明确错误，不创建成功签名记录，不静默切换为普通 BPM 审批或前端临时证据。

## Target Traceability Matrix

| Target | PRD requirements | Data model contract | Acceptance points |
| --- | --- | --- | --- |
| T-001 版本与摘要绑定 | FR-001, FR-002, BR-002, BR-006, BR-012 | `dcc_controlled_file_signature.revision_id`, `version_no`, `source_file_id`, `source_file_hash`, `source_file_hash_status`, `controlled_copy_file_id`, `controlled_copy_hash`, `controlled_copy_hash_status` | AC-003, AC-008, AC-014, AC-015, AC-016 |
| T-002 证据防篡改摘要 | FR-003, FR-004, BR-003, BR-010 | `evidence_payload_version`, `evidence_hash`, `evidence_hash_algorithm`, `evidence_status` | AC-004, AC-008, AC-017, AC-018 |
| T-003 明确授权 | FR-004, FR-005, BR-001, BR-011 | `dcc_electronic_signature_authorization.authorization_state`, `locked_until`, `failure_count` | AC-001, AC-002, AC-013 |
| T-004 授权变更审计 | FR-006, BR-005, BR-009 | `dcc_electronic_signature_authorization_audit` | AC-005, AC-013 |
| T-005 标准签名含义 | FR-001, FR-007, FR-009 | `meaning_code`, `meaning_label`, `action_type` | AC-003, AC-004 |
| T-006 页面/导出/归档证据 | FR-007, FR-008, FR-009, FR-010, BR-007 | 签名证据字段、授权审计、导出证据清单读取模型 | AC-004, AC-009, AC-011, AC-012 |
| T-007 失败审计与锁定 | FR-011, FR-012, BR-008, BR-010 | `dcc_electronic_signature_failure_audit`, `authorization_state`, `locked_until`, `failure_count`, `last_failure_at` | AC-006, AC-007, AC-018 |

## Rejection Criteria

- 签名成功但未绑定文件版本或文件摘要。
- 新签名缺少必需源文件摘要却返回成功。
- 必填受控副本摘要场景把空摘要标记为成功或不校验。
- 未授权用户可以签名。
- 授权变更无审计原因或审计记录。
- 密码错误后仍提交审批。
- 证据摘要生成失败时仍创建成功签名。
- 前端隐藏错误或自动跳过签名。
- 使用 mock 数据、备份数据或接口直写代替真实用户路径。
- 导出证据由前端临时拼接，或与落库签名记录不一致。
- 历史未绑定签名被展示为证据校验成功。

## Product Blockers

- 暂无阻塞一期验收的产品决策。历史授权初始化、摘要来源、受控副本摘要适用范围、失败锁定策略和导出格式范围均按 PRD 默认方案验收。
