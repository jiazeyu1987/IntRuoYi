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
  - Resolve controlled file, signed revision ID, source file ID/content/hash, controlled-copy file ID/content/hash and hash status before BPM approval.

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

### Shared DTOs

`DccSignatureTaskActionReqVO`

| Field | Type | Required | Rule |
| --- | --- | --- | --- |
| `taskId` | String | Yes | BPM task ID from the current controlled-file approval action. Must use the BPM task ID string used by workflow/service code. |
| `password` | String | Yes | Current user's signing password. Never log or persist. |
| `reason` | String | Reject yes, approve optional | Reject blank triggers `CONTROLLED_FILE_TASK_REASON_REQUIRED`. Approve blank is canonicalized to empty string for evidence payload. |

`DccSignatureActionRespVO`

| Field | Type | Rule |
| --- | --- | --- |
| `taskActionResult` | String | Exact enum: `APPROVED` or `REJECTED`. No boolean response. |
| `signatureId` | Long | Newly persisted DCC signature row ID. |
| `controlledFileId` | Long | Path `{id}` and persisted signature must match. For phase-1 new signatures, this is the signed revision row ID and must equal `revisionId`. |
| `revisionId` | Long | Controlled-file revision used for the signature evidence. For phase-1 new signatures, it must equal `controlledFileId`. |
| `versionNo` | String | Version number from the signed revision snapshot. |
| `meaningCode` | String | Derived from approval stage and action, for example `REVIEW_APPROVE`, `QA_REJECT`, `ARCHIVE_SEAL`. |
| `controlledCopyHashStatus` | String | Exact enum for new successful actions: `BOUND` or `NOT_APPLICABLE`; `HISTORICAL_UNBOUND` must not be returned for a new success. |
| `evidenceStatus` | String | Exact enum: `VALID`, `PENDING_VERIFY`, `INVALID`, `HISTORICAL_UNBOUND`; action success must return `VALID`. |
| `evidenceHashShort` | String | First 12 lowercase hex characters of `evidenceHash`. |
| `signedAt` | DateTime | Persisted signing time, ISO-8601 with timezone, same value used in canonical payload. |
| `nextStatus` | String | Controlled-file business status after BPM action completes. |

Action response example:

```json
{
  "code": 0,
  "data": {
    "taskActionResult": "APPROVED",
    "signatureId": 8400123,
    "controlledFileId": 710088,
    "revisionId": 710088,
    "versionNo": "A.1",
    "meaningCode": "REVIEW_APPROVE",
    "controlledCopyHashStatus": "NOT_APPLICABLE",
    "evidenceStatus": "VALID",
    "evidenceHashShort": "6f2c91ab03d4",
    "signedAt": "2026-05-26T14:32:18.123+08:00",
    "nextStatus": "QA_REVIEW"
  },
  "msg": ""
}
```

Action request examples:

```json
{"taskId": "bpm-task-9001", "password": "******", "reason": ""}
```

```json
{"taskId": "bpm-task-9002", "password": "******", "reason": "关键工艺参数不完整，退回修订"}
```

### Existing endpoints to extend

- `POST /admin-api/dcc/controlled-files/{id}/approve-task`
  - Request: `DccSignatureTaskActionReqVO`.
  - Backend derives signature meaning from stage and action.
  - Response: `CommonResult<DccSignatureActionRespVO>`.
  - `taskActionResult` must be `APPROVED`; `evidenceStatus` must be `VALID` on success.

- `POST /admin-api/dcc/controlled-files/{id}/reject-task`
  - Request: `DccSignatureTaskActionReqVO`.
  - `reason` remains required.
  - Response: `CommonResult<DccSignatureActionRespVO>`.
  - `taskActionResult` must be `REJECTED`; `evidenceStatus` must be `VALID` on success.

- `GET /admin-api/dcc/electronic-signatures/page`
  - Add filters: `fileNumber`, `revisionId`, `versionNo`, `meaningCode`, `evidenceStatus`.
  - Response item fields: `id`, `controlledFileId`, `fileNumber`, `fileName`, `revisionId`, `versionNo`, `signerUserId`, `signerName`, `taskId`, `taskActionResult`, `meaningCode`, `sourceFileHash`, `sourceFileHashShort`, `controlledCopyHashStatus`, `controlledCopyHash`, `controlledCopyHashShort`, `payloadVersion`, `hashAlgorithm`, `keyVersion`, `evidenceHash`, `evidenceHashShort`, `evidenceStatus`, `signedAt`.
  - Example item:

