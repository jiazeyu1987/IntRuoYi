# PRD: eDHR Archive WORM Database Guard

## Problem

eDHR archive records and archive events are compliance-sensitive evidence. Application checks alone cannot guarantee immutability when direct SQL, migrations, or future persistence paths can bypass service logic.

## Goals

- Enforce archive event append-only behavior at the database layer.
- Enforce SEALED archive immutability at the database layer.
- Preserve non-SEALED archive lifecycle updates.
- Fail fast when migration prerequisites are missing.
- Produce TDD evidence for schema contract and real DB behavior.

## Users

- Quality and compliance reviewers.
- Manufacturing execution users relying on trusted archive history.
- Backend maintainers.
- Database operators applying migrations.

## Stories And Acceptance

### Immutable Archive Events

As a compliance reviewer, I need archive event rows to be append-only.

Acceptance:

- INSERT remains allowed.
- UPDATE on any existing event row is rejected by the database.
- DELETE on any existing event row is rejected by the database.

### Immutable SEALED Archives

As a quality owner, I need SEALED archive rows to be protected from modification and deletion.

Acceptance:

- UPDATE is rejected when `OLD.archive_status = 'SEALED'`.
- DELETE is rejected when `OLD.archive_status = 'SEALED'`.
- The trigger decision uses the old persisted value, not the proposed new value.

### Non-SEALED Compatibility

As a backend maintainer, I need existing non-SEALED archive workflows to remain valid.

Acceptance:

- UPDATE remains allowed when `OLD.archive_status <> 'SEALED'`, subject to existing constraints.
- No fallback or silent downgrade is added.

### Fail-Fast Migration

As a database operator, I need missing archive tables to stop the migration clearly.

Acceptance:

- Required archive table existence is checked before trigger creation.
- Missing prerequisites produce a hard failure.
- No data is deleted, rewritten, mocked, or skipped.

## BDD

BDD: Archive event append-only guard -> Given a persisted archive event row; When UPDATE or DELETE is attempted; Then the database rejects the operation and the row remains unchanged.

BDD: SEALED archive immutable guard -> Given a persisted archive row whose old `archive_status` is `SEALED`; When UPDATE or DELETE is attempted; Then the database rejects the operation and the row remains unchanged.

BDD: Non-SEALED archive compatibility -> Given a persisted archive row whose old `archive_status` is not `SEALED`; When an existing valid service workflow updates it; Then the database allows the update.

BDD: Missing prerequisite fail-fast -> Given a schema missing a required archive table; When the migration is applied; Then it fails clearly before partial trigger setup.

## Out Of Scope

- Frontend work.
- API contract changes.
- Archive data backfill.
- Any mutation of the `芋道源码` tenant for verifier setup.
