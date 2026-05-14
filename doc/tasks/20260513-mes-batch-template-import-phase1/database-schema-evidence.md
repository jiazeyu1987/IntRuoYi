# Database Schema Evidence: MES batch record template import phase 1

## Scope

- `mes_pro_batch_record_template_import`
- `mes_pro_batch_record_template`
- H2 test schema updates in `yudao-module-mes/src/test/resources/sql/create_tables.sql`
- H2 cleanup updates in `yudao-module-mes/src/test/resources/sql/clean.sql`
- MySQL schema updates in `sql/mysql/20260512_mes_base_schema.sql`

## Data Model And Engine

- Engine target: MySQL for application schema, H2 for module integration tests
- Persistence contract source: `doc/tasks/20260513-mes-batch-template-import-phase1/api-contract.md`
- ORM path: MyBatis Plus DO + Mapper under `cn.iocoder.yudao.module.mes.dal.*.pro.batchrecord`

## Migration

- Added the Phase 1 import-session fields required by the current DO: `source_file_id`, `parse_status`, `selected_count`, `raw_parse_json`, `error_message`, and `remark`.
- Aligned the first H2 `mes_pro_batch_record_import` / `mes_pro_batch_record_template` definitions so `IF NOT EXISTS` no longer freezes an outdated schema before the later duplicate block.
- Aligned the MySQL baseline in `sql/mysql/20260512_mes_base_schema.sql` with the same Phase 1 import and template columns, including `process_name` on the template table.

## BDD Scenarios

- `BDD: parse preview stores one import session without creating official templates`
- `BDD: commit persists only selected parsed tables as template rows`
- `BDD: delete removes one saved template row without mutating the original import session`

## Safety

- Risk level: additive only for Phase 1 scope
- No destructive backfill or silent coercion is allowed

## Rollback

- Rollback expectation: remove the two new Phase 1 tables only if the feature is abandoned before production use.
- Because this change is additive, rollback does not require data rewrite as long as production data has not been adopted.

## RED / GREEN Evidence

- RED: `mvn -pl yudao-module-mes -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" test` -> FAIL, the resumed branch initially hit H2 SQL errors because the first `mes_pro_batch_record_import` definition still lacked `parse_status` and related Phase 1 columns.
- GREEN: `mvn -pl yudao-module-mes -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" test` -> PASS, the aligned H2/MySQL schemas now satisfy the Phase 1 import/template DOs and CRUD queries.

## Verification

- `mvn -pl yudao-module-mes -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" test` -> PASS
- `python C:\Users\BJB110\.codex\skills\database-schema-delivery\scripts\validate_database_schema.py --evidence D:\wt\rbt-be\doc\tasks\20260513-mes-batch-template-import-phase1\database-schema-evidence.md` -> PASS

## Blockers

- None remaining inside the scoped Phase 1 schema slice.
