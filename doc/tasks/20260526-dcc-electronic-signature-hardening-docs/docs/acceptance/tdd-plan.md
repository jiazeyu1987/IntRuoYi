# TDD Plan: DCC 电子签名强化

## Purpose and Scope

本文定义后续实现 DCC 电子签名强化的严格 TDD 顺序。生产代码必须在 RED 测试失败后最小实现，再运行 GREEN 和回归验证。

## Evidence Reviewed

- `docs/acceptance/bdd-scenarios.md`
- `docs/system/backend-api-design.md`
- `docs/system/data-model.md`
- `doc/tasks/20260516-dcc-electronic-signature-management/execution-log.md`
- Existing tests:
  - `DccControlledFileSignatureServiceTest`
  - `DccElectronicSignatureAuthorizationServiceTest`
  - `DccElectronicSignatureManagementServiceTest`
  - `BpmTaskExternalSignatureGuardTest`

## TDD Sequence

1. Schema tests for new signature evidence, authorization audit, failure audit and indexes.
2. Authorization service tests for fail-closed default and explicit enabled state.
3. Authorization audit tests for enable, disable and unlock reason requirements.
4. Signature evidence service tests for canonical payload and evidence hash.
5. Signature service tests for version/hash binding on approve and reject.
6. Failure audit and lock policy tests for password errors.
7. Management API tests for signature filters, evidence detail and authorization audit.
8. Export summary tests for including signature evidence and blocking invalid evidence.
9. Frontend unit/type tests for dialog validation, authorization reason dialog and evidence status rendering.
10. Playwright E2E for real DCC user paths.

## RED Commands

- `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureAuthorizationAuditServiceTest,DccElectronicSignatureFailureAuditServiceTest test`
- `mvn --% -f pom.xml -pl yudao-module-dcc,yudao-module-bpm -Dtest=DccControlledFileSignatureServiceTest,DccElectronicSignatureManagementServiceTest,BpmTaskExternalSignatureGuardTest test`
- `pnpm --dir D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\yudao-ui-admin-vue3 exec eslint src/api/dcc/controlledFile/signatures.ts src/views/dcc/controlled-file/signatures/index.vue src/views/dcc/controlled-file/detail/index.vue`
- `pnpm --dir D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\yudao-ui-admin-vue3 test -- --run dcc-electronic-signature`

## Expected Failures

- RED 1 should fail because schema fields and new tables do not exist.
- RED 2 should fail because missing authorization currently defaults to enabled.
- RED 3 should fail because authorization change audit does not exist.
- RED 4 should fail because evidence payload and evidence hash service do not exist.
- RED 5 should fail because signature records do not store revision, version or hashes.
- RED 6 should fail because password failure audit and lock policy do not exist.
- RED 7 should fail because management APIs do not expose new filters and evidence fields.
- RED 8 should fail because export summary does not include signature evidence.
- Frontend RED should fail because new fields, reason dialogs and evidence status UI do not exist.

## GREEN Commands

- `mvn --% -f pom.xml -pl yudao-module-dcc,yudao-module-bpm -Dtest=DccBaseSchemaTest,DccControlledFileSignatureServiceTest,DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureAuthorizationServiceTest,DccElectronicSignatureAuthorizationAuditServiceTest,DccElectronicSignatureFailureAuditServiceTest,DccElectronicSignatureManagementServiceTest,BpmTaskExternalSignatureGuardTest test`
- `pnpm --dir D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\yudao-ui-admin-vue3 exec eslint src/api/dcc/controlledFile/signatures.ts src/api/dcc/controlledFile/workflow.ts src/views/dcc/controlled-file/signatures/index.vue src/views/dcc/controlled-file/detail/index.vue`
- `pnpm --dir D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-electronic-signature-hardening-docs\yudao-ui-admin-vue3 ts:check`
- `npx.cmd --yes --package @playwright/cli playwright-cli --session dcc-electronic-signature-hardening run-code --filename <task-script>`

## Refactor Checks

- No fallback path may treat missing authorization as enabled.
- No catch block may swallow evidence generation or persistence errors.
- No frontend path may hide a required signature error.
- No test may seed mock-only data for E2E.
- No implementation may alter live approval matrix.

## Evidence Log Template

Use these exact markers in `execution-log.md` during implementation:

- `BDD: <scenario name> -> Given ... / When ... / Then ...`
- `RED: <command> -> FAIL, <expected reason>`
- `GREEN: <command> -> PASS`
- `REGRESSION: <command> -> PASS`
- `BLOCKER: <missing prerequisite> -> <impact>`

## Test Blockers

- Lock threshold must be confirmed before exact lock-policy tests can be final.
- Hash canonical payload must be confirmed before evidence hash assertions can be final.
- Test tenant users and DCC file data must exist before E2E can run.
