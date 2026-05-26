# Data Model: DCC 电子签名强化

## Purpose and Scope

本文定义 DCC 电子签名强化涉及的数据模型。范围包括签名证据、授权状态、授权审计、失败审计、锁定状态和导出证据关联。

## Evidence Reviewed

- `sql/mysql/20260513_dcc_base_schema.sql`
- `sql/mysql/20260515_dcc_runtime_schema_repair.sql`
- `sql/mysql/20260516_dcc_electronic_signature_management.sql`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject/file/DccControlledFileSignatureDO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject/file/DccElectronicSignatureAuthorizationDO.java`

## Entities

Existing `dcc_controlled_file_signature` additions:

- `revision_id bigint null`
  - Runtime required for every new successful signature.
  - Historical records may remain null and must be marked `HISTORICAL_UNBOUND`.
- `version_no varchar(64) null`
  - Runtime required for every new successful signature.
- `meaning_code varchar(64) null`
  - Runtime required for every new successful signature.
- `meaning_label varchar(128) null`
  - Runtime required for every new successful signature.
- `source_file_id bigint null`
  - Runtime required for every new successful signature.
  - Source is `dcc_controlled_file.source_file_id` for the signed revision.
- `source_file_hash varchar(128) null`
  - Runtime required for every new successful signature.
  - Value is SHA-256 over bytes read from the `infra_file` row referenced by `source_file_id`.
- `source_file_hash_algorithm varchar(32) null`
  - Runtime required with value `SHA-256` for every new successful signature.
- `source_file_hash_status varchar(32) not null default 'HISTORICAL_UNBOUND'`
  - Values: `BOUND`, `HISTORICAL_UNBOUND`.
  - New successful signatures must use `BOUND`.
- `controlled_copy_file_id bigint null`
- `controlled_copy_hash varchar(128) null`
- `controlled_copy_hash_algorithm varchar(32) null`
- `controlled_copy_hash_status varchar(32) not null default 'NOT_APPLICABLE'`
  - Values: `BOUND`, `NOT_APPLICABLE`, `HISTORICAL_UNBOUND`.
  - `BOUND` is required when the signing action attests an already generated controlled copy, stamped PDF, archive seal, obsolete confirmation, or post-release controlled-copy evidence.
  - `NOT_APPLICABLE` is required for review/approval signatures before the controlled copy exists.
- `evidence_payload_version varchar(32) null`
  - Runtime required for every new successful signature.
- `evidence_hash varchar(128) null`
  - Runtime required for every new successful signature.
- `evidence_hash_algorithm varchar(32) null`
  - Runtime required with exact stored value `HMAC_SHA256` for every new successful signature. The algorithm is HMAC-SHA256; the DB/config/API enum is `HMAC_SHA256`.
- `evidence_status varchar(32) not null default 'HISTORICAL_UNBOUND'`
- `actor_username_snapshot varchar(64) null`
- `actor_nickname_snapshot varchar(64) null`
- `actor_dept_id_snapshot bigint null`
- `actor_dept_name_snapshot varchar(128) null`

Existing `dcc_electronic_signature_authorization` additions:

- `authorization_state varchar(32) not null`
- `locked_until datetime null`
- `lock_reason varchar(255) null`
- `last_failure_at datetime null`
- `failure_count int not null default 0`

New `dcc_electronic_signature_authorization_audit`:

- `id`
- `target_user_id`
- `operator_id`
- `before_state`
- `after_state`
- `before_enabled`
- `after_enabled`
- `reason`
- `operated_at`
- tenant and audit columns.

New `dcc_electronic_signature_failure_audit`:

- `id`
- `target_user_id`
- `controlled_file_id`
- `revision_id`
- `task_id`
- `action_type`
- `meaning_code`
- `failure_type`
- `failure_message`
- `failed_at`
- `remote_ip`
- `user_agent`
- tenant and audit columns.

New `dcc_electronic_signature_policy`:

- `id`
- `password_failure_window_minutes`
- `password_failure_threshold`
- `lock_minutes`
- `evidence_payload_version`
- `hash_algorithm`
- status and tenant columns.

## Relationships

- `dcc_controlled_file_signature.controlled_file_id` -> `dcc_controlled_file.id`
- `dcc_controlled_file_signature.revision_id` -> `dcc_controlled_file.id`
  - `dcc_controlled_file` is the DCC controlled file revision table in the current schema.
  - For new signatures, `controlled_file_id` and `revision_id` must both reference the signed revision row; neither field may point to `dcc_controlled_file_master`.
- `dcc_controlled_file_signature.source_file_id` -> `infra_file.id`, resolved from `dcc_controlled_file.source_file_id` of the signed revision.
- `dcc_controlled_file_signature.controlled_copy_file_id` -> `infra_file.id`, resolved from the generated published/stamped/archived controlled-copy artifact when `controlled_copy_hash_status = BOUND`.
- `dcc_electronic_signature_authorization.user_id` -> `system_users.id`
- `dcc_electronic_signature_authorization_audit.target_user_id` -> `system_users.id`
- `dcc_electronic_signature_authorization_audit.operator_id` -> `system_users.id`
- `dcc_electronic_signature_failure_audit.target_user_id` -> `system_users.id`
- Failure audit may reference controlled file and task when available; missing task context is allowed only for pre-task authorization checks.

## State Models

Authorization states:

- `UNAUTHORIZED`
- `ENABLED`
- `DISABLED`
- `LOCKED`

Evidence states:

- `VALID`
- `HISTORICAL_UNBOUND`
- `NOT_APPLICABLE`
- `MISSING_PREREQUISITE`
- `HASH_MISMATCH`
- `VERIFY_FAILED`

Failure types:

- `PASSWORD_INVALID`
- `AUTHORIZATION_MISSING`
- `AUTHORIZATION_DISABLED`
- `AUTHORIZATION_LOCKED`
- `EVIDENCE_MISSING`
- `EVIDENCE_HASH_FAILED`
- `PERSISTENCE_FAILED`

## Migration Notes

- Add nullable evidence fields first for historical records. Runtime validation, API validation, and post-migration regression tests must enforce required fields for new successful signatures.
- New signatures after deployment must require non-null `revision_id`, `version_no`, `meaning_code`, `meaning_label`, `source_file_id`, `source_file_hash`, `source_file_hash_algorithm`, `source_file_hash_status = BOUND`, `evidence_payload_version`, `evidence_hash`, `evidence_hash_algorithm`, and `evidence_status`.
- New signatures must not derive the source hash from `original_file_id`, `infra_file.url`, file name, client-provided hash, or any default value. If `dcc_controlled_file.source_file_id` is null, the migration or signing precheck must fail.
- Existing signature records without version/hash should be marked `HISTORICAL_UNBOUND`; their hash columns may remain null and must not be reported as verified.
- Authorization migration default:
  - Initialize `ENABLED` rows for active users resolved from current valid DCC approval routes or route snapshots, active unfinished DCC BPM task assignees, and existing rows where `electronic_signature_enabled = 1`.
  - Preserve existing disabled authorization rows as `DISABLED`.
  - Write `dcc_electronic_signature_authorization_audit` for every initialized, preserved, or changed row with reason `PHASE1_FAIL_CLOSED_INITIALIZATION`.
  - After migration, no row means `UNAUTHORIZED`; no runtime fallback is allowed.
- Password failure policy default should be inserted or configured as `password_failure_window_minutes = 15`, `password_failure_threshold = 5`, `lock_minutes = 30`, `evidence_payload_version = 'v1'`, `hash_algorithm = 'HMAC_SHA256'`.
- Add indexes for signature query filters: controlled file, revision, actor, meaning, signed time, evidence status.
- Add indexes for source and controlled-copy evidence lookup:
  - `idx_dcc_signature_source_file` on `source_file_id`
  - `idx_dcc_signature_copy_file` on `controlled_copy_file_id`
- Add unique or business guard only if duplicate same-task signatures are proven impossible by BPM validation.

## Data Integrity Rules

- Successful signature records are append-only.
- Evidence hash fields cannot be updated after insert except through an audited repair task approved by the owner.
- New successful signature records must have `revision_id = controlled_file_id = dcc_controlled_file.id` for the signed revision and `version_no = dcc_controlled_file.version_no` captured at signing time.
- New successful signature records must have `source_file_hash_status = BOUND`, non-null `source_file_id`, non-null `source_file_hash`, and `source_file_hash_algorithm = SHA-256`.
- Historical records may have null `revision_id`, `source_file_id`, `source_file_hash`, and `evidence_hash` only when `evidence_status = HISTORICAL_UNBOUND` or `source_file_hash_status = HISTORICAL_UNBOUND`.
- `controlled_copy_hash_status = BOUND` requires non-null `controlled_copy_file_id`, `controlled_copy_hash`, and `controlled_copy_hash_algorithm = SHA-256`.
- `controlled_copy_hash_status = NOT_APPLICABLE` requires null `controlled_copy_file_id`, null `controlled_copy_hash`, and null `controlled_copy_hash_algorithm`; it is valid only for signing actions before a controlled copy/stamped PDF/archive artifact exists.
- `controlled_copy_hash_status = HISTORICAL_UNBOUND` is valid only for historical signatures created before these fields existed.
- Evidence payload `v1` must include tenant ID, controlled file revision ID, version number, source file ID/hash, controlled copy hash status, the canonical `controlledCopyHash` field, task ID, action type, meaning code, actor ID, password verified result, signed time, and immutable user snapshots. When `controlled_copy_hash_status = BOUND`, canonical `controlledCopyHash` is the non-null DB hash. When `controlled_copy_hash_status = NOT_APPLICABLE`, DB hash columns stay null and canonical `controlledCopyHash` is the exact empty string `""`.
- Missing HMAC secret, missing required payload fields, unreadable file content, or failed digest calculation must fail the signature transaction before inserting a successful signature row.
- Authorization state changes must always have a matching audit row.
- Password failure audit must not store password or password hash.
- Lock state changes must be auditable.
- Export must read signature records from database and must not create synthetic signature records.

## Open Questions

- Whether historical signatures should later be backfilled through an owner-approved repair task;一期默认保持 `HISTORICAL_UNBOUND`。
- Whether authorization state should allow `EXPIRED` in a later phase.
- Whether a later phase should embed visible signature blocks into generated PDF files;一期默认只生成证据清单和 `.xlsx` 导出。

## Design Blockers

- 暂无阻塞一期实现的数据模型决策。`revision_id` 来源、历史授权初始化、摘要来源、受控副本摘要适用条件、证据算法和导出范围均已有一期默认方案。
