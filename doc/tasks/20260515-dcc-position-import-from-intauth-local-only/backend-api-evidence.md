# Backend API Evidence: DCC 审批岗位从 IntAuth 一次性导入并改为本地只读

## Scope

- Added an explicit one-time approval-position import entry for IntAuth-backed positions.
- Removed the runtime IntAuth call from the normal `GET /dcc/approval-positions` list path.
- Preserved existing local semantics for same-name adoption, source mapping, assignment retention, and disabling of missing mapped positions.
- Added focused approval-position regression tests for local-only listing, explicit import, same-name adoption, missing-config failure, and duplicate-name failure.

## Contract

- Normal list endpoint: `GET /dcc/approval-positions`
- Import endpoint: `POST /dcc/approval-positions/import-intauth`
- Permissions:
  - list: `dcc:controlled-file:query`
  - import: `dcc:controlled-file:position:manage`
- Import response contract:
  - `totalCount`
  - `createdCount`
  - `adoptedCount`
  - `updatedCount`
  - `disabledCount`
- IntAuth source contract:
  - `GET /internal/quality-system/positions`
  - request header `X-Internal-Token`
  - response field `positions`
  - item fields `id`, `name`, `assigned_users`

## Auth, Validation, And Error Behavior

- Normal list reads only the local `dcc_approval_position` table and does not silently call IntAuth.
- Import remains explicit and admin-triggered; no background sync, fallback branch, or compatibility shim was added.
- Missing `yudao.dcc.int-auth.base-url` or `yudao.dcc.int-auth.internal-service-token` fails fast with `INTAUTH_POSITION_SYNC_CONFIG_MISSING`.
- Invalid IntAuth payload fails fast with `INTAUTH_POSITION_SYNC_RESPONSE_INVALID`.
- Duplicate same-name unmapped local positions fail fast with `INTAUTH_POSITION_SYNC_AMBIGUOUS`.

## Required Config And Services

- `yudao.dcc.int-auth.base-url`
- `yudao.dcc.int-auth.internal-service-token`
- Reachable IntAuth internal endpoint `/internal/quality-system/positions`
- Local `dcc_approval_position` and `dcc_position_assignment` tables

BDD: 审批岗位列表只读取本地表 -> Given 本地 `dcc_approval_position` 已经存在导入后的 IntAuth 岗位映射 / When 管理员请求 `GET /dcc/approval-positions` / Then 列表接口只返回本地激活岗位且不在运行时调用 IntAuth。
BDD: 管理员显式导入 IntAuth 审批岗位 -> Given IntAuth 内部岗位接口可返回当前岗位列表 / When 管理员请求 `POST /dcc/approval-positions/import-intauth` / Then 系统把缺失岗位导入本地、复用同名本地岗位并保留岗位分配数据。
BDD: IntAuth 岗位导入配置缺失时失败 -> Given `yudao.dcc.int-auth` 配置缺失 / When 管理员请求岗位导入 / Then 后端返回明确的 IntAuth 岗位导入配置错误且不写入本地岗位。

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, test compile stopped at missing symbol `DccApprovalPositionImportResult` and missing method `importPositionsFromIntAuth()`, proving the explicit import contract and local-only list behavior were absent.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 7 focused approval-position tests green.

## Contract And Integration Verification

- Focused backend verification passed:
  - `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- The local-only list contract is directly covered by `getPositionList_readsImportedLocalTableWithoutCallingIntAuth`, which asserts `verifyNoInteractions(intAuthPositionClient)`.
- The explicit import contract is directly covered by:
  - `importPositionsFromIntAuth_createsMissingLocalPosition`
  - `importPositionsFromIntAuth_reusesSameNameLocalPositionAndPreservesAssignments`
  - `importPositionsFromIntAuth_disablesMappedPositionMissingFromIntAuth`

## Observability Touchpoints

- No new logs, metrics, or tracing hooks were added.
- Failure visibility continues through the existing `ServiceException` + error-code path for DCC IntAuth sync failures.

## Blockers And Follow-up

- No blocker remains for the scoped approval-position decoupling behavior.
- Broader module-level verification that includes `DccIntAuthPositionClientImplTest` is currently blocked by unrelated dirty directory-import test work in the same repo (`DccDirectoryAdminServiceImplTest`, `DccIntAuthDirectoryClientImplTest`), so those files were intentionally left out of this task.
