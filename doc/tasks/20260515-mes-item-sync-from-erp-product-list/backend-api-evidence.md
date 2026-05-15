# Backend API Evidence: MES Item Sync From ERP Product List

## Endpoint, Service, Job, Or Handler Scope

- Endpoint retained: `POST /mes/md/item/sync-kingdee`
- Changed backend scope: `MesKingdeeItemSyncServiceImpl`

## API Contract And Data Contract

- API response contract is unchanged: created, updated, disabled, and skipped counts still come from `MesKingdeeItemSyncResult`.
- Source data contract changed:
  - old source: direct Kingdee material rows
  - new source: local `erp_product` rows plus ERP unit metadata
- MES target contract remains:
  - target table: `mes_md_item`
  - managed item type code: `KINGDEE_PRODUCT`

## Auth, Permissions, Validation, And Error Behavior

- Endpoint permission is unchanged: `mes:md-item:create`
- New fail-fast validation:
  - ERP product bar code must not be blank
  - ERP product bar code must not be duplicated in the source set
  - ERP product unit id must exist
  - ERP product unit name must not be blank
  - ERP product status must be one of enabled or disabled

## Required Config, Services, Fixtures, And Migrations

- No new config keys
- No schema migration
- New service dependencies used inside the sync implementation:
  - `ErpProductMapper`
  - `ErpProductUnitService`

## BDD Scenarios

- BDD: MES item sync mirrors ERP product list -> Given ERP products already contain the authoritative local material list / When MES item sync runs / Then it should read `erp_product` and ERP units instead of querying Kingdee material rows directly / And missing MES rows should be created or disabled according to the ERP product list

## RED Evidence

RED: `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL
- Expected reason: the targeted regression test no longer matched the old Kingdee-direct constructor and behavior.

## GREEN Evidence

GREEN: `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS

## Contract Or Integration Verification

- The MES sync service test verifies:
  - source rows are read from ERP product data
  - ERP unit metadata resolves local MES unit measures
  - update/create/disable counts remain stable
  - non-managed local MES item types are not disabled by this sync

## Observability Touchpoints

- No new logging or metrics were added in this slice.
- Existing failure path continues to surface explicit service exceptions for bad source data.

## Blockers And Downstream Skill Needs

- No blocker for code completion.
- Operational follow-up is required to restart the local backend and run the sync action so live data reflects the new source.
