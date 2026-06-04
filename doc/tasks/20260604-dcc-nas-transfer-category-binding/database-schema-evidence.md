# Database Schema Evidence: DCC 其他类别目录绑定恢复

## Data Change Goal And Affected Entities

恢复本机 `tenant_id=1` 的 DCC 模板类别 `其他(906104)` 到正式受控目录的唯一活动绑定，使 NAS 管理页“转移到 DCC”默认模板类别能够通过后端类别目录绑定前置校验。

Affected entities:

- `dcc_file_category`: 只读确认 `id=906104`、`tenant_id=1`、`name=其他`、`active=1`、`deleted=0`。
- `dcc_file_directory`: 创建新的活动根目录 `906357 / 1. QMS documents`。
- `dcc_category_directory_binding`: 创建新的活动绑定 `906255`，`category_id=906104 -> directory_id=906357`。

## Database Engine And Migration Tool

- Engine：本机 Docker MySQL `int-ruoyi-mysql`，数据库 `ruoyi-vue-pro`。
- Tool：MySQL SQL procedure executed through `docker exec ... mysql --default-character-set=utf8mb4`。
- Script：复用既有 fail-fast 修复脚本 `doc/tasks/20260603-dcc-other-category-directory-binding/apply-local-other-qms-binding.sql`。

## Schema, Migration, Fixture, Seed, Index, Or Constraint Changes

本次没有 schema、索引或约束变更；只做本机运行数据修复。脚本在没有活动 DCC 目录和没有活动 `906104` 绑定时创建根目录和绑定；若存在不唯一目录、跨目录活动绑定或类别身份不匹配，则直接失败。

## Data Safety Analysis

- 固定作用域为本机 `tenant_id=1` 和 `category_id=906104`。
- 不修改正式服务器、测试服务器、MinIO、NAS 共享盘或受保护展厅文件配置。
- 不覆盖其他活动绑定，不跨租户推断目录。
- 不删除历史 deleted 行；保留历史 `906254 -> 906306` 作为 deleted 记录。

## Rollback Or Recovery Plan

如需回滚本机数据修复，确认没有新的 NAS 转移任务、DCC 文件、子目录或权限规则引用 `directory_id=906357` 后，逻辑删除 `dcc_category_directory_binding.id=906255`，再在无引用时逻辑删除 `dcc_file_directory.id=906357`。若已产生转移数据，必须先盘点引用后再处理。

## BDD Scenarios

BDD: 其他类别必须恢复唯一活动目录绑定 -> Given `906104 / 其他` 是本机 tenant `1` 的启用模板类别 / When 用户在 NAS 管理页选择模板类别 `其他` 转移到 DCC / Then 后端能解析到唯一活动目录绑定，且不再返回 `selected category is not bound to a directory: 906104`。

BDD: 数据修复不得覆盖正式配置 -> Given 本机存在历史 deleted 目录或绑定 / When 执行修复脚本 / Then 只在没有活动目标目录和没有活动绑定时创建新活动行，遇到不唯一或冲突活动绑定必须失败。

## RED Command And Expected Failure

RED: read-only SQL -> FAIL, `dcc_category_directory_binding.id=906254` pointed to `906306 / 1. QMS documents` but `deleted=1`; active binding count for `906104` was `0`。

## GREEN Command And Passing Result

GREEN: `docker exec int-ruoyi-mysql mysql --default-character-set=utf8mb4 -uroot -p123456 -D ruoyi-vue-pro -e "source /tmp/apply-local-other-qms-binding.sql"` -> PASS, returned `category_id=906104`, `directory_id=906357`, `directory_name=1. QMS documents`。

## Migration Verification

Verification: post-fix read-only SQL -> PASS, `active_qms_roots=1`, `active_binding_count=1`, and active binding `906255` maps `906104 / 其他` to active directory `906357 / 1. QMS documents`。

## Blockers

- Playwright full submit-prevention path was not used as sole GREEN because local real data differs by tenant: `测试租户/aoteman` lacks enabled `其他` template category, while `芋道源码/admin` NAS directory loading is not stable across runs. No mock data or DOM injection was used.
