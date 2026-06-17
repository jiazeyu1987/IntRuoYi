# Database Schema Evidence: Company Honor Hall Data Repair

## Data Change Goal

Create or normalize the `company_honor` showroom hall for tenants that have published awards, then bind all published awards to that hall with complete canvas layout.

## Affected Entities

- `showroom_hall`
- `showroom_hall_product`
- `showroom_hall_item`
- `showroom_award`

## Database Engine And Migration Tool

- Engine: MySQL-compatible SQL used by the IntRuoyi backend.
- Tool: manual SQL script under `sql/showroom/20260616_showroom_company_honor_hall.sql`.

## Schema Or Data Changes

- Upserts the canonical `company_honor` hall per target tenant.
- Removes products from the company honor hall.
- Removes award mappings from non-company-honor halls.
- Rebuilds company honor hall `AWARD` mappings and normalized layout rectangles.

## Data Safety Analysis

- The script uses `@showroom_company_honor_target_tenant_id`; value `0` means all tenants, any positive value limits the data repair to one tenant.
- It only selects awards where `deleted = b'0'` and `current_revision_id IS NOT NULL`.
- It does not touch system, BPM, AI, or file tables.
- It is intentionally not a fallback path; missing required tables or columns should fail fast.

## Rollback Or Recovery Plan

Restore affected `showroom_hall`, `showroom_hall_product`, and `showroom_hall_item` rows from the database backup or transaction snapshot taken before running the script. If only a target tenant was used, rollback can be limited to that tenant.

## BDD Scenarios

BDD: company honor hall data repair -> Given a tenant has published awards When the data repair SQL runs Then `company_honor` exists and all published awards are mapped there.

BDD: award placement uniqueness -> Given a non-company-honor hall has `AWARD` items When the data repair SQL runs Then those award mappings are removed from non-company-honor halls.

BDD: target tenant guard -> Given `@showroom_company_honor_target_tenant_id` is set When the data repair SQL runs Then only the selected tenant is repaired.

## RED

RED: `python -X utf8 -m pytest script\tests\test_showroom_company_honor_hall_sql.py -q` -> FAIL, expected reason: SQL contract test did not exist.

## GREEN

GREEN: `python -X utf8 -m pytest script\tests\test_showroom_company_honor_hall_sql.py -q` -> PASS, 5 passed.

GREEN: `python -X utf8 C:\Users\BJB110\.codex\skills\database-schema-delivery\scripts\validate_database_schema.py --evidence doc\tasks\20260616-showroom-company-honor-hall\database-schema-evidence.md` -> PASS.

## Migration Verification

The owning task execution log records a real local MySQL run for `tenant_id=122` and readonly verification:

- `award_count=46`
- `honor_award_mapping_count=46`
- `non_honor_award_mapping_count=0`
- `incomplete_layout_count=0`
- `layout_area=1.000000`

## Blockers

None for the static SQL contract test. Real Playwright page verification remained blocked in the owning task by invalid local login credentials and was recorded there without account/environment fallback.
