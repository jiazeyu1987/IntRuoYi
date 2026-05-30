# Test Plan

## Status

`verified`

Tests and verifiers completed.

## Strategy

Follow BDD plus strict TDD:

1. RED: schema contract test fails before SQL implementation.
2. GREEN: minimal SQL migration makes focused contract pass.
3. REGRESSION: schema/test/real DB verifier passes against isolated test data.

## BDD Scenarios

BDD: Event table rejects mutation -> Given a persisted archive event row; When UPDATE or DELETE is attempted; Then the database rejects the operation and leaves the row unchanged.

BDD: SEALED archive rejects mutation -> Given a persisted archive row with old `archive_status = 'SEALED'`; When UPDATE or DELETE is attempted; Then the database rejects the operation and leaves the row unchanged.

BDD: Non-SEALED archive update remains allowed -> Given a persisted archive row with old `archive_status <> 'SEALED'`; When an existing approved persistence flow updates it; Then the database allows the update.

BDD: Missing prerequisite table fails fast -> Given a schema missing a required archive table; When the WORM migration is applied; Then migration fails clearly before partial trigger creation.

## RED Plan

Actual command:

```powershell
python -X utf8 -m pytest script\tests\test_edhr_archive_sql.py -q
```

Expected result:

- FAIL because archive WORM triggers/precondition checks do not exist yet.
- Record exact failure in `execution-log.md`.

Marker:

`RED: python -X utf8 -m pytest script\tests\test_edhr_archive_sql.py -q -> FAIL, expected missing archive WORM trigger/precondition reason`

## GREEN Plan

Actual commands:

```powershell
python -X utf8 -m pytest script\tests\test_edhr_archive_sql.py -q
java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\9.7.0\mysql-connector-j-9.7.0.jar" doc\tasks\20260528-edhr-archive-worm-guard\scripts\VerifyEdhrArchiveWormMysql.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260525_edhr_archive_schema.sql
```

Expected result:

- PASS after SQL migration creates required guards.
- Event UPDATE/DELETE rejected.
- SEALED archive UPDATE/DELETE rejected.
- Non-SEALED valid update allowed.

Marker:

`GREEN: python -X utf8 -m pytest script\tests\test_edhr_archive_sql.py -q -> PASS`

`GREEN: java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\9.7.0\mysql-connector-j-9.7.0.jar" doc\tasks\20260528-edhr-archive-worm-guard\scripts\VerifyEdhrArchiveWormMysql.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260525_edhr_archive_schema.sql -> PASS`

## REGRESSION Plan

Actual commands:

```powershell
mvn -pl yudao-module-mes "-Dtest=MesBatchRecordBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -pl yudao-module-mes "-Dtest=MesProBatchRecordExecutionArchiveServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

Expected result:

- Contract tests pass.
- Migration succeeds when prerequisites exist.
- Migration fails fast when prerequisites are missing.
- Real DB verifier uses only test tenant/test rows or transaction cleanup.

Marker:

`REGRESSION: <command> -> PASS`

## Verified Results

- SQL contract: PASS.
- Real MySQL verifier: PASS.
- Backend archive service regression: PASS.
- Schema contract regression: PASS after teaching the test to recognize later `ALTER TABLE ADD COLUMN` migrations.

## Real DB Rules

- Do not mutate `芋道源码` tenant.
- Use the independent test tenant, dedicated verifier rows, or transaction rollback.
- Confirm direct SQL failures are database rejections.
- Cleanup only rows created by the verifier, if rollback is not available.

## Required Negative Assertions

- Direct SQL UPDATE on archive event row fails.
- Direct SQL DELETE on archive event row fails.
- Direct SQL UPDATE on SEALED archive row fails.
- Direct SQL DELETE on SEALED archive row fails.
- Direct SQL UPDATE on non-SEALED archive row succeeds when otherwise valid.

## Fail-Fast Blockers

Report and stop if any are missing:

- Test database access.
- Test tenant credentials or tenant ID.
- Required archive schema tables.
- Trigger creation permission.
- Existing harness or approved command path for schema/real DB verification.
