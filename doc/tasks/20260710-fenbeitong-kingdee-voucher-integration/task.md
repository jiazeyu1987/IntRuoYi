# Task: Fenbeitong to Kingdee Voucher Integration

## Goal

Extend `yudao-module-erp` with a non-RPA integration that accepts fixed JSON shaped like Fenbeitong OpenAPI responses, builds a traceable accounting voucher, and saves it to the Kingdee test account set as a draft for manual review.

## Safety Boundary

- Kingdee form: `GL_VOUCHER`.
- Allowed ERP operations: authentication, required read-only query/view operations, and `Save`.
- Forbidden ERP operations: `Submit`, `Audit`, approval, posting, automatic deletion, and any equivalent status advancement.
- The configured ERP is a writable test account set.
- Fenbeitong access token is not required for P1, P2, P4, P5, P6, P7, P8, or P9 automated verification because fixed JSON, mock HTTP, and fail-fast source boundaries are the current source mode.
- Missing source fields, invalid amounts, missing mappings, unbalanced vouchers, ERP rejection, and uncertain ERP results must fail fast.
- Credentials and secret-bearing responses must not be committed.

## Preflight Rules

- Windows and PowerShell must read fixed JSON explicitly as UTF-8; default `Get-Content -Raw` corrupted non-BOM Chinese JSON during live smoke.
- ERP writes must use the Kingdee OpenAPI transport pattern already used by IntRuoyi, with the same configured write-permission gate.
- Mock success, page RPA, default success, silent retry, and any non-OpenAPI downgrade are forbidden.
- Before any further real Save, obtain one independently accepted tenant-valid `GL_VOUCHER` Save request body. Do not keep guessing field names, base-data serialization, or auxiliary-accounting structure.
- A real Save attempt must remain Save-only and must preserve the manual review boundary.

## Design Constraint Check

- Fallback, graceful degradation, or swallowed exception introduced: no.
- Root-cause posture: yes; P1/P2/P4/P5/P6/P7/P8/P9 are implemented and tested, while P3 remains blocked on the tenant-specific Save contract and real Fenbeitong pull verification remains blocked on the external access token.
- Temporary workaround or RPA path introduced: no.

## Milestones

- [x] P1 - Fixed reimbursement-detail JSON parsing and strict validation.
- [x] P2 - Kingdee `GL_VOUCHER` Save-only client boundary and forbidden-operation tests.
- [x] P4 - Fixed JSON voucher preview and gated, idempotent Save API.
- [x] P5 - Persistent idempotency, processing status, and ERP trace records.
- [x] P6 - Maintainable voucher mapping configuration and configured mock workflow.
- [ ] P3 - One authorized real test-ERP Save and read-back verification.
- [x] P7 - Mock fixed-JSON scheduled workflow and admin UI for pre-token development.
- [x] P8 - Fenbeitong OpenAPI read-client boundary for token-pending development.
- [x] P9 - Token-ready Fenbeitong reimbursement pull job wired to the Save-only voucher workflow.
- [x] P10 - Admin copy cleanup and token-ready configuration UI.
- [x] P11 - Controller permission alignment with menu SQL permissions.
- [x] P12 - Copy contract self-guard against garbled expected text.
- [x] P13 - Fenbeitong migration contract and replay-safety verification.
- [x] P14 - Fenbeitong access-token response masking and preservation.
- [x] P15 - External platform readiness inventory.

## Expected Verification

