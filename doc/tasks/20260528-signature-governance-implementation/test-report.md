# Test Report

## Current Status

In progress. SG-GOV-00 共享契约已完成 RED/GREEN；四个业务功能点仍待 worker 实施与 E2E。

## Evidence

| Scope | Command | Result |
| --- | --- | --- |
| Backend shared contract RED | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceSharedContractTest test` | FAIL as expected, missing shared classes and error codes |
| Backend shared contract GREEN | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceSharedContractTest test` | PASS, 4 tests |
| Frontend shared contract RED | `node scripts\signature-governance-shared-contract.test.mjs` | FAIL as expected, missing `shared.ts` |
| Frontend dependency prerequisite | `pnpm install --node-linker=hoisted` | PASS, worktree-local dependencies installed |
| Frontend shared contract GREEN | `node scripts\signature-governance-shared-contract.test.mjs` | PASS, 1 test |
| Frontend type check | `npm run ts:check` | PASS |

## Remaining Verification

- F1 retention/recovery backend, frontend and E2E.
- F2 periodic review backend, frontend and E2E.
- F3 CSV/quality package backend, frontend and E2E.
- F4 cross-module policy backend, frontend and E2E.
- Reviewer integration, no-fallback audit and independent regression gate.
