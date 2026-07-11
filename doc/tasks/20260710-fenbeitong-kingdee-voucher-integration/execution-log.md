# Execution Log

## P1

BDD: Fixed reimbursement detail JSON is normalized strictly -> Given a successful fixed JSON response matching Fenbeitong reimbursement-detail V2 with valid identity, user, department, currency, expense, attribution, invoice-tax, and total data; When the parser validates and normalizes it; Then it produces one traceable source document without calling ERP

Status: completed

RED: `mvn -pl yudao-module-erp -Dtest=FenbeitongFixedJsonParserTest test` -> FAIL, test compilation cannot find `FenbeitongFixedJsonParser`, confirming the fixed JSON parser and normalized source model are not implemented.

RED: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -Dtest=FenbeitongFixedJsonParserTest -DforkCount=0 test` -> FAIL, 2 expected assertion failures proved fractional `expense_number` values were truncated and negative `payment_amount` values were accepted.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -Dtest=FenbeitongFixedJsonParserTest -DforkCount=0 test` -> PASS, 10 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 96 tests, 0 failures, 0 errors, 0 skipped.

Review: source scan of `service/finance/fenbeitong` found no Kingdee form, Save, Submit, Audit, posting, or delete integration reference. P1 remains an ERP-independent source contract.

## P2

BDD: Kingdee voucher integration is Save-only -> Given a valid mapped voucher and enabled ERP write switch; When the voucher client sends it to Kingdee; Then it uses `GL_VOUCHER` Save and cannot invoke Submit, Audit, posting, or delete

Status: completed

RED: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -Dtest=ErpKingdeeVoucherClientImplTest -DforkCount=0 test` -> FAIL, test compilation could not find the voucher client, Save/View results, or voucher error classifications.

RED: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -Dtest=ErpKingdeeVoucherClientImplTest -DforkCount=0 test` -> FAIL, the independent main-thread review added the required read-only query contract and compilation proved it was missing.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -Dtest=ErpKingdeeVoucherClientImplTest -DforkCount=0 test` -> PASS, 7 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 103 tests, 0 failures, 0 errors, 0 skipped.

Review: the client forces `GL_VOUCHER`, exposes only query, view, and Save, requires a real Save success entity with both ID and number, distinguishes explicit rejection, invalid response, and post-dispatch result unknown, and performs no automatic retry. Source and architecture scans found no Submit, Audit, posting, or delete operation in the voucher package.

## P3

BDD: Real test voucher remains saved for manual review -> Given the tenant-valid GL voucher contract and authorized test account set; When one unique voucher is saved and queried back; Then its content matches and it remains unsubmitted, unaudited, and unposted

Status: blocked by tenant-specific Save serialization and finance mapping

BLOCKER: experience-preflight -> The writable test account, authentication, external-write switch, account book `011`, voucher word, accounts, currency, metadata keys, and a valid template voucher were previously confirmed. Three controlled Save requests were explicitly rejected and exact-marker queries proved that no residual voucher was created. No further Save is permitted until one accepted tenant-specific `GL_VOUCHER` request body is independently confirmed.

Read-only evidence: the prior smoke-test task confirmed `FAccountBookID`, `FVOUCHERGROUPID`, `FVOUCHERGROUPNO`, `FDocumentStatus`, `FEntity`, account/currency/exchange-rate references, and `FDetailID` as the unresolved serialization boundary.

Read-only browser check: the official Kingdee OpenAPI page redirected to the Kingdee cloud-account authorization login page. No credentials were entered, no form was submitted, and no ERP write operation was called.

Required unblock input: sign in to the official Kingdee documentation/test console in the current Chrome window and provide or export one successful `GL_VOUCHER` Save request example for this tenant, or obtain the same payload from the ERP/vendor administrator. The example must include the accepted reference format for the header, `FEntity`, base data, and `FDetailID`.

### Contract Unblocked

BDD: Official and tenant-specific voucher payload is constructed strictly -> Given the official `GL_VOUCHER` Save example, tenant `QueryBusinessInfo` metadata, and the known-valid template voucher; When the payload factory builds a saved-draft voucher; Then it uses the official Save flags, `FNumber` references, all 22 tenant auxiliary-accounting keys, balanced debit/credit lines, and document status `Z`

Read-only documentation evidence: the authenticated Kingdee OpenAPI page exposed the full `GL_VOUCHER` Save request example. The accepted top-level contract includes `IsVerifyBaseDataField="false"`, `NumberSearch="true"`, `Model`, `FEntity`, and `FDetailID` reference objects.

Read-only tenant metadata evidence: `QueryBusinessInfo` returned 22 Save keys under `FDetailID`, including `FDETAILID__FFLEX5` for department and `FDETAILID__FF100009` for bank account.

Read-only template evidence: voucher `779869` confirmed account book `011`, voucher word `PZZ8`, currency `PRE001`, exchange-rate type `HLTX01_SYS`, expense account `6601.07`, bank account `1002.01`, department `BM000330`, and bank account number `31050179420000002440`. Its status was `A`, so that status is explicitly not copied; the new draft contract requires `FDocumentStatus="Z"`.

RED: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -Dtest=ErpKingdeeVoucherSavePayloadFactoryTest -DforkCount=0 test` -> FAIL, the payload factory did not exist.

