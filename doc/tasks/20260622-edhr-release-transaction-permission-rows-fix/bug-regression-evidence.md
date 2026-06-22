# Bug Regression Evidence: 20260622-edhr-release-transaction-permission-rows-fix

## Bug Summary

- 维护仓真实页面 `上线正式服(release-20260621-page-full-flow-mainmerge-v12)` 失败于 `20260618_mes_edhr_release_transaction_lifecycle.sql` line `341`，报错 `Missing eDHR release transaction permission rows; cannot merge tenant package menu_ids`。

## Expected

- 即使正式库里已存在 legacy `900263/900264` 菜单 id，只要它们属于 eDHR 放行提交/审批能力，发布 SQL 也应先纠正到当前 submit/approve 权限契约，再继续 lifecycle 的 permission 合并门禁，不能把旧 permission 漂移带到正式服失败。

## Reproduction

- 真实路径：运行控制台前端页面 `上线正式服(v12)`，operation `op-2026-06-22T074300534524700Z-82f9bc5a-9e16-466d-97ec-fe9173debb83`。
- 失败证据：维护仓日志 `D:\ProjectPackage\Int\IntRuoyiMaintance\runtime\runtime-control\logs\op-2026-06-22T074300534524700Z-82f9bc5a-9e16-466d-97ec-fe9173debb83.log` 证明 `20260618_mes_edhr_release_precheck_engine.sql` 已先 `APPLIED`，随后 `20260618_mes_edhr_release_transaction_lifecycle.sql` 在 line `341` 失败。
- 本地复现命令：`python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_release_precheck_schema_sql.py -q`。

## Root Cause

- `sql/mysql/20260618_mes_edhr_release_precheck_engine.sql` 对 `900263/900264` 当前只有“缺失插入”逻辑：如果正式库已存在 legacy 同 id 记录，但 permission 不是当前 `mes:pro-edhr-release:submit/approve`，插入会因为 `id` 已存在而跳过。
- `sql/mysql/20260618_mes_edhr_release_transaction_lifecycle.sql` 后续又强制要求 `submit/approve/reject/withdraw/event-query` 五条 permission 都存在，因此 prod 会出现“system_menu id 还在，但 permission 契约不齐”的失败。

## Regression Test Added Or Updated

- 更新 `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_release_precheck_schema_sql.py`
- 新增测试：`test_edhr_release_precheck_normalizes_legacy_submit_and_approve_permissions`
- 契约要求：release precheck SQL 必须包含 `UPDATE system_menu`，显式把 `900263` 纠正到 `mes:pro-edhr-release:submit`，把 `900264` 纠正到 `mes:pro-edhr-release:approve`。

## RED:

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_release_precheck_schema_sql.py -q` -> `FAIL`
- 预期失败原因：当前 SQL 缺少 `UPDATE system_menu` legacy permission 纠偏语句，断言 `UPDATE `system_menu`` 不存在。

## GREEN:

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_release_precheck_schema_sql.py -q` -> `6 passed`
- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_release_transaction_schema_sql.py -q` -> `4 passed`
- `python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql` -> `status=passed, migrationCount=186`

## Verification

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_release_precheck_schema_sql.py -q`
- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_release_transaction_schema_sql.py -q`
- `python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql`

## Risk and Regression Scope

- 修复范围仅限 eDHR 放行预检菜单中的 `900263/900264` legacy permission 纠偏，不引入 fallback，不改正式服数据，不改维护仓发布脚本。
- 影响面是后续所有 `test/backup/prod` 环境执行 `20260618_mes_edhr_release_precheck_engine.sql` 的场景；若已有老菜单 id 但 permission 漂移，本修复会把其标准化到当前发布契约。
- 未触碰 `20260618_mes_edhr_release_transaction_lifecycle.sql` 的事件表、package merge、role_menu 合并逻辑，生命周期 SQL 现有契约测试保持通过。

## Blockers and Follow-up Actions

- 仍需将本次修复提交到业务后端仓，并同步到 clean release backend worktree `D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-mainmerge-release-clean`。
- 维护仓主任务需回写“发布输入已变化，必须改用新的 releaseTag 从真实页面重新执行 build-release -> deploy-test -> mark-tested -> prod -> backup”。