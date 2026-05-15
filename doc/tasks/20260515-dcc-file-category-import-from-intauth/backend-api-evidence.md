# Backend API Evidence: DCC 文件类别一次性导入 IntAuth

## Scope

- Added a one-time DCC file-category import client for IntAuth `GET /internal/quality-system/file-categories`.
- Added `POST /dcc/file-categories/import-intauth` as the explicit admin import entry.
- Kept `GET /dcc/file-categories` local-only so normal DCC runtime no longer depends on IntAuth.
- Added focused DCC service and IntAuth-client regression tests for import, same-name adoption, local-only listing, config failure, and invalid payload failure.

## Contract

- Import endpoint: `POST /dcc/file-categories/import-intauth`
- Permission: `dcc:controlled-file:category:manage`
- Response contract:
  - `totalCount`
  - `createdCount`
  - `adoptedCount`
  - `updatedCount`
- IntAuth source contract:
  - `GET /internal/quality-system/file-categories`
  - request header `X-Internal-Token`
  - response field `file_categories`
  - item fields `id`, `name`, `seeded_from_json`, `is_active`

## Validation

- No runtime fallback: file-category listing remains local-only and does not silently call IntAuth.
- Import is explicit and admin-triggered; no background sync or compatibility shim was added.
- Missing `yudao.dcc.int-auth.base-url` or `yudao.dcc.int-auth.internal-service-token` fails fast with the existing IntAuth file-category config error.
- Invalid IntAuth payload fails fast with the existing IntAuth file-category response-invalid error.

BDD: 管理员一次性导入 IntAuth 文件类别 -> Given IntAuth 内部文件类别接口返回有效类别列表 / When 管理员触发 DCC 文件类别导入 / Then 本地 `dcc_file_category` 写入缺失类别并返回导入结果 / And 后续文件类别列表继续来自本地表。

BDD: 同名本地类别在导入时被复用 -> Given 本地 DCC 已存在与 IntAuth 同名的文件类别并挂有治理数据 / When 管理员触发导入 / Then 系统复用该本地类别行并写入来源标识 / And 既有治理挂载保持不丢失。

BDD: IntAuth 导入配置缺失时失败 -> Given `yudao.dcc.int-auth.base-url` 或 `yudao.dcc.int-auth.internal-service-token` 缺失 / When 管理员触发导入 / Then 后端返回明确的 IntAuth 文件类别导入配置错误 / And 不写入任何本地类别。

BDD: IntAuth 文件类别 payload 异常时失败 -> Given IntAuth 返回的 `file_categories` payload 缺少必需字段或结构非法 / When 管理员触发导入 / Then 后端返回明确的响应非法错误 / And 不写入任何本地类别。

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryAdminServiceImplTest,DccIntAuthFileCategoryClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, test compile stopped at missing symbol `DccIntAuthFileCategoryClient`, proving the explicit import contract was absent.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryAdminServiceImplTest,DccIntAuthFileCategoryClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 9 focused tests green.

## Verification

- Focused test pass:
  - `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryAdminServiceImplTest,DccIntAuthFileCategoryClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Local data-source cross-check:
  - Read-only query against `D:\ProjectPackage\Int\IntAuth\data\auth.db` confirmed 48 active IntAuth file categories.
  - Read-only query against local `ruoyi-vue-pro` MySQL at `127.0.0.1:23306` confirmed 48 non-E2E active local DCC categories.
  - Name-set comparison found `missing_in_local=[]` and `extra_in_local=[]`, so current local data is already aligned and the new endpoint mainly formalizes the import path for future environments.

## Blockers

- No blocker remains for the scoped backend delivery.
- The currently running local backend process on port `48081` was started from the pre-change jar, so the new import endpoint requires the next backend restart/deploy before it can be invoked through HTTP.