RED: the same targeted command -> FAIL, the initial generic contract rejected tenant field `FDETAILID__FF100009`, proving the tenant metadata had not yet been encoded.

GREEN: the same targeted command -> PASS, 3 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp "-Dtest=ErpKingdeeVoucherClientImplTest,ErpKingdeeVoucherSavePayloadFactoryTest" -DforkCount=0 test` -> PASS, 10 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 106 tests, 0 failures, 0 errors, 0 skipped.

BLOCKER: experience-preflight -> The authenticated Kingdee connection, exact contract, account book, voucher word, accounts, currency, exchange-rate type, tenant auxiliary dimensions, unique-marker strategy, one-Save budget, and forbidden operations are confirmed. However, the IntRuoyi external-write permission endpoint currently returns `401 账号未登录`; the browser's admin token is expired. No real Save was attempted, and no new voucher was created.

## P4

BDD: Fixed Fenbeitong JSON can be previewed as a mapped voucher -> Given explicit currency, expense-category, tax, credit-account, and auxiliary-dimension mappings; When an administrator previews fixed reimbursement JSON; Then the service produces a balanced `GL_VOUCHER` Save payload without calling ERP

BDD: Fixed Fenbeitong JSON save is gated and idempotent -> Given a valid preview mapping and an enabled external-write gate; When an administrator requests Save; Then the service checks the gate, queries Kingdee for the deterministic reimbursement marker, rejects duplicates, and invokes only `GL_VOUCHER` Save

BDD: Missing finance mapping fails before ERP -> Given a source expense category or currency without an explicit ERP mapping; When preview or Save is requested; Then processing fails with a mapping error and performs no ERP operation

Status: completed

RED: `mvn -pl yudao-module-erp -Dtest=FenbeitongVoucherIntegrationServiceImplTest -DforkCount=0 test` -> FAIL, test compilation could not find `FenbeitongVoucherProcessCommand`, proving the mapped preview and gated-save orchestration did not exist.

GREEN: `mvn -pl yudao-module-erp -Dtest=FenbeitongVoucherIntegrationServiceImplTest -DforkCount=0 test` -> PASS, 4 tests, 0 failures, 0 errors, 0 skipped.

RED: `mvn -pl yudao-module-erp -Dtest=FenbeitongVoucherControllerTest -DforkCount=0 test` -> FAIL, test compilation could not find the request contract or controller package.

GREEN: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherControllerTest,FenbeitongVoucherIntegrationServiceImplTest' -DforkCount=0 test` -> PASS, 6 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 112 tests, 0 failures, 0 errors, 0 skipped.

Review: preview requires explicit source-to-ERP mappings and performs no ERP access. Save builds the same preview, checks `assertExternalWriteEnabled()`, queries the deterministic reimbursement marker, rejects duplicates, and calls Save once. Both admin endpoints require `super_admin`. Source scan found no Submit, Audit, UnAudit, posting, or delete operation.

BLOCKER: the automated P4 implementation is approved, but P3 real Save/read-back remains blocked until a fresh authenticated IntRuoyi admin session confirms the external-write permission gate. No real Save was attempted.

## P5

BDD: First processing claim is persisted before ERP access -> Given valid fixed JSON and no local idempotency record; When Save processing begins; Then the system persists a processing claim before duplicate query or Save and records the real ERP result afterward

BDD: Same source and same content is idempotent -> Given a saved local record with the same idempotency key and content hash; When the same source is processed again; Then the existing ERP identifiers are returned without any ERP access

BDD: Same source with changed content is rejected -> Given a local record for the same source identity; When a different normalized voucher content hash arrives; Then the system records an idempotency conflict and does not access ERP

BDD: Unknown ERP result blocks automatic retry -> Given a local record whose ERP Save result is unknown; When the same source is processed again; Then processing fails fast and does not call Save again

BDD: Processing state is traceable by source ID -> Given a processed reimbursement source ID; When an integration administrator queries its processing record; Then the system returns the idempotency key, content hash, stage, status, ERP identifiers, and redacted error without exposing voucher payload

Status: completed

