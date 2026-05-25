# 缺陷回归证据：展柜名称后缀统一

## Bug Summary

展柜管理列表中的 `showroom_hall.name` 仍以“展厅”结尾，`showroom_hall.name_en` 仍以 `Hall` 结尾，与当前后台统一使用“展柜”术语的要求不一致。

## Expected Behavior

- 中文展柜名称只在尾缀位置从“展厅”改为“展柜”。
- 英文展柜名称只在尾缀位置从 `Hall` 改为 `Showcase`。
- 展柜编码、产品映射、描述、发布与审批链路不变化。

## Reproduction

- 只读 SQL：
  `docker exec int-ruoyi-mysql mysql --default-character-set=utf8mb4 -uroot -p123456 -D ruoyi-vue-pro -e "SELECT id, hall_code, name, name_en FROM showroom_hall WHERE deleted = 0 ORDER BY display_order, id;"`
- 复现结果：8 条展柜名称均存在旧尾缀，例如 `心内介植入展厅 / Cardiac Intervention Implant Hall`。

## Root Cause

展柜名称来自 `showroom_hall` 持久化数据；前端 `HallListTable` 如实展示接口返回值。此前已统一前端菜单和表单文案，但运行库数据与 Excel 种子 SQL 仍保留旧后缀。

## Regression Test

- 新增 `script/tests/test_showroom_sql_scripts.py::test_showroom_hall_name_suffix_patch_updates_only_name_suffixes`
- 更新 `script/tests/test_showroom_excel_seed_tooling.py::test_showroom_excel_seed_script_matches_committed_sql`

## RED

RED: `python -X utf8 -m pytest script/tests/test_showroom_sql_scripts.py::test_showroom_hall_name_suffix_patch_updates_only_name_suffixes` -> FAIL，缺少 `sql/mysql/20260525_showroom_hall_name_suffix_showcase.sql`。

RED: `python -X utf8 -m pytest script/tests/test_showroom_excel_seed_tooling.py::test_showroom_excel_seed_script_matches_committed_sql` -> FAIL，生成 SQL 仍包含 `心内介植入展厅`，缺少 `心内介植入展柜`。

## GREEN

GREEN: `python -X utf8 -m pytest script/tests/test_showroom_sql_scripts.py::test_showroom_hall_name_suffix_patch_updates_only_name_suffixes` -> PASS。

GREEN: `python -X utf8 -m pytest script/tests/test_showroom_excel_seed_tooling.py::test_showroom_excel_seed_script_matches_committed_sql` -> PASS。

GREEN: 执行 `sql/mysql/20260525_showroom_hall_name_suffix_showcase.sql` 后只读核对 -> PASS，8 条展柜均为“展柜 / Showcase”后缀，`old_suffix_count = 0`。

GREEN: Playwright 真实前端路径 `/showroom/hall` -> PASS，8 条展柜列表均显示新后缀。

## Verification

- PASS: SQL 脚本回归测试。
- PASS: Excel 种子生成一致性测试。
- PASS: 本地运行库只读核对。
- PASS: Playwright 真实前端路径 `/showroom/hall`。

## Risk And Regression Scope

- 风险范围：仅 `showroom_hall.name` 和 `showroom_hall.name_en` 两个字段的尾缀修正。
- 不触碰 `description/description_en`、产品映射、发布资产或审批数据。
- SQL 通过尾缀条件限定，只改以目标旧后缀结尾的记录。

## Blockers And Follow-Up

- 暂无阻塞。
- 发布到其他环境时需要执行同一 SQL 脚本，执行后使用相同只读查询确认旧后缀数量为 0。
