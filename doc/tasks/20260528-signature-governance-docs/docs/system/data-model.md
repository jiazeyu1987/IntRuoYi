# Data Model：电子签名治理增强

## Purpose and Scope

本文定义后续数据模型方向，用于周期审阅、留存恢复、CSV 质量包和统一策略。当前任务不创建迁移。

## Evidence Reviewed

- DCC 签名授权、授权审计、失败审计、签名证据表。
- eDHR execution signature、field audit、archive、approval snapshot 表。
- 四份专题设计文档。

## Entities

- `signature_governance_retention_policy`：策略版本、bucket、retentionDays、objectLockMode、owner、status。
- `signature_governance_recovery_rehearsal`：backupId、environment、startedAt、completedAt、result、hashSummary、reportPath。
- `signature_review_batch`：periodStart、periodEnd、moduleScope、ruleVersion、ownerId、snapshotHash、status、signedAt。
- `signature_review_item`：batchId、moduleCode、objectType、objectId、riskType、evidenceStatus、sourceHash、decision、remediationId。
- `signature_review_remediation`：itemId、ownerId、dueAt、status、closureEvidenceHash、reviewerId。
- `signature_csv_package`：releaseId、documentSetVersion、qualityOwner、approvalStatus、approvalEvidencePath。
- `signature_policy_version`：policyCode、versionNo、status、sourceSystem、activatedAt、retiredAt。
- `signature_policy_action`：policyVersionId、actionCode、meaningCode、requiredEvidence、failureBehavior。
- `signature_policy_adapter`：moduleCode、adapterClass、supportedActions、compatibilityStatus。

## Relationships

一个 review batch 包含多个 review item；review item 可关联一个或多个 remediation。CSV package 引用策略版本、测试报告、SOP、培训和发布门禁。policy version 与多个 action、adapter 关联。

## State Models

- `retention_policy.status`: `DRAFT | PRECHECK_PASSED | ACTIVE | SUSPENDED | RETIRED`
- `recovery_rehearsal.result`: `RUNNING | VERIFIED | FAILED`
- `signature_review_batch.status`: `DRAFT | COLLECTED | READY_FOR_REVIEW | REMEDIATION_OPEN | READY_FOR_SIGNATURE | SIGNED | CLOSED | BLOCKED`
- `signature_review_remediation.status`: `OPEN | SUBMITTED | VERIFIED | REJECTED | ESCALATED | CLOSED`
- `signature_policy_version.status`: `DRAFT | ACTIVE | SUPERSEDED | RETIRED`

## Migration Notes

迁移必须先建治理表和只读 adapter，不改现有 DCC/eDHR/Showroom/IntAuth 签名事实表。历史签名缺字段时标为历史风险，不补写成新证据。策略迁移先影子校验，再灰度激活。

## Data Integrity Rules

- 批次快照 hash 必须可重算。
- 签字关闭必须绑定 batchId、snapshotHash、itemCount 和 openRemediationCount。
- 恢复演练必须保存 backupId、manifest、checksum、样例 hash 和失败报告。
- 策略动作未定义时模块签名失败。
- CSV 批准不能覆盖工程测试失败证据。

## Open Questions

- 数据表归属模块和命名需架构确认。
- 治理签名是否写独立表或复用现有签名表需确认。

## Design Blockers

- 缺 owner、策略源和质量批准字段时，不得创建生产迁移。
- 缺对象存储保留能力时，不得把 retention policy 标为 ACTIVE。

