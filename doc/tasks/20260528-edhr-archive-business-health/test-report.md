# eDHR 归档业务健康采集测试报告

## Current Status

Status: `PASS_COMPLETED`

The previous planning-only placeholder has been replaced with actual task evidence. The T4 repair worker only addressed the independent verification blocking issues for AC-03, AC-08, and AC-11; no storage-retention dirty files, frontend files, staging, or commits were touched. Main reviewer re-ran the repaired backend, static, integration, and real E2E gates on 2026-05-28 and found them green. Independent re-verification passed at 2026-05-28T15:25:01+08:00.

## BDD Evidence

BDD: mapper query failure stays in archive integrity collector -> Given the archive mapper or archive event mapper throws during a DB query / When runtime-control invokes the eDHR archive business health collector / Then the collector returns code `edhr-archive-integrity`, status `BLOCKED`, and a reason containing mapper/query context instead of letting runtime-control emit generic `business-health-collector-failed`.

BDD: missing mapper dependency blocks explicitly -> Given `archiveMapper` or `archiveEventMapper` is missing / When the collector runs / Then it returns code `edhr-archive-integrity`, status `BLOCKED`, and a reason naming the missing mapper dependency.

BDD: missing ARCHIVE_SEAL reports summary and archive id -> Given a SEALED archive has valid storage evidence but no `ARCHIVE_SEAL` event / When the collector runs / Then it returns `BLOCKED` with `archiveId`, `missingCount=1`, and `missingSummary=ARCHIVE_SEAL`, while storageRetention evidence remains a separate source-event responsibility.

BDD: runtime-control page exposes eDHR archive integrity through real user path -> Given the test tenant logs in through `/login?redirect=/infra/monitors/runtime-control` / When the runtime-control page calls `/admin-api/infra/runtime-control/business-health` / Then the response contains item code `edhr-archive-integrity`, name `eDHR 归档完整性`, status `PASS`/`WARN`/`BLOCKED`, and the page renders `eDHR 归档完整性`.

## RED Evidence

RED: `mvn -pl yudao-module-mes "-Dtest=MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, expected reason: 14 tests ran with 2 failures and 3 errors; mapper query exceptions escaped (`archive query failed`, `archive event query failed`), missing `archiveMapper` caused NPE, missing `archiveEventMapper` returned PASS, and missing `ARCHIVE_SEAL` reason lacked `missingCount=1`.

## GREEN And Regression Evidence

GREEN: `mvn -pl yudao-module-mes "-Dtest=MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 14 tests run, 0 failures, 0 errors. Reviewer rerun at 2026-05-28T15:05:03+08:00 also PASS, 14 tests.

GREEN: `$env:PYTHONUTF8='1'; python -X utf8 -m pytest script\tests\test_edhr_archive_business_health_contract.py -q` -> PASS, 5 passed.

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeBusinessHealthServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 2 tests run, 0 failures, 0 errors.

GREEN: `node tests\e2e\runtime-control-edhr-archive-health-static.spec.js` -> PASS.

GREEN: `$env:PYTHONUTF8='1'; python -X utf8 -m json.tool .\doc\tasks\20260528-edhr-archive-business-health\task-state.json` -> PASS.

GREEN: `git diff --check -- .\doc\tasks\20260528-edhr-archive-business-health .\script\tests\test_edhr_archive_business_health_contract.py .\yudao-module-mes\src\test\java\cn\iocoder\yudao\module\mes\service\pro\batchrecord\MesProBatchRecordExecutionArchiveBusinessHealthCollectorTest.java .\yudao-module-mes\src\main\java\cn\iocoder\yudao\module\mes\service\pro\batchrecord\MesProBatchRecordExecutionArchiveBusinessHealthCollector.java` -> PASS.

Regression scope covered by the Maven GREEN includes PASS, WARN, BLOCKED, malformed metadata, storageRetention mismatch, missing seal, mapper query failure, and mapper missing dependency paths. The static contract GREEN confirms the collector remains DB-only, keeps `ARCHIVE_SEAL` separate from `storageRetention` source events, and has no FileService/S3/storageRetention API coupling.

## E2E Evidence

Latest actual real-user E2E evidence is the T4 reviewer rerun after reinstalling the repaired MES module and restarting the current-code backend on `127.0.0.1:48098`:

GREEN: `mvn -pl yudao-module-mes -am -DskipTests install` -> PASS, repaired MES module installed into the local Maven repository for runtime E2E.

GREEN: `http://127.0.0.1:48098/actuator/health` -> PASS after backend restart.

GREEN: `$env:RUNTIME_CONTROL_E2E_BASE_URL='http://localhost:8081'; $env:RUNTIME_CONTROL_E2E_TEST_TENANT='测试租户'; $env:RUNTIME_CONTROL_E2E_TEST_USERNAME='aoteman'; $env:RUNTIME_CONTROL_E2E_TEST_PASSWORD='admin123'; node tests\e2e\runtime-control-edhr-archive-health.e2e.js` -> PASS, `edhr-archive-integrity` / `eDHR 归档完整性` visible, item status `BLOCKED`, `writes=0`.

This T4 blocking repair did not change frontend code or E2E scripts; Playwright was rerun by the main reviewer against the repaired backend runtime.

## Gate Decision

T4 blocking issues AC-03, AC-08, and AC-11 are repaired and passed main reviewer re-check. Independent re-verification passed. Functional task status is `completed`.

Closeout cleanup preview was run and returned `blocked` because unrelated storage-retention dirty files remain in the linked worktree, the main worktree is dirty, and ff-only merge into `int_main` is unavailable. Cleanup apply was not run; no deletion, merge, or worktree removal was performed.
