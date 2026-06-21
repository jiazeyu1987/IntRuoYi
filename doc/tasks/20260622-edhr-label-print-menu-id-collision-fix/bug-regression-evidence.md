# Bug Regression Evidence

## Bug

- bug id: `20260622-edhr-label-print-menu-id-collision-fix`
- symptom: 维护仓真实页面 `deploy-test(v4)` 在测试服执行 `20260618_mes_edhr_label_print_queue.sql` 时失败，报错 `ERROR 1062 (23000): Duplicate entry '900273' for key 'system_menu.PRIMARY'`。
- expected behavior: `20260618_mes_edhr_label_print_queue.sql` 必须使用一段独立且未冲突的 `system_menu` ID，确保页面测试服发布能在跨过 deployment SQL 后继续执行，不被 label print 菜单主键冲突打断。

## Expected

- `20260618_mes_edhr_label_print_queue.sql` 必须使用一段独立且未冲突的 `system_menu` ID。
- 真实页面测试服发布在跨过 `20260619_mes_edhr_deployment_license_interface.sql` 后，不得再因 label print 菜单主键冲突中断。

## Reproduction

- page path: 运行控制台真实页面 `http://127.0.0.1:48181/` -> `部署测试服` -> `release-20260621-page-full-flow-mainmerge-v4`
- operation evidence: `op-2026-06-21T162151191084700Z-02589c3a-5079-454a-b336-9b1fa37c588e`
- deterministic test command: `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_label_print_queue_schema_sql.py -q`

## Root Cause

- `20260618_mes_edhr_label_print_queue.sql` 复用了 `900272-900283` 菜单号段。
- 真实测试库中 `900272-900279` 已由 `20260618_mes_edhr_form_instance.sql` 占用，`900280-900283` 又被其他 eDHR 菜单占用。
- 因此 label print SQL 在执行第二条菜单插入时尝试写入已存在的 `900273`，触发 `system_menu.PRIMARY` 冲突。

## Regression Test

- updated test: `script/tests/test_edhr_label_print_queue_schema_sql.py`
- regression expectation:
  - label print 菜单必须切换到独立 `900320-900331` 号段
  - label print SQL 不得继续包含 `900272-900283`
  - label print 菜单号段必须与 `20260618_mes_edhr_form_instance.sql` 已占用的 `900272-900279` 分离

## RED:

- command: `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_label_print_queue_schema_sql.py -q`
- result: `FAIL`
- expected reason:
  - 正式 SQL 仍使用旧号段，未包含 `900320-900331`
  - 正式 SQL 仍包含 `900272-900283`

## GREEN:

- command: `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_label_print_queue_schema_sql.py D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_form_schema_sql.py -q`
- result: `PASS`
- command: `python -X utf8 script\release\run-release-migration-policy-gate.py --sql-root sql\mysql`
- result: `PASS`

## Verification

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_label_print_queue_schema_sql.py D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_edhr_form_schema_sql.py -q` -> `9 passed`
- `python -X utf8 script\release\run-release-migration-policy-gate.py --sql-root sql\mysql` -> `status=passed`

## Risk And Regression Scope

- scope:
  - `sql/mysql/20260618_mes_edhr_label_print_queue.sql`
  - `script/tests/test_edhr_label_print_queue_schema_sql.py`
- risk:
  - 修复会改变发布包输入，维护仓必须重新构建新 `releaseTag`
  - 真实页面链路仍需从 `build-release -> deploy-test` 重走验证测试服、正式服、备份服

## Blockers

- 当前源码级修复与本地回归无阻塞。

## Follow-up

- 回填维护仓主任务，明确旧 `release-20260621-page-full-flow-mainmerge-v4` 不能继续使用
- 通过真实页面重新构建新 `releaseTag`，再从测试服开始重走全链路
