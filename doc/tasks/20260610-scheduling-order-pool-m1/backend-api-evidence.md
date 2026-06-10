# Backend API Evidence

## Scope

- `GET /mes/pro/schedule-order/page`
- `GET /mes/pro/schedule-order/get?id=...`
- `POST /mes/pro/schedule-order/create-from-work-order`
- `GET /mes/pro/schedule-order/process/list?scheduleOrderId=...`

## API Contract

- 创建入参：`workOrderId`、`promisedDeliveryDate`、`priority`、`remark`。
- 创建出参：排产工单 id。
- 分页返回：排产工单编码、生产工单编码、产品、数量、承诺交期、优先级、状态、风险状态、差异状态。
- 工序明细返回：工序编码、工序名称、工位、参与排产、计划数量、已归属报工数量、产能来源和产能快照。

## Auth

- 查询权限：`mes:pro-schedule-order:query`
- 创建权限：`mes:pro-schedule-order:create`

## Validation

- 承诺交期必填。
- 生产工单必须存在。
- 同一生产工单已有有效排产工单时拒绝创建。
- 产品必须能匹配有效工艺路线和工序。

## BDD Scenarios

- BDD: 从生产工单生成唯一排产工单。
- BDD: 重复生成排产工单失败。
- BDD: 生成排产工单工序明细。
- BDD: 缺少承诺交期失败。

## RED:

- `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderServiceImplTest test` -> FAIL，排产工单 VO/DO/Mapper/Service 不存在。

## GREEN:

- `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderServiceImplTest test` -> PASS。
- `python -m pytest script\tests\test_mes_schedule_order_schema_sql.py` -> PASS。
- `node tests\e2e\mes-schedule-order-pool-static.spec.js` -> PASS。
- `$env:NODE_OPTIONS='--max-old-space-size=8192'; pnpm ts:check` -> PASS。

## Observability

- 创建失败通过业务异常显式返回。
- 后续接入重排运行记录时记录排产工单输入，本任务不新增异步任务。

## Verification

- 后端单元测试覆盖创建、工序明细和重复创建失败。
- 前端静态契约测试覆盖页面与接口路径。
- 前端 relaxed 类型检查通过。

## Blockers

- 未启动新后端 runtime 做浏览器 E2E；本阶段已完成单元、契约、类型和本机 DB schema 验证。下一阶段接入排产工单池真实页面操作时需重建或重启包含新接口的后端。
