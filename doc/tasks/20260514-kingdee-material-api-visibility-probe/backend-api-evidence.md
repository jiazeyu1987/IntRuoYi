# Backend API Evidence: Kingdee material API visibility probe

## Scope

- Real `BD_MATERIAL` visibility probe for representative PTCA material codes.

## Contract

- Reuse the current Kingdee auth endpoint and `ExecuteBillQuery` flow against `BD_MATERIAL`.

## Validation

- Real targeted `BD_MATERIAL` exact-code probes with the configured local Kingdee API account
- Real paged `BD_MATERIAL` probes using the exact same `FilterString`, `OrderString`, page size, and total-range behavior as the current sync implementation
- Local ERP/MES PTCA row comparison

BDD: Targeted Kingdee material probe explains PTCA mismatch -> Given PTCA material codes are visible in the Kingdee UI, When the local integration account queries `BD_MATERIAL` directly for those codes, Then we can determine whether the current API account/query can see them and why local sync differs from the UI.

RED: prior thread state -> FAIL, there was no direct `BD_MATERIAL` probe result yet, so the mismatch explanation could not be proven.

GREEN: exact-code probe -> PASS, the configured Kingdee API account returned rows for `A006.049.1002`, `A006.049.1003`, `AW.129.01`, `AW.129.02`, `YXN.037.001.1004`, and `YXN.037.011.1004`.

GREEN: current-sync-shape paged probe -> PASS, scanning the first `5000` `FNumber ASC` rows returned `MATCHES=0` for the 15 PTCA codes that were missing from MES.

## Verification

- The local integration really queries `BD_MATERIAL`
- The configured Kingdee API account can see representative PTCA rows by exact code lookup
- Those same codes are absent from the first `5000` rows consumed by the current sync
- Root cause: sync-range truncation under multi-organization duplicate rows, not wrong table selection and not account invisibility

## Blockers

- None.
