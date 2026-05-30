# Backend/API Evidence

## Status

`verified`

## Scope

Backend/API scope is limited to proving existing archive service behavior remains compatible with the new database WORM guards. No controller, route, request DTO, response DTO, permission, or frontend contract changed.

## Contract

The public API contract is unchanged. The persistence contract is stricter:

- BDD: Archive generation lifecycle remains valid -> Given a non-SEALED `GENERATING` archive row; When the existing archive service seals it; Then the update succeeds and the row becomes immutable afterward.
- BDD: SEALED archive mutation is rejected -> Given a SEALED archive row; When a direct persistence mutation attempts UPDATE or DELETE; Then the database rejects the operation.
- BDD: Archive events are append-only -> Given an archive event row; When UPDATE or DELETE is attempted; Then the database rejects the operation.

## API Boundary

This slice does not plan public API shape changes. It adds database and backend persistence guard verification for archive immutability.

No planned changes to:

- HTTP routes.
- Request DTO fields.
- Response DTO fields.
- Frontend contracts.
- Permission model shape.

## Persistence Boundary

Expected behavior is enforced at the database layer:

- Archive event rows are append-only.
- SEALED archive rows are immutable.
- Non-SEALED archive rows remain available to existing persistence workflows.

## Backend Verification Expectations

If backend verification is added during implementation, it should prove:

- Existing non-SEALED archive workflows still work.
- Protected-row mutation surfaces database rejection clearly.
- Exceptions are not swallowed.
- No default-success, mock-success, fallback, or silent downgrade path exists.

## Validation

RED: `mvn -pl yudao-module-mes "-Dtest=MesBatchRecordBaseSchemaTest,MesProBatchRecordExecutionArchiveServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, expected schema-contract reason: the runtime schema test did not recognize later `ALTER TABLE ADD COLUMN` migrations.

GREEN: `mvn -pl yudao-module-mes "-Dtest=MesBatchRecordBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS.

GREEN: `mvn -pl yudao-module-mes "-Dtest=MesProBatchRecordExecutionArchiveServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 15 tests.

## API Compatibility Evidence

No API files changed; route/request/response shape unchanged.

The slice only added database protection and a focused backend regression around the existing archive service.

Verification:

- `mvn -pl yudao-module-mes "-Dtest=MesProBatchRecordExecutionArchiveServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 15 tests.

## Verification

No API files changed. Backend archive service regression passed after the database WORM migration and schema-contract repair.

## Blockers

None for this slice.

## Final API Decision

PASS.
