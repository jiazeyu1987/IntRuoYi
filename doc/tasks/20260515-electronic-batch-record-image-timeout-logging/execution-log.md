BDD: image recognition timeout applies to the full Codex CLI lifecycle -> Given the backend starts a Codex CLI image-recognition process, When the process does not complete within the configured timeout budget, Then the backend should stop the process and return the image-timeout error instead of waiting indefinitely on stdout reads.

BDD: recognition logs identify the slow phase -> Given an image-recognition request is processed, When the backend runs the Codex CLI command, Then logs should record request start, process start, process finish or timeout, stdout size, and structured output summary so operators can locate the bottleneck.

BDD: successful recognition logs the structured summary -> Given Codex CLI returns valid structured JSON, When parsing completes, Then logs should record confidence, issue count, table count, and elapsed milliseconds before returning the result.

RED: existing runtime behavior from the previous image-import task -> FAIL, the request could enter `/admin-api/mes/pro/batch-record-report/import-image` and then stall long enough for the client to time out, proving the old timeout/observability behavior was insufficient.
GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordCodexCliImageParserTest,MesProBatchRecordReportControllerTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`.
RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -DskipTests package` -> FAIL, unrelated pre-existing test compile error `MesProBatchRecordReportLayoutCalibratorTest` blocked the standard package path.
GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package` -> PASS, rebuilt `yudao-server.jar` after targeted regressions had already passed.
RED: `D:\ProjectPackage\Int\IntRuoyi\restart-ruoyi.bat` -> FAIL, false-negative executable-jar check claimed `Main-Class` was missing.
GREEN: manual runtime recovery -> PASS, inspected `META-INF/MANIFEST.MF`, confirmed `Main-Class` exists, and manually relaunched the backend service.
