# Bug Regression Evidence

## Bug

The frontend repeatedly displayed `[CRM 系统 yudao-module-crm - 表结构未导入][参考 https://cloud.iocoder.cn/crm/build/ 开启]` after CRM was enabled.

## Expected

CRM API requests should reach real CRM database tables instead of failing through the global missing-table handler.

## Reproduction

- Screenshot evidence from the user showed the CRM missing-table notification.
- Local SQL inventory confirmed `sql/mysql/ruoyi-vue-pro.sql` contains CRM menu/dictionary seed rows but no `CREATE TABLE ... crm_` DDL.

## Root Cause

`yudao-module-crm` had been enabled in Maven, but the configured local MySQL database did not have the required CRM business tables. The global exception handler maps missing `crm_` table failures to the CRM schema-not-imported notification.

## Regression Test

Added `CrmBaseSchemaTest`, which fails unless `sql/mysql/20260512_crm_base_schema.sql` exists, is non-destructive, and covers every CRM DO table and declared column.

## RED

RED: `node doc/tasks/20260512-crm-schema-repair/scripts/validate-crm-schema.cjs` -> FAIL, missing `sql\\mysql\\20260512_crm_base_schema.sql`.
RED: `mvn "-Dflatten.skip=true" -pl yudao-module-crm -am "-Dtest=CrmBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, `CRM MySQL schema file must exist`.

## GREEN

GREEN: `node doc/tasks/20260512-crm-schema-repair/scripts/validate-crm-schema.cjs` -> PASS, 19 CRM tables covered.
GREEN: `mvn "-Dflatten.skip=true" -pl yudao-module-crm -am "-Dtest=CrmBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 1 test passed.
GREEN: `java -cp "C:\Users\BJB110\\.m2\\repository\\com\\mysql\\mysql-connector-j\\8.0.33\\mysql-connector-j-8.0.33.jar" doc\\tasks\\20260512-crm-schema-repair\\scripts\\MysqlCrmSchemaRunner.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\\mysql\\20260512_crm_base_schema.sql` -> PASS, 19 CRM tables applied and verified.
GREEN: `python C:\Users\BJB110\.codex\skills\bug-regression-fix-loop\scripts\validate_bug_regression.py --evidence doc\tasks\20260512-crm-schema-repair\bug-regression-evidence.md` -> PASS.

## Verification

The schema file is idempotent (`CREATE TABLE IF NOT EXISTS`) and contains no `DROP TABLE`, `TRUNCATE TABLE`, or `DELETE FROM crm_` statements. The live local MySQL database now has the required CRM tables with `tenant_id`.

## Blockers

None remaining for the local schema repair.