RED: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherIntegrationServiceImplTest,ErpFenbeitongVoucherProcessMapperTest' -DforkCount=0 test` -> FAIL, compilation could not find the persistent process record and mapper required by the new idempotency scenarios.

GREEN: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherControllerTest,FenbeitongVoucherIntegrationServiceImplTest,ErpFenbeitongVoucherProcessMapperTest' -DforkCount=0 test` -> PASS, 13 tests, 0 failures, 0 errors, 0 skipped.

Review: the local claim is inserted before remote duplicate query or Save. Same-key/same-hash requests return the saved ERP identifiers without ERP access; changed content conflicts; processing, failed, and result-unknown states block automatic retry. The trace endpoint excludes the stored voucher payload.

## P6

BDD: Voucher finance mappings are stored explicitly -> Given a super administrator supplies a complete voucher configuration; When the configuration is saved; Then it is stored as tenant-scoped long JSON and can rebuild the same process command without hardcoded accounts

BDD: Missing voucher configuration fails fast -> Given no saved voucher configuration; When configured preview or Save is requested; Then processing fails before parsing source data or accessing ERP

BDD: Configured fixed JSON uses the same core workflow -> Given valid saved configuration and fixed Fenbeitong JSON; When configured preview or Save is requested; Then the controller delegates to the existing preview and persistent idempotent Save services without a separate voucher implementation

Status: completed

RED: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherControllerTest' -DforkCount=0 test` -> FAIL, compilation could not find the configuration request contracts or configuration service.

GREEN: the same targeted command -> PASS, 5 tests, 0 failures, 0 errors, 0 skipped.

RED: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherConfigServiceImplTest,ErpFenbeitongVoucherConfigMapperTest' -DforkCount=0 test` -> FAIL, compilation could not find the dedicated long JSON configuration record and mapper required to exceed the 500-character `infra_config.value` limit.

GREEN: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherConfigServiceImplTest,ErpFenbeitongVoucherConfigMapperTest,FenbeitongVoucherControllerTest' -DforkCount=0 test` -> PASS, 6 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 123 tests, 0 failures, 0 errors, 0 skipped.

Review: mapping configuration is validated without defaults, requires explicit non-empty map keys and values, requires a positive exchange rate, and requires a tax account when deductible tax splitting is enabled. A dedicated tenant-scoped `longtext` table avoids the system parameter table's 500-character limit. Configured preview and Save delegate to the existing core workflow, and the production-package forbidden-operation scan passes.

## P3 Live Save Recheck - 2026-07-11 11:49 CST

BDD: Real ERP Save rejection is traceable and does not claim success -> Given runtime migrations are applied, the external-write gate is enabled, and fixed Fenbeitong JSON previews as a balanced voucher; When Kingdee rejects the real `GL_VOUCHER` Save request; Then the process record is failed at `ERP_SAVE`, no ERP identifiers are returned, and no forbidden operation is invoked.

RED: `runtime/live-save-smoke-20260711-114908.json` -> FAIL, Kingdee rejected the real Save with business code `1030101024`: account book, voucher word, and entry entity were treated as missing. Preview succeeded with total `228.00`, marker `FBT-BX-LIVE-20260711114908-79ebd613579e`, and external write enabled. No `erpFid` or voucher number was returned; the process record failed at `ERP_SAVE` with draft document status `Z`.

GREEN: `mvn -pl yudao-module-erp '-Dtest=ErpKingdeeVoucherSavePayloadFactoryTest,FenbeitongVoucherIntegrationServiceImplTest,FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherControllerTest' -DforkCount=0 test` -> PASS, 17 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 124 tests, 0 failures, 0 errors, 0 skipped.

BLOCKER: P3 remains blocked by tenant-specific `GL_VOUCHER` Save serialization. Runtime schema and write gate are no longer the blocker. No further real Save should run until one accepted tenant-valid Save request body is exported from Kingdee WebAPI console or supplied by ERP/vendor support. Save-only boundary remains intact: no Submit, Audit, posting, approval, or delete operation was used.

## P3 Read-Only Metadata Diagnostic - 2026-07-11 12:45 CST

BDD: Voucher metadata can be queried without ERP write access -> Given the Kingdee test configuration is available; When an administrator requests the `GL_VOUCHER` business metadata diagnostic; Then the system authenticates, calls only `QueryBusinessInfo`, returns the raw read-only metadata response, does not call Save, and does not require the external-write gate.

