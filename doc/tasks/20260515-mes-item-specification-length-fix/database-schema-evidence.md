# Database Schema Evidence: MES Item Specification Length Fix

## Data Change Goal And Affected Entities

- Data goal: allow MES item sync to persist ERP product specifications longer than 255 characters.
- Affected entity: `mes_md_item`
- Affected column: `specification`

## Database Engine And Migration Tool

- Database engine: MySQL 8 compatible runtime at `127.0.0.1:23306`
- Migration tool for this task: tracked SQL migration file plus direct local `ALTER TABLE` application for the running dev database

## Migration, Schema, Fixture, Seed, Index, Or Constraint Changes

- Updated schema baseline: `sql/mysql/20260512_mes_schema.sql`
- Added migration script: `sql/mysql/20260515_mes_md_item_specification_512.sql`
- Change: `mes_md_item.specification` from `varchar(255)` to `varchar(512)`

## Safety Analysis

- This is a widening change only.
- No rows are dropped, truncated, or coerced.
- Existing data remains valid because all old `varchar(255)` values are still valid under `varchar(512)`.

## Rollback Or Recovery Plan

- Rollback SQL if required:
  - `ALTER TABLE mes_md_item MODIFY COLUMN specification varchar(255) DEFAULT NULL;`
- Recovery caveat:
  - rollback is only safe if no values longer than 255 have been inserted after the widening migration.

## BDD Scenarios

BDD: MES item sync accepts long ERP specifications -> Given some ERP product `standard` values are longer than the current MES `specification` column / When MES sync imports ERP products into `mes_md_item` / Then the insert should succeed without truncation and the sync transaction should complete

## RED Evidence

RED: live `POST /admin-api/mes/md/item/sync-kingdee` before schema change -> FAIL
- Expected reason: MySQL returned `Data too long for column 'specification'`
- Confirming query: `SHOW CREATE TABLE mes_md_item` showed `specification varchar(255)`

## GREEN Evidence

GREEN: direct local `ALTER TABLE mes_md_item MODIFY COLUMN specification varchar(512) DEFAULT NULL` -> PASS
GREEN: live `POST /admin-api/mes/md/item/sync-kingdee` after schema change -> PASS
- Response counts: `createdCount=12841`, `updatedCount=417`, `disabledCount=0`, `skippedCount=3048`

## Verification

- Verified live schema after migration reports `mes_md_item.specification` as `varchar(512)`.
- Verified the live MES sync endpoint succeeds after the schema change.
- Verified PTCA counts after the successful live sync:
  - ERP exact `PTCA球囊` = `22`
  - ERP exact `PTCA球囊` enabled = `22`
  - MES exact `PTCA球囊` = `22`
  - MES exact `PTCA球囊` enabled = `22`

## Blockers

- None after the schema widening change.
