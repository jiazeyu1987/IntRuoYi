# 故障证据：正式服 DCC NAS ACL 快照表缺失

## Bug Summary And Expected Behavior

正式服 NAS 管理点击“转移”时报错：`Table 'ruoyi-vue-pro.dcc_nas_acl_snapshot' doesn't exist`。预期行为是后端能查询或创建 NAS ACL snapshot，不应因缺少 ACL 快照表而失败。

## Reproduction Command Or Path

- 用户路径：正式服 `http://172.30.30.57:8081/` -> NAS 管理 -> 点击“转移”。
- 只读复现：正式服查询 `information_schema.tables` 中 `dcc_nas_acl_*` 表，返回数量 0。

## Root Cause

正式服数据库未执行 DCC NAS 权限快照/恢复建表脚本。后端 `DccNasAclSnapshotMapper` 在转移流程中查询 `dcc_nas_acl_snapshot`，MySQL 因表不存在抛出 `SQLSyntaxErrorException`。

## Regression Test Added Or Updated

未新增代码测试；仓库已有回归测试 `script/tests/test_dcc_nas_acl_snapshot_restore_sql.py` 覆盖迁移脚本幂等性、8 张表、关键唯一键和 base schema 同步。本次执行该测试并通过。

## RED Command And Expected Failure

- RED: 正式服只读 SQL 查询 `dcc_nas_acl_*` 表数量 -> FAIL，数量 0。
- RED: 用户点击“转移” -> FAIL，后端报 `dcc_nas_acl_snapshot` 缺表。

## GREEN Command And Passing Result

- GREEN: 测试服重复执行 `sql/mysql/20260527_dcc_nas_acl_snapshot_restore.sql` -> PASS。
- GREEN: 正式服执行 `sql/mysql/20260527_dcc_nas_acl_snapshot_restore.sql` -> PASS。
- GREEN: 正式服验证 SQL -> PASS，表数量 8、唯一键数量 8、原查询可正常执行。
- GREEN: `python -X utf8 -m pytest script\tests\test_dcc_nas_acl_snapshot_restore_sql.py -q` -> PASS，2 passed。

## Verification

- 正式服 `dcc_nas_acl_*` 表数量：8。
- 正式服关键唯一键数量：8。
- 测试服 `dcc_nas_acl_*` 表数量：8。
- 测试服关键唯一键数量：8。

## Risk And Regression Scope

- 风险：新增表为空表，不改既有业务数据；风险较低。
- 回归范围：NAS 管理转移、DCC NAS ACL 快照采集、权限恢复接口。
- 未修改代码、未修改 NAS 文件、未重启服务。

## Blockers And Follow-Up Actions

无阻塞。用户刷新正式服页面后可以重新点击“转移”。如果继续出现新错误，应继续按错误信息补齐对应缺失前置条件。