RED: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp '-Dtest=ErpKingdeeVoucherClientImplTest,FenbeitongVoucherIntegrationServiceImplTest,FenbeitongVoucherControllerTest' -DforkCount=0 test` -> FAIL, test compilation could not find `queryVoucherBusinessInfo`, `queryErpVoucherBusinessInfo`, or the `/erp-business-info` controller endpoint.

GREEN: same targeted command -> PASS, 19 tests, 0 failures, 0 errors, 0 skipped.

Runtime verification: `GET /admin-api/erp/fenbeitong-voucher/erp-business-info` on local port `48083` -> PASS, response code `0`, evidence file `runtime/business-info-readonly-20260711-125337.json`, summary file `runtime/business-info-readonly-20260711-125337-summary.txt`.

Metadata result: tenant `QueryBusinessInfo` confirms header keys `FAccountBookID`, `FVOUCHERGROUPID`, `FVOUCHERGROUPNO`, and `FDocumentStatus`; entry entity key `FEntity`; entry keys `FACCOUNTID`, `FDetailID`, `FCURRENCYID`, `FEXCHANGERATETYPE`, `FEXCHANGERATE`, `FAMOUNTFOR`, `FDEBIT`, `FCREDIT`, and `FDC`. The `FDetailID` flex metadata confirms `FDETAILID__FFLEX5` is department and `FDETAILID__FF100009` is bank account.

Review: added `/admin-api/erp/fenbeitong-voucher/erp-business-info`, which is read-only and guarded by `super_admin`. The integration service uses `getEffectiveProperties()` but deliberately does not call `assertExternalWriteEnabled()`. The voucher client calls `DynamicFormService.QueryBusinessInfo` with forced form id `GL_VOUCHER`; the client interface remains free of Submit, Audit, posting, approval, and delete methods.

BLOCKER: this diagnostic improves root-cause inspection but does not satisfy P3. Real Save/read-back remains blocked until an accepted tenant-valid `GL_VOUCHER` Save body is exported or supplied.

## P3 Template Payload Follow-up - 2026-07-11 14:10 CST

BDD: Template-enriched Save payload preserves business claim -> Given a previewed fixed Fenbeitong voucher and a Kingdee template View model; When Save payload is built from the template; Then account, date, voucher word, entry, debit, credit, auxiliary-accounting, and source marker business fields remain identical to the preview while template-only transport fields are allowed.

RED: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherIntegrationServiceImplTest,ErpKingdeeVoucherSavePayloadFactoryTest' -DforkCount=0 test` -> FAIL, template-adjusted Save payload differed from the persisted processing claim.

GREEN: same targeted command -> PASS, 13 tests, 0 failures, 0 errors, 0 skipped.

Runtime verification: `runtime/live-save-template-reuse-20260711-131409.json` -> FAIL at real Kingdee Save. The code successfully reused a template voucher View model and preserved the canonical business payload hash, but Kingdee still returned business code `1030101024`: account book, voucher word, and entry entity were treated as missing.

Probe: property-name payload using `AccountBookID`, `VOUCHERGROUPID`, and `GL_VOUCHERENTRY` -> FAIL, evidence `runtime/live-save-property-key-fix-20260711-134945.json`, same Kingdee business code `1030101024`.

Probe: `IsVerifyBaseDataField=true` with the property-name payload -> FAIL, evidence `runtime/live-save-verify-base-data-fix-20260711-135608.json`, same Kingdee business code `1030101024`.

Decision: the unsafe probe changes were reverted. The production code remains on the documented and tenant-metadata-confirmed contract: `FAccountBookID`, `FVOUCHERGROUPID`, `FEntity`, `FDetailID`, and `IsVerifyBaseDataField=false`, while retaining template View enrichment and canonical business-hash comparison.

GREEN: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherIntegrationServiceImplTest,ErpKingdeeVoucherSavePayloadFactoryTest' -DforkCount=0 test` -> PASS, 13 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-voucher-revert-after-failed-probes.log`.

GREEN: `mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 126 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-erp-module-after-revert-failed-probes.log`.

BLOCKER: P3 remains blocked on one accepted tenant-valid `GL_VOUCHER` Save request body. No further real Save attempts should be made until the ERP administrator, Kingdee WebAPI console, or vendor support provides an accepted request for this account set. Save-only boundary remains intact: no Submit, Audit, posting, approval, or delete operation was used.

## Mock Scheduled Workflow and Admin UI - 2026-07-11 14:20 CST

BDD: Configured mock fixed JSON can be saved by a scheduled job -> Given saved voucher mapping configuration, mock Fenbeitong fixed JSON, mock voucher date, year, and period; When `fenbeitongVoucherMockSaveJob` executes; Then it runs through the shared sync runtime with sync type `FENBEITONG_VOUCHER`, builds the same configured command, and calls the existing Save-only voucher workflow.

BDD: Missing mock source fails before ERP access -> Given mapping configuration without mock fixed JSON or mock period fields; When the mock job builds its command; Then configuration validation fails and no ERP client call is made.

