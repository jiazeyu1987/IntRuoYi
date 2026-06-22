# Bug Regression Evidence: 20260622-edhr-dhr-template-menu-id-collision-fix

## Bug Summary

- Bug summary: 维护仓真实页面 `deploy-test(v10)` 在测试服执行 `20260618_mes_edhr_dhr_template_lifecycle.sql` 时，于 line `120` 抛出 `Duplicate entry '900293' for key 'system_menu.PRIMARY'`，导致发布链路卡在“部署测试服”阶段。

## Expected Behavior

- DHR 模板 SQL 必须使用独立未冲突的 `system_menu` 按钮号段，确保真实页面 `deploy-test` 能顺利跨过该 SQL，并继续后续 `mark-tested -> prod -> backup`。

## Reproduction

- Real path: 运行控制台页面 `http://127.0.0.1:48181/` -> `部署测试服` -> `release-20260621-page-full-flow-mainmerge-v10` -> operation `op-2026-06-22T031709289783300Z-b87c3859-b5bf-4f2c-b03f-008cf8d5e7b3`
- Local regression command:
  - `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_dhr_template_schema_sql.py -q`

## Root Cause

- `20260618_mes_edhr_dhr_template_lifecycle.sql` 复用了 `900293-900298` 这一段按钮菜单号：
  - 测试服真实 `system_menu` 只读查询已确认 `900290-900292` 是 DHR 模板页面/查询/创建。
  - 同一真实查询已确认 `900293-900299` 被 `20260618_mes_edhr_unified_change_impact.sql` 的“eDHR统一变更 / 创建 / 提交 / 审批 / 生效申请 / 影响范围 / 事件”整段占用。
- 因此 DHR 模板 SQL 在插入第一条按钮菜单 `900293` 时，直接撞上真实测试库中已存在的 `eDHR统一变更`，触发主键冲突。
- 正式修复：将 DHR 模板按钮菜单整体迁移到独立未占用的 `900347-900352`，并同步更新 fail-fast 校验和租户菜单合并使用的菜单 ID 列表。

## Regression Test Added Or Updated

- Updated: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_dhr_template_schema_sql.py`
- Added regression: `test_dhr_template_schema_uses_dedicated_button_menu_ids_and_avoids_unified_change_range`
- Contract:
  - SQL 必须使用 `900347-900352`
  - SQL 不得再复用 `900293-900299`

## RED

- `RED: python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_dhr_template_schema_sql.py -q -> FAIL, 断言 '900347' 不在当前 SQL 中，证明旧 SQL 仍停留在冲突号段 900293-900298`

## GREEN

- `GREEN: python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_dhr_template_schema_sql.py -q -> PASS`
- `GREEN: python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql -> PASS`

## Risk And Regression Scope

- Risk:
  - 后续新的 eDHR SQL 若再次复用 `900347-900352`，仍可能制造新的菜单号冲突。
  - DHR 模板菜单号变更会改变发布包输入，维护仓必须重新构建新包，不能继续沿用 `release-20260621-page-full-flow-mainmerge-v10`。
- Regression scope:
  - `20260618_mes_edhr_dhr_template_lifecycle.sql`
  - `script/tests/test_edhr_dhr_template_schema_sql.py`
  - 维护仓真实页面后续 `build-release -> deploy-test`

## Blockers And Follow-up

- Current blocker: 业务仓代码修复完成后，维护仓仍需用新 `releaseTag` 重新走真实页面 `build-release -> deploy-test` 验证。
- Follow-up:
  - 回填维护仓主任务 `20260621-frontend-release-full-flow-main-merge-rerun`
  - 将本次修复并入 clean release backend worktree
  - 使用新的 `releaseTag` 从真实页面重新构建发布包并重走测试服链路

## Verification

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_dhr_template_schema_sql.py -q`
- `python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql`
