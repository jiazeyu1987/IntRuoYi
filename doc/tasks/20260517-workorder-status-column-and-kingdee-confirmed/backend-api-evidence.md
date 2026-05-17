# Backend API Evidence: 生产工单金蝶新增默认已确认

## Scope

- Change only the Kingdee new-work-order sync path.
- Keep duplicate-skip and fail-fast behavior unchanged.

## Acceptance

- New MES work orders created from Kingdee sync land in `已确认`.
- Existing local work orders or source records remain skipped.

## Verification

- `mvn --% -pl yudao-module-mes -Dtest=MesKingdeeProductionOrderSyncServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS

## Result

- New Kingdee-synced work orders now use `已确认` as the persisted status.
