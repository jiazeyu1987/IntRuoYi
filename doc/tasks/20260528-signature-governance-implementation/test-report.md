# Test Report

## Current Status

GO for task-specific commit. SG-GOV-00 共享契约、F1/F2/F3/F4 后端服务契约、后端 API/controller 契约、前端 API client、前端工作台、菜单权限 seed、真实 MinIO/Object Lock verifier、统一策略配置源和四条真实 Playwright E2E 均已通过。`task-closeout-cleanup` preview 已执行，临时产物已按 preview 候选清理；最终 reviewer 子 agent Round 4 已放行。worktree 快进合并/删除被 dirty main worktree 或 non-fast-forward branch state 阻塞，不声明完成。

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
| Independent verification gate | `doc/tasks/20260528-signature-governance-implementation/verification-report.md` | Initial NO-GO superseded by final verification PASS; current decision is conditional GO pending final reviewer loop and task-specific commit; cleanup preview executed and temporary artifacts removed |
| E2E tenant guard RED | `node tests\e2e\signature-governance-e2e-static.spec.js` | FAIL as expected, helper did not require actual selected tenant assertion |
| E2E tenant guard GREEN | `node tests\e2e\signature-governance-e2e-static.spec.js` | PASS, helper now requires `assertSelectedTenant` and `Login tenant mismatch` |
| E2E tenant guard syntax | `node --check tests\e2e\signature-governance-real-flow-helper.js` | PASS |
| Admin credential attempt | `SIGNATURE_GOVERNANCE_E2E_BASE_URL=http://127.0.0.1:18098 SIGNATURE_GOVERNANCE_E2E_TENANT=测试租户 SIGNATURE_GOVERNANCE_E2E_USERNAME=admin SIGNATURE_GOVERNANCE_E2E_PASSWORD=admin123 node tests\e2e\signature-governance-policy.e2e.js` | FAIL fast, `Login tenant mismatch: expected 测试租户, actual 芋道源码` |
| Local default-tenant diagnostic | current worktree frontend `http://127.0.0.1:18098` + local backend `http://127.0.0.1:48098` + `admin/admin123` | Login succeeds on default local tenant, `/signature-governance` opens, backend returns `No static resource admin-api/signature-governance/policies/current` |
| E2E visible tenant guard RED | `node tests\e2e\signature-governance-e2e-static.spec.js` | FAIL as expected, helper read hidden login-form tenant values |
| E2E visible tenant guard GREEN | `node tests\e2e\signature-governance-e2e-static.spec.js` | PASS, helper reads visible `.login-form .el-form-item` containing `.el-select` |
| Test tenant credential attempt | `SIGNATURE_GOVERNANCE_E2E_BASE_URL=http://127.0.0.1:18098 SIGNATURE_GOVERNANCE_E2E_TENANT=测试租户 SIGNATURE_GOVERNANCE_E2E_USERNAME=aoteman SIGNATURE_GOVERNANCE_E2E_PASSWORD=admin123 node tests\e2e\signature-governance-policy.e2e.js` | FAIL at backend API, selected tenant and credentials pass; backend returns `No static resource admin-api/signature-governance/policies/current` |
| Retention receipt/recovery verifier gate RED | `mvn --% -pl yudao-module-dcc -Dtest=SignatureGovernanceRetentionServiceTest test` | FAIL as expected, no verifier still allowed DCC/eDHR receipt `RECORDED` and recovery `PASSED` |
| Retention receipt/recovery verifier gate GREEN | `mvn --% -pl yudao-module-dcc -Dtest=SignatureGovernanceRetentionServiceTest test` | PASS, 15 tests |
| Backend reviewer Round 1 targeted regression | `mvn --% -pl yudao-module-dcc -Dtest=SignatureGovernanceRetentionServiceTest,SignatureGovernanceControllerTest test` | PASS, 24 tests; no `-am` required because `yudao-module-dcc` compiled directly |
| Real S3/Object Lock verifier RED | `mvn --% -pl yudao-module-dcc -Dtest=SignatureGovernanceRetentionObjectStoreVerificationServiceTest test` | FAIL as expected, object-store verifier classes absent |
| Real S3/Object Lock verifier GREEN | `mvn --% -pl yudao-module-dcc -Dtest=SignatureGovernanceRetentionObjectStoreVerificationServiceTest test` | PASS, 9 tests |
| Backend Round 1 remaining blocker regression | `mvn --% -pl yudao-module-dcc -Dtest=SignatureGovernanceRetentionServiceTest,SignatureGovernanceRetentionObjectStoreVerificationServiceTest,SignatureGovernanceControllerTest test` | PASS, 33 tests |
| Unified policy source RED | `mvn --% -pl yudao-module-dcc -Dtest=ConfigurableSignatureGovernancePolicySourceProviderTest test` | FAIL as expected, configurable policy source classes absent |
| Unified policy source GREEN | `mvn --% -pl yudao-module-dcc -Dtest=ConfigurableSignatureGovernancePolicySourceProviderTest,SignatureGovernancePolicyIntAuthAdapterTest,SignatureGovernancePolicyServiceTest test` | PASS |
| Signature governance menu permissions | `sql/mysql/20260528_signature_governance_menu.sql` applied to test DB | PASS, 8 menu permissions created and granted to `tenant_admin`; Redis permission/menu caches evicted |
| Policy ready response RED | `node tests\e2e\signature-governance-policy.e2e.js` | FAIL as expected, API lacked top-level `ready=true` |
| Policy ready response GREEN | `mvn --% -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` | PASS, 10 tests |
| Backend final targeted regression | `mvn --% -pl yudao-module-dcc -Dtest=SignatureGovernanceRetentionServiceTest,SignatureGovernanceRetentionObjectStoreVerificationServiceTest,SignatureGovernanceControllerTest,ConfigurableSignatureGovernancePolicySourceProviderTest,SignatureGovernancePolicyIntAuthAdapterTest,SignatureGovernancePolicyServiceTest test` | PASS, 47 tests |
| eDHR adapter regression | `mvn --% -pl yudao-module-mes -am -Dtest=MesEdhrSignatureGovernanceAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test` | PASS, 2 tests |
| Showroom adapter regression | `mvn --% -pl yudao-module-showroom -am -Dtest=ShowroomSignatureGovernanceAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test` | PASS, 2 tests |
| Server package | `mvn --% -pl yudao-server -am -DskipTests package` | PASS |
| Frontend page contract | `node scripts\signature-governance-page-contract.test.mjs` | PASS, 3 tests |
| Frontend static E2E contract | `node tests\e2e\signature-governance-e2e-static.spec.js` | PASS |
| Frontend type check | `npm run ts:check` | PASS |
| Real retention/recovery E2E | `node tests\e2e\signature-governance-retention-recovery.e2e.js` | PASS with test tenant `测试租户 / aoteman / admin123` and MinIO bucket `signature-governance-e2e-20260528` |
| Real periodic review E2E | `node tests\e2e\signature-governance-periodic-review.e2e.js` | PASS |
| Real CSV package E2E | `node tests\e2e\signature-governance-csv-package.e2e.js` | PASS |
| Real unified policy E2E | `node tests\e2e\signature-governance-policy.e2e.js` | PASS |
| Final reviewer gate | `review-fix-loop round 4` | PASS, `final_decision: pass` |
| Final pre-commit backend verification | `mvn --% -pl yudao-module-dcc -Dtest=SignatureGovernanceRetentionServiceTest,SignatureGovernanceRetentionObjectStoreVerificationServiceTest,SignatureGovernanceControllerTest,ConfigurableSignatureGovernancePolicySourceProviderTest,SignatureGovernancePolicyIntAuthAdapterTest,SignatureGovernancePolicyServiceTest test` | PASS, 47 tests |
| Final pre-commit frontend page contract | `node scripts\signature-governance-page-contract.test.mjs` | PASS, 3 tests |
| Final pre-commit frontend static E2E | `node tests\e2e\signature-governance-e2e-static.spec.js` | PASS |
| Final pre-commit frontend type check | `npm run ts:check` | PASS |
| SQL seed script contract | `python -m pytest script\tests\test_signature_governance_menu_sql.py` | PASS, 2 tests |