BDD: Admin UI supports mock configuration and manual Save-only testing -> Given a super administrator opens the Fenbeitong voucher page; When configuration, fixed JSON, preview, save, trace, ERP read-only view, or metadata actions are used; Then the UI calls the existing backend contracts, shows loading/result/error state surfaces, and explicitly confirms that Save only creates a draft for manual review.

RED: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherMockSaveJobTest' -DforkCount=0 test` -> FAIL, test compilation could not find `buildMockCommand`, `FENBEITONG_VOUCHER`, mock config fields, or `FenbeitongVoucherMockSaveJob`.

GREEN: same targeted command -> PASS, 7 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherMockSaveJobTest,FenbeitongVoucherControllerTest,FenbeitongVoucherIntegrationServiceImplTest' -DforkCount=0 test` -> PASS, 18 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 130 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-erp-module-after-mock-job-and-ui.log`.

Verification: Added paused SQL seed `sql/mysql/20260711_erp_fenbeitong_voucher_mock_job.sql` for handler `fenbeitongVoucherMockSaveJob`; it must be enabled only after mapping, mock JSON, and the external-write switch are confirmed.

Verification: Added admin UI files under `yudao-ui/yudao-ui-admin-vue3/src/api/erp/finance/fenbeitong-voucher` and `yudao-ui/yudao-ui-admin-vue3/src/views/erp/finance/fenbeitong-voucher`; this subtree has no local `package.json`, so frontend verification is static contract inspection plus backend API regression rather than a runnable frontend build in this workspace.

BLOCKER: P3 real ERP Save/read-back remains blocked on one accepted tenant-valid `GL_VOUCHER` Save request body. The mock job and UI improve system completeness but do not prove real Kingdee Save success.

## Fenbeitong OpenAPI Read Boundary - 2026-07-11 14:29 CST

BDD: Fenbeitong reads require an explicit access token -> Given Fenbeitong OpenAPI base URL but no `access-token`; When reimbursement detail is queried; Then the client fails before HTTP and does not use fixed JSON or default success.

BDD: Fenbeitong reimbursement list posts to the documented endpoint -> Given Fenbeitong OpenAPI base URL, access token, and list payload; When reimbursement list is queried; Then the client sends JSON POST to `/openapi/reimbursement/v1/list` with `access-token` and returns the real JSON response.

BDD: Fenbeitong auth rejection is surfaced -> Given Fenbeitong returns a token/auth error; When reimbursement detail is queried; Then the client raises a Fenbeitong auth failure and does not hide the downstream rejection.

BDD: Fenbeitong client exposes read endpoints only -> Given the source integration boundary; When the interface is inspected; Then it exposes only business-bill list/detail and reimbursement list/detail reads, with no Save, Submit, Audit, or Delete method.

RED: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp '-Dtest=FenbeitongOpenApiClientImplTest' -DforkCount=0 test` -> FAIL, compilation could not find `FenbeitongOpenApiProperties`, proving the OpenAPI source boundary had not been implemented.

GREEN: same targeted command -> PASS, 4 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp '-Dtest=FenbeitongOpenApiClientImplTest,FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherMockSaveJobTest,FenbeitongVoucherIntegrationServiceImplTest,FenbeitongVoucherControllerTest' -DforkCount=0 test` -> PASS, 22 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 134 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-erp-module-after-fenbeitong-openapi-client.log`.

Review: `FenbeitongOpenApiClient` is read-only and covers only the documented endpoints `/openapi/bill/business/v1/list`, `/openapi/bill/business/v1/detail`, `/openapi/reimbursement/v1/list`, and `/openapi/reimbursement/v2/detail`. It validates `baseUrl` and `access-token`, posts JSON with the `access-token` header, rejects missing/invalid JSON response bodies, and maps token/auth rejection to a distinct error. No fallback to fixed JSON or mock success is introduced.

BLOCKER: real Fenbeitong pulling remains blocked until the requested Fenbeitong `access-token` is issued. This does not block fixed-JSON/mock development or ERP-side Save-only workflow testing.

## Fenbeitong Token-Ready Reimbursement Pull Job - 2026-07-11 14:47 CST

BDD: Token-ready reimbursement pull uses documented Fenbeitong reads -> Given saved Fenbeitong OpenAPI configuration, voucher mapping configuration, and a runtime sync window; When `fenbeitongVoucherPullJob` executes; Then it posts a reimbursement list request to `/openapi/reimbursement/v1/list`, reads each reimbursement detail from `/openapi/reimbursement/v2/detail`, and does not use fixed JSON or mock success.

BDD: Reimbursement detail delegates to existing voucher workflow -> Given a Fenbeitong reimbursement detail response; When the pull job processes the detail; Then it serializes the detail JSON, builds the configured voucher command, and calls the existing persistent Save-only voucher workflow.

BDD: Missing Fenbeitong token blocks real pull before HTTP -> Given Fenbeitong OpenAPI configuration without `access-token`; When the pull job starts; Then configuration validation raises `FENBEITONG_SOURCE_TOKEN_MISSING` before any source HTTP request or ERP access.

BDD: Pull job remains disabled until explicitly enabled -> Given the SQL scheduler seed is applied; When no operator enables the job; Then no automatic Fenbeitong pull or ERP write is scheduled.

RED: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherPullJobTest' -DforkCount=0 test` -> FAIL, compilation could not find the token-ready pull job, OpenAPI configuration builder, list request builder, sync type, or pull-job tests.

