# Database Schema Evidence

## Scope

- 新增 `mes_pro_schedule_order`
- 新增 `mes_pro_schedule_order_process`
- 新增 `mes_pro_schedule_order_diff`

## Data Contract

- 排产工单一对一来源于生产工单。
- 同一生产工单只能存在一张未取消、未删除的有效排产工单。
- 排产工单数量等于生产工单数量。
- 工序明细保存路线工序快照，不直接修改基础工艺路线。

## Rollback

- 本任务新增表，无破坏性变更。
- 回滚方式：在确认无业务数据依赖时删除新增菜单权限和三张新增表；生产数据环境执行前需先备份。

## Migration

- `sql/mysql/20260610_mes_schedule_order_schema.sql`
- MySQL 8，本机 Docker 容器 `int-ruoyi-mysql`。
- 迁移包含新建表与旧版草稿表在线升级，升级不删除旧字段。

## Safety

- 无 `DROP TABLE`、`TRUNCATE`、生产工单/生产任务删除语句。
- 旧数据只做字段回填和菜单名修正。
- 菜单中文名使用 UTF-8 hex 写入，避免 PowerShell 管道编码损坏。

## BDD Scenarios

- BDD: 从生产工单生成唯一排产工单。
- BDD: 重复生成排产工单失败。
- BDD: 生成排产工单工序明细。

## RED:

- `python -m pytest script\tests\test_mes_schedule_order_schema_sql.py` -> FAIL，SQL 文件不存在。

## GREEN:

- `python -m pytest script\tests\test_mes_schedule_order_schema_sql.py` -> PASS。
- 本机 Docker MySQL 应用 `sql/mysql/20260610_mes_schedule_order_schema.sql` -> PASS。
- 只读校验：
  - `missing_order_columns=0`
  - `missing_process_columns=0`
  - `unbackfilled_orders=0`
  - `mes:pro-schedule-order:query` 菜单名 UTF-8 正常，组件为 `mes/pro/schedule-order/index`。

## Existing Schema Upgrade

- 本机库已存在旧版 `mes_pro_schedule_order` 和 `mes_pro_schedule_order_process`。
- 旧主表字段为 `work_order_id`、`quantity`、`promise_date`、`priority_no`。
- 本次迁移未删旧字段，新增正式字段并从旧字段回填。
- 为避免新接口插入失败，旧字段 `work_order_id`、`quantity`、`promise_date` 已放宽为 nullable；正式代码写入新字段。
- 菜单名写入改用 UTF-8 hex，避免 PowerShell 管道导致中文变成问号。

## Verification

- SQL 契约测试通过。
- 本机库应用脚本通过。
- 只读校验确认字段和菜单均已到位。

## Blockers

- 无。

## Risks

- 若现有生产工单缺产品路线关系，则创建排产工单必须失败，不能自动选错路线。
