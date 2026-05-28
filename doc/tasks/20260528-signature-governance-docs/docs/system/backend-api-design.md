# Backend API Design：电子签名治理增强

## Purpose and Scope

本文定义后续后端 API 入口，汇总留存恢复、周期审阅、CSV 质量包和跨模块策略。当前任务不修改生产代码；所有 API 为后续 TDD 目标。

## Evidence Reviewed

- DCC 授权和失败审计服务。
- eDHR 签名、字段审计、审批追踪和归档服务。
- 四份专题设计文档。

## Modules

- `signature-governance-retention`：存储能力预检、留存策略、恢复演练和样例校验。
- `signature-governance-review`：审阅批次、数据汇聚、整改、签字、导出。
- `signature-governance-csv`：质量包、文档状态、追溯矩阵、批准状态。
- `signature-governance-policy`：统一策略版本、动作字典、adapter 注册和例外审批。

## API Contracts

- `POST /admin-api/signature-governance/retention/precheck`
- `POST /admin-api/signature-governance/recovery/rehearsals`
- `GET /admin-api/signature-governance/recovery/rehearsals/{id}`
- `POST /admin-api/signature-governance/periodic-review/batches`
- `POST /admin-api/signature-governance/periodic-review/batches/{id}/collect`
- `POST /admin-api/signature-governance/periodic-review/batches/{id}/items/{itemId}/remediations`
- `POST /admin-api/signature-governance/periodic-review/batches/{id}/sign`
- `GET /admin-api/signature-governance/csv/packages/{releaseId}`
- `POST /admin-api/signature-governance/policies`
- `POST /admin-api/signature-governance/policies/{id}/activate`

所有写接口必须包含操作者、租户、幂等键或版本号、原因字段和审计事件。

## Error Model

- `SIGNATURE_GOVERNANCE_OWNER_MISSING`
- `SIGNATURE_GOVERNANCE_POLICY_SOURCE_MISSING`
- `SIGNATURE_GOVERNANCE_RETENTION_PRECHECK_FAILED`
- `SIGNATURE_GOVERNANCE_RECOVERY_HASH_MISMATCH`
- `SIGNATURE_GOVERNANCE_OPEN_REMEDIATION_EXISTS`
- `SIGNATURE_GOVERNANCE_CSV_APPROVAL_MISSING`
- `SIGNATURE_GOVERNANCE_MODULE_ADAPTER_MISSING`

错误必须暴露缺失前置条件和影响，不得返回默认成功。

## Transactions and Idempotency

审阅批次创建、汇聚、签字、关闭必须按状态机校验。汇聚生成快照后，不允许实时来源变更覆盖快照。恢复演练报告写入失败时，演练不得标为成功。策略激活必须检查 adapter 兼容矩阵和版本号。

## Open Questions

- 治理模块属于 DCC、MES、System 还是独立模块需架构确认。
- 审阅签字服务复用 DCC、IntAuth 还是新增治理签名服务需确认。

## Design Blockers

- 未确认统一策略权威源前，不得激活跨模块策略版本。
- 未确认恢复演练权限前，不得提供生产恢复动作入口。

