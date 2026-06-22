# Bug Regression Evidence: 20260622-edhr-release-transaction-permission-rows-fix

## Bug Summary

- 维护仓真实页面 `上线正式服(release-20260621-page-full-flow-mainmerge-v14)` 失败于 `20260618_mes_edhr_release_transaction_lifecycle.sql` line `341`，报错 `Missing eDHR release transaction permission rows; cannot merge tenant package menu_ids`。
- 只读对比正式库与测试库后确认：正式库 `900266/900267/900268` 仍被 `eDHR流转单 / eDHR流转单查询 / eDHR流转单生成` 占用，而测试库同一职责位已是 `900353/900354/900355` 的放行事务菜单，说明当前 release transaction lifecycle SQL 仍复用 traveler 号段。

## Expected

- `20260618_mes_edhr_release_transaction_lifecycle.sql` 必须为 `reject / withdraw / event-query` 使用独立且未冲突的放行事务菜单号段，不能继续复用 traveler 的 `900266/900267/900268`。
- 修复后的 SQL 重新进入发布包后，真实页面 `promote-prod` 不得再因 release transaction permission 行缺失在正式服失败。

## Reproduction

- 真实路径：运行控制台前端页面 `上线正式服(v14)`，operation `op-2026-06-22T112009502106400Z-21cf8b20-6eca-494a-9404-1d16285d1ad1`。
- 失败证据：维护仓日志 `D:\ProjectPackage\Int\IntRuoyiMaintance\runtime\runtime-control\logs\op-2026-06-22T112009502106400Z-21cf8b20-6eca-494a-9404-1d16285d1ad1.log` 证明 `20260618_mes_edhr_release_precheck_engine.sql` 已先成功，随后 `20260618_mes_edhr_release_transaction_lifecycle.sql` 在 line `341` 失败。
- 现场核对：只读查询正式服与测试服 `system_menu` 的 `900260-900268` 及 `mes:pro-edhr-release:%` 权限菜单，正式服仍保留 traveler 号段，测试服已经是 `900353/900354/900355`。
- 本地复现命令：`python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\tests\test_edhr_release_transaction_schema_sql.py -q`。

## Root Cause

- 当前 `sql/mysql/20260618_mes_edhr_release_transaction_lifecycle.sql` 仍把 `eDHR放行驳回 / eDHR放行撤回 / eDHR放行事务事件查询` 绑定到 `900266/900267/900268`。
- 但 `sql/mysql/20260618_mes_edhr_traveler_instance_binding.sql` 已明确把 `900266/900267/900268` 作为 traveler 菜单号段使用，正式库现场也证明这三条 id 已长期被 traveler 占用。
- 因此 lifecycle SQL 在正式服既无法插入新的放行事务菜单，也拿不到 `reject / withdraw / event-query` 三条目标 permission，最终在 permission 合并门禁处 fail fast。

## Regression Test Added Or Updated

- 更新 `D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\tests\test_edhr_release_transaction_schema_sql.py`
- 新增测试：`test_release_transaction_lifecycle_uses_dedicated_menu_ids_not_traveler_slots`
- 契约要求：
  - release transaction lifecycle SQL 必须使用 `900353/900354/900355`
  - SQL 中不得继续出现 `SELECT 900266/900267/900268` 的放行事务菜单定义
  - package merge 与 `system_role_menu` 合并必须同步改到 `900353/900354/900355`

## RED:

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\tests\test_edhr_release_transaction_schema_sql.py -q` -> `FAIL`
- 预期失败原因：当前 SQL 仍使用 `900266/900267/900268`，缺少 `900353/900354/900355` 号段与对应 merge 片段。

## GREEN:

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\tests\test_edhr_release_transaction_schema_sql.py -q` -> `5 passed`
- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\tests\test_edhr_traveler_schema_sql.py -q` -> `4 passed`
- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\tests\test_edhr_release_precheck_schema_sql.py -q` -> `6 passed`
- `python -X utf8 D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\sql\mysql` -> `status=passed, migrationCount=186`

## Verification

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\tests\test_edhr_release_transaction_schema_sql.py -q`
- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\tests\test_edhr_traveler_schema_sql.py -q`
- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\tests\test_edhr_release_precheck_schema_sql.py -q`
- `python -X utf8 D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean\sql\mysql`

## Risk and Regression Scope

- 修复范围仅限 `20260618_mes_edhr_release_transaction_lifecycle.sql` 的三条放行事务按钮菜单号段和对应 merge 逻辑，不引入 fallback，不改正式服数据，不改维护仓发布脚本。
- 影响面是所有首次在 `test/backup/prod` 应用该 lifecycle SQL 的环境；其中正式库最关键，因为 traveler 号段冲突正是在真实正式库暴露。
- 已补跑 traveler 菜单契约与 release precheck 契约，确认本次修复不会覆盖 traveler 号段，也不会回退上一轮 `submit/approve` 漂移修复。

## Blockers and Follow-up Actions

- 仍需将 clean release backend worktree 的本次修复提交到当前发布分支。
- 维护仓主任务需继续回写“发布输入已变化，必须改用新的 releaseTag 从真实页面重新执行 build-release -> deploy-test -> mark-tested -> prod -> backup”。
