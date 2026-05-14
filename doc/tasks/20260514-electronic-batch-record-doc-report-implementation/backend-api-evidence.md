# Backend API Evidence: Electronic Batch Record DOC Report Backend

## Scope

- `POST /admin-api/mes/pro/batch-record-report/import`
- `GET /admin-api/mes/pro/batch-record-report/page`
- `GET /admin-api/mes/pro/batch-record-report/designer-path`
- `DELETE /admin-api/mes/pro/batch-record-report/delete`

## API Contract And Data Contract

- Import accepts `multipart/form-data` with one `file` field and returns import counts plus the generated reports.
- Page returns only generated electronic-batch-record reports tracked by `mes_pro_batch_record_report`.
- Designer-path returns one relative JimuReport designer path for the requested `reportId`.
- Delete removes the linked JimuReport record and the local metadata binding in one service flow.
- Local metadata table: `mes_pro_batch_record_report`.

## Auth, Validation, Error Behavior

- Endpoints stay under authenticated admin APIs and currently do not add new explicit permission codes because the runtime menu/permission seed for the existing `电子批记录` menu is not present in the checked-in SQL baseline.
- Validation is fail-fast for:
  - empty file
  - non-`.doc` extension
  - file name mismatch with the approved pilot sample
  - Word parse failure
  - linked JimuReport missing
- Import parses every discoverable Word table from the pilot sample and creates one report per parsed table.

## Required Config, Services, Fixtures, And Migrations

- Added `yudao-module-report` dependency in `yudao-module-mes/pom.xml`.
- Added `poi-scratchpad` in `yudao-module-mes/pom.xml`.
- Repaired the existing `ErrorCodeConstants.java` bad source state on `int_main` so focused MES verification could run.
- Added SQL migration `ruoyi-vue-pro/sql/mysql/20260514_mes_batch_record_report.sql`.
- Added test-schema table and clean-up entry in `yudao-module-mes/src/test/resources/sql/create_tables.sql` and `clean.sql`.
- Runtime integration depends on the existing JimuReport tables/services from `yudao-module-report`.

## BDD Scenarios

- pilot DOC import creates or updates generated reports
- generated-report list only shows electronic batch-record reports
- deleting a generated report removes both persistence layers

## RED Command And Expected Failure

- `mvn -pl yudao-module-mes "-Dtest=MesProBatchRecordDocParserTest,MesProBatchRecordReportServiceImplDbTest" test`
- Expected RED before implementation:
  - missing parser/service/mapper classes
  - missing generated-report metadata model
  - missing backend API constants and methods

## GREEN Command And Passing Result

- Local package-only main compile via `javac` argfile -> PASS
- Local package-only test compile via `javac` argfile -> PASS
- Local parser probe against the approved pilot sample -> PASS, parsed `11` Word tables
- `mvn -pl yudao-module-mes -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=MesProBatchRecordDocParserTest,MesProBatchRecordReportServiceImplDbTest" test` -> PASS

## Contract Or Integration Verification

- The pilot sample file was directly parsed by the new `MesProBatchRecordDocParser`.
- The parser collects multi-level Word tables instead of only the three level-1 tables.
- JimuReport integration is wrapped behind `MesProBatchRecordJimuReportGateway`.

## Observability Touchpoints

- Import response exposes created/updated/imported counts to the frontend.
- Fail-fast exceptions surface exact missing prerequisites to the caller.

## Blockers And Downstream Skill Needs

- No remaining blocker for the focused backend implementation and regression scope.
