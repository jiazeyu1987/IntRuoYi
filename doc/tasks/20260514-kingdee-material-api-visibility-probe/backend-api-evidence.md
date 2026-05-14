# Backend API Evidence: Kingdee material API visibility probe

## Scope

- Real `BD_MATERIAL` visibility probe for representative PTCA material codes.

## Contract

- Reuse the current Kingdee auth endpoint and `ExecuteBillQuery` flow against `BD_MATERIAL`.

## Validation

- Planned validation: direct targeted API probes plus local ERP/MES row comparison.

BDD: pending

RED: pending

GREEN: pending

## Verification

- Pending

## Blockers

- Current priority switched before the direct probe ran, so there is no real API result yet.