GREEN: same targeted command -> PASS, 9 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp '-Dtest=FenbeitongOpenApiClientImplTest,FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherPullJobTest,FenbeitongVoucherMockSaveJobTest,FenbeitongVoucherIntegrationServiceImplTest,FenbeitongVoucherControllerTest' -DforkCount=0 test` -> PASS, 26 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-fenbeitong-token-ready-pull-focused.log`.

GREEN: `$env:MAVEN_OPTS='-Xms64m -Xmx384m -XX:MaxMetaspaceSize=256m -XX:+UseSerialGC'; mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 138 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-erp-module-after-fenbeitong-pull-job.log`.

Review: `FenbeitongVoucherPullJob` runs through `ErpKingdeeSyncRuntimeService` as `FENBEITONG_REIMBURSEMENT_VOUCHER`, trigger `AUTO`. It builds list requests from configured `apply_state`, page size, and the runtime window, requires explicit `fenbeitongBaseUrl` and `fenbeitongAccessToken`, calls reimbursement detail using the list item `id` as `reimb_code`, and delegates voucher creation to `FenbeitongVoucherConfigService.buildCommand()` plus `FenbeitongVoucherIntegrationService.saveFixedJson()`. The job adds no Submit, Audit, posting, approval, delete, or mock-success path.

Verification: Added paused SQL seed `sql/mysql/20260711_erp_fenbeitong_voucher_pull_job.sql` for handler `fenbeitongVoucherPullJob`; it must stay disabled until Fenbeitong token, mapping configuration, idempotency expectations, and the ERP external-write switch are confirmed.

BLOCKER: real Fenbeitong pull verification remains blocked until the requested Fenbeitong `access-token` is issued. P3 real Kingdee Save/read-back remains separately blocked until an accepted tenant-valid `GL_VOUCHER` Save body is supplied or exported.

## Admin Copy and Token-Ready Configuration UI - 2026-07-11 15:06 CST

BDD: Fenbeitong voucher admin copy is readable -> Given the Fenbeitong voucher controller, configuration validation, API typing, and Vue page are task-owned user-facing surfaces; When they are scanned for known mojibake markers; Then no garbled copy is present in those files.

BDD: Token-ready pull configuration is visible to administrators -> Given the token-ready pull job requires Fenbeitong base URL, `access-token`, reimbursement apply state, and page size; When the admin API typing and Vue page are inspected; Then all four fields are exposed and the page warns that real pulling remains paused until token configuration is complete.

BDD: Save-only wording remains explicit -> Given an administrator manually tests fixed JSON Save; When the confirmation dialog is shown; Then it states that only a draft voucher is saved to the Kingdee test account set and finance review remains manual.

RED: `python -m pytest script/tests/test_fenbeitong_voucher_copy_contract.py -q` -> FAIL, the frontend API contract did not expose `fenbeitongBaseUrl`, `fenbeitongAccessToken`, `fenbeitongReimbursementApplyState`, or `fenbeitongReimbursementPageSize`, and the admin page still contained garbled user-facing copy.

GREEN: `python -m pytest script/tests/test_fenbeitong_voucher_copy_contract.py -q` -> PASS, 2 tests, 0 failures. Evidence: `runtime/test-fenbeitong-copy-contract.log`.

GREEN: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherControllerTest,FenbeitongVoucherPullJobTest' -DforkCount=0 test` -> PASS, 11 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 138 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-erp-module-after-fenbeitong-copy-cleanup.log`.

Verification: Task-owned `git diff --check` over Fenbeitong controller, config service, API/page files, copy contract test, and config service test passed.

BLOCKER: repo-wide `git diff --check` remains blocked by unrelated conflict markers in MES files and MES docs outside this Fenbeitong task scope. Fenbeitong-specific formatting and copy checks passed.

## Controller Permission Alignment - 2026-07-11 15:18 CST

