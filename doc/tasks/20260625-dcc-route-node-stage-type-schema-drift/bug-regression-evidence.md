# Bug Regression Evidence：DCC 审阅矩阵 route node stage_type 运行时 schema 漂移

## Bug

- 现象：查询 `dcc_category_approval_route_node` 时，MySQL 报错 `Unknown column 'stage_type' in 'field list'`，导致 DCC 审阅矩阵节点查询失败。

## Expected

- 历史运行时库执行 DCC runtime schema repair 后，`stage_type` 及同批规则元数据列被幂等补齐，后端可按完整字段集正常查询 route node。

## Reproduction

- 代码回归入口：`mvn -pl yudao-module-dcc -Dtest=DccBaseSchemaTest#mysqlRuntimeRepairSchemaShouldUpgradeLegacyDccTables "-Dsurefire.failIfNoSpecifiedTests=false" test`
- 真实报错 SQL 证据：`SELECT ... stage_type ... FROM dcc_category_approval_route_node WHERE deleted = 0 AND (route_id = ?) AND tenant_id = 1`

## Root Cause

- `DccCategoryApprovalRouteNodeDO`、`20260513_dcc_base_schema.sql` 与 `yudao-module-dcc/src/test/resources/sql/create_tables.sql` 已经把 `stage_type`、`subject_label`、`marker`、`subject_type`、`subject_id`、`subject_name`、`subject_department_path`、`rule_remark` 视为正式表结构。
- 但历史库升级依赖的 `sql/mysql/20260515_dcc_runtime_schema_repair.sql` 只补了 `stage_code`、`stage_order`、`candidate_source_ids`、`require_all_approvals`，没有补这批 2026-06-25 审阅矩阵规则元数据列。
- 因此旧库未重新建表、只走 runtime repair 时，mapper 查询完整字段集会直接触发 `SQLSyntaxErrorException`。

## Regression test added or updated

- 更新 `ruoyi-vue-pro/yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/DccBaseSchemaTest.java`
- 在 `mysqlRuntimeRepairSchemaShouldUpgradeLegacyDccTables` 中新增断言，要求 runtime repair 必须覆盖 `stage_type` 及同批 7 个规则元数据列。

## RED

- `RED: mvn -pl yudao-module-dcc -Dtest=DccBaseSchemaTest#mysqlRuntimeRepairSchemaShouldUpgradeLegacyDccTables "-Dsurefire.failIfNoSpecifiedTests=false" test -> FAIL, DCC runtime repair schema must add the route-node stage_type metadata column`

## GREEN

- `GREEN: mvn -pl yudao-module-dcc -Dtest=DccBaseSchemaTest#mysqlRuntimeRepairSchemaShouldUpgradeLegacyDccTables "-Dsurefire.failIfNoSpecifiedTests=false" test -> PASS`

## Verification

- `mvn -pl yudao-module-dcc -Dtest=DccBaseSchemaTest#mysqlRuntimeRepairSchemaShouldUpgradeLegacyDccTables "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
- `python -X utf8 C:\Users\BJB110\.codex\skills\bug-regression-fix-loop\scripts\validate_bug_regression.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260625-dcc-route-node-stage-type-schema-drift\bug-regression-evidence.md` -> PASS

## Risk and regression scope

- 本次只扩展 DCC runtime schema repair 的幂等补列范围，不改业务查询、mapper 或返回合同。
- 影响范围限定在历史库升级路径；新库建表路径原本已含这些列。
- 当前未额外执行真实数据库写入，因为本任务按门禁限定为源码与定向单测闭环。

## Blockers

- 无当前任务阻塞。
- 另有与本任务无关的 `DccBaseSchemaTest.mysqlSchemaShouldCoverEveryDccDoTableAndColumn` 失败，提示 `dcc_category_view_matrix_rule` 运行时 schema 覆盖缺口；该问题在本次修复中仅记录，不扩展处理范围。
