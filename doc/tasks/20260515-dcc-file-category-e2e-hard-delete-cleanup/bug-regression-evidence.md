# Bug Regression Evidence: DCC 文件类别列表混入旧 E2E 历史链

## Bug

After the formal IntAuth-derived file categories were migrated into the current tenant, the old `DCC_RUNTIME_CATEGORY / 运行时文件类别` E2E history chain still remained in the live database and could continue to pollute the live DCC file-category list and related governance data.

## Expected

The live DCC file-category list should show only the 48 formal current-tenant IntAuth-derived categories and should not retain the obsolete E2E category, directory, route, controlled files, snapshots, or stamp history.

## Reproduction

- Read-only pre-delete inspection showed the old E2E chain still existed in live MySQL:
  - `dcc_file_category`: `id=900201`, code `DCC_RUNTIME_CATEGORY`
  - `dcc_file_directory`: `id=900002`, code `DCC_RUNTIME_PDF`
  - `dcc_category_approval_route`: `id=900401`
  - `dcc_controlled_file`: 6 rows tied to category `900201` and directory `900002`
  - `dcc_controlled_file_route_snapshot`: 6 rows tied to those file ids
  - `dcc_controlled_file_stamp`: 4 rows tied to those file ids
  - `dcc_directory_access_rule`: 4 rows tied to directory `900002`
- This meant the old E2E history chain still occupied live data even after the formal 48 categories became available.

## Root Cause

The earlier E2E verification data had created a live DCC category chain with its own directory, route, access rules, controlled files, snapshots, and stamp records. Migrating the formal IntAuth-derived categories into the current tenant did not automatically remove this older test chain.

RED: read-only MySQL inspection before cleanup confirmed one E2E category chain plus 6 live controlled-file rows and 4 live stamp rows still referenced `category_id=900201` / `directory_id=900002` / `route_id=900401`.

GREEN: one transaction deleted the full E2E chain from `dcc_controlled_file_stamp`, `dcc_controlled_file_route_snapshot`, `dcc_controlled_file`, `dcc_controlled_file_master`, `dcc_category_approval_route_node`, `dcc_category_approval_route`, `dcc_directory_access_rule`, `dcc_category_directory_binding`, `dcc_file_directory`, and `dcc_file_category`, leaving `tenant_id=1` with exactly 48 active formal categories and no remaining `DCC_RUNTIME_CATEGORY` row.

## Verification

- Transaction delete counts:
  - `dcc_controlled_file_stamp` -> 4
  - `dcc_controlled_file_route_snapshot` -> 6
  - `dcc_controlled_file` -> 6
  - `dcc_controlled_file_master` -> 6
  - `dcc_category_approval_route_node` -> 1
  - `dcc_category_approval_route` -> 1
  - `dcc_directory_access_rule` -> 4
  - `dcc_category_directory_binding` -> 1
  - `dcc_file_directory` -> 1
  - `dcc_file_category` -> 1
- Post-delete MySQL checks:
  - `tenant1_not_deleted=48`
  - `runtime_category_rows=0`
- Post-delete live category API behavior:
  - current admin-tenant `GET /dcc/file-categories` no longer depends on the old E2E row and should now expose only the 48 formal imported categories.

## Blockers

- No blocker remains for the physical cleanup itself.
