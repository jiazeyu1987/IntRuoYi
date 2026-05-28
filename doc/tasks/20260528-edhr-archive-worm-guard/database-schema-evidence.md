# Database Schema Evidence

## Status

`verified`

This evidence records the final schema contract, SQL migration, and real MySQL verifier results for the archive WORM guard slice.

## Target Tables

- `mes_pro_batch_record_execution_archive`
- `mes_pro_batch_record_execution_archive_event`

## Data

No existing archive data is rewritten or deleted by the migration. The real verifier creates transient tenant 122 rows inside a transaction and rolls them back.

## Migration

`sql/mysql/20260528_edhr_archive_worm_guard.sql` now creates four WORM triggers after fail-fast prerequisite checks. The base `sql/mysql/20260525_edhr_archive_schema.sql` remains only the archive table creation schema.

- `trg_execution_archive_sealed_no_update`
- `trg_execution_archive_sealed_no_delete`
- `trg_execution_archive_event_no_update`
- `trg_execution_archive_event_no_delete`

## Safety

The archive main table trigger only rejects UPDATE/DELETE when `OLD.archive_status = 'SEALED'`, so existing `GENERATING -> SEALED` and `GENERATING -> FAILED` service transitions are not blocked.

## Rollback

DDL rollback is the standard MySQL trigger rollback path: drop the four named triggers. Test verifier rows are protected by transaction rollback and were not persisted.

## Expected Migration Properties

- Fail fast if either required table is missing.
- Do not delete existing data.
- Do not rewrite existing data.
- Do not mock, fallback, or silently skip.
- Create database-level WORM guards.

## Expected Trigger Contract

BDD: Archive event rows are append-only -> Given an existing event row; When UPDATE or DELETE is attempted; Then the database rejects the operation.

BDD: SEALED archive rows are immutable -> Given an existing SEALED archive row; When UPDATE or DELETE is attempted; Then the database rejects the operation.

BDD: Non-SEALED archive rows remain editable -> Given a non-SEALED archive row; When the existing service workflow updates it; Then the database allows the update.

BDD: Migration prerequisites fail fast -> Given a required table is missing; When WORM trigger creation is attempted; Then the migration fails clearly before trigger creation.

### Event Table

| Operation | Expected Result |
| --- | --- |
| INSERT | Allowed |
| UPDATE existing row | Rejected by database |
| DELETE existing row | Rejected by database |

### Archive Main Table

| Row State | Operation | Expected Result |
| --- | --- | --- |
| `OLD.archive_status = 'SEALED'` | UPDATE | Rejected by database |
| `OLD.archive_status = 'SEALED'` | DELETE | Rejected by database |
| `OLD.archive_status <> 'SEALED'` | UPDATE | Allowed if otherwise valid |

## RED Evidence

`RED: python -X utf8 -m pytest script\tests\test_edhr_archive_sql.py -q -> FAIL, expected missing archive WORM trigger/precondition reason`

## GREEN Evidence

`GREEN: python -X utf8 -m pytest script\tests\test_edhr_archive_sql.py -q -> PASS`

`GREEN: java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\9.7.0\mysql-connector-j-9.7.0.jar" doc\tasks\20260528-edhr-archive-worm-guard\scripts\VerifyEdhrArchiveWormMysql.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260525_edhr_archive_schema.sql sql\mysql\20260528_edhr_archive_worm_guard.sql -> PASS`

## REGRESSION Evidence

`REGRESSION: mvn -pl yudao-module-mes "-Dtest=MesBatchRecordBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> PASS`

`REGRESSION: mvn -pl yudao-module-mes "-Dtest=MesProBatchRecordExecutionArchiveServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> PASS`

## Real DB Evidence

Environment/database: local MySQL `127.0.0.1:23306/ruoyi-vue-pro`.

Tenant used: `122`.

Confirmation that `芋道源码` tenant was not modified: the verifier used a transient test archive code under tenant 122 and rolled back the transaction.

Test row identifiers from main reviewer run: `archiveId=14`, `eventId=35`, `archiveCode=WORM-VERIFY-1779930182383`.

Rollback or cleanup method: transaction `ROLLBACK` after the mutation checks.

Rejected operations and database error messages: SEALED archive UPDATE/DELETE and archive event UPDATE/DELETE were rejected with SQLSTATE `45000`.

Allowed non-SEALED operation: `GENERATING -> SEALED` update succeeded before the row became immutable.

Missing-table fail-fast evidence: the verifier created temporary databases with prefix `worm_guard_verify_`, dropped one required table at a time, ran only `sql/mysql/20260528_edhr_archive_worm_guard.sql`, confirmed SQLSTATE `45000` for both missing-table scenarios, then dropped the temporary databases.

## Verification

All schema, service, and real MySQL verifier commands listed above passed after implementation.

## Blockers

None for this slice.

## Final Decision

PASS.
