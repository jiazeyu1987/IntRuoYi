# 数据变更证据：DCC 其他类别绑定 QMS 根目录

## Data Change Goal

在本机 `tenant_id=1` 的 DCC 运行库中，为启用类别 `其他(906104)` 建立唯一有效目录绑定，使 NAS 转移选择 `1. QMS documents` 时通过类别目录绑定前置校验。

## Affected Entities

- `dcc_file_category`: 只读确认 `id=906104`。
- `dcc_file_directory`: 在活动目录为空且目标根目录不存在时创建根目录 `1. QMS documents`。
- `dcc_category_directory_binding`: 为 `category_id=906104` 绑定目标根目录。

## Database Engine And Tool

- Engine: MySQL in local Docker container `int-ruoyi-mysql`。
- Tool: `mysql --default-character-set=utf8mb4` 执行任务目录内 SQL。

## Data Safety Analysis

- 脚本固定作用域为本机 `tenant_id=1` 与 `category_id=906104`。
- 若 `906104` 不是启用的 tenant `1` / `其他`，脚本失败。
- 若 tenant `1` 已存在其他活动 DCC 目录且没有唯一活动目标根目录，脚本失败，避免猜测绑定目标。
- 若 `906104` 已有活动绑定且指向其他目录，脚本失败，避免覆盖正式配置。
- 不删除、不清空、不修改 NAS、MinIO、服务器或受保护展厅资源。

## Rollback Or Recovery Plan

如需回滚本次本机数据修复，确认没有新转移任务使用该目录后，可删除或逻辑删除本次创建的 `dcc_category_directory_binding`，并在无子目录/文件引用时逻辑删除本次创建的 `dcc_file_directory`。若已产生转移数据，必须先盘点引用后再处理。

## BDD Scenarios

BDD: 其他类别必须有目录绑定 -> Given 用户在 NAS 转移弹窗中选择目录 `1. QMS documents` 且模板类别为 `其他(906104)` / When 提交转移任务 / Then 后端必须确认该类别存在有效目录绑定且覆盖所选目录，否则明确返回类别未绑定目录错误。

BDD: 数据修复不得跨租户或误绑目录 -> Given 类别、目录和绑定数据属于具体租户 / When 修复 `906104` 的目录绑定 / Then 只能在同一租户、唯一确认的目标目录上新增或恢复绑定；如果租户或目标目录不唯一，必须失败并报告。

## RED

RED: 本机只读 SQL -> FAIL, expected reason: `906104` exists as active `其他`, but `active_dirs=0`, `active_qms_roots=0`, and `active_bindings_906104=0`。

## GREEN

GREEN: `docker exec int-ruoyi-mysql mysql --default-character-set=utf8mb4 -uroot -p123456 -D ruoyi-vue-pro -e "source /tmp/apply-local-other-qms-binding.sql"` -> PASS, returned `category_id=906104`, `directory_id=906306`, `directory_name=1. QMS documents`。

## Migration Verification

Verification: post-fix read-only SQL -> PASS, `dcc_file_directory.id=906306` is active and not deleted; `dcc_category_directory_binding.id=906254` binds `category_id=906104` to `directory_id=906306` with `active=1`, `deleted=0`。

Verification: idempotency rerun -> PASS, returned the same `directory_id=906306` and did not create duplicate active rows。

## Blockers

none.
