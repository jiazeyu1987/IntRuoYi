# Bug Regression Evidence

## Bug Summary

`release-20260627-2147-head-full-v14` 测试服部署执行 `20260624_dcc_view_matrix_test_tenant_prereq.sql` 时失败，错误为 `VIEW_MATRIX_TEST_PREREQ_DEPT_RESOLUTION_FAILED`。

## Expected Behavior

测试租户已有部分历史 DCC 部门时，prerequisite 应按计划组织树补齐缺失父链，并能唯一解析部门、用户和负责人关系。

## Reproduction

RED: runtime-control-deploy-test-20260627-v14 -> FAIL，operation `op-2026-06-27T140529058593900Z-da047d1c-947c-4985-846f-f9aad9396d1a` 在测试服 required SQL 阶段复现失败。

## Root Cause

旧 SQL 用父部门名称解析节点，测试租户存在 `顶级部门/质量体系中心/QA/QC/QMS` 的部分历史组织树但缺少完整 `瑛泰医疗/注册服务中心/注册部` 父链，导致计划部门无法按预期父级唯一解析。

## Regression Test

- `script/tests/test_dcc_view_matrix_independent_seed_sql.py` 增加父级按计划 key 解析契约。
- `script/dcc_view_matrix_test_tenant_prereq_sql_test.py` 增加辅助脚本 SQL 契约。

## RED

RED: regression-contract-before-fix -> FAIL，预期原因：旧 SQL 缺少 `tmp_dcc_view_matrix_test_parent_plan` / `tmp_dcc_view_matrix_test_grand_plan`，且存在仅按父名称解析的旧路径。

## GREEN

GREEN: `python -X utf8 -m pytest script\tests\test_dcc_view_matrix_independent_seed_sql.py script\tests\test_dcc_view_matrix_excel_seed_sql.py -q` -> PASS，`7 passed`。

GREEN: `python -X utf8 script\dcc_view_matrix_test_tenant_prereq_sql_test.py` -> PASS。

GREEN: UTF-8 临时文件测试服 dry-run -> PASS，事务内解析 `17` 个部门、`16` 个用户、`8` 条负责人关系并回滚。

## Verification

- 定向 SQL 契约测试通过，证明修复后的 prerequisite 使用计划 key 与父级 ID 解析部门。
- 发布迁移策略门禁通过，证明 SQL 元数据仍满足发布扫描契约。
- 测试服 UTF-8 dry-run 通过，证明真实测试租户数据形态下不再触发原始错误。

## Risk And Regression Scope

风险范围限定测试环境 prerequisite SQL；生产和备份不执行该测试租户前置脚本。修复不改变 DCC seed 主体规则，只修正测试租户前置数据解析。

## Blockers And Follow-up

无。下一步需重新构建新候选包，并从运行控制台重新执行测试服部署。
