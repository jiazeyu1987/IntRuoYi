# Backend API Evidence

## Endpoint Scope

- `/mes/pro/route-process/list-by-route`
- `/mes/pro/route-process/list-by-product`
- `/mes/pro/route-process/get`
- `/mes/pro/route-process/get-by-route-and-process`

## API Contract

- Response VO 新增 `processHourlyCapacityTotal`、`processShiftCapacityTotal`、`workerQuantityTotal`、`capacitySource`。
- 权限沿用 `mes:pro-route:query`。
- 不新增数据库迁移。

## Data Contract

- `MACHINE`：`processHourlyCapacityTotal=sum(machineryStandardHourlyCapacity * quantity)`，`processShiftCapacityTotal=processHourlyCapacityTotal * 10.5`，`workerQuantityTotal=0`。
- `WORKER`：无设备但有工位时，`workerQuantityTotal` 来自人工绑定；无人工绑定时使用既有默认 `5`，`processHourlyCapacityTotal=singleStandardHourlyCapacity * workerQuantityTotal`。
- `UNCONFIGURED`：无工位时，人数和产能均为 `0`。

## Auth, Permissions, Validation, Error Behavior

- 权限沿用 `mes:pro-route:query`。
- 设备主档缺失、设备数量缺失继续 fail fast。
- 人工绑定存在但 `quantity` 为空时 fail fast；不使用其他数据源兜底。

## Required Config, Services, Fixtures, Migrations

- 依赖现有 `MesMdWorkstationWorkerService`、`MesMdWorkstationMachineService`、`MesDvMachineryProcessService`。
- 不新增配置和数据库迁移。

## BDD Scenarios

- BDD: 有设备工序返回机器班次产能 -> Given/When/Then 见 `execution-log.md`。
- BDD: 无设备工序返回人工班次产能 -> Given/When/Then 见 `execution-log.md`。
- BDD: 有设备时不使用人工兜底 -> Given/When/Then 见 `execution-log.md`。

## Evidence Status

通过。

## Verification Evidence

- RED: `mvn -pl yudao-module-mes -Dtest=MesProRouteProcessControllerWorkstationViewTest test` -> FAIL，缺少新响应字段 getter。
- GREEN: `mvn -pl yudao-module-mes -Dtest=MesProRouteProcessControllerWorkstationViewTest test` -> PASS，6 tests。
- GREEN: `powershell -NoProfile -ExecutionPolicy Bypass -File script\deploy\restart-int-ruoyi-local.ps1 -Component backend` -> PASS。
- GREEN: `Invoke-RestMethod http://127.0.0.1:48081/actuator/health` -> PASS，status `UP`。
- GREEN: `python -X utf8 C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc\tasks\20260608-route-process-shift-capacity-display\backend-api-evidence.md` -> PASS。
- GREEN: `python -X utf8 C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260608-route-process-shift-capacity-display --mode preview --workspace D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro --worktree-closeout off --json` -> PASS。

## Contract or Integration Verification

- 前端真实页面 E2E 已通过 `/mes/pro/route?openId=900026`，接口返回 `B010 capacitySource=MACHINE` 和真实 `B080 capacitySource=WORKER`、`workerQuantityTotal=5`。

## Observability Touchpoints

- 本机后端健康检查 `/actuator/health` 返回 `UP`。

## Blockers

- 无。
