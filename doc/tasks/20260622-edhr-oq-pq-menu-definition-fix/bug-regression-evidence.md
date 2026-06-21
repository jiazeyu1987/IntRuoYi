# Bug Regression Evidence: eDHR OQ/PQ 菜单定义冲突

## Bug Summary

维护仓真实页面 `deploy-test(v5)` 在测试服执行 `20260618_mes_edhr_oq_pq_execution_deviation.sql` 时失败，错误为 `Invalid eDHR OQ/PQ button menu definition; cannot merge tenant package menu_ids`。

## Expected Behavior

`20260618_mes_edhr_oq_pq_execution_deviation.sql` 必须使用独立且正确的 OQ/PQ 页面与按钮菜单定义，并能在真实测试库把测试租户菜单与角色绑定顺利合并，不得因复用其他 eDHR 菜单号段而中断页面发布链路。

## Reproduction

- 真实页面路径：运行控制台 `http://127.0.0.1:48181/` -> `部署测试服` -> `release-20260621-page-full-flow-mainmerge-v5`
- 失败 evidence：维护仓 operation `op-2026-06-21T224939775740400Z-71e88cac-530c-41f0-a189-d2ca59292b50`
- 本地回归命令：`python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_oq_pq_schema_sql.py -q`

## Root Cause

`sql/mysql/20260618_mes_edhr_oq_pq_execution_deviation.sql` 把 OQ/PQ 菜单定义写死在 `900290-900295`。只读核对源码与真实测试库确认：

- `900290-900292` 与 `20260618_mes_edhr_flow_intervention_log.sql`、`20260618_mes_edhr_print_policy_reissue_void.sql` 存在直接复用。
- `900293-900295` 已被 `20260618_mes_edhr_unified_change_impact.sql` 占用；测试服真实 `system_menu` 里这三条当前就是 `eDHR统一变更*`。
- 页面发布执行时，OQ/PQ SQL 先插入了 `900290-900292`，但在校验 `900293-900295` 按钮菜单定义时命中统一变更现有行，于是 fail fast。

## Regression Test Added Or Updated

- 更新：`D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_oq_pq_schema_sql.py`
- 新增契约：`test_oq_pq_schema_uses_dedicated_menu_ids_and_normalizes_legacy_rows`

## RED

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_oq_pq_schema_sql.py -q` -> FAIL，新增契约要求 OQ/PQ SQL 改用 `900332-900337` 并吸收 legacy 残留，但旧 SQL 仍停留在 `900290-900295` 且缺少 legacy 映射/清理逻辑。
RED: `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_oq_pq_schema_sql.py -q` -> FAIL，新增契约要求 OQ/PQ SQL 改用 `900332-900337` 并吸收 legacy 残留，但旧 SQL 仍停留在 `900290-900295` 且缺少 legacy 映射/清理逻辑。

## GREEN

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_oq_pq_schema_sql.py -q` -> PASS
- `python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql` -> PASS
GREEN: `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_oq_pq_schema_sql.py -q` -> PASS
GREEN: `python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql` -> PASS

## Fix Summary

- 将 OQ/PQ 正式菜单号段整体迁移到独立未占用的 `900332-900337`。
- 新增 `tmp_mes_edhr_oq_pq_legacy_menu_map`，用于吸收旧 OQ/PQ 残留签名，并在正式插入新菜单前清理旧 OQ/PQ `system_menu`。
- 在测试租户 `menu_ids` 合并时，用 legacy 映射把旧 OQ/PQ 菜单 ID 归一到新号段。
- 在测试租户角色菜单绑定前，先删除 legacy OQ/PQ `system_role_menu` 绑定，再补入新号段菜单。

## Risk And Regression Scope

- 影响范围限定在 OQ/PQ SQL 切片和对应测试契约。
- 迁移保留 legacy 映射，目的是吸收测试库里已经落下的旧 OQ/PQ 页面/按钮残留，避免重建发布包后再次卡在同一位置。
- 本次修复会改变发布包输入；维护仓必须使用新的 `releaseTag` 重新 `build-release -> deploy-test`，旧 `release-20260621-page-full-flow-mainmerge-v5` 不能继续使用。

## Blockers And Follow-up

- 无代码级 blocker。
- 后续必须回维护仓重新构建新包，并通过真实页面从测试服开始重走整条发布链路。

## Verification

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_oq_pq_schema_sql.py -q`
- `python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql`
