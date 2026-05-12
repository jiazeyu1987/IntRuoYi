# External Platform Evidence

## Platform

- Kingdee K3Cloud WebAPI.
- Purpose: pull Kingdee purchase orders into IntRuoyi ERP purchase orders through manual administrator action.

## Environments

- Local automated tests: CONFIRMED with in-process HTTP server tests; no Kingdee secrets used.
- Sandbox: MISSING. No Kingdee sandbox endpoint or test account has been provided.
- Staging: MISSING. No staging Kingdee endpoint or account has been provided.
- Production: BLOCKED until endpoint, credentials, account approval, and mappings are supplied.

## Credentials And Ownership

- Required secrets: account id, username, password.
- Secret values are not stored in the repository or task docs.
- Credential owner: MISSING from current inputs.

## API Version And Endpoints

- WebAPI paths used: `ValidateUser.common.kdsvc`, `ExecuteBillQuery.common.kdsvc`.
- Kingdee form id: `PUR_PurchaseOrder`.
- Query field mapping follows the local demo reference but removes the demo fallback endpoint behavior.
- No callback URL or webhook is required for this pull-only sync.

## Domains

- Callback domain: NOT REQUIRED because this integration is a manual pull from IntRuoyi to Kingdee.
- Allowed outbound domain/base URL: MISSING until the real Kingdee `base-url` is provided.
- Webhook URL: NOT REQUIRED.

## Approval

- Kingdee account/API approval: MISSING from current inputs.
- Legal or contract approval: MISSING from current inputs.
- Production enablement approval: BLOCKED until endpoint, credentials, quota, mappings, and live verification are completed.

## Quotas And Limits

- Query window is controlled by `yudao.erp.kingdee.purchase-order.query-days`.
- Query size is controlled by `yudao.erp.kingdee.purchase-order.query-limit`.
- Kingdee account/API quota is MISSING from current inputs.

## Required Runtime Configuration

- `yudao.erp.kingdee.base-url`
- `yudao.erp.kingdee.acct-id`
- `yudao.erp.kingdee.username`
- `yudao.erp.kingdee.password`
- `yudao.erp.kingdee.lcid`
- `yudao.erp.kingdee.purchase-order.purchase-org-number`
- `yudao.erp.kingdee.purchase-order.query-days`
- `yudao.erp.kingdee.purchase-order.query-limit`
- `yudao.erp.kingdee.purchase-order.supplier-mappings`
- `yudao.erp.kingdee.purchase-order.material-mappings`

## Guardrails

- No demo credentials are stored.
- No alternate endpoint fallback is allowed by default.
- Missing configuration must fail the sync request before Kingdee is contacted.

## Verification Procedure

- Configure all required `yudao.erp.kingdee.*` properties in a controlled environment.
- Configure supplier/material mappings from Kingdee numbers to IntRuoyi IDs.
- Grant `erp:purchase-order:sync-kingdee` to a test administrator.
- Trigger `POST /admin-api/erp/purchase-order/sync-kingdee`.
- Verify created/skipped counts, local purchase orders, and `erp_kingdee_purchase_order_sync_record` rows.

## Monitoring And Support

- Sync failures surface through the backend API response with Kingdee-specific business errors.
- Operational owner and Kingdee support contact are MISSING from current inputs.

## Blockers And Launch Impact

- BLOCKED: live verification cannot be completed without real endpoint, credentials, account owner, quota information, and master-data mappings.
- Impact: feature can be built and locally verified, but production use must not be enabled until the missing Kingdee prerequisites are supplied and tested.
