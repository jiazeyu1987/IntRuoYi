# Database Schema Evidence

## Data Change Goal

修复测试租户 DCC view matrix prerequisite seed 在测试租户已有部分历史组织树时的父级解析方式，确保发布 SQL 能幂等补齐完整测试组织树。

## Affected Entities

- `system_dept`
- `system_users`
- DCC view matrix prerequisite 临时表

## Database Engine And Migration Tool

- Database engine: MySQL 8.0。
- Migration tool: IntRuoyi release required SQL 执行链路。

## Changes

- `sql/mysql/20260624_dcc_view_matrix_test_tenant_prereq.sql` 增加计划表副本 `tmp_dcc_view_matrix_test_parent_plan` 与 `tmp_dcc_view_matrix_test_grand_plan`，避免 MySQL reopen temp table 问题。
- 父级解析从仅按父部门名称改为按 `parent_key` 与具体 `parent_id` 定位。
- 同步辅助脚本 `script/dcc_view_matrix_test_tenant_prereq_20260624.sql`。

## Data Safety

- SQL 限定 `tenant_id=122`，非测试租户直接失败。
- 验证使用测试服事务内 dry-run 并最终 `ROLLBACK`，不持久化验证数据。
- 未引入 fallback、降级或吞异常。

## Rollback Or Recovery Plan

如发布 SQL 出现异常，运行控制台发布会 fail fast 阻断；回滚方式为停止使用当前候选包，修复 SQL 后重新构建新候选发布包，不手工改测试租户数据绕过。

## BDD Scenarios

BDD: 测试租户已有部分 DCC 历史部门 -> Given 测试租户仅已有 `质量体系中心` 及 `QA/QC/QMS` When 执行 DCC view matrix prerequisite Then SQL 应补齐 `瑛泰医疗/注册服务中心/注册部` 等缺失父链，并按父级 key 唯一解析所有计划部门。

## RED

RED: runtime-control-deploy-test-20260627-v14 -> FAIL，真实运行控制台测试服部署 operation `op-2026-06-27T140529058593900Z-da047d1c-947c-4985-846f-f9aad9396d1a` 在 `20260624_dcc_view_matrix_test_tenant_prereq.sql` 失败：`VIEW_MATRIX_TEST_PREREQ_DEPT_RESOLUTION_FAILED`。

## GREEN

GREEN: targeted-regression-tests -> PASS，`python -X utf8 -m pytest script\tests\test_dcc_view_matrix_independent_seed_sql.py script\tests\test_dcc_view_matrix_excel_seed_sql.py -q` -> `7 passed`。

GREEN: release-migration-policy-gate -> PASS，`python -X utf8 script\release\run-release-migration-policy-gate.py --sql-root sql\mysql` -> `status=passed`、`migrationCount=218`。

GREEN: test-server-utf8-rollback-dryrun -> PASS，事务内输出 `dryrun_department_count=17`、`dryrun_user_count=16`、`dryrun_leader_count=8` 后 `ROLLBACK`，未触发 prerequisite 错误。

## Migration Verification

发布迁移策略门禁通过，`20260624_dcc_view_matrix_test_tenant_prereq` 纳入扫描且限定 `allowedEnvironments=test`。

## Blockers

无。