BDD: Menu-seeded permissions control the Fenbeitong voucher page -> Given the SQL menu seed creates `erp:fenbeitong-voucher:query`, `erp:fenbeitong-voucher:config`, and `erp:fenbeitong-voucher:save`; When the controller endpoints are inspected; Then read/preview/trace/view endpoints require `query`, metadata and configuration writes require `config`, and draft Save endpoints require `save`.

BDD: Save-only permission does not widen ERP operations -> Given a user has the `erp:fenbeitong-voucher:save` permission; When fixed JSON Save is requested; Then the endpoint can only call the existing draft `GL_VOUCHER` Save workflow and still exposes no Submit, Audit, posting, approval, or delete operation.

RED: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherControllerTest' -DforkCount=0 test` -> FAIL, the controller test expected the menu-seeded permissions but the controller still used `@ss.hasRole('super_admin')`.

GREEN: same targeted command -> PASS, 2 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherControllerTest,FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherPullJobTest' -DforkCount=0 test` -> PASS, 11 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 138 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-erp-module-after-fenbeitong-permission-alignment.log`.

GREEN: `python -m pytest script/tests/test_fenbeitong_voucher_copy_contract.py -q` -> PASS, 2 tests, 0 failures. Evidence: `runtime/test-fenbeitong-copy-contract-after-permission-alignment.log`.

Verification: Task-owned `git diff --check` over the Fenbeitong controller, controller test, admin API/page, and copy contract test passed.

Review: The controller authorization now matches the menu migration `sql/mysql/20260711_erp_fenbeitong_voucher_menu.sql`, so authorized finance/admin roles can use the page without requiring a hardcoded super-admin role. The Save-only boundary remains unchanged.

BLOCKER: P3 real ERP Save/read-back remains blocked on one accepted tenant-valid `GL_VOUCHER` Save request body. Real Fenbeitong pull verification remains blocked until the requested Fenbeitong `access-token` is issued.

## External Platform Readiness Inventory - 2026-07-11 15:55 CST

BDD: External platform blockers are explicit -> Given the integration depends on Kingdee Cloud Galaxy OpenAPI and Fenbeitong OpenAPI; When readiness evidence is reviewed; Then each platform lists environment status, credential ownership, approval gates, verification steps, blockers, and launch impact without storing secret values.

BDD: Real integration cannot be launched from mock evidence -> Given fixed JSON and mock jobs are approved only for pre-token development; When external readiness is assessed; Then Kingdee P3 Save/read-back and real Fenbeitong pull remain blocked until vendor/account prerequisites are supplied and verified.

BDD: Readiness evidence is machine-checkable -> Given the external readiness evidence file; When the validator runs; Then all required sections are present.

RED: readiness inventory audit -> FAIL, no project-level external platform readiness document existed for this Fenbeitong/Kingdee integration.

GREEN: `python C:\Users\BJB110\.codex\skills\external-platform-integration-readiness\scripts\validate_external_platform_integration.py --evidence docs\integrations\external-platform-readiness.md` -> PASS.

GREEN: `python C:\Users\BJB110\.codex\skills\external-platform-integration-readiness\scripts\validate_external_platform_integration.py --self-test` -> PASS.

GREEN: readiness-doc secret scan -> PASS, no raw token test literal or token-shaped `fenbeitongAccessToken` JSON value was found in `docs/integrations/external-platform-readiness.md`.

GREEN: `git diff --check -- docs/integrations/external-platform-readiness.md` -> PASS.

Review: The readiness document makes the remaining non-code prerequisites explicit and prevents treating mock/fixed-JSON evidence as production readiness. It adds no runtime behavior, fallback path, credential value, scheduler enablement, Submit, Audit, posting, approval, or delete behavior.

BLOCKER: P3 real ERP Save/read-back remains blocked on one accepted tenant-valid `GL_VOUCHER` Save request body. Real Fenbeitong pull verification remains blocked until the requested Fenbeitong `access-token` is issued.

## Copy Contract Self-Guard - 2026-07-11 15:23 CST

BDD: Copy contract test source remains readable -> Given the static copy contract protects Fenbeitong voucher Chinese UI/API copy; When the test file itself is inspected; Then its expected-copy literals are readable Chinese and contain no Unicode replacement character.

BDD: Copy contract still protects the admin UI -> Given the Fenbeitong voucher frontend API and Vue page; When the copy contract runs; Then token-ready source fields are present and the admin page contains readable Save-only Chinese copy.

RED: inline source audit over `script/tests/test_fenbeitong_voucher_copy_contract.py` -> FAIL, the test source contained a Unicode replacement character and the expected-copy literals were garbled even though the previous test command could still pass.

GREEN: `python -m pytest script/tests/test_fenbeitong_voucher_copy_contract.py -q` -> PASS, 3 tests, 0 failures. Evidence: `runtime/test-fenbeitong-copy-contract-self-guard.log`.

