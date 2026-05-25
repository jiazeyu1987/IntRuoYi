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

- `revision_id bigint not null`
- `version_no varchar(64) not null`
- `meaning_code varchar(64) not null`
- `meaning_label varchar(128) not null`
- `source_file_hash varchar(128) null`
- `source_file_hash_algorithm varchar(32) null`
- `controlled_copy_hash varchar(128) null`
- `controlled_copy_hash_algorithm varchar(32) null`
- `evidence_payload_version varchar(32) not null`
- `evidence_hash varchar(128) not null`
- `evidence_hash_algorithm varchar(32) not null`
- `evidence_status varchar(32) not null`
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

Optional `dcc_electronic_signature_policy`:

- `id`
- `password_failure_window_minutes`
- `password_failure_threshold`
- `lock_minutes`
- `evidence_payload_version`
- `hash_algorithm`
- status and tenant columns.

## Relationships

- `dcc_controlled_file_signature.controlled_file_id` -> `dcc_controlled_file.id`
- `dcc_controlled_file_signature.revision_id` -> current DCC revision table or controlled file revision field used by the implementation.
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

- Add nullable evidence fields first for historical records, then backfill where source data is deterministic.
- New signatures after deployment must require non-null `revision_id`, `version_no`, `meaning_code`, `evidence_payload_version`, `evidence_hash`, `evidence_hash_algorithm`, and `evidence_status`.
- Existing signature records without version/hash should be marked `HISTORICAL_UNBOUND`.
- Authorization migration must follow product decision:
  - Option A: create enabled authorization rows for current DCC approvers before switching to fail-closed.
  - Option B: switch to fail-closed and require administrators to explicitly enable users.
- Add indexes for signature query filters: controlled file, revision, actor, meaning, signed time, evidence status.
- Add unique or business guard only if duplicate same-task signatures are proven impossible by BPM validation.

## Data Integrity Rules

- Successful signature records are append-only.
- Evidence hash fields cannot be updated after insert except through an audited repair task approved by the owner.
- Authorization state changes must always have a matching audit row.
- Password failure audit must not store password or password hash.
- Lock state changes must be auditable.
- Export must read signature records from database and must not create synthetic signature records.

## Open Questions

- Exact DCC revision table/field to use as `revision_id` in all lifecycle states.
- Whether historical signatures should be backfilled with best-effort hashes or kept as historical unbound records.
- Whether authorization state should allow `EXPIRED` in a later phase.

## Design Blockers

- Confirm DCC revision identifier source before schema migration.
- Confirm historical authorization initialization strategy before fail-closed rollout.
