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
- `dcc.signature.evidence.hash-algorithm=HMAC_SHA256` or `SHA256`
- `dcc.signature.password-failure.window-minutes`
- `dcc.signature.password-failure.threshold`
- `dcc.signature.password-failure.lock-minutes`
- `dcc.signature.export.require-valid-evidence=true`

Missing mandatory config must fail application startup or fail the affected action explicitly. Do not use runtime fallback defaults for security-sensitive signing.

## Secrets

If HMAC-SHA256 is selected, `dcc.signature.evidence.hmac-secret` is mandatory.

Rules:

- The secret must not be committed.
- The secret must not be returned by any API.
- Missing secret must block signature creation and evidence verification.
- Secret rotation requires a payload version or key version strategy before implementation.

## Permissions

Existing permission:

- `dcc:controlled-file:signature:manage`

Required permission mapping:

- Signature record query: `dcc:controlled-file:signature:manage`
- Signature evidence detail/verify: `dcc:controlled-file:signature:manage`
- Authorization change: `dcc:controlled-file:signature:manage`
- Authorization audit query: `dcc:controlled-file:signature:manage`
- User signing approval/reject: existing `dcc:controlled-file:review` or `dcc:controlled-file:approve`
- Export signature evidence: existing DCC file view/export permission plus evidence validity check.

## Security Controls

- Fail closed for missing authorization.
- Password never logged and never stored in audit.
- Failed signing attempts are auditable.
- Evidence payload uses canonical field ordering.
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

## Design Blockers

- Secret strategy must be confirmed if HMAC evidence hash is selected.
- Deployment owner must confirm test and production configuration channels before implementation.
