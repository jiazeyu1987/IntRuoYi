# Database Data Evidence

## Data Change Goal

Populate default `single_standard_hourly_capacity=30.00` for missing admin-tenant workstation capacity records.

## Scope

- Table: `mes_md_workstation`
- Field: `single_standard_hourly_capacity`
- Tenant: `tenant_id=1`
- Condition: `deleted = b'0'` and `single_standard_hourly_capacity IS NULL`

## Data Safety

- Existing non-null capacity values are preserved.
- Non-admin tenants are not updated.
- SQL is transactional and captures evidence rows in a temporary table before update.

## Migration

- Script: `sql/mysql/20260609_mes_workstation_default_single_capacity_30.sql`
- Migration type: protected data migration.
- Runtime execution: applied to local MySQL container `int-ruoyi-mysql`, database `ruoyi-vue-pro`.
- Update boundary: `tenant_id=1 AND deleted=b'0' AND single_standard_hourly_capacity IS NULL`.
- Execution result: 89 rows were updated from `NULL` to `30.00`.

## Rollback

- Do not run a broad rollback such as setting every `tenant_id=1 AND single_standard_hourly_capacity=30.00` row back to `NULL`, because one admin row already had value `30.00` before this task.
- Current audit boundary after execution: 89 rows have `single_standard_hourly_capacity=30.00` and `update_time='2026-06-09 11:10:06'`; the pre-existing `30.00` row has `update_time='2026-06-09 11:05:21'`.
- If rollback is explicitly required, use an audited rollback bounded to the 89 rows with `tenant_id=1`, `deleted=b'0'`, `single_standard_hourly_capacity=30.00`, and `update_time='2026-06-09 11:10:06'`, then re-check the row count before commit.

## BDD

BDD: 缺失单人小时产能的工作站补 30 -> Given admin 租户工作站 `single_standard_hourly_capacity` 为空 / When 执行默认产能 SQL / Then 这些工作站产能更新为 `30.00`。
BDD: 已配置产能的工作站不被覆盖 -> Given admin 租户工作站已有非空产能 / When 执行默认产能 SQL / Then 原产能保持不变。
BDD: 其他租户不受影响 -> Given 非 admin 租户也存在工作站 / When 执行默认产能 SQL / Then 非 admin 租户数据不被修改。

## Verification

RED: `python -m pytest script\tests\test_mes_workstation_default_single_capacity_sql.py` -> FAIL，目标 SQL 文件不存在。
GREEN: `python -m pytest script\tests\test_mes_workstation_default_single_capacity_sql.py` -> PASS，2 tests。
GREEN: 执行前 SQL 只读统计 -> PASS，admin 租户 `workstation_count=93`、`missing_single_capacity_count=89`、`already_30_count=1`；测试租户 `missing_single_capacity_count=90`、`already_30_count=0`。
GREEN: 执行 SQL `sql/mysql/20260609_mes_workstation_default_single_capacity_30.sql` -> PASS，`pending_update_count=89`、`updated_to_default_count=89`、`remaining_missing_count=0`。
GREEN: 执行后 SQL 校验 -> PASS，admin 租户 `missing_single_capacity_count=0`、`default_30_count=90`；测试租户 `default_30_count=0`。
GREEN: 回滚边界只读校验 -> PASS，admin 租户 `30.00` 中本次更新 `update_time=2026-06-09 11:10:06` 为 89 条，原有 `30.00` 为 1 条。

## Blockers

None known.