- BDD, RED, and GREEN evidence is recorded in `execution-log.md`.
- P1 tests prove valid fixed JSON is normalized and invalid input is rejected before ERP access.
- P2 tests prove no Submit, Audit, posting, or delete operation is exposed or invoked.
- P4 tests prove explicit mappings produce a balanced preview without ERP access and Save checks the write gate plus duplicate marker before one Save call.
- P5 tests prove processing claims, content hashes, terminal states, ERP identifiers, and source trace queries are persisted without automatic retry.
- P6 tests prove tenant-scoped long JSON configuration supports realistic mapping volume and configured fixed JSON reuses the same preview and Save workflow.
- P7 tests prove the mock scheduled job reuses the same configured Save-only workflow and stays paused until explicitly enabled.
- P8 tests prove Fenbeitong OpenAPI reads require an explicit access token, call only documented read endpoints, and surface auth rejection without mock success.
- P9 tests prove the scheduled Fenbeitong reimbursement pull uses documented list/detail reads, fails fast without token configuration, and delegates detail JSON to the existing Save-only voucher workflow.
- P10 tests prove user-visible Fenbeitong voucher copy is readable, token-ready configuration fields are exposed in the admin UI/API contract, and the ERP module still passes regression.
- P11 tests prove the controller uses the menu-seeded `query`, `config`, and `save` permissions instead of a hardcoded `super_admin` role gate.
- P12 tests prove the copy contract test source itself contains readable expected Chinese copy and no replacement-character corruption.
- P13 tests prove the Fenbeitong SQL migrations pass the release metadata policy gate in isolation, seed jobs paused, keep menu/package updates replay-safe, and contain readable copy.
- P14 tests prove admin configuration reads do not return the Fenbeitong `access-token`, saving a loaded config preserves the existing token when no new token is submitted, and real OpenAPI execution still uses the saved token.
- P15 proves Kingdee and Fenbeitong external prerequisites, credential ownership, environment status, approval gates, verification steps, blockers, and launch impact are explicit without storing secrets.
- P3 proves a real saved voucher can be queried back and remains unsubmitted, unaudited, and unposted.

## Current Status

blocked

## Current Phase

P3 / real Fenbeitong pull verification

## Current Blocker

