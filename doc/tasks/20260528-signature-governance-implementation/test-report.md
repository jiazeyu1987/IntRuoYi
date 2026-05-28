# Test Report

## Current Status

In progress. SG-GOV-00 共享契约、F1/F2/F3/F4 后端服务契约、后端 API/controller 契约、前端 API client、前端工作台和 E2E 门禁脚本已完成 RED/GREEN/静态验证；真实 Playwright E2E 仍为 NO-GO。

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
| Backend API controller RED | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` | FAIL as expected, missing `SignatureGovernanceController` |
| Backend API controller GREEN | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` | PASS, 5 tests |
| Backend API Bean registration RED | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` | FAIL as expected, review/CSV service impls not registered as Spring services |
| Backend API Bean registration GREEN | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` | PASS, 6 tests |
| Backend API no-placeholder RED | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` | FAIL as expected, blocked retention response used empty receipt id placeholder |
| Backend API no-placeholder GREEN | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` | PASS, 6 tests |
| Governance backend regression | `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernance* test` | PASS, 41 tests |
| Frontend API client GREEN | frontend API export static check | PASS |
| Frontend workbench GREEN | `node scripts\signature-governance-page-contract.test.mjs` | PASS, 2 tests |
| Frontend type check after workbench | `npm run ts:check` | PASS |
| E2E gate static RED | `node tests\e2e\signature-governance-e2e-static.spec.js` | FAIL as expected, helper and E2E entries missing |
| E2E gate static GREEN | `node tests\e2e\signature-governance-e2e-static.spec.js` | PASS |
| E2E syntax check | `node --check tests\e2e\signature-governance-real-flow-helper.js` and four entries | PASS |
| Real E2E blocker | `node tests\e2e\signature-governance-policy.e2e.js` | FAIL fast, missing common `SIGNATURE_GOVERNANCE_E2E_*` runtime inputs |
| Independent verification gate | `doc/tasks/20260528-signature-governance-implementation/verification-report.md` | NO-GO, real E2E and real retention evidence blocked |
| E2E tenant guard RED | `node tests\e2e\signature-governance-e2e-static.spec.js` | FAIL as expected, helper did not require actual selected tenant assertion |
| E2E tenant guard GREEN | `node tests\e2e\signature-governance-e2e-static.spec.js` | PASS, helper now requires `assertSelectedTenant` and `Login tenant mismatch` |
| E2E tenant guard syntax | `node --check tests\e2e\signature-governance-real-flow-helper.js` | PASS |
| Admin credential attempt | `SIGNATURE_GOVERNANCE_E2E_BASE_URL=http://127.0.0.1:18098 SIGNATURE_GOVERNANCE_E2E_TENANT=测试租户 SIGNATURE_GOVERNANCE_E2E_USERNAME=admin SIGNATURE_GOVERNANCE_E2E_PASSWORD=admin123 node tests\e2e\signature-governance-policy.e2e.js` | FAIL fast, `Login tenant mismatch: expected 测试租户, actual 芋道源码` |
| Local default-tenant diagnostic | current worktree frontend `http://127.0.0.1:18098` + local backend `http://127.0.0.1:48098` + `admin/admin123` | Login succeeds on default local tenant, `/signature-governance` opens, backend returns `No static resource admin-api/signature-governance/policies/current` |
| E2E visible tenant guard RED | `node tests\e2e\signature-governance-e2e-static.spec.js` | FAIL as expected, helper read hidden login-form tenant values |
| E2E visible tenant guard GREEN | `node tests\e2e\signature-governance-e2e-static.spec.js` | PASS, helper reads visible `.login-form .el-form-item` containing `.el-select` |
| Test tenant credential attempt | `SIGNATURE_GOVERNANCE_E2E_BASE_URL=http://127.0.0.1:18098 SIGNATURE_GOVERNANCE_E2E_TENANT=测试租户 SIGNATURE_GOVERNANCE_E2E_USERNAME=aoteman SIGNATURE_GOVERNANCE_E2E_PASSWORD=admin123 node tests\e2e\signature-governance-policy.e2e.js` | FAIL at backend API, selected tenant and credentials pass; backend returns `No static resource admin-api/signature-governance/policies/current` |

## Remaining Verification

- F1 retention/recovery real Playwright E2E.
- F2 periodic review real Playwright E2E.
- F3 CSV/quality package real Playwright E2E.
- F4 cross-module policy real Playwright E2E.
- Current worktree frontend/backend deployment URL, non-production tenant credentials, real DCC signature sample, eDHR archive sample and CSV release gate data.
- Confirmed non-production tenant credentials are available: `测试租户 / aoteman / admin123`.
- Backend endpoint under test must run the backend worktree code containing `/admin-api/signature-governance/**`.
- Policy source persistence/API, production audit evidence and recovery rehearsal persistence follow-up.
- Reviewer integration, no-fallback audit and independent regression gate.
