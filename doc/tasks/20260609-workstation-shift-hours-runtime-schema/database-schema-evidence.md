# Database Schema Evidence: 工作站班次小时运行库结构修复

## Data Change Goal And Affected Entities

- 目标：为当前本机 MySQL 运行库的 `mes_md_workstation` 补齐正式字段 `shift_hours`。
- 影响实体：`mes_md_workstation` 表结构。
- 不影响实体：生产工单、工艺路线、工位设备、工作站人力资源、工作站已有产能数据。

## Database Engine And Migration Tool

- 数据库：MySQL 8，Docker 容器 `int-ruoyi-mysql`，库 `ruoyi-vue-pro`。
- 迁移方式：执行项目已有迁移 `sql/mysql/20260609_mes_md_workstation_shift_hours.sql` 的等价 DDL。

## Schema Change

```sql
ALTER TABLE `mes_md_workstation`
    ADD COLUMN `shift_hours` decimal(10,2) NULL COMMENT '班次小时数' AFTER `single_standard_hourly_capacity`;
```

## Data Safety Analysis

- 非破坏性新增列，不删除、不重命名、不覆盖已有列。
- 新列允许 `NULL`，不会强制回填或改变已有记录。
- 应用已有 DO/VO 查询字段，运行库补列后与代码模型一致。

## Rollback Or Recovery Plan

- 如需回滚本地结构，可在确认没有业务依赖写入后执行 `ALTER TABLE mes_md_workstation DROP COLUMN shift_hours;`。
- 因当前代码已经读取该字段，回滚会重新触发 `Unknown column 'shift_hours'`，仅适用于同步回退代码的场景。

## BDD Scenarios

- BDD: 工作站查询包含班次小时字段 -> Given 应用查询 `mes_md_workstation` 并选择 `shift_hours` / When 当前运行库已包含该列 / Then SQL 查询成功返回工作站记录。
- BDD: 补字段不修改已有产能数据 -> Given 工作站已有 `single_standard_hourly_capacity` 等业务数据 / When 执行 `ADD COLUMN shift_hours` / Then 仅新增空列，已有字段值保持不变。

## RED Command And Expected Failure

- RED: `SHOW COLUMNS FROM mes_md_workstation LIKE 'shift_hours'` -> FAIL，返回空结果。
- RED: 用户提供的应用 SQL -> FAIL，`Unknown column 'shift_hours' in 'field list'`。

## GREEN Command And Passing Result

- GREEN: `ALTER TABLE mes_md_workstation ADD COLUMN shift_hours decimal(10,2) NULL COMMENT '班次小时数' AFTER single_standard_hourly_capacity;` -> PASS。
- GREEN: `SHOW COLUMNS FROM mes_md_workstation LIKE 'shift_hours'` -> PASS，返回 `shift_hours decimal(10,2) NULL`。
- GREEN: `SELECT id, code, name, single_standard_hourly_capacity, shift_hours FROM mes_md_workstation WHERE tenant_id=1 AND deleted=b'0' ORDER BY id LIMIT 5;` -> PASS，返回真实工作站记录。
- GREEN: 数据安全校验 -> PASS，执行前后 `workstation_count=93`、`single_capacity_non_null_count=93`、`single_capacity_sum=5579.06` 保持一致，`shift_hours_non_null_count=0`。

## Migration Verification

- `python -m pytest script\tests\test_mes_workstation_shift_hours_sql.py` -> PASS，2 tests。
- `SHOW COLUMNS FROM mes_md_workstation LIKE 'shift_hours'` -> PASS。

## Blockers

- 无。
