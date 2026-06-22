# Bug Regression Evidence: 20260622-edhr-print-policy-menu-id-collision-fix

## Bug Summary

- Bug summary: 维护仓真实页面 `deploy-test(v9)` 在测试服执行 `20260618_mes_edhr_print_policy_reissue_void.sql` 时，于 line 103 抛出 `Duplicate entry '900285' for key 'system_menu.PRIMARY'`，导致发布链路卡在“部署测试服”阶段。

## Expected Behavior

- print policy SQL 必须使用独立未冲突的 `system_menu` 号段，确保真实页面 `deploy-test` 能顺利跨过该 SQL，并继续后续 `mark-tested -> prod -> backup`。

## Reproduction

- Real path: 运行控制台页面 `http://127.0.0.1:48181/` -> `部署测试服` -> `release-20260621-page-full-flow-mainmerge-v9` -> operation `op-2026-06-22T011513436036700Z-42784c13-1bca-48e9-b0a9-fa51f2309f0a`
- Local regression command:
  - `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_print_policy_reissue_schema_sql.py -q`

## Root Cause

- `20260618_mes_edhr_print_policy_reissue_void.sql` 复用了 `900284-900292` 这一整段菜单号：
  - 测试服真实 `system_menu` 只读查询已确认 `900283-900285` 被 `eDHR交付驾驶舱 / 交付查询 / 交付项目创建` 占用。
  - 同一真实查询已确认 `900286-900289` 被 `eDHR验证包矩阵 / 验证包查询 / 验证包创建 / 追溯门禁评估` 占用。
  - 源码搜索同时证明 `20260618_mes_edhr_flow_intervention_log.sql` 也复用了 `900286-900292`。
- 因此 print policy SQL 在插入第二条菜单 `900285` 时，直接撞上真实测试库中已存在的 `eDHR交付项目创建`，触发主键冲突。
- 正式修复：将 print policy 菜单整体迁移到独立未占用的 `900338-900346`，并同步更新 fail-fast 校验和租户菜单合并使用的菜单 ID 列表。

## Regression Test Added Or Updated

- Updated: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_print_policy_reissue_schema_sql.py`
- Added regression: `test_print_policy_schema_uses_dedicated_menu_ids_and_avoids_existing_ranges`
- Contract:
  - SQL 必须使用 `900338-900346`
  - SQL 不得再复用 `900284-900292`

## RED

- `RED: python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_print_policy_reissue_schema_sql.py -q -> FAIL, 断言 '900338' 不在当前 SQL 中，证明旧 SQL 仍停留在冲突号段 900284-900292`

## GREEN

- `GREEN: python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_print_policy_reissue_schema_sql.py -q -> PASS`
- `GREEN: python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql -> PASS`

## Risk And Regression Scope

- Risk:
  - 后续新的 eDHR SQL 若再次复用 `900338-900346`，仍可能制造新的菜单号冲突。
  - print policy 菜单号变更会改变发布包输入，维护仓必须重新构建新包，不能继续沿用 `release-20260621-page-full-flow-mainmerge-v9`。
- Regression scope:
  - `20260618_mes_edhr_print_policy_reissue_void.sql`
  - `script/tests/test_edhr_print_policy_reissue_schema_sql.py`
  - 维护仓真实页面后续 `build-release -> deploy-test`

## Blockers And Follow-up

- Current blocker: 业务仓代码修复已完成，但维护仓尚未用新 `releaseTag` 重新走真实页面 `build-release -> deploy-test` 验证。
- Follow-up:
  - 回填维护仓主任务 `20260621-frontend-release-full-flow-main-merge-rerun`
  - 使用新的 `releaseTag` 从真实页面重新构建发布包并重走测试服链路

## Verification

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_print_policy_reissue_schema_sql.py -q`
- `python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql`
