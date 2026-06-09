# Backend API Evidence

## Feature Goal

Expose and persist editable artificial capacity from route process rows while keeping the underlying data in workstation and workstation worker tables.

## Scope

- Endpoint: `/mes/pro/route-process/list-by-route`
- Endpoint: `/mes/pro/route-resource/save`
- Data entities: `mes_md_workstation`, `mes_md_workstation_worker`

## API Contract

- Route process response includes `workstationWorkerId`, `workerQuantityTotal`, `workerSingleStandardHourlyCapacity`, `shiftHours`, `processShiftCapacityTotal`.
- Resource save accepts `resourceType=WORKER`, `workstationId`, optional `workstationWorkerId`, `workerQuantity`, `singleStandardHourlyCapacity`, `shiftHours`.

## Auth And Validation

- Query remains under `mes:pro-route:query`.
- Save remains under `mes:pro-route:update`.
- `workerQuantity >= 1`, `singleStandardHourlyCapacity >= 0`, `shiftHours > 0`.

## BDD

BDD: 人工工序返回可编辑资源绑定 -> Given 人工工序已绑定工作站和人力资源 / When 查询工艺路线工序列表 / Then 接口返回工作站编号、人力资源绑定编号、人数、单人产能/h、班次小时和班次总产能。
BDD: 人工产能保存更新既有底层表 -> Given 人工工序的工作站已有一条人力资源绑定 / When 保存人数、单人产能/h 和班次小时 / Then 系统更新既有人力资源数量，并更新工作站单人产能/h 与班次小时，不新增重复人力绑定。
BDD: 无人力绑定时创建工作站人力资源 -> Given 人工工序工作站没有人力资源绑定 / When 保存人数、单人产能/h 和班次小时 / Then 系统为该工作站创建人力资源绑定，并更新工作站产能字段。

## Verification

RED: `mvn -pl yudao-module-mes "-Dtest=MesProRouteProcessControllerWorkstationViewTest,MesProRouteResourceServiceImplTest" test` -> FAIL，缺少 `shiftHours`、`workstationWorkerId` 和 `updateWorkerCapacity`。
GREEN: `mvn -pl yudao-module-mes "-Dtest=MesProRouteProcessControllerWorkstationViewTest,MesProRouteResourceServiceImplTest" test` -> PASS，11 tests。
GREEN: Contract verification passed; route process response exposes the worker binding id and shift hours, and resource save updates existing worker binding by `workstationId` when the binding id is absent.

## Blockers

- None known.
