# Database Schema Evidence

## Data Change Goal

Provide and verify the MySQL ERP base schema needed by `yudao-module-erp`, plus the Kingdee sync schema added by the current branch.

## Database Engine And Migration Tool

- Engine: MySQL.
- Source default in `application-local.yaml`: `jdbc:mysql://127.0.0.1:3306/ruoyi-vue-pro`.
- Running backend process override verified on 2026-05-12: `jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro`.
- Migration delivery: SQL scripts under `sql/mysql/`.

## Schema

- Added `sql/mysql/20260512_erp_base_schema.sql`.
- The base schema creates 33 ERP base tables derived from `yudao-module-erp` DO `@TableName` annotations and fields.
- Every ERP table includes `tenant_id`, because the tenant interceptor applies to ERP DO tables unless explicitly ignored.
- Updated `sql/mysql/20260512_erp_kingdee_purchase_order_sync.sql` to be repeatable with `CREATE TABLE IF NOT EXISTS` and an idempotent permission menu insert.
- Added task verification tooling:
  - `doc/tasks/20260512-erp-schema-repair/scripts/generate-erp-base-schema.cjs`
  - `doc/tasks/20260512-erp-schema-repair/scripts/validate-erp-schema.cjs`
  - `doc/tasks/20260512-erp-schema-repair/scripts/MysqlSchemaRunner.java`

## Data Safety

- The schema repair must create missing tables only.
- Existing user/system data must not be dropped or overwritten.
- Seed/menu inserts must be idempotent where this task adds scripts.

## BDD

- BDD: ERP base schema exists -> Given the backend connects to MySQL, When ERP APIs query `erp_*` tables, Then the tables exist.
- BDD: Kingdee sync table exists -> Given sync is enabled, When a source record is inserted, Then the sync table enforces unique `source_form_id + source_fid`.

## RED

RED: `node doc/tasks/20260512-erp-schema-repair/scripts/validate-erp-schema.cjs` -> FAIL.
- Expected reason: `Missing schema file: sql\mysql\20260512_erp_base_schema.sql`.

## GREEN

GREEN: `node doc/tasks/20260512-erp-schema-repair/scripts/generate-erp-base-schema.cjs` -> PASS, generated 33 ERP base tables.
GREEN: `node doc/tasks/20260512-erp-schema-repair/scripts/validate-erp-schema.cjs` -> PASS, 34 ERP DO tables covered by two schema files.
GREEN: `java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar" doc\tasks\20260512-erp-schema-repair\scripts\MysqlSchemaRunner.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260512_erp_base_schema.sql sql\mysql\20260512_erp_kingdee_purchase_order_sync.sql` -> PASS, applied and verified 34 ERP tables in MySQL.
GREEN: `mvn -pl yudao-module-erp -am "-Dtest=ErpKingdeePurchaseOrderSyncRecordMapperTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS.

## Migration Verification

- The live backend process was using port `48081` and MySQL port `23306`.
- `MysqlSchemaRunner.java` executed the two SQL files against the live MySQL database and checked `information_schema.tables` and `information_schema.columns`.
- Verified table count: 34 ERP tables.
- Verified required tenant column: every created/validated ERP table has `tenant_id`.

## Rollback

- Do not drop ERP base tables automatically. If rollback is needed, back up the database first and manually remove only tables created for a disposable local environment.
- The Kingdee sync table can be removed only after confirming no created purchase orders depend on its audit mapping.

## Blockers

- None remaining for the local repair.
- Note: the official ERP SQL is still not present in this repository. This repair uses local DO-derived MySQL schema instead of third-party or guessed SQL dumps.