GREEN: inline source audit -> PASS, `COPY_CONTRACT_SELF_GUARD_OK`; expected readable copy literals are present and no replacement character remains.

Verification: `git diff --check -- script/tests/test_fenbeitong_voucher_copy_contract.py doc/tasks/20260710-fenbeitong-kingdee-voucher-integration` passed after the fix.

Review: The static test now guards both the production copy and its own expected Chinese literals, reducing the chance of a false positive if a future encoding issue corrupts the regression test.

BLOCKER: P3 real ERP Save/read-back and real Fenbeitong pull verification remain blocked by the same external prerequisites.

## Fenbeitong Migration Contract - 2026-07-11 15:31 CST

BDD: Fenbeitong migrations pass release metadata policy -> Given only the Fenbeitong voucher SQL migrations; When the release migration policy gate runs; Then metadata dependencies resolve by migration ID and the policy report passes.

BDD: Fenbeitong jobs remain paused until explicit enablement -> Given the mock and real pull scheduler seeds; When the SQL is inspected; Then both jobs are created with status `2`, zero retry count, zero retry interval, and zero monitor timeout.

BDD: Menu package updates are replay-safe by permission -> Given tenant packages already contain the parent menu ID but not every child permission; When the menu migration is replayed; Then each Fenbeitong menu ID is appended through an independent `NOT JSON_CONTAINS` guard.

RED: `python -m pytest script/tests/test_fenbeitong_voucher_migration_contract.py -q` -> FAIL, release metadata dependencies used `.sql` filenames instead of migration IDs, and tenant-package JSON update checked only menu `991200` while appending all four IDs together.

GREEN: same command -> PASS, 6 tests, 0 failures. Evidence: `runtime/test-fenbeitong-migration-contract.log`.

Verification: The Fenbeitong migration contract checks schema tables/indexes, paused scheduler seeds, migration metadata types, menu permissions, replay-safe tenant-package updates, `CHAR` casting for `menu_ids`, readable SQL copy, and isolated release policy-gate compliance.

Review: SQL changes are non-destructive and limited to metadata/seed safety. The two scheduler rows remain paused and do not enable automatic Fenbeitong pull or ERP write.

BLOCKER: Full repo migration policy gate is still blocked by unrelated `20260711_mes_batch_record_cell_link_rule.sql` missing release metadata outside this Fenbeitong task scope.

## Fenbeitong Token Security Hardening - 2026-07-11 15:45 CST

BDD: Admin config read masks Fenbeitong token -> Given a saved Fenbeitong OpenAPI configuration contains an `access-token`; When the admin configuration endpoint loads the configuration through `getConfig()`; Then the response keeps non-secret fields but does not return the raw token.

BDD: Config save preserves existing token when omitted -> Given the admin page reloads a masked configuration and the user saves without entering a new token; When `saveConfig()` persists the request; Then the existing saved Fenbeitong `access-token` is retained instead of being cleared.

BDD: Real Fenbeitong pull still uses the stored token -> Given the token is saved in the backend configuration; When `buildOpenApiProperties()` prepares a real Fenbeitong OpenAPI call; Then it reads the unmasked stored token internally and still fails fast if the stored token is absent.

RED: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherConfigServiceImplTest' -DforkCount=0 test` -> FAIL, `getConfig()` returned a raw test token to the admin response and `saveConfig()` overwrote the saved token with an empty value after a masked reload.

GREEN: same targeted command -> PASS, 10 tests, 0 failures, 0 errors, 0 skipped.

GREEN: `mvn -pl yudao-module-erp '-Dtest=FenbeitongVoucherConfigServiceImplTest,FenbeitongVoucherControllerTest,FenbeitongVoucherPullJobTest' -DforkCount=0 test` -> PASS, 14 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-fenbeitong-token-security-focused.log`.

GREEN: `python -m pytest script/tests/test_fenbeitong_voucher_copy_contract.py -q` -> PASS, 3 tests, 0 failures. Evidence: `runtime/test-fenbeitong-copy-contract-after-token-security.log`.

GREEN: `mvn -pl yudao-module-erp -DforkCount=0 test` -> PASS, 141 tests, 0 failures, 0 errors, 0 skipped. Evidence: `runtime/test-erp-module-after-token-security.log`.

Review: The admin configuration API no longer exposes the source-system secret, but the real pull path still uses the saved token through an internal unmasked load. This change adds no fallback, mock success, ERP status advancement, Submit, Audit, posting, approval, or delete behavior.

BLOCKER: P3 real ERP Save/read-back remains blocked on one accepted tenant-valid `GL_VOUCHER` Save request body. Real Fenbeitong pull verification remains blocked until the requested Fenbeitong `access-token` is issued.
