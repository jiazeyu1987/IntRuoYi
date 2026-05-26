# Subagent-Driven Plan: DCC 电子签名强化

## Purpose and Scope

本文定义 DCC 电子签名强化文档包和后续实现任务的 subagent-driven 执行方式。范围覆盖 Worker/Reviewer 分工、文件归属、复审门禁、失败后修复循环和证据归档。

## Evidence Reviewed

- `docs/product/prd.md`
- `docs/product/acceptance-criteria.md`
- `docs/system/backend-api-design.md`
- `docs/system/data-model.md`
- `docs/acceptance/bdd-scenarios.md`
- `docs/acceptance/tdd-plan.md`
- `docs/acceptance/e2e-plan.md`
- `docs/acceptance/test-data.md`
- Project policy: strict BDD + TDD, no fallback by default, real-data E2E, no commit by repair workers unless explicitly assigned.

## Worker Roles

| Role | Primary responsibility | File ownership for this documentation package | Must not change |
| --- | --- | --- | --- |
| Worker A: Product/Data | Product behavior, acceptance criteria, data model, migration and fixture requirements. | `docs/product/*`, `docs/system/data-model.md` | Worker B interface docs, Worker C acceptance docs, unrelated source code. |
| Worker B: Interface/System | Backend API contract, frontend interaction contract, deployment and security constraints. | `docs/system/backend-api-design.md`, `docs/system/frontend-design.md`, `docs/system/config-security-deployment.md` | Worker A product/data docs, Worker C acceptance docs, unrelated source code. |
| Worker C: Acceptance/TDD/E2E | BDD scenarios, strict TDD plan, real-path E2E plan, test data rules, execution log evidence repair. | `docs/acceptance/bdd-scenarios.md`, `docs/acceptance/tdd-plan.md`, `docs/acceptance/e2e-plan.md`, `docs/acceptance/test-data.md`, `docs/acceptance/subagent-driven-plan.md`, `execution-log.md` | Product/data/API/system docs owned by other workers, production code, commits. |
| Reviewer | Independent release gate across logic, usability, UI, testability, evidence, and ownership. | Review notes only unless explicitly assigned a repair file. | Silent fixes outside review scope, reverting worker changes, approving unverified evidence. |

## Second-Round Repair Ownership

| Worker | Second-round responsibility | Evidence consistency point |
| --- | --- | --- |
| Worker A | Product/data defaults for historical authorization initialization, source hash, controlled-copy applicability, 15/5/30 lock policy and phase-one migration acceptance. | Acceptance docs must treat these as PRD defaults, not unresolved blockers. |
| Worker C | Earlier acceptance/TDD/E2E structure and no-mock real-path constraints. | Worker E may preserve these constraints while correcting stale blocker wording. |
| Worker B2 | Backend/frontend/config contract consistency after reviewer feedback. | Acceptance docs must rely on real frontend/API routes and must not add test-only controls or API-only E2E substitutes. |
| Worker D | Canonical evidence payload closure, including `payloadVersion=v1`, `hashAlgorithm=HMAC_SHA256`, fixed UTF-8 JSON field order, mandatory key version and HMAC secret. | TDD evidence-hash assertions are implementation work, not a document decision blocker. |
| Worker E | This pass: acceptance/TDD/E2E/test-data/subagent plan and execution-log cleanup for stale blockers and subagent evidence consistency. | Worker E edits only the allowed acceptance/task/log files and returns to Reviewer for final review. |

## Execution Flow

1. Worker confirms the task directory and current worktree status before editing.
2. Worker edits only owned files and records BDD/TDD evidence in `execution-log.md`.
3. Worker records planned RED commands with expected failure reasons before implementation changes.
4. Worker runs only verification commands that are available for the current scope.
5. Worker records actual GREEN lines only for commands that were run and passed.
6. Reviewer checks file ownership, evidence format, no-fallback policy, TDD sequence, real-data E2E, and cross-document consistency.
7. If Reviewer rejects, the owning Worker fixes only owned files, reruns the relevant validator, and appends new evidence.
8. The loop repeats until Reviewer explicitly releases or records a blocker with impact.

## Reviewer Gates

Gate 1: Ownership

- Diff must only include files owned by the Worker for the current pass.
- No Worker may revert or normalize another Worker's parallel edits.
- Repair workers do not commit unless the user explicitly assigns commit ownership.

Gate 2: BDD completeness

- Each major behavior has an observable Given/When/Then scenario.
- Process scenarios must block missing evidence and mock-based E2E.

Gate 3: Strict TDD

- Each implementation slice has a RED command, expected failure reason, GREEN command and reviewer release point.
- Missing prerequisites must be recorded as `BLOCKER: <missing prerequisite> -> <impact>`.
- No log line may claim a command passed unless the worker actually ran it.

Gate 4: Real E2E and data

- Playwright must operate `http://localhost:8081` with real test-tenant accounts.
- APIs or SQL may be used only for final verification or approved reset procedures.
- Mock data, backup data, hidden controls, and test-only UI are not acceptable substitutes.

Gate 5: No fallback

- Missing authorization, evidence hash, file hash, audit persistence, export evidence, or lock policy must fail fast.
- No implementation or plan may add silent downgrade, default-success, mock-success, or compatibility fallback.

Gate 6: Evidence archive

- `execution-log.md` must use exact markers:
  - `BDD: <scenario name> -> Given/When/Then`
  - `RED: <command> -> FAIL, <expected reason>`
  - `GREEN: <command> -> PASS`
  - `REGRESSION: <command> -> PASS`
  - `BLOCKER: <missing prerequisite> -> <impact>`

## Failure Repair Loop

1. Reviewer records the failed gate, affected files and required correction.
2. The owning Worker repairs only the affected owned files.
3. The owning Worker reruns the smallest relevant validator or search command.
4. The owning Worker appends new GREEN or BLOCKER evidence without deleting prior evidence unless it was factually wrong.
5. Reviewer repeats the same gate and then continues to the next gate.

## Evidence Archive

- BDD/TDD evidence lives in `execution-log.md`.
- Acceptance planning evidence lives in `docs/acceptance/*.md`.
- Future implementation evidence must include test output command names, expected RED reasons, actual GREEN commands, Playwright screenshots on failure, and final reviewer decision.
- Evidence must not include plaintext passwords, live approval matrix rewrites, or non-test tenant mutations.
