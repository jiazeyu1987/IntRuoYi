# Development Plan

## Status

`ready_for_independent_review`

## Maintainability Direction

Use narrow, explicit database triggers as the durable enforcement boundary. Keep trigger behavior auditable and table-specific. Do not introduce fallback branches, compatibility shims, mock success paths, or service-only enforcement in place of database protection.

## Milestones

### M1 Documentation Package

Status: Completed

Created task documents, BDD, TDD sequence, and evidence templates.

### M2 Schema Contract RED

Status: Completed

Steps:

1. Locate existing schema/migration contract test patterns.
2. Add a failing contract test that expects archive WORM guards.
3. Assert direct SQL rejection for event UPDATE/DELETE.
4. Assert direct SQL rejection for SEALED archive UPDATE/DELETE.
5. Assert valid non-SEALED archive UPDATE remains allowed.
6. Assert migration fails fast when required table prerequisites are absent.
7. Run focused command and record RED evidence.

Required marker:

`RED: <command> -> FAIL, expected missing archive WORM trigger/precondition reason`

### M3 SQL Migration GREEN

Status: Completed

Steps:

1. Add a migration under the repository's SQL migration convention.
2. Fail fast if `mes_pro_batch_record_execution_archive` or `mes_pro_batch_record_execution_archive_event` is missing.
3. Add event table triggers that reject UPDATE and DELETE.
4. Add archive main table triggers that reject UPDATE and DELETE only when `OLD.archive_status = 'SEALED'`.
5. Avoid data deletion, data rewrite, fallback, and silent skip logic.
6. Run focused command and record GREEN evidence.

Required marker:

`GREEN: <command> -> PASS`

### M4 Regression And Real DB Verification

Status: Completed

Steps:

1. Re-run schema contract verification.
2. Run migration verification against an isolated schema/database.
3. Run real DB verifier with test tenant/test rows or transaction cleanup.
4. Record tenant, row IDs, rejected operations, allowed non-SEALED operation, and cleanup/rollback method.

Required marker:

`REGRESSION: <command> -> PASS`

### M5 Closeout

Status: Pending

Steps:

1. Update evidence files.
2. Mark task complete only after required verification passes.
3. Run task-closeout-cleanup preview.
4. Commit only current-task changes after verification, if this worker owns implementation closeout.

## Implemented Change Areas

- SQL migration under `sql/mysql/`.
- Schema contract test under `script/tests/`.
- Runtime schema contract repair under `yudao-module-mes/src/test/java/`.
- Real MySQL verifier under this task directory.

No API route, request, response, or frontend files changed.
