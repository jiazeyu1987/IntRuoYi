# Database Schema Evidence

## Data Change Goal

Unify MES route schedule configuration by tenant, route version, and route process. Product-specific active configurations are not allowed.

## Database Engine And Migration Tool

- MySQL 8.
- Release-managed SQL files under `sql/mysql`.

## Planned Changes

- Keep the active generic row where `item_id IS NULL`.
- Soft-delete active product-specific rows.
- Repoint schedule-order process references to the generic config.
- Add an active-only unique constraint that permits multiple deleted history rows.
- Update runtime and test baseline schemas.

## Data Safety

- Migration must fail before mutation unless every active group has exactly one generic row.
- Completed and frozen order snapshot values are not recalculated.
- Backup and release migration manifest verification are required before non-local rollout.

## Rollback

Rollback uses the pre-migration database backup. The migration will document index and column rollback operations, but soft-deleted product-specific settings are not automatically promoted back to active.

## BDD:

- One generic plus product-specific rows migrates to one active generic row.
- Missing or duplicate generic rows fail before updates.
- No schedule-order process reference points to a deleted product config after migration.

## TDD Evidence

- RED: the old product unique index blocked product-config soft deletion and left retired references.
- GREEN: 17 migration and release contract tests passed.
- GREEN: isolated success migration produced zero active product configs, zero invalid active groups, zero product-config references, and rejected duplicate active route-process configs.
- GREEN: missing or duplicate canonical configs failed before index changes or data mutation.
- GREEN: deleted route-process configs were retired rather than reclassified as current; completed and frozen history remained historical.
- GREEN: runtime and test baseline schemas use the nullable `active_unique_flag` generated column and active-only route-process unique index.
- Rollout blocker: migration was verified locally only; no test-server or production execution was authorized.

## Verification

- SQL contract and release metadata tests passed.
- Isolated success and fail-fast databases were executed and then removed.

## Blockers

- Test-server and production migration execution require separate authorization, backup, and release gates.
