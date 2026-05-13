# Task: MES batch record template import phase 1

## Goal

Implement the backend Phase 1 paperless batch-processing slice in MES: upload one batch-processing `.doc/.docx` file, parse it into multiple batch-record form templates, preview the parsed tables, and support template save, base-information update, and delete.

## Scope

- Lock the backend API contract before code changes begin.
- Implement backend import-session persistence and template persistence.
- Implement a parser adapter that supports the pilot `.doc` sample through the system import flow.
- Verify the feature with BDD + strict TDD evidence and focused checks.

## Milestones

- [x] M1: Previous unfinished backend repo task explicitly blocked before starting this task.
- [x] M2: This task document, execution log, and API contract were created before production code changes.
- [x] M3: Record BDD scenarios and RED evidence against the locked Phase 1 contract.
- [x] M4: Implement backend parse/commit/template CRUD with focused tests.
- [x] M5: Run agreed verification commands and complete backend review.
- [ ] M6: Update final status and commit only current task changes.

## Expected Verification

- The pilot sample `C:\Users\BJB110\Desktop\2\2\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc` parses through the system import flow without manual pre-conversion.
- Parse preview returns multiple template candidates and does not create official template rows.
- Commit persists only selected template candidates.
- Template page/get/update/delete follow `api-contract.md` exactly.

## Current Status

Implementation complete in `yudao-module-mes`. Focused Phase 1 tests pass in the clean worktree. Final task close-out depends on whether the verified changes are committed in this branch.
