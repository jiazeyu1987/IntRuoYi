# TDD Plan: DCC 电子签名强化

## Purpose and Scope

本文定义后续实现 DCC 电子签名强化的严格 TDD 顺序。生产代码必须在 RED 测试失败后最小实现，再运行 GREEN 和回归验证。本文同时定义每个 Worker 的负责范围、RED/GREEN 命令和 Reviewer 放行点。

## Evidence Reviewed

- `docs/acceptance/bdd-scenarios.md`
- `docs/acceptance/e2e-plan.md`
- `docs/acceptance/test-data.md`
- `docs/acceptance/subagent-driven-plan.md`
- `docs/system/backend-api-design.md`
- `docs/system/data-model.md`
- `doc/tasks/20260516-dcc-electronic-signature-management/execution-log.md`
- Existing tests:
  - `DccBaseSchemaTest`
  - `DccControlledFileSignatureServiceTest`
  - `DccElectronicSignatureAuthorizationServiceTest`
  - `DccElectronicSignatureManagementServiceTest`
  - `BpmTaskExternalSignatureGuardTest`

## Worker Scope and Reviewer Gates

| Worker | Scope | RED owner command | GREEN release command | Reviewer release point |
| --- | --- | --- | --- | --- |
| Worker A: Data/Domain | Schema fields, authorization fail-closed behavior, authorization audit, failure audit, lock policy, evidence payload and evidence hash service. | Maven RED for DCC schema/domain tests. | Maven GREEN for DCC schema/domain tests. | Reviewer confirms missing authorization fails closed, evidence/audit failures are not swallowed, schema indexes match the data model. |
| Worker B: API/Frontend | DCC signing API, management filters/detail APIs, BPM bypass guard, export evidence, frontend dialogs/status rendering. | Maven RED for DCC+BPM API tests and frontend lint/type commands. | Maven GREEN for DCC+BPM API tests, frontend eslint and `ts:check`. | Reviewer confirms API contracts match docs, frontend exposes errors instead of hiding them, no test-only controls were added. |
| Worker C: Acceptance/E2E | BDD scenarios, TDD plan, Playwright real-user paths, test data requirements, evidence log format. | Planned Playwright RED for real DCC paths and acceptance-plan validator. | Acceptance-plan validator plus Playwright GREEN after implementation exists. | Reviewer confirms exact evidence markers, real test tenant usage, no mock/backup data, and complete evidence archive. |
| Worker E: Second-round acceptance repair | Remove stale documentation blockers, align TDD/E2E/test-data with PRD defaults, and repair execution-log evidence consistency. | Acceptance-plan validator and targeted stale-blocker search. | Acceptance-plan validator after this repair. | Reviewer confirms historical authorization initialization, 15/5/30 lock policy, and canonical evidence payload are no longer treated as document blockers. |

## TDD Sequence

1. Worker A writes RED schema tests for signature evidence fields, authorization audit table, failure audit table, lock metadata and required indexes.
2. Worker A writes RED authorization tests proving missing authorization is denied by default and only explicit enabled state can sign.
3. Worker A writes RED audit tests for enable, disable, unlock and required reason persistence.
4. Worker A writes RED evidence tests for canonical payload, file hash, evidence hash and fail-fast persistence.
5. Worker B writes RED signing service and BPM guard tests for version/hash binding and DCC route enforcement.
6. Worker B writes RED management/export tests for filters, evidence detail, authorization audit, failure audit and export evidence summary.
7. Worker B writes RED frontend lint/type coverage for authorization reason dialogs, evidence status rendering and error exposure.
8. Worker C writes or updates RED Playwright scripts for real DCC admin, reviewer, unauthorized, locked and export paths.
9. Worker E keeps the acceptance docs aligned with Worker A/B2/D decisions and removes stale document blockers before final reviewer recheck.
10. Workers implement the smallest production change needed to pass their GREEN commands.
11. Reviewer runs the release gate after each Worker GREEN and again after the integrated regression command.

## RED Commands

- Worker A schema/domain RED: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureAuthorizationAuditServiceTest,DccElectronicSignatureFailureAuditServiceTest test`
- Worker A authorization RED: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=DccElectronicSignatureAuthorizationServiceTest,DccElectronicSignatureAuthorizationAuditServiceTest test`
- Worker B signing/API RED: `mvn --% -f pom.xml -pl yudao-module-dcc,yudao-module-bpm -Dtest=DccControlledFileSignatureServiceTest,DccElectronicSignatureManagementServiceTest,BpmTaskExternalSignatureGuardTest test`
- Worker B frontend RED: `pnpm --dir D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\yudao-ui-admin-vue3 exec eslint src/api/dcc/controlledFile/signatures.ts src/api/dcc/controlledFile/workflow.ts src/views/dcc/controlled-file/signatures/index.vue src/views/dcc/controlled-file/detail/index.vue`
- Worker B frontend type RED: `pnpm --dir D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\yudao-ui-admin-vue3 ts:check`
- Worker C E2E RED: `npx.cmd --yes --package @playwright/cli playwright-cli --session dcc-electronic-signature-hardening run-code --filename doc\tasks\20260526-dcc-electronic-signature-hardening-docs\e2e\dcc-electronic-signature-hardening.mjs`
- Worker C documentation RED: `python C:\Users\BJB110\.codex\skills\bdd-tdd-acceptance-planner\scripts\validate_acceptance_plan.py --root D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\ruoyi-vue-pro\doc\tasks\20260526-dcc-electronic-signature-hardening-docs`

