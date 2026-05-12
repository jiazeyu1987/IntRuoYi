# Database Schema Evidence

## Data Change Goal

Provide and verify the MySQL CRM base schema needed by `yudao-module-crm`.

## Database Engine And Migration Tool

- Engine: MySQL.
- Running backend process override observed on 2026-05-12: `jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro`.
- Migration delivery: SQL script under `sql/mysql/`.

## Schema

- Added `sql/mysql/20260512_crm_base_schema.sql`.
- The base schema creates 19 CRM tables derived from `yudao-module-crm` DO `@TableName` annotations and fields.
- Every CRM table includes `tenant_id`, because the tenant interceptor applies to CRM tables unless explicitly ignored.
- Added task verification tooling:
  - `doc/tasks/20260512-crm-schema-repair/scripts/crm-schema-lib.cjs`
  - `doc/tasks/20260512-crm-schema-repair/scripts/generate-crm-base-schema.cjs`
  - `doc/tasks/20260512-crm-schema-repair/scripts/validate-crm-schema.cjs`
  - `doc/tasks/20260512-crm-schema-repair/scripts/MysqlCrmSchemaRunner.java`
- Added Maven regression coverage:
  - `yudao-module-crm/src/test/java/cn/iocoder/yudao/module/crm/CrmBaseSchemaTest.java`

## BDD

- BDD: CRM base schema exists -> Given the backend connects to MySQL, When CRM APIs query `crm_*` tables, Then every CRM DO table exists with its declared columns.

## Data Safety

- The repair must create missing tables only.
- The SQL must be repeatable with `CREATE TABLE IF NOT EXISTS`.
- Existing data must not be dropped, truncated, deleted, or overwritten.

## RED

RED: `node doc/tasks/20260512-crm-schema-repair/scripts/validate-crm-schema.cjs` -> FAIL.
- Expected reason: `Missing schema file: sql\mysql\20260512_crm_base_schema.sql`.

RED: `mvn "-Dflatten.skip=true" -pl yudao-module-crm -am "-Dtest=CrmBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL.
- Expected reason: `CRM MySQL schema file must exist`.

## GREEN

GREEN: `node doc/tasks/20260512-crm-schema-repair/scripts/generate-crm-base-schema.cjs` -> PASS, generated 19 CRM base tables.
GREEN: `node doc/tasks/20260512-crm-schema-repair/scripts/validate-crm-schema.cjs` -> PASS, 19 CRM DO tables covered by `sql/mysql/20260512_crm_base_schema.sql`.
GREEN: `mvn "-Dflatten.skip=true" -pl yudao-module-crm -am "-Dtest=CrmBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 1 test passed.
GREEN: `java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar" doc\tasks\20260512-crm-schema-repair\scripts\MysqlCrmSchemaRunner.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260512_crm_base_schema.sql` -> PASS, 19 CRM tables applied and verified.
GREEN: `python C:\Users\BJB110\.codex\skills\database-schema-delivery\scripts\validate_database_schema.py --evidence doc\tasks\20260512-crm-schema-repair\database-schema-evidence.md` -> PASS.

## Migration Verification

- The live backend process uses MySQL at `127.0.0.1:23306/ruoyi-vue-pro`.
- `MysqlCrmSchemaRunner.java` executed the CRM SQL file against the live MySQL database and checked `information_schema.tables` and `information_schema.columns`.
- Verified table count: 19 CRM tables.
- Verified required tenant column: every created/validated CRM table has `tenant_id`.
- Repeated migration verification passed, proving the SQL can be run repeatedly without destructive side effects.

## Rollback

Do not drop CRM tables automatically. For a disposable local database, back up first and manually remove only tables created by `sql/mysql/20260512_crm_base_schema.sql` if rollback is needed.

## Blockers

- None remaining for the local repair.
- Note: the official CRM SQL is still not present in this repository. This repair uses local DO-derived MySQL schema instead of third-party or guessed SQL dumps.