## Remaining Verification

- Worktree fast-forward merge/delete is blocked by dirty main worktree and non-fast-forward branch state; it is not claimed as completed in this task report.

## Superseded Blockers

- Missing `SIGNATURE_GOVERNANCE_E2E_*` runtime inputs: superseded by four real Playwright E2E PASS runs against current worktree frontend/backend and test tenant.
- Wrong/default tenant and backend port `48098` diagnostics: superseded by current backend worktree on `http://127.0.0.1:48198` and frontend on `http://127.0.0.1:18198`.
- Missing real retention/recovery samples: superseded by MinIO Object Lock bucket `signature-governance-e2e-20260528` and retention/recovery E2E PASS.
- Missing CSV release gate data: superseded by CSV package E2E PASS with real material, trace, training, change-control and QA approval inputs.
- Missing authoritative policy source: superseded by policy E2E PASS with `ready=true/status=READY` and four confirmed module statuses.

## Final Runtime Evidence

- Backend under test: current backend worktree packaged from `codex/20260528-signature-governance-docs`, serving on `http://127.0.0.1:48198`.
- Frontend under test: current frontend worktree serving on `http://127.0.0.1:18198`.
- Test tenant: `测试租户 / aoteman / admin123`.
- MinIO Object Lock bucket: `signature-governance-e2e-20260528` on `http://127.0.0.1:9000`.
- Retained DCC evidence sourceId `302`, retained eDHR archive sourceId `9`, recovery backup `backup-sg-20260528-001`.
