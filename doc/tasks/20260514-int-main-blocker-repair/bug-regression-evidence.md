# Bug Regression Evidence: Repair int_main backend blocker

## Bug Summary And Expected Behavior

- Summary: `int_main` backend could not complete the MES compile and targeted
  batch-record report regression run.
- Expected behavior: the branch should compile, and the focused
  `MesProBatchRecordDocParserTest` plus
  `MesProBatchRecordReportServiceImplDbTest` regression commands should pass.

## Reproduction

- Compile blocker:
  `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-erp,yudao-module-mes -am -DskipTests compile`
- Regression blocker:
  `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-erp,yudao-module-mes -am -Dtest=MesProBatchRecordDocParserTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Root Cause

- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/enums/ErrorCodeConstants.java`
  still carried a UTF-8 BOM and leftover merge-marker tail, so `int_main` could
  not be recompiled reliably.
- `yudao-module-mes/pom.xml` did not expose the `poi-scratchpad` and
  `jimureport-spring-boot3-starter` classes required by the new
  `batchrecordreport` package.
- `MesProBatchRecordReportServiceImpl` re-queried JimuReport metadata even
  though `saveOrUpdateReport` already returned the needed identifiers and names,
  which made import/delete regression tests fail under mocked gateway behavior.
- `yudao-module-mes/src/test/resources/sql/clean.sql` did not delete
  `mes_pro_batch_record_report`, so DB tests polluted each other.

## Regression Test Added Or Updated

- Updated focused backend verification to include:
  `MesProBatchRecordDocParserTest`
- Updated focused backend verification to include:
  `MesProBatchRecordReportServiceImplDbTest`
- Updated DB cleanup fixture:
  `yudao-module-mes/src/test/resources/sql/clean.sql`

## RED Evidence

- RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-erp,yudao-module-mes -am -DskipTests compile`
  -> FAIL, the backend compile stopped on the broken `ErrorCodeConstants.java`
  source and on missing batch-record report dependencies.
- RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-erp,yudao-module-mes -am -Dtest=MesProBatchRecordDocParserTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> FAIL, batch-record regression tests exposed unnecessary JimuReport
  re-queries and stale test rows in `mes_pro_batch_record_report`.

## GREEN Evidence

- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-erp,yudao-module-mes -am -DskipTests compile`
  -> PASS
- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-erp,yudao-module-mes -am -Dtest=MesProBatchRecordDocParserTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> PASS

## Verification

- Verified that the focused backend compile command now succeeds on `int_main`.
- Verified that the parser regression and DB regression tests now both pass on
  `int_main`.

## Risk And Regression Scope

- Scope: `yudao-module-mes` batch-record report compile path, metadata service,
  and DB test isolation.
- Risk: low to medium; the service now relies on generated-report return values
  and persisted metadata instead of performing redundant JimuReport lookups
  during import/list/delete.

## Blockers And Follow-Up

- No focused backend blocker remains for the repaired `int_main` compile and
  batch-record report regression scope.
