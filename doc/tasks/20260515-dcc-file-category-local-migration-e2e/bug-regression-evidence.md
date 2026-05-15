# Bug Regression Evidence: DCC 文件类别当前租户列表为空

## Bug

The live DCC file-category list for the current admin tenant showed no imported IntAuth categories even though the local database already contained 48 active imported file-category rows.

## Expected

After the local-only file-category import design, the current runtime tenant should be able to read and display imported local file categories through `GET /dcc/file-categories` and the real frontend `DCC文件类别` page.

## Reproduction

- Read-only MySQL check before migration:
  - `dcc_file_category` had `48` active rows in `tenant_id=0`
  - `dcc_file_category` had `0` active rows in `tenant_id=1`
- Live API check before migration with the current admin token:
  - `GET http://127.0.0.1:48081/admin-api/dcc/file-categories`
  - result: `{"code":0,"msg":"","data":[]}`
- Real frontend before migration:
  - `http://127.0.0.1:8081/dcc/controlled-file/categories`
  - visible symptom: no imported category rows for the current tenant view

## Root Cause

The local-only imported file categories had been written into `tenant_id=0`, while the current live admin runtime operated under `tenant_id=1`. Because the normal DCC category list respects tenant scoping, the current tenant saw an empty list until the categories were imported into the current tenant view.

RED: live `GET /dcc/file-categories` with the current admin token returned an empty array while the database still contained 48 active imported rows in another tenant scope.

GREEN: live `POST /dcc/file-categories/import-intauth` returned `createdCount=48`, after which `tenant_id=1` contained 48 active `INTAUTH:*` rows and `GET /dcc/file-categories` returned a non-empty list.

## Verification

- Live migration API:
  - `POST http://127.0.0.1:48081/admin-api/dcc/file-categories/import-intauth`
  - response: `{"code":0,"msg":"","data":{"totalCount":48,"createdCount":48,"adoptedCount":0,"updatedCount":0}}`
- Read-only MySQL verification after migration:
  - `tenant_id=1` active row count in `dcc_file_category` -> `48`
- Live API verification after migration:
  - `GET http://127.0.0.1:48081/admin-api/dcc/file-categories`
  - response contains `INTAUTH-1` through `INTAUTH-48`
- Real frontend verification after migration:
  - `http://127.0.0.1:8081/dcc/controlled-file/categories`
  - visible rows begin with `INTAUTH-1 / 产品技术要求`

## Blockers

- No blocker remains for the live tenant-visible migration.