- Runtime schema migrations were applied and the Fenbeitong process/config tables exist.
- The IntRuoyi external-write gate was confirmed enabled in the live smoke.
- Fixed UTF-8 JSON preview succeeded with total `228.00` and marker `FBT-BX-LIVE-20260711114908-79ebd613579e`.
- The live Save reached Kingdee, but Kingdee rejected the `GL_VOUCHER` request: account book, voucher word, and entry entity were still treated as missing.
- No `erpFid` or voucher number was returned. The local process record failed fast at `ERP_SAVE` with draft document status `Z`.
- Evidence: `runtime/live-save-smoke-20260711-114908.json`.
- No Submit, Audit, posting, approval, or delete operation was used.
- Added a read-only `GL_VOUCHER` business-info diagnostic endpoint to pull Kingdee voucher metadata without opening the Save gate or invoking Save.
- Targeted verification passed 19 tests covering the new read-only metadata client method, integration service method, and controller endpoint.
- Runtime read-only diagnostic succeeded through `/admin-api/erp/fenbeitong-voucher/erp-business-info` with response code `0`; evidence: `runtime/business-info-readonly-20260711-125337.json`.
- The diagnostic response confirms metadata keys `FAccountBookID`, `FVOUCHERGROUPID`, `FEntity`, and `FDetailID` are present in the tenant business object contract.
- Template View enrichment and canonical business-hash comparison were added so template-only Kingdee transport fields can be reused without changing the previewed voucher business content.
- Additional real Save probes using property-name keys and `IsVerifyBaseDataField=true` both returned the same Kingdee `1030101024` rejection, so those unsafe probes were reverted.
- Latest verification after reverting probes: targeted voucher tests passed 13 tests; full `yudao-module-erp` regression passed 126 tests.
- Latest evidence: `runtime/live-save-template-reuse-20260711-131409.json`, `runtime/live-save-property-key-fix-20260711-134945.json`, `runtime/live-save-verify-base-data-fix-20260711-135608.json`, `runtime/test-voucher-revert-after-failed-probes.log`, and `runtime/test-erp-module-after-revert-failed-probes.log`.
- Added mock scheduled workflow `fenbeitongVoucherMockSaveJob`, sync type `FENBEITONG_VOUCHER`, mock config fields, and paused job seed `sql/mysql/20260711_erp_fenbeitong_voucher_mock_job.sql` for access-token-prep development.
- Added Vue3 admin API/page files for mapping config, mock JSON preview/save, process trace, ERP read-only view, and business metadata diagnostics.
- Latest verification after mock job/UI: targeted backend tests passed 18 tests; full `yudao-module-erp` regression passed 130 tests.
- Added Fenbeitong OpenAPI read-client boundary for the documented reimbursement and business-bill read endpoints. It requires explicit `baseUrl` and `access-token`, sends JSON POST with `access-token`, exposes no Save/Submit/Audit/Delete methods, and fails fast on missing token or rejected auth.
- Latest verification after Fenbeitong OpenAPI boundary: focused client tests passed 4 tests; focused Fenbeitong voucher regression passed 22 tests; full `yudao-module-erp` regression passed 134 tests.
- Evidence: `runtime/test-erp-module-after-fenbeitong-openapi-client.log`.
- Added token-ready real Fenbeitong reimbursement pull job `fenbeitongVoucherPullJob`, sync type `FENBEITONG_REIMBURSEMENT_VOUCHER`, and paused scheduler seed `sql/mysql/20260711_erp_fenbeitong_voucher_pull_job.sql`.
- The pull job builds `/openapi/reimbursement/v1/list` requests from configured `apply_state`, page size, and runtime window; it then calls `/openapi/reimbursement/v2/detail` with each list item's reimbursement code and delegates the full detail JSON to the existing Save-only voucher workflow.
- Latest verification after the token-ready pull job: focused pull/config tests passed 9 tests; focused Fenbeitong voucher regression passed 26 tests; full `yudao-module-erp` regression passed 138 tests.
- Evidence: `runtime/test-fenbeitong-token-ready-pull-focused.log` and `runtime/test-erp-module-after-fenbeitong-pull-job.log`.
- Cleaned Fenbeitong voucher admin/API user-visible copy, added frontend fields for Fenbeitong OpenAPI base URL, `access-token`, reimbursement apply state, and page size, and added a static copy/config contract regression.
- Latest verification after copy/config UI cleanup: static copy contract passed 2 tests; full `yudao-module-erp` regression passed 138 tests.
- Evidence: `runtime/test-fenbeitong-copy-contract.log` and `runtime/test-erp-module-after-fenbeitong-copy-cleanup.log`.
- Aligned Fenbeitong voucher controller authorization with the menu SQL permissions: read/preview/trace/view use `erp:fenbeitong-voucher:query`, metadata/config save use `erp:fenbeitong-voucher:config`, and draft Save uses `erp:fenbeitong-voucher:save`.
- Latest verification after permission alignment: focused controller/config/pull regression passed 11 tests; static copy contract passed 2 tests; full `yudao-module-erp` regression passed 138 tests.
- Evidence: `runtime/test-erp-module-after-fenbeitong-permission-alignment.log` and `runtime/test-fenbeitong-copy-contract-after-permission-alignment.log`.
- Repaired the copy contract test itself after finding its expected Chinese copy literals had become garbled while still passing.
- Latest verification after copy-contract self-guard: static copy contract now passes 3 tests and includes a self-test for readable expected copy; source audit confirms no replacement character remains.
- Evidence: `runtime/test-fenbeitong-copy-contract-self-guard.log` and `bug-regression-evidence.md`.
- Added a Fenbeitong migration contract test and fixed migration metadata dependencies to use migration IDs instead of `.sql` filenames.
- Split tenant-package menu appends into one replay-safe update per menu ID so replay does not partially skip child permissions when parent `991200` already exists.
- Latest verification after migration contract: static Fenbeitong migration contract passed 6 tests.
- Tenant-package menu appends now cast the `JSON_ARRAY_APPEND` result back to `CHAR`, matching the existing `system_tenant_package.menu_ids` storage pattern.
- Evidence: `runtime/test-fenbeitong-migration-contract.log` and `database-schema-evidence.md`.
- Hardened Fenbeitong token handling: `getConfig()` now masks `fenbeitongAccessToken` in admin responses, `saveConfig()` preserves an existing token when the admin reloads and saves without entering a new token, and `buildOpenApiProperties()` uses an unmasked internal config load for real OpenAPI calls.
- Latest verification after token-security hardening: focused controller/config/pull regression passed 14 tests and the static copy contract passed 3 tests.
- Full ERP module regression after token-security hardening passed 141 tests.
- Evidence: `runtime/test-fenbeitong-token-security-focused.log`, `runtime/test-fenbeitong-copy-contract-after-token-security.log`, and `runtime/test-erp-module-after-token-security.log`.
- Added external platform readiness inventory at `docs/integrations/external-platform-readiness.md` covering Kingdee Cloud Galaxy OpenAPI and Fenbeitong OpenAPI environments, credentials, domains, approvals, verification, blockers, and launch impact.
- Latest external readiness verification passed the readiness validator, validator self-test, readiness-doc secret scan, and readiness-doc diff check.
- Task-owned `git diff --check` passed; repo-wide `git diff --check` is still blocked by unrelated pre-existing MES conflict markers outside this Fenbeitong task scope.
- No further real Save should run until a Kingdee WebAPI console export, ERP administrator, or vendor engineer supplies one accepted tenant-valid `GL_VOUCHER` Save body for this account set.
- Real Fenbeitong API pull execution should remain disabled until the requested Fenbeitong `access-token` is issued and configured.
