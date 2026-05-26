# Config, Security, Deployment: DCC 电子签名强化

## Purpose and Scope

本文定义 DCC 电子签名强化涉及的配置、密钥、权限、安全控制、部署步骤和可观测性要求。

## Evidence Reviewed

- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/enums/ErrorCodeConstants.java`
- `yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/service/task/BpmTaskExternalSignatureGuard.java`
- `sql/mysql/20260520_dcc_signature_menu_restore.sql`
- `docs/server-access.md`
- `docs/login-access.md`
- `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`

## Configuration

Required configuration candidates:

- `dcc.signature.authorization.default-enabled=false`
- `dcc.signature.evidence.payload-version=v1`
- `dcc.signature.evidence.hash-algorithm=HMAC_SHA256`
- `dcc.signature.evidence.key-version`
- `dcc.signature.password-failure.window-minutes`
- `dcc.signature.password-failure.threshold`
- `dcc.signature.password-failure.lock-minutes`
- `dcc.signature.export.require-valid-evidence=true`

Mandatory config values are `payload-version`, `hash-algorithm`, `key-version`, password-failure policy values, export evidence policy and the HMAC secret. Missing mandatory config must fail application startup. If a required value becomes unavailable at runtime, the affected signature/evidence action must fail with `CONTROLLED_FILE_SIGNATURE_CONFIG_MISSING`. Do not use runtime fallback defaults for security-sensitive signing.

## Secrets

`dcc.signature.evidence.hmac-secret` is mandatory because phase 1 uses `HMAC_SHA256` only.

Rules:

- The secret must not be committed.
- The secret must not be returned by any API.
- Missing or blank secret must fail application startup; if detected at runtime, it must block signature creation and evidence verification with `CONTROLLED_FILE_SIGNATURE_CONFIG_MISSING`.
- Secret rotation must publish a new `dcc.signature.evidence.key-version` before new signatures are created.
- Existing signatures must keep their original `keyVersion`; verification must use that exact key version and fail fast when the matching secret material is unavailable.

## Canonical Evidence Payload

Phase-1 canonical evidence is a fixed UTF-8 JSON object with stable field order. It must use `payloadVersion=v1`, `hashAlgorithm=HMAC_SHA256` and the active `keyVersion`. No fields may be omitted. Required field nulls are invalid. `controlledCopyHashStatus` is mandatory with value `BOUND` or `NOT_APPLICABLE`; new successful signatures must not use `HISTORICAL_UNBOUND`. `controlledCopyHash` is always present: nonblank when status is `BOUND`, exact empty string `""` when status is `NOT_APPLICABLE`. Approve `reasonText` may be an empty string only by the v1 canonical rule; reject `reasonText` must be nonblank.

Stable field order:

1. `payloadVersion`
2. `hashAlgorithm`
3. `keyVersion`
4. `tenantId`
5. `controlledFileId`
6. `fileNumber`
7. `revisionId`
8. `versionNo`
9. `sourceFileHash`
10. `controlledCopyHashStatus`
11. `controlledCopyHash`
12. `processInstanceId`
13. `taskId`
14. `taskActionResult`
15. `meaningCode`
16. `signerUserId`
17. `signerDeptId`
18. `signedAt`
19. `reasonText`

Hash rule: `evidenceHash = lowercaseHex(HMAC_SHA256(hmacSecretForKeyVersion, canonicalPayloadUtf8Bytes))`; `evidenceHashShort` is the first 12 hex characters. A missing field source, null required field, invalid controlled-copy status/hash pairing, unavailable key version or missing HMAC secret blocks signature creation before BPM completion. No SHA-256-only fallback is allowed.

## Permissions

Existing permission:

- `dcc:controlled-file:signature:manage`

Required permission matrix:

| Capability | API | Permission | Security condition |
| --- | --- | --- | --- |
| User signing approve | `POST /admin-api/dcc/controlled-files/{id}/approve-task` | Existing `dcc:controlled-file:review` or `dcc:controlled-file:approve` | Current BPM task assignee/candidate; signature authorization enabled and unlocked. |
| User signing reject | `POST /admin-api/dcc/controlled-files/{id}/reject-task` | Existing `dcc:controlled-file:review` or `dcc:controlled-file:approve` | Same as approve; reject reason required. |
| Signature record query | `GET /admin-api/dcc/electronic-signatures/page` | `dcc:controlled-file:signature:manage` | None. |
| Signature evidence detail | `GET /admin-api/dcc/electronic-signatures/{id}/evidence` | `dcc:controlled-file:signature:manage` | Evidence payload may be viewed, not edited. |
| Signature evidence verify | `POST /admin-api/dcc/electronic-signatures/{id}/verify` | `dcc:controlled-file:signature:manage` | Read-only recompute; no record mutation. |
| Authorization query | `GET /admin-api/dcc/electronic-signature-authorizations/page` | `dcc:controlled-file:signature:manage` | None. |
| Authorization change | `PUT /admin-api/dcc/electronic-signature-authorizations/{userId}` | `dcc:controlled-file:signature:manage` | Reason required; audit inserted atomically. |
| Authorization audit query | `GET /admin-api/dcc/electronic-signature-authorizations/{userId}/audits/page` | `dcc:controlled-file:signature:manage` | None. |
| Unlock signer | `POST /admin-api/dcc/electronic-signature-authorizations/{userId}/unlock` | `dcc:controlled-file:signature:manage` | Reason required; audit inserted atomically. |
| Export signature evidence | `GET /admin-api/dcc/controlled-files/{id}/signature-export-summary` | Existing DCC file view/export permission | Required evidence must be valid when `dcc.signature.export.require-valid-evidence=true`. |

## Security Controls

- Fail closed for missing authorization.
- Password never logged and never stored in audit.
- Failed signing attempts are auditable.
- Evidence payload uses canonical field ordering.
- Evidence HMAC uses the active key version; missing secret/key material fails fast.
- Evidence hash verification must not mutate signature records.
- Generic BPM endpoint continues to reject DCC controlled-file approve/reject.
- Export must block or explicitly fail when required signature evidence is invalid.
- Authorization changes require reason and must be auditable.

## Deployment

Recommended deployment sequence:

1. Apply schema additions for signature evidence, authorization audit, failure audit and policy.
2. Backfill historical signature evidence status as `HISTORICAL_UNBOUND`.
3. Initialize authorization records according to confirmed business migration policy.
4. Deploy backend services with fail-closed behavior enabled.
5. Deploy frontend pages that show evidence fields and authorization audit.
6. Run smoke verification on the test tenant.
7. Verify menu and role mapping for `DCC电子签名管理`.

Rollback:

- If schema is additive, rollback application code first.
- Do not delete audit or signature evidence tables during rollback.
- If fail-closed authorization blocks critical users, use an approved SQL/data task to enable those users and record the operation.

## Observability

Logs:

- Signature success and failure with IDs only, no password.
- Evidence generation failure with controlled file ID, revision ID and error code.
- Authorization state change with operator ID and target user ID.
- Export blocked due to invalid evidence.

Metrics:

- Signature success count.
- Signature failure count by failure type.
- Evidence verification failure count.
- Authorization change count.
- Locked signer count.

Alerts:

- Spike in password failures.
- Evidence hash mismatch.
- Export blocked due to invalid evidence.
- Missing mandatory signature config.

## Open Questions

- Which metric system is available in the target deployment.
- Whether evidence hash mismatch should alert immediately or only during scheduled audit.
- Whether unlock requires a second administrator approval.
- Which external secret channel will provide production and test HMAC secret material.

## Design Blockers

- Deployment owner must confirm test and production configuration channels before release. This does not change the phase-1 contract; missing channels block deployment, not implementation.
