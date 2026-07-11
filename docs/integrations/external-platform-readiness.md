# External Platform Readiness - Fenbeitong to Kingdee Voucher Integration

## Platform

### Kingdee Cloud Galaxy OpenAPI

- Purpose: receive Fenbeitong reimbursement data as `GL_VOUCHER` draft vouchers for manual finance review.
- Intended operation set: authenticate, required read-only query/view diagnostics, and `Save` only.
- Forbidden operation set: `Submit`, `Audit`, approval, posting, automatic deletion, and any equivalent status advancement.
- Evidence: existing IntRuoyi Kingdee transport pattern successfully writes production orders; Fenbeitong voucher code reuses that OpenAPI transport and has Save-only regression tests.
- Current readiness: BLOCKED for real voucher success because the tenant-valid `GL_VOUCHER` Save body is not yet confirmed.

### Fenbeitong OpenAPI

- Purpose: provide reimbursement list/detail source data for scheduled voucher creation.
- Intended operation set: reimbursement list/detail reads and business-bill list/detail reads only.
- Forbidden operation set: source-side writes, mock-success substitution, silent fallback to fixed JSON for real pull, and any non-OpenAPI/RPA path.
- Evidence: token-ready client and pull job call documented read endpoints and delegate reimbursement detail JSON to the existing Save-only voucher workflow.
- Current readiness: BLOCKED for real source execution because the requested Fenbeitong `access-token` has not been issued.

## Environment

### Kingdee

- Test account set: CONFIRMED writable test account set.
- Authentication: CONFIRMED through existing Kingdee OpenAPI login flow.
- External-write gate: CONFIRMED enabled during the live smoke.
- FormId: CONFIRMED as `GL_VOUCHER`.
- Live Save result: BLOCKED; Kingdee returned business code `1030101024` and treated account book, voucher word, and entry entity as missing.
- Production readiness: NOT APPROVED until one accepted tenant-valid `GL_VOUCHER` Save body is supplied and verified by Save plus read-back.

### Fenbeitong

- API base URL: CONFIGURED by admin setting; no hardcoded production credential is committed.
- Source mode before token: CONFIRMED fixed JSON/mock development mode only.
- Real scheduled pull: PAUSED by default through SQL seed; must remain disabled until token and mappings are confirmed.
- Production readiness: NOT APPROVED until the real `access-token` is issued, configured, and verified against list/detail reads.

## Credentials

### Kingdee

- Credential owner: existing IntRuoyi ERP configuration owner.
- Secret storage: existing Kingdee configuration path; no Kingdee secret is added to task docs.
- Required before release: confirm credentials are valid for the target test/staging/prod account set and are authorized for `GL_VOUCHER` Save plus read-only query/view.
- Current status: PARTIALLY CONFIRMED for authentication and write-gate reachability; BLOCKED on accepted voucher serialization.

### Fenbeitong

- Credential owner: requester/business owner applying for Fenbeitong OpenAPI access.
- Secret required: Fenbeitong `access-token`.
- Secret handling: admin reads mask `fenbeitongAccessToken`; blank saves preserve existing stored token; task docs must not contain raw tokens.
- Current status: MISSING; real pull cannot start until the token is issued and configured.

## Domains

### Kingdee

- Test URL evidence: local task evidence references the logged-in Kingdee test account set and OpenAPI flow.
- Callback/webhook requirement: NOT REQUIRED for the current voucher Save-only flow.
- Network requirement: application runtime must reach the configured Kingdee Cloud Galaxy OpenAPI host.
- Current status: CONFIRMED enough for authentication and live Save dispatch; not sufficient for final release because the accepted Save body is missing.

### Fenbeitong

- API host: configured by `fenbeitongBaseUrl`.
- Callback/webhook requirement: NOT REQUIRED for the current polling/list-detail design.
- Network requirement: scheduler runtime must reach the configured Fenbeitong OpenAPI host over HTTPS.
- Current status: BLOCKED on token issuance before real network verification.

## Approval

### Kingdee

- Business approval: vouchers must be saved as drafts only; finance users perform review/audit manually in Kingdee.
- Technical approval needed: ERP admin/vendor must provide or export one accepted tenant-valid `GL_VOUCHER` Save request body for this account set.
- Required request body evidence: header references, `FEntity`, base-data reference format, all required auxiliary-accounting `FDetailID` dimensions, document status `Z`, and accepted Save flags.
- Current status: BLOCKED.

### Fenbeitong

- Business approval: token application is in progress.
- Technical approval needed: issue an `access-token` with read access to reimbursement list/detail endpoints.
- Scheduler approval needed: confirm pull window, `apply_state`, page size, idempotency expectation, and enablement time before unpausing `fenbeitongVoucherPullJob`.
- Current status: BLOCKED.

## Verification

### Automated Verification Already Passing

- Fixed JSON parser and validation: covered by `FenbeitongFixedJsonParserTest`.
- Kingdee voucher client Save-only boundary: covered by voucher client and forbidden-operation tests.
- Preview, idempotency, process trace, config, mock job, OpenAPI client, pull job, permissions, SQL migration contract, copy contract, and token masking: covered by task evidence.
- Latest full ERP module regression: `mvn -pl yudao-module-erp -DforkCount=0 test` passed 141 tests.
- Latest static contracts: copy contract passed 3 tests; Fenbeitong migration contract passed 6 tests.

### Required Manual/External Verification Before Release

- Kingdee P3 Save/read-back:
  - Obtain one accepted tenant-valid `GL_VOUCHER` Save body from Kingdee WebAPI console, ERP administrator, or vendor support.
  - Run exactly one controlled Save-only test using a unique deterministic marker.
  - Query the returned voucher by `erpFid`/number.
  - Confirm accounting content matches the preview and status remains saved draft, unsubmitted, unaudited, and unposted.
- Fenbeitong real pull:
  - Configure the issued `access-token`.
  - Run a read-only list/detail smoke test first.
  - Confirm no token is logged or committed.
  - Enable `fenbeitongVoucherPullJob` only after mappings, idempotency, pull window, and ERP write gate are explicitly confirmed.

## Blockers

- BLOCKED: Kingdee `GL_VOUCHER` Save/read-back cannot be completed until an accepted tenant-valid Save request body is supplied.
- BLOCKED: real Fenbeitong pull cannot be verified until the requested `access-token` is issued and configured.
- BLOCKED: automatic scheduled source pull must stay paused until token, mappings, idempotency, pull window, and ERP write gate are confirmed.
- BLOCKED OUTSIDE THIS TASK: repo-wide `git diff --check` remains affected by unrelated MES conflict markers; task-owned diff checks pass.

## Launch Impact

- Current implementation is usable for fixed JSON/mock development and internal verification.
- It is not release-ready for unattended real integration because both real external paths still have unresolved vendor/account prerequisites.
- No production or scheduled real pull should be enabled until all BLOCKED items above are resolved and recorded with evidence.
