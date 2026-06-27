# Database Schema Evidence

## Data change goal and affected entities

- Goal: 修复发布期 required SQL 的执行顺序，使 `20260626_showroom_keyword_schema_seed_runtime.sql` 在 `20260626_showroom_keyword_bu_seed_runtime.sql` 之前执行。
- Affected entities: `deploy-release` required SQL apply order、`preflight-plan.json` 消费逻辑、`showroom_keyword` runtime schema/seed migration contract。

## Database engine and migration tool

- Engine: MySQL
- Migration tool: IntRuoyi `publish-int-ruoyi.ps1` + `release_preflight_plan.py` required SQL release pipeline

## Schema, migration, fixture, seed, index, or constraint changes

- 计划修改发布脚本 required SQL APPLY 排序逻辑。
- 计划补充发布脚本契约测试与 preflight 依赖顺序测试。

## Data safety analysis

- 不直接修改测试服/正式服业务数据。
- 修复目标是让发布器遵守现有 `dependsOn` 契约，避免 seed 在 schema 前执行造成失败。

## Rollback or recovery plan

- 若脚本修复验证失败，不发布新包，不进入测试服写入阶段。
- 仅在通过定向测试与发布门禁后，才重新构建候选包并重新走测试服发布。

## BDD scenarios

- `BDD: required SQL 执行顺序必须服从 dependsOn 契约 -> Given release package 同时包含 showroom keyword schema runtime SQL 与 BU seed runtime SQL 且 BU seed dependsOn schema / When deploy-release 读取 preflight-plan 并执行 APPLY 项 / Then schema runtime SQL 必须先于 BU seed runtime SQL 执行。`

## RED command and expected failure

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_publish_int_ruoyi_to_test_tooling.py -k "preserves_preflight_dependency_order_for_non_priority_required_sql or executes_dcc_view_matrix_test_tenant_prereq_before_seed_on_test" -q`
- 预期失败：发布脚本当前会在测试环境按 migrationId 重新排序非优先 required SQL，破坏 preflight 已计算出的依赖顺序。

## GREEN command and passing result

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_publish_int_ruoyi_to_test_tooling.py -q` -> `94 passed`
- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_release_preflight_plan.py -q` -> `11 passed`

## Migration verification

- `python -X utf8 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\release\run-release-migration-policy-gate.py --sql-root D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql` -> `status=passed`, `migrationCount=218`

## Blockers

- 已清除 blocker：测试服真实发布链路在 `20260626_showroom_keyword_bu_seed_runtime.sql` 处失败的根因已修复，后续需基于已提交代码重新构建发布包并重新走测试服发布。
