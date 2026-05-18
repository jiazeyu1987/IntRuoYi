# Backend API Evidence: Production Work Order Row Temporary Freeze API

## Scope

- Row-level production work-order temporary freeze update contract and service behavior

## Goal

Expose a row-level temporary freeze update API for production work orders.

## Non-Goals

- No database schema change
- No modification to the global temporary-freeze switch contract
- No schedule reconstruction or fallback behavior on unfreeze

## Acceptance IDs

- `BE-1`: freeze one work order and clear its open schedule tasks
- `BE-2`: unfreeze one work order without recreating cleared tasks
- `BE-3`: missing work order fails fast with the existing not-found path

## Routes, Services, And Owned Files

- Controller: `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/workorder/MesProWorkOrderController.java`
- Request VO: `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/workorder/vo/MesProWorkOrderUpdateTemporaryFrozenReqVO.java`
- Service contract: `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/workorder/MesProWorkOrderService.java`
- Service implementation: `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/workorder/MesProWorkOrderServiceImpl.java`
- Tests:
  - `yudao-module-mes/src/test/java/cn/iocoder/yudao/module/mes/controller/admin/pro/workorder/MesProWorkOrderControllerTest.java`
  - `yudao-module-mes/src/test/java/cn/iocoder/yudao/module/mes/service/pro/workorder/MesProWorkOrderServiceImplTest.java`

## Contract And Data Behavior

- Request: `PUT /mes/pro/work-order/update-temporary-frozen`
- Permission: `mes:pro-work-order:update`
- Payload: `{ id: Long, temporaryFrozen: Boolean }`
- Freeze behavior:
  - persist `temporaryFrozen=true`
  - clear open schedule tasks for the target work order
  - reset scheduled quantity to zero through the existing schedule-clear path
- Unfreeze behavior:
  - persist `temporaryFrozen=false`
  - do not recreate tasks or introduce fallback logic

## BDD Scenarios

- `BDD: freeze one eligible work order`
- `BDD: unfreeze one eligible work order`
- `BDD: missing work order fails fast`

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProWorkOrderServiceImplTest,MesProWorkOrderControllerTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, because the targeted controller test referenced `MesProWorkOrderUpdateTemporaryFrozenReqVO` before the contract and endpoint existed.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProWorkOrderServiceImplTest,MesProWorkOrderControllerTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, with 8 tests passing across controller and service scopes.

## Validation, Auth, And Failure Behavior

- Validation: both `id` and `temporaryFrozen` are required in the new request VO.
- Authorization: the endpoint keeps the existing update permission boundary.
- Fail-fast behavior: missing work-order ids still use the existing `validateWorkOrderExists` exception path; no default success or fallback branch was added.
- Config/migrations: none.

## Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProWorkOrderServiceImplTest,MesProWorkOrderControllerTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Blockers

- None.