## Expected Failures

- Worker A schema/domain RED should fail before implementation because signature evidence fields, audit tables, 15/5/30 lock metadata and indexes are not present in production code yet.
- Worker A authorization RED should fail before implementation because the PRD default historical authorization initialization and fail-closed authorization behavior are not implemented yet.
- Worker B signing/API RED should fail before implementation because signature records do not bind revision, version, file hash and Worker D canonical evidence hash payload yet, and ordinary BPM approval can still bypass DCC-specific signature evidence.
- Worker B frontend RED should fail before implementation because the new API fields, authorization reason dialogs and evidence status UI do not exist.
- Worker B frontend type RED should fail before implementation if new API types and component state are referenced by tests before code exists.
- Worker C E2E RED should fail before implementation because the real frontend path, real test tenant data, feature UI and Playwright script are not all available yet.
- Worker C documentation RED should fail only when required acceptance sections, RED/GREEN markers, test blockers or real-data constraints are missing.

## GREEN Commands

- Worker A GREEN: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureAuthorizationServiceTest,DccElectronicSignatureAuthorizationAuditServiceTest,DccElectronicSignatureFailureAuditServiceTest test`
- Worker B GREEN: `mvn --% -f pom.xml -pl yudao-module-dcc,yudao-module-bpm -Dtest=DccControlledFileSignatureServiceTest,DccElectronicSignatureManagementServiceTest,BpmTaskExternalSignatureGuardTest test`
- Worker B frontend GREEN: `pnpm --dir D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\yudao-ui-admin-vue3 exec eslint src/api/dcc/controlledFile/signatures.ts src/api/dcc/controlledFile/workflow.ts src/views/dcc/controlled-file/signatures/index.vue src/views/dcc/controlled-file/detail/index.vue`
- Worker B frontend type GREEN: `pnpm --dir D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\yudao-ui-admin-vue3 ts:check`
- Worker C acceptance GREEN: `python C:\Users\BJB110\.codex\skills\bdd-tdd-acceptance-planner\scripts\validate_acceptance_plan.py --root D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\ruoyi-vue-pro\doc\tasks\20260526-dcc-electronic-signature-hardening-docs`
- Worker C E2E GREEN: `npx.cmd --yes --package @playwright/cli playwright-cli --session dcc-electronic-signature-hardening run-code --filename doc\tasks\20260526-dcc-electronic-signature-hardening-docs\e2e\dcc-electronic-signature-hardening.mjs`
- Integrated regression GREEN: `mvn --% -f pom.xml -pl yudao-module-dcc,yudao-module-bpm -Dtest=DccBaseSchemaTest,DccControlledFileSignatureServiceTest,DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureAuthorizationServiceTest,DccElectronicSignatureAuthorizationAuditServiceTest,DccElectronicSignatureFailureAuditServiceTest,DccElectronicSignatureManagementServiceTest,BpmTaskExternalSignatureGuardTest test`

## Refactor Checks

- No fallback path may treat missing authorization as enabled.
- No catch block may swallow evidence generation or persistence errors.
- No frontend path may hide a required signature error.
- No test may seed mock-only data for E2E.
- No implementation may alter live approval matrix.
- No Worker may change another Worker's owned files to make a gate pass.

## Evidence Log Template

Use these exact markers in `execution-log.md` during implementation:

- `BDD: <scenario name> -> Given/When/Then`
- `RED: <command> -> FAIL, <expected reason>`
- `GREEN: <command> -> PASS`
- `REGRESSION: <command> -> PASS`
- `BLOCKER: <missing prerequisite> -> <impact>`

## Test Blockers

- PRECONDITION: Test tenant users with known passwords must exist before signature E2E can run.
- PRECONDITION: Real DCC source files, controlled-copy/export artifacts and assigned approval tasks must exist before browser signing and export paths can run.
- PRECONDITION: The real frontend entry and DCC routes under `http://localhost:8081` must exist before Playwright verification can run.
- PRECONDITION: The Playwright E2E script is created in the implementation task; this documentation repair does not create or run it.
