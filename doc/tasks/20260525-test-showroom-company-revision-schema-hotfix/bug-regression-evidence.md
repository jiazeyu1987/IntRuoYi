# Bug Regression Evidence：测试服展厅公司版本表缺列

## Bug

- 测试服报错：`Unknown column 'display_name_snapshot' in 'field list'`。
- 触发 SQL：查询 `showroom_company_revision` 时字段列表包含 `display_name_snapshot`、`display_name_en_snapshot`、`company_type_snapshot`。

## Expected Behavior

- 测试服 schema 应与已部署后端代码一致，查询公司版本记录时不应出现 Unknown column。

## Reproduction

- 测试服直接查询 `showroom_company_revision.display_name_snapshot` 可稳定复现 `ERROR 1054`。
- 用户提供的后端报错 SQL 同样选择了 `display_name_snapshot`、`display_name_en_snapshot`、`company_type_snapshot`，与缺失列完全一致。

## Root Cause

- 测试服已部署的后端代码引用展厅版本中心新增快照列。
- 测试服数据库未同步执行 `sql/showroom/20260523_showroom_version_center_schema.sql` 中对应的 `ADD COLUMN` schema 迁移。
- 这次发布采用了不执行数据同步/回填的口径，导致代码与测试服 schema 漂移。

## BDD Scenarios

- BDD: 测试服展厅公司版本查询不再缺列 -> Given 测试服已部署引用 `display_name_snapshot` 的后端代码, When 查询或打开展厅公司版本相关页面, Then 查询不再报 Unknown column。

## RED: Evidence

- 测试服 `information_schema.columns` 只读检查显示 3 个目标列命中数为 `0`。
- 直接执行 `SELECT id, display_name_snapshot FROM showroom_company_revision WHERE deleted = b'0' LIMIT 1;` 返回 `ERROR 1054 (42S22): Unknown column 'display_name_snapshot' in 'field list'`。

## GREEN: Evidence

- 测试服执行既有 schema 迁移中的最小 DDL 后，3 个目标列存在且顺序正确。
- 直接执行 `SELECT id, display_name_snapshot, display_name_en_snapshot, company_type_snapshot FROM showroom_company_revision WHERE deleted = b'0' LIMIT 1;` 返回记录，不再报 `ERROR 1054`。
- 测试服真实 API：
  - `POST /admin-api/system/auth/login`，tenant-id `122`，账号 `aoteman/admin123` 登录成功。
  - `GET /admin-api/showroom/company/current` 返回 HTTP 200、`code=0`，响应不包含 `Unknown column`。
  - `GET /admin-api/showroom/version-center/detail?targetType=COMPANY&targetId=1&revisionId=8` 不再返回缺列 SQL 语法错误；当前业务错误为 `SHOWROOM_VERSION_BUNDLE_NOT_FOUND: COMPANY:1:8`，这是未执行 backfill 的后续前置问题。
- Playwright 真实前端：
  - 打开 `http://172.30.30.58:8081/login?redirect=%2Fshowroom%2Fcompany`，使用默认租户 `芋道源码` 与 `admin/admin123` 登录。
  - 成功进入 `http://172.30.30.58:8081/showroom/company`。
  - 捕获到 `/admin-api/showroom/company/current` HTTP 200 且 `code=0`，页面文本和展厅接口响应均未出现 `Unknown column`。

## Risk

- 本次仅新增 nullable 列，不改已有数据。风险主要是测试服 schema 与代码不一致导致的运行失败。

## Verification

- `python -X utf8 C:\Users\BJB110\.codex\skills\database-schema-delivery\scripts\validate_database_schema.py --evidence doc/tasks/20260525-test-showroom-company-revision-schema-hotfix/database-schema-evidence.md`
- `python -X utf8 C:\Users\BJB110\.codex\skills\bug-regression-fix-loop\scripts\validate_bug_regression.py --evidence doc/tasks/20260525-test-showroom-company-revision-schema-hotfix/bug-regression-evidence.md`

## Blockers

- 本缺列回归已修复。
- 后续非本任务范围：如需版本中心完整打开，需要单独执行 readable bundle backfill；本次按用户计划“不执行 backfill、不改业务数据”保留该明确业务前置错误。
