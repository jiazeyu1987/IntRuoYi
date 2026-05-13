# Task: MES batch record template import phase 1 backend

## Goal

Implement the backend Phase 1 paperless batch-processing slice in MES: upload one batch-processing `.doc/.docx` file, parse it into multiple batch-record form templates, preview the parsed tables, and support template save, base-information update, and delete.

## Milestones

- [x] M1: Previous unfinished backend repo task explicitly blocked before starting this task.
- [x] M2: This task document, execution log, and API contract were created before production code changes.
- [x] M3: Record BDD scenarios and RED evidence against the locked Phase 1 contract.
- [x] M4: Implement backend parse/commit/template CRUD with focused tests.
- [x] M5: Restore clean runtime packaging for `yudao-module-mes` in `pom.xml` and `yudao-server/pom.xml`.
- [x] M6: Verify direct HTTP and frontend-backed real-user flow against the clean backend.
- [x] M7: Update final status and commit only current task changes.

## Expected Verification

- The pilot sample `C:\Users\BJB110\Desktop\2\2\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc` parses through the system import flow without manual pre-conversion.
- Parse preview returns `3` candidates and does not create official template rows.
- Commit persists only selected template candidates.
- Template page/get/update/delete follow `api-contract.md` exactly.

## Current Status

Completed in the clean backend worktree. Focused MES tests pass, clean server packaging includes the MES module again, and the backend supported the frontend real-user smoke flow on port `48083`.

## Final Verification

- `mvn -f yudao-module-mes/pom.xml "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
- `mvn -pl yudao-server -am -DskipTests package` -> PASS
- Direct HTTP verification of `/page`, `/import/parse`, `/import/commit` on `http://127.0.0.1:48083/admin-api` -> PASS
- Frontend Playwright smoke against the clean backend -> PASS