```json
{
  "id": 8400123,
  "controlledFileId": 710088,
  "fileNumber": "DCC-SOP-001",
  "fileName": "成品检验规程",
  "revisionId": 710088,
  "versionNo": "A.1",
  "signerUserId": 101,
  "signerName": "张三",
  "taskId": "bpm-task-9001",
  "taskActionResult": "APPROVED",
  "meaningCode": "REVIEW_APPROVE",
  "sourceFileHash": "0e7b...",
  "sourceFileHashShort": "0e7b12ca44fe",
  "controlledCopyHashStatus": "NOT_APPLICABLE",
  "controlledCopyHash": "",
  "controlledCopyHashShort": "",
  "payloadVersion": "v1",
  "hashAlgorithm": "HMAC_SHA256",
  "keyVersion": "dcc-signature-2026-05",
  "evidenceHash": "6f2c...",
  "evidenceHashShort": "6f2c91ab03d4",
  "evidenceStatus": "VALID",
  "signedAt": "2026-05-26T14:32:18.123+08:00"
}
```

- `GET /admin-api/dcc/electronic-signature-authorizations/page`
  - Add response fields: `userId`, `userName`, `deptName`, `electronicSignatureEnabled`, `authorizationState`, `locked`, `lockedUntil`, `latestAuditReason`, `latestAuditAt`, `latestAuditOperatorId`, `latestAuditOperatorName`.
  - `authorizationState` enum: `ENABLED`, `DISABLED`, `LOCKED`.

- `PUT /admin-api/dcc/electronic-signature-authorizations/{userId}`
  - Request: `electronicSignatureEnabled`, `reason`.
  - Reason required.
  - Response: `CommonResult<DccSignatureAuthorizationRespVO>` with the same row fields as the authorization page item.
  - Request example:

```json
{"electronicSignatureEnabled": true, "reason": "完成岗位电子签名授权"}
```

  - Response data example:

```json
{
  "userId": 101,
  "userName": "张三",
  "deptName": "质量部",
  "electronicSignatureEnabled": true,
  "authorizationState": "ENABLED",
  "locked": false,
  "lockedUntil": null,
  "latestAuditReason": "完成岗位电子签名授权",
  "latestAuditAt": "2026-05-26T13:00:00.000+08:00",
  "latestAuditOperatorId": 1,
  "latestAuditOperatorName": "系统管理员"
}
```

### New endpoints

- `GET /admin-api/dcc/electronic-signatures/{id}/evidence`
  - Returns immutable evidence detail and verification result.
  - Response: `CommonResult<DccSignatureEvidenceRespVO>`.
  - Fields: signature page item fields plus `canonicalPayload`, `canonicalPayloadFieldOrder`, `verificationStatus`, `verifiedAt`.
  - Response data example:

```json
{
  "signatureId": 8400123,
  "payloadVersion": "v1",
  "hashAlgorithm": "HMAC_SHA256",
  "keyVersion": "dcc-signature-2026-05",
  "controlledCopyHashStatus": "NOT_APPLICABLE",
  "controlledCopyHash": "",
  "controlledCopyHashShort": "",
  "canonicalPayloadFieldOrder": ["payloadVersion", "hashAlgorithm", "keyVersion", "tenantId", "controlledFileId", "fileNumber", "revisionId", "versionNo", "sourceFileHash", "controlledCopyHashStatus", "controlledCopyHash", "processInstanceId", "taskId", "taskActionResult", "meaningCode", "signerUserId", "signerDeptId", "signedAt", "reasonText"],
  "canonicalPayload": "{\"payloadVersion\":\"v1\",\"hashAlgorithm\":\"HMAC_SHA256\",\"keyVersion\":\"dcc-signature-2026-05\",\"tenantId\":1,\"controlledFileId\":710088,\"fileNumber\":\"DCC-SOP-001\",\"revisionId\":710088,\"versionNo\":\"A.1\",\"sourceFileHash\":\"0e7b12ca44fe...\",\"controlledCopyHashStatus\":\"NOT_APPLICABLE\",\"controlledCopyHash\":\"\",\"processInstanceId\":\"bpm-pi-8001\",\"taskId\":\"bpm-task-9001\",\"taskActionResult\":\"APPROVED\",\"meaningCode\":\"REVIEW_APPROVE\",\"signerUserId\":101,\"signerDeptId\":20,\"signedAt\":\"2026-05-26T14:32:18.123+08:00\",\"reasonText\":\"\"}",
  "evidenceHash": "6f2c91ab03d4...",
  "evidenceHashShort": "6f2c91ab03d4",
  "evidenceStatus": "VALID",
  "verificationStatus": "VALID",
  "verifiedAt": "2026-05-26T14:35:00.000+08:00"
}
```

