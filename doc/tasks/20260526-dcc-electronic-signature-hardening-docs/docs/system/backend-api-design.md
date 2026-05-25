# Backend API Design: DCC 电子签名强化

## Purpose and Scope

本文定义 DCC 电子签名强化的一期后端/API 设计。范围包括签名创建、签名证据、授权管理、授权审计、失败审计、锁定策略、导出/归档证据和普通 BPM 绕过防护。

## Evidence Reviewed

- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccSignatureVerificationServiceImpl.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccElectronicSignatureAuthorizationServiceImpl.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/signature`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/mysql/file/DccControlledFileSignatureMapper.java`
- `yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/service/task/BpmTaskExternalSignatureGuard.java`
- `doc/tasks/20260516-dcc-electronic-signature-management/backend-api-evidence.md`

## Modules

- `DccSignatureVerificationService`
  - Extend from password verification plus insert to full evidence creation.
  - Resolve controlled file, revision, source file URL, controlled-copy file URL and hashes before BPM approval.

- `DccSignatureEvidenceService`
  - Build canonical evidence payload.
  - Generate evidence hash.
  - Verify stored signature evidence.

- `DccElectronicSignatureAuthorizationService`
  - Change default behavior from missing record equals enabled to missing record equals unauthorized.
  - Manage authorization state and lock state.

- `DccElectronicSignatureAuthorizationAuditService`
  - Record authorization changes.

- `DccElectronicSignatureFailureAuditService`
  - Record failed attempts and enforce lock policy.

- `DccControlledFileExportSignatureService`
  - Provide signature evidence list for export/归档.

- `BpmTaskExternalSignatureGuard`
  - Continue blocking generic BPM approve/reject for DCC controlled-file process key.

## API Contracts

Existing endpoints to extend:

- `POST /admin-api/dcc/controlled-files/{id}/approve-task`
  - Request: `taskId`, `password`, `reason`.
  - Backend derives signature meaning from stage and action.
  - Response remains boolean for compatibility unless frontend requires evidence summary.

- `POST /admin-api/dcc/controlled-files/{id}/reject-task`
  - Request: `taskId`, `password`, `reason`.
  - `reason` remains required.

- `GET /admin-api/dcc/electronic-signatures/page`
  - Add filters: `fileNumber`, `revisionId`, `versionNo`, `meaningCode`, `evidenceStatus`.
  - Add response fields: `revisionId`, `versionNo`, `meaningCode`, `sourceFileHash`, `controlledCopyHash`, `evidenceHash`, `evidenceStatus`.

- `GET /admin-api/dcc/electronic-signature-authorizations/page`
  - Add response fields: `authorizationState`, `lockedUntil`, `latestAuditReason`, `latestAuditAt`, `latestAuditOperatorId`.

- `PUT /admin-api/dcc/electronic-signature-authorizations/{userId}`
  - Request: `electronicSignatureEnabled`, `reason`.
  - Reason required.

New endpoints:

- `GET /admin-api/dcc/electronic-signatures/{id}/evidence`
  - Returns immutable evidence detail and verification result.

- `POST /admin-api/dcc/electronic-signatures/{id}/verify`
  - Recomputes evidence hash from stored canonical fields and returns status.

- `GET /admin-api/dcc/electronic-signature-authorizations/{userId}/audits/page`
  - Returns authorization change audit records.

- `POST /admin-api/dcc/electronic-signature-authorizations/{userId}/unlock`
  - Requires reason and management permission.

- `GET /admin-api/dcc/controlled-files/{id}/signature-export-summary`
  - Returns signature evidence summary for export/归档 preview and final export data.

## Error Model

- `CONTROLLED_FILE_SIGNATURE_NOT_AUTHORIZED`: missing authorization record, disabled authorization or locked state.
- `CONTROLLED_FILE_TASK_PASSWORD_INVALID`: password verification failed.
- `CONTROLLED_FILE_SIGNATURE_PERSIST_FAILED`: signature or required audit insert failed.
- New `CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING`: file version, revision, file URL or hash prerequisite missing.
- New `CONTROLLED_FILE_SIGNATURE_EVIDENCE_INVALID`: stored evidence hash does not match canonical payload.
- New `CONTROLLED_FILE_SIGNATURE_AUTH_REASON_REQUIRED`: authorization change reason missing.
- New `CONTROLLED_FILE_SIGNATURE_LOCKED`: user locked due to failed attempts.
- New `CONTROLLED_FILE_SIGNATURE_EXPORT_BLOCKED`: export blocked because signature evidence verification failed.

## Transactions and Idempotency

- Signature creation and BPM task approval/rejection must remain in one transaction.
- Signature evidence, success signature row and failure audit must not be mixed in one success path when password fails.
- Authorization change and authorization audit must commit atomically.
- Evidence verification is read-only and idempotent.
- Export summary generation is read-only; final export generation may record export audit but must not mutate signature evidence.
- Retrying the same task approval after success must fail through existing BPM task validation and must not create duplicate signatures.

## Open Questions

- Whether evidence hash is SHA-256 over canonical fields or HMAC-SHA256 with a mandatory secret.
- Whether source file hash should be read from file storage metadata or computed by streaming the file.
- Whether lock/unlock state belongs in authorization table or a separate policy table.
- Whether `ARCHIVE_SEAL` belongs to DCC only or remains shared with MES/eDHR.

## Design Blockers

- Finalize canonical evidence payload fields before migration and test implementation.
- Confirm hash source for files stored in NAS/object storage before implementing fail-fast evidence checks.
