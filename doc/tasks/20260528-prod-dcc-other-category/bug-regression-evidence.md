# 故障证据：正式服 NAS 转移缺少 DCC“其他”类别

## Bug Summary And Expected Behavior

正式服务器 NAS 管理点击“转移”时报错：`DCC 模板类别缺少启用的“其他”，请先在 DCC 文件类别中补齐后再转移`。

预期行为：正式服 DCC 文件类别中应存在唯一启用的“其他”模板类别，NAS 转移弹窗能自动选中该类别并继续转移。

## Reproduction Command Or Path

- 前端路径：正式服 `http://172.30.30.57:8081/` -> NAS 管理 -> 点击“转移”。
- 只读复现 SQL：查询 `dcc_file_category` 中 `name='其他' AND active=1 AND deleted=0`，执行前真实租户无记录。

## Root Cause

NAS 管理前端在转移前调用 `/dcc/file-categories` 并只接受启用类别。正式服真实租户缺少启用的 DCC 文件类别“其他”，所以前端按设计 fail fast 阻断转移。仓库中已存在补齐该类别和治理数据的种子 SQL，但测试服/正式服尚未执行。

## Regression Test Added Or Updated

本次没有新增代码回归测试；修复为正式服/测试服数据补齐，使用可重复执行种子 SQL 和数据库 GREEN 查询作为回归证据。既有前端逻辑保持不变。

## RED Command And Expected Failure

- RED: 正式服只读 SQL 查询 -> FAIL，`active_other_count` 无返回。
- RED: 测试服只读 SQL 查询 -> FAIL，`active_other_count` 无返回。

## GREEN Command And Passing Result

- GREEN: 测试服执行 `sql/mysql/20260526_dcc_other_template_category.sql` -> PASS。
- GREEN: 正式服执行 `sql/mysql/20260526_dcc_other_template_category.sql` -> PASS。
- GREEN: 正式服重复执行同一 SQL 后验证 -> PASS，启用“其他”仍为 1，审批路线 1 条，路线节点 4 个。

## Verification

- 正式服 `tenant_id=1`：启用“其他”数量 1，类别 `id=906104`，审批路线 1 条，路线节点 4 个。
- 测试服 `tenant_id=1`：启用“其他”数量 1，类别 `id=906104`，审批路线 1 条，路线节点 4 个。
- 正式服重复执行种子 SQL 后数量不变，未生成重复类别。

## Risk And Regression Scope

- 风险：新增 DCC 文件类别会进入文件类别列表；该类别是 NAS 转移依赖的模板类别，属于预期数据。
- 回归范围：NAS 管理转移、DCC 文件类别列表、DCC 审批路线。
- 未改代码、未改表结构、未触碰 NAS 文件。

## Blockers And Follow-Up Actions

无阻塞。用户刷新正式服前端后可以重新点击“转移”。
