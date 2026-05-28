# Test Report

## Current Status

In progress. SG-GOV-00 共享契约、F1/F2/F3/F4 后端服务契约已完成 RED/GREEN；四个业务功能点仍待 API/前端/E2E 完整实施。

## Evidence

| Scope | Command | Result |
| --- | --- | --- |
| Backend shared contract RED | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceSharedContractTest test` | FAIL as expected, missing shared classes and error codes |
| Backend shared contract GREEN | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceSharedContractTest test` | PASS, 4 tests |
| Frontend shared contract RED | `node scripts\signature-governance-shared-contract.test.mjs` | FAIL as expected, missing `shared.ts` |
| Frontend dependency prerequisite | `pnpm install --node-linker=hoisted` | PASS, worktree-local dependencies installed |
| Frontend shared contract GREEN | `node scripts\signature-governance-shared-contract.test.mjs` | PASS, 1 test |
| Frontend type check | `npm run ts:check` | PASS |
| F1 retention service GREEN | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernanceRetention* test` | PASS, 9 tests |
| F1 retention regression | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*DccControlledFileSignatureEvidence*,*SignatureGovernanceRetention* test` | PASS, 14 tests |
| F4 policy service GREEN | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernancePolicy* test` | PASS, 8 tests |
| F2 review service GREEN | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview* test` | PASS, 5 tests |
| F3 CSV service GREEN | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv* test` | PASS, 9 tests |
| Governance backend regression | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernance* test` | PASS, 35 tests |

## Remaining Verification

- F1 retention/recovery API/controller, frontend and E2E.
- F2 periodic review API/controller, frontend and E2E.
- F3 CSV/quality package API/controller, frontend and E2E.
- F4 cross-module policy API/controller, frontend and E2E.
- Reviewer integration, no-fallback audit and independent regression gate.
