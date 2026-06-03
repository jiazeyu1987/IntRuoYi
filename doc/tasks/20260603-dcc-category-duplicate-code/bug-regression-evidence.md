# Bug Regression Evidence

## Bug Summary

DCC 文件分类写入时可能插入已存在的 `code`，触发数据库唯一键 `dcc_file_category.uk_dcc_file_category_code` 冲突。

## Expected Behavior

重复分类编码应在服务层按既有业务规则处理，并给出明确结果；不得暴露原始 `SQLIntegrityConstraintViolationException`。

## Reproduction

- Read-only SQL shows local `dcc_file_category` still has unique index `uk_dcc_file_category_code(code)`.
- Read-only SQL shows `NASCAT-5F0BD34779C93F398B82B1AF3F7F43CB5284E7FB` already exists as `tenant_id=1/source=NAS_TRANSFER/deleted=1`.
- Current local backend process runs `E:\Int\CacheData\IntRuoyi\runtime\backend-20260603-112956.jar`, built before the source fix that removed NAS category insertion.

## Root Cause

- Runtime drift: the running backend jar predates `3e32eedca1`, where old `NASCAT-*` category generation and `categoryMapper.insert(created)` were removed.
- Schema drift: local MySQL still has the old global unique indexes instead of the existing tenant-scoped DCC code index migration.

## Regression Test

- `script/tests/test_restart_int_ruoyi_local_schema.py`
- `DccControlledFileNasTransferServiceTest#processWaitingTasks_usesSelectedCategoryInsteadOfCreatingDirectoryCategory`
- `DccBaseSchemaTest#mysqlSchemaShouldScopeDccCodeUniquenessByTenant`

## RED:

- `python -m pytest script/tests/test_restart_int_ruoyi_local_schema.py -q` -> FAIL，restart script did not reference `20260530_dcc_tenant_scoped_code_indexes.sql`.

## GREEN:

- `python -m pytest script/tests/test_restart_int_ruoyi_local_schema.py -q` -> PASS，2 passed。
- PowerShell parser check for `script/deploy/restart-int-ruoyi-local.ps1` -> PASS。
- `powershell -NoProfile -ExecutionPolicy Bypass -File script\tests\test_dcc_download_encryption_runtime_config.ps1` -> PASS。
- `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileNasTransferServiceTest#processWaitingTasks_usesSelectedCategoryInsteadOfCreatingDirectoryCategory" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，1 test。
- `mvn -pl yudao-module-dcc "-Dtest=DccBaseSchemaTest#mysqlSchemaShouldScopeDccCodeUniquenessByTenant" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，1 test。
- `powershell -NoProfile -ExecutionPolicy Bypass -File script\deploy\restart-int-ruoyi-local.ps1 -Component backend` -> PASS。
- `GET http://127.0.0.1:48081/actuator/health` -> PASS，`{"status":"UP"}`。
- Read-only MySQL confirms `dcc_file_category.uk_dcc_file_category_tenant_code(tenant_id,code)` and `dcc_approval_position.uk_dcc_approval_position_tenant_code(tenant_id,code)`.

## Risk And Regression Scope

- DCC 文件分类创建、导入、NAS 转移分类同步相关路径。
- 本次代码改动范围为本地重启脚本与脚本测试；DCC 业务源码保持当前已验证的 NAS 转移所选类别行为。

## Verification

- Target restart-script regression and DCC service/schema regressions passed after the fix.
- Runtime restart completed after confirming `deploy-release` mode did not run local Maven packaging.

## Blockers And Follow-Up Actions

- none.