- `POST /admin-api/dcc/electronic-signatures/{id}/verify`
  - Recomputes evidence hash from stored canonical fields and returns status.
  - Response: `CommonResult<DccSignatureVerifyRespVO>`.
  - Fields: `signatureId`, `storedEvidenceHash`, `recomputedEvidenceHash`, `evidenceHashShort`, `verificationStatus`, `verifiedAt`.
  - Must not mutate signature records.
  - Response data example:

```json
{
  "signatureId": 8400123,
  "storedEvidenceHash": "6f2c91ab03d4...",
  "recomputedEvidenceHash": "6f2c91ab03d4...",
  "evidenceHashShort": "6f2c91ab03d4",
  "verificationStatus": "VALID",
  "verifiedAt": "2026-05-26T14:35:00.000+08:00"
}
```

- `GET /admin-api/dcc/electronic-signature-authorizations/{userId}/audits/page`
  - Returns authorization change audit records.
  - Response item fields: `id`, `targetUserId`, `operatorUserId`, `operatorName`, `beforeState`, `afterState`, `reason`, `operatedAt`.
  - Response item example:

```json
{
  "id": 61001,
  "targetUserId": 101,
  "operatorUserId": 1,
  "operatorName": "系统管理员",
  "beforeState": "DISABLED",
  "afterState": "ENABLED",
  "reason": "完成电子签名授权复核",
  "operatedAt": "2026-05-26T13:00:00.000+08:00"
}
```

- `POST /admin-api/dcc/electronic-signature-authorizations/{userId}/unlock`
  - Requires reason and management permission.
  - Request: `reason`.
  - Response: `CommonResult<DccSignatureAuthorizationRespVO>`.
  - Request example:

```json
{"reason": "签名人完成身份复核，解除锁定"}
```

- `GET /admin-api/dcc/controlled-files/{id}/signature-export-summary`
  - Returns signature evidence summary for export/归档 preview and final export data.
  - Response fields: `controlledFileId`, `revisionId`, `versionNo`, `allRequiredEvidenceValid`, `blockedReason`, `signatures[]`.
  - `signatures[]` uses the signature page item evidence fields. `allRequiredEvidenceValid=false` must block final export when `dcc.signature.export.require-valid-evidence=true`.
  - Response data example:

```json
{
  "controlledFileId": 710088,
  "revisionId": 710088,
  "versionNo": "A.1",
  "allRequiredEvidenceValid": true,
  "blockedReason": "",
  "signatures": [
    {
      "signatureId": 8400123,
      "taskActionResult": "APPROVED",
      "meaningCode": "REVIEW_APPROVE",
      "controlledCopyHashStatus": "NOT_APPLICABLE",
      "evidenceStatus": "VALID",
      "evidenceHashShort": "6f2c91ab03d4",
      "signedAt": "2026-05-26T14:32:18.123+08:00"
    }
  ]
}
```

## Canonical Evidence Payload

一期 uses `payloadVersion=v1`, `hashAlgorithm=HMAC_SHA256` and a mandatory `keyVersion`. The hash input is UTF-8 JSON with fixed object field order, no pretty printing, no omitted fields and no extra fields. The evidence hash is `lowercaseHex(HMAC_SHA256(hmacSecret, canonicalPayloadUtf8Bytes))`; `evidenceHashShort` is the first 12 hex characters. `dcc.signature.evidence.hmac-secret` and `dcc.signature.evidence.key-version` are mandatory. Missing or blank secret/key version must fail fast at startup; if configuration is unavailable at runtime, signature creation and evidence verification fail with `CONTROLLED_FILE_SIGNATURE_CONFIG_MISSING`.

