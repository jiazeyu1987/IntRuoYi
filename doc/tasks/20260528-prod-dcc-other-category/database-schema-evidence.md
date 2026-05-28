# 数据证据：正式服 NAS 转移缺少 DCC“其他”类别

## Data Change Goal And Affected Entities

目标是在正式服和测试服真实租户中补齐 DCC 文件类别“其他”，用于 NAS 管理转移时作为模板类别。受影响实体：

- `dcc_file_category`
- `dcc_file_category_permission_rule`
- `dcc_file_category_distribution_rule`
- `dcc_file_category_training_rule`
- `dcc_category_approval_route`
- `dcc_category_approval_route_node`

## Database Engine And Migration Tool

- 数据库：MySQL，运行在 `intruoyi-mysql` 容器中。
- 执行方式：通过 SSH 进入测试服 `172.30.30.58` 与正式服 `172.30.30.57`，使用 `mysql` CLI 执行既有种子 SQL。
- 种子文件：`sql/mysql/20260526_dcc_other_template_category.sql`。

## Schema Migration Fixture Seed Index Or Constraint Changes

- 未修改表结构、索引或约束。
- 执行既有可重复种子 SQL：以真实租户启用的“产品技术要求”为来源，创建或更新启用的“其他”类别，并复制审批路线、权限、分发和培训规则。
- 种子 SQL 会在缺少来源模板、来源审批路线缺失、来源或目标类别重复时 fail fast。

## Data Safety Analysis

- RED 查询确认执行前正式服和测试服真实租户均没有启用“其他”，不存在覆盖已有“其他”的风险。
- 种子 SQL 使用唯一编码 `DCC_OTHER_TEMPLATE_<sourceCategoryId>`，重复执行不会生成第二个启用“其他”。
- 只补真实租户 `tenant_id=1`，不把 `tenant_id=0` 系统基线行作为 NAS 转移模板。

## Rollback Or Recovery Plan

如需回滚本次数据补齐，应先确认没有使用该类别生成的 DCC 文件，再按类别 `id=906104` 删除或软删相关治理数据：

```sql
UPDATE dcc_file_category SET deleted = 1, active = 0, updater = 'rollback-dcc-other-template', update_time = NOW()
WHERE id = 906104 AND name = '其他' AND creator = 'dcc-other-template-seed';
UPDATE dcc_category_approval_route SET deleted = 1, active = 0, updater = 'rollback-dcc-other-template', update_time = NOW()
WHERE category_id = 906104 AND creator = 'dcc-other-template-seed';
```

路线节点和规则表可按对应 route/category 继续软删。正常不建议回滚，因为 NAS 转移依赖该类别。

## BDD Scenarios

BDD: 正式服 NAS 转移可找到 DCC 其他类别 -> Given 正式服 DCC 文件类别存在唯一启用的“其他” / When NAS 管理发起转移 / Then 前端不再因缺少模板类别而阻断转移。

BDD: DCC 其他类别治理数据完整 -> Given “其他”类别由“产品技术要求”模板复制 / When 转移生成 DCC 文件 / Then 审批路线、权限、分发和培训规则按模板存在。

## RED Command And Expected Failure

- RED: 正式服只读 SQL 查询 `dcc_file_category WHERE name='其他' AND active=1 AND deleted=0` -> FAIL，真实租户无记录。
- RED: 测试服只读 SQL 查询同上 -> FAIL，真实租户无记录。

## GREEN Command And Passing Result

- GREEN: 测试服执行 `sql/mysql/20260526_dcc_other_template_category.sql` -> PASS。
- GREEN: 正式服执行 `sql/mysql/20260526_dcc_other_template_category.sql` -> PASS。
- GREEN: 正式服重复执行同一 SQL -> PASS，启用“其他”仍为 1。

## Migration Verification

- 正式服：`active_other_count tenant_id=1 count=1`。
- 正式服：`other_route_count tenant_id=1 category_id=906104 count=1`。
- 正式服：`other_node_count tenant_id=1 category_id=906104 count=4`。
- 测试服同样为 `count=1/1/4`。

## Blockers

无阻塞。前端可刷新正式服页面后重新点击 NAS 管理“转移”。
