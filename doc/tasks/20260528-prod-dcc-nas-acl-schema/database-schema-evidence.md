# 数据库证据：正式服 DCC NAS ACL 快照表缺失

## Data Change Goal And Affected Entities

目标是补齐正式服 DCC NAS 权限快照/恢复功能所需的整组表，避免 NAS 管理转移时查询 ACL snapshot 因缺表失败。受影响实体：

- `dcc_nas_acl_snapshot`
- `dcc_nas_acl_directory_snapshot`
- `dcc_nas_acl_descriptor`
- `dcc_nas_acl_ace`
- `dcc_nas_acl_identity_mapping`
- `dcc_nas_acl_restore_plan`
- `dcc_nas_acl_restore_plan_item`
- `dcc_nas_acl_restore_log`

## Database Engine And Migration Tool

- 数据库：MySQL，运行在 `intruoyi-mysql` 容器中。
- 执行方式：SSH 到正式服 `172.30.30.57` 与测试服 `172.30.30.58`，使用容器内 `mysql` CLI 执行。
- 迁移脚本：`sql/mysql/20260527_dcc_nas_acl_snapshot_restore.sql`。

## Schema Migration Fixture Seed Index Or Constraint Changes

- 创建 8 张 `dcc_nas_acl_*` 表。
- 每张表包含租户字段、审计字段、软删除字段和主键。
- 创建 8 个关键唯一键，以及任务、状态、SID、descriptor 等查询索引。
- 未修改既有业务表，未删除或更新业务数据。

## Data Safety Analysis

- 脚本使用 `CREATE TABLE IF NOT EXISTS`，对已存在表幂等。
- 脚本无 `DROP TABLE`、`TRUNCATE TABLE`、面向 DCC 数据表的 `DELETE`。
- 测试服已存在 8 张表，重复执行脚本成功，证明对已有结构无破坏。
- 正式服执行前 `dcc_nas_acl_*` 表数量为 0，因此本次只新增缺失表。

## Rollback Or Recovery Plan

正常不建议回滚，因为 NAS 转移权限快照依赖这些表。若必须回滚，且确认没有任何 NAS ACL 快照/恢复数据，可删除这 8 张新表；如果已有数据，应先导出备份再处理。

```sql
DROP TABLE dcc_nas_acl_restore_log;
DROP TABLE dcc_nas_acl_restore_plan_item;
DROP TABLE dcc_nas_acl_restore_plan;
DROP TABLE dcc_nas_acl_identity_mapping;
DROP TABLE dcc_nas_acl_ace;
DROP TABLE dcc_nas_acl_descriptor;
DROP TABLE dcc_nas_acl_directory_snapshot;
DROP TABLE dcc_nas_acl_snapshot;
```

## BDD Scenarios

BDD: NAS 转移权限快照表存在 -> Given 正式服发起 NAS 转移 / When 后端查询最近一次 ACL snapshot / Then `dcc_nas_acl_snapshot` 表存在且查询不会因缺表失败。

BDD: NAS ACL 快照恢复整组表完整 -> Given NAS 转移需要采集与恢复权限快照 / When 迁移脚本执行 / Then 8 张 `dcc_nas_acl_*` 表及关键唯一键/索引全部存在。

## RED Command And Expected Failure

- RED: 正式服 `information_schema.tables` 查询 `table_name LIKE 'dcc_nas_acl%'` -> FAIL，返回数量 0。

## GREEN Command And Passing Result

- GREEN: 测试服执行 `sql/mysql/20260527_dcc_nas_acl_snapshot_restore.sql` -> PASS。
- GREEN: 正式服执行 `sql/mysql/20260527_dcc_nas_acl_snapshot_restore.sql` -> PASS。
- GREEN: `python -X utf8 -m pytest script\tests\test_dcc_nas_acl_snapshot_restore_sql.py -q` -> PASS，2 passed。

## Migration Verification

- 正式服：`dcc_nas_acl_*` 表数量 8。
- 正式服：关键唯一键数量 8。
- 正式服：原报错查询 `dcc_nas_acl_snapshot WHERE transfer_task_id = -1 AND tenant_id = 1` 可正常执行。
- 测试服：`dcc_nas_acl_*` 表数量 8，关键唯一键数量 8。

## Blockers

无阻塞。用户刷新正式服页面后可重新点击 NAS 管理“转移”。