Canonical field order and sources:

| Order | Field | Source | Null/blank rule |
| --- | --- | --- | --- |
| 1 | `payloadVersion` | `dcc.signature.evidence.payload-version` | Required, exact `v1`. |
| 2 | `hashAlgorithm` | `dcc.signature.evidence.hash-algorithm` | Required, exact `HMAC_SHA256`. |
| 3 | `keyVersion` | `dcc.signature.evidence.key-version` | Required, nonblank. |
| 4 | `tenantId` | Login/security context | Required. |
| 5 | `controlledFileId` | Path `{id}` and controlled-file row | Required and must match. For phase-1 new signatures, it is the signed revision row ID and must equal `revisionId`. |
| 6 | `fileNumber` | Controlled-file snapshot | Required, nonblank. |
| 7 | `revisionId` | Signed revision row | Required. For phase-1 new signatures, it must equal `controlledFileId`. |
| 8 | `versionNo` | Signed revision row | Required, nonblank. |
| 9 | `sourceFileHash` | Source attachment hash persisted for the signed revision | Required, nonblank. |
| 10 | `controlledCopyHashStatus` | Controlled-copy hash applicability for the signed revision | Required, exact `BOUND` or `NOT_APPLICABLE` for new successful signatures; `HISTORICAL_UNBOUND` is invalid for new success. |
| 11 | `controlledCopyHash` | Controlled-copy artifact hash persisted for the signed revision | Field is mandatory in canonical JSON. When `controlledCopyHashStatus=BOUND`, required nonblank. When `controlledCopyHashStatus=NOT_APPLICABLE`, required exact empty string `""`. Null or omitted is invalid. |
| 12 | `processInstanceId` | BPM task/process context | Required, nonblank. |
| 13 | `taskId` | Request `taskId` after BPM validation | Required, nonblank BPM task ID string. |
| 14 | `taskActionResult` | Endpoint action | Required, `APPROVED` or `REJECTED`. |
| 15 | `meaningCode` | Stage/action derivation | Required, nonblank. |
| 16 | `signerUserId` | Login/security context | Required. |
| 17 | `signerDeptId` | Login/security context or user's active department | Required. |
| 18 | `signedAt` | Persisted signing timestamp | Required, same ISO-8601 value returned by API. |
| 19 | `reasonText` | Trimmed request `reason` | Reject requires nonblank; approve blank becomes empty string by v1 canonical rule. |

Any missing prerequisite, null in a required canonical field, invalid controlled-copy status/hash pairing or mismatch between path/request/context values fails before BPM task completion. The service must not insert a success signature row without the canonical payload and hash.

Canonical payload example:

```json
{"payloadVersion":"v1","hashAlgorithm":"HMAC_SHA256","keyVersion":"dcc-signature-2026-05","tenantId":1,"controlledFileId":710088,"fileNumber":"DCC-SOP-001","revisionId":710088,"versionNo":"A.1","sourceFileHash":"0e7b12ca44fe...","controlledCopyHashStatus":"NOT_APPLICABLE","controlledCopyHash":"","processInstanceId":"bpm-pi-8001","taskId":"bpm-task-9001","taskActionResult":"APPROVED","meaningCode":"REVIEW_APPROVE","signerUserId":101,"signerDeptId":20,"signedAt":"2026-05-26T14:32:18.123+08:00","reasonText":""}
```

## Error Model

