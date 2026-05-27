# Database Schema Evidence

## Scope

- DCC 电子签名授权、签名证据和策略 schema。

## RED

- 测试租户真实前端详情页 -> FAIL，测试库缺少 `dcc_external_file_review`，详情页 SQL 错误阻断审批动作。
- 测试租户真实前端详情页 -> FAIL，测试库缺少 `dcc_approval_print_template`，详情页 SQL 错误阻断审批动作。

## GREEN

- `python -X utf8 -m pytest script\tests\test_dcc_sql_scripts.py -q` -> PASS, 4 tests。
- 测试库应用 `sql/mysql/20260526_dcc_electronic_signature_hardening.sql` 后验证签名 evidence 字段、授权状态字段与策略表存在。
- 测试库应用 `sql/mysql/20260527_dcc_external_file_review.sql` 后验证 `dcc_external_file_review` 存在。
- 测试库应用 `sql/mysql/20260527_dcc_approval_print_template.sql` 建表部分后验证 `dcc_approval_print_template` 存在。
- 测试租户真实前端 E2E 和 `芋道源码/admin` 严格只读 E2E 均通过，证明 schema 可支撑签名生成、管理查询和导出摘要。

## Data Safety

- 目标迁移 `sql/mysql/20260526_dcc_electronic_signature_hardening.sql` 使用 `ADD COLUMN`、`CREATE TABLE IF NOT EXISTS`、`INSERT IGNORE` 与字段状态初始化。
- 远端执行前必须保留 schema/data 证据；测试租户可写，`芋道源码` 租户不得写入测试数据。
- `dcc_approval_print_template` 本次只执行建表语句，未执行菜单插入，避免测试环境 schema 修复扩散到无关权限数据。