| Error code | Trigger condition | Result |
| --- | --- | --- |
| `CONTROLLED_FILE_SIGNATURE_NOT_AUTHORIZED` | Missing authorization record or `electronicSignatureEnabled=false`. | Reject action before password verification. |
| `CONTROLLED_FILE_SIGNATURE_LOCKED` | User is locked by failed signing policy and `lockedUntil` is in the future. | Reject action and return lock information when available. |
| `CONTROLLED_FILE_TASK_PASSWORD_INVALID` | Password verification fails. | Record failure audit only; do not create signature/evidence. |
| `CONTROLLED_FILE_TASK_REASON_REQUIRED` | Reject request has blank `reason`. | Reject request before password verification. |
| `CONTROLLED_FILE_SIGNATURE_CONFIG_MISSING` | Mandatory `payloadVersion`, `hashAlgorithm`, `keyVersion` or HMAC secret is missing/blank. | Startup fail fast, or affected action fails if detected at runtime. |
| `CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING` | Revision, version, source hash, controlled-copy status/hash contract, BPM context or required canonical field is missing/null/invalid. | Reject before BPM completion and before success signature insert. |
| `CONTROLLED_FILE_SIGNATURE_EVIDENCE_INVALID` | Stored evidence hash does not match recomputed canonical payload hash. | Verification returns invalid; export fails when valid evidence is required. |
| `CONTROLLED_FILE_SIGNATURE_AUTH_REASON_REQUIRED` | Authorization enable/disable/unlock reason is blank. | Reject authorization operation. |
| `CONTROLLED_FILE_SIGNATURE_PERSIST_FAILED` | Signature row, evidence fields or required audit insert fails. | Roll back task action transaction. |
| `CONTROLLED_FILE_SIGNATURE_EXPORT_BLOCKED` | Export summary has required signature evidence that is invalid or missing while export requires valid evidence. | Block final export/归档. |

## Permission Matrix

| API | Required permission | Additional condition |
| --- | --- | --- |
| `POST /admin-api/dcc/controlled-files/{id}/approve-task` | Existing `dcc:controlled-file:review` or `dcc:controlled-file:approve` for the current task stage | Current user must own/candidate the BPM task and have enabled, unlocked signature authorization. |
| `POST /admin-api/dcc/controlled-files/{id}/reject-task` | Existing `dcc:controlled-file:review` or `dcc:controlled-file:approve` for the current task stage | Same as approve; `reason` is mandatory. |
| `GET /admin-api/dcc/electronic-signatures/page` | `dcc:controlled-file:signature:manage` | None. |
| `GET /admin-api/dcc/electronic-signatures/{id}/evidence` | `dcc:controlled-file:signature:manage` | None. |
| `POST /admin-api/dcc/electronic-signatures/{id}/verify` | `dcc:controlled-file:signature:manage` | Read-only verification; no mutation allowed. |
| `GET /admin-api/dcc/electronic-signature-authorizations/page` | `dcc:controlled-file:signature:manage` | None. |
| `PUT /admin-api/dcc/electronic-signature-authorizations/{userId}` | `dcc:controlled-file:signature:manage` | Reason required and audit must be inserted atomically. |
| `GET /admin-api/dcc/electronic-signature-authorizations/{userId}/audits/page` | `dcc:controlled-file:signature:manage` | None. |
| `POST /admin-api/dcc/electronic-signature-authorizations/{userId}/unlock` | `dcc:controlled-file:signature:manage` | Reason required and audit must be inserted atomically. |
| `GET /admin-api/dcc/controlled-files/{id}/signature-export-summary` | Existing DCC file view/export permission | Export remains blocked when required evidence is invalid/missing. |

## Transactions and Idempotency

- Signature creation and BPM task approval/rejection must remain in one transaction.
- Signature evidence, success signature row and failure audit must not be mixed in one success path when password fails.
- Authorization change and authorization audit must commit atomically.
- Evidence verification is read-only and idempotent.
- Export summary generation is read-only; final export generation may record export audit but must not mutate signature evidence.
- Retrying the same task approval after success must fail through existing BPM task validation and must not create duplicate signatures.

## Open Questions

- No open question blocks phase-1 API implementation. Historical signatures remain `HISTORICAL_UNBOUND`; any later backfill requires a separate owner-approved repair task.
- Phase-1 lock/unlock state belongs to the `dcc_electronic_signature_authorization` table, with authorization audit rows recording enable, disable and unlock operations.
- Phase-1 `ARCHIVE_SEAL` is limited to the DCC electronic-signature evidence scope. MES/eDHR usage is a later cross-system change, not part of this contract.

## Design Blockers

- None for the phase-1 API contract. Missing runtime prerequisites must fail fast through the error model above instead of using compatibility fallback.
