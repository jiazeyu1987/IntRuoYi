# QA Evidence：NAS 权限恢复真实 E2E 后端修复

## Scope

NAS 权限快照/恢复后端表结构、恢复调度、DCC 目录访问规则主体类型契约、测试租户真实恢复路径和发布放行阻塞项。

## Requirement-To-Test Matrix

| Requirement | Evidence |
| --- | --- |
| 恢复版本与 hash 可持久化 | `DccNasPermissionSchemaTest`、`test_dcc_nas_acl_snapshot_restore_sql.py`、测试服 ALTER |
| 恢复计划可自动执行 | `DccNasPermissionRestoreExecutionSchedulerTest`、真实 E2E `restoreId=5` 完成；异常路径 fail-fast |
| 恢复后的目录权限可读取 | `DccDirectoryControllerTest`、真实 E2E 最终规则校验 |
| 历史数字主体类型不破坏新字符串契约 | `test_dcc_directory_access_rule_subject_type_contract_sql.py`、测试服归一后 `USER=101` |
| 测试租户完整真实写路径 | `PASS: test-write taskId=42, restoreId=12, directories=2, rules=47, unmapped=0, savedMappings=0, blockers=0` |
| 芋道源码/admin 只读验证 | PASS: `PASS: admin-readonly baseUrl=http://172.30.30.58:8081`；`其他` 已由运行库补齐任务创建并复验 |
| 身份映射保存分支 | `PASS: test-mapping taskId=39, restoreId=10, directories=2, rules=47, unmapped=1, savedMappings=1, blockers=0`；`DccNasPrincipalMappingServiceTest` 覆盖 `INACTIVE` SID 重新激活 |
| blocker/禁用恢复分支 | `PASS: test-blocker taskId=41, unmapped=0, blockers=1` |
| fixture 非污染复验 | `PASS: test-write taskId=42` 在 mapping/blocker 后仍 `unmapped=0, blockers=0` |

## Test Data And Fixtures

- 测试租户：`测试租户` / `aoteman`。
- 只读验证租户：`芋道源码` / `admin`。
- 测试租户安全 NAS 路径：`NAS_PERMISSION_E2E_TEST_NAS_PATH=9. 其他`。

## RED Evidence

- RED: `mvn -pl yudao-module-dcc -am -Dtest=DccNasPermissionSchemaTest '-Dsurefire.failIfNoSpecifiedTests=false' test` -> FAIL，恢复计划版本列为 `varchar(32)`，真实版本值写入失败。
- RED: `python -X utf8 -m pytest script\tests\test_dcc_nas_acl_snapshot_restore_sql.py -q` -> FAIL，初始化 SQL 未包含版本列和 hash 列宽度断言。
- RED: 测试租户真实 E2E 应用恢复 -> FAIL，`expected_after_hash` 为 `char(64)`，真实 `sha256:` 前缀 hash 写入时报 `Data too long`。
- RED: `mvn -pl yudao-module-dcc -am -Dtest=DccNasPermissionRestoreExecutionSchedulerTest '-Dsurefire.failIfNoSpecifiedTests=false' test` -> FAIL，缺少恢复调度器时恢复计划停留 `READY`。
- RED: `mvn -pl yudao-module-dcc -am -Dtest=DccDirectoryControllerTest '-Dsurefire.failIfNoSpecifiedTests=false' test` -> FAIL，`subjectType=USER` 转 `Integer` 抛错。
- RED: `python -X utf8 -m pytest script\tests\test_dcc_directory_access_rule_subject_type_contract_sql.py -q` -> FAIL，缺少历史数字主体类型归一 SQL。
- RED: 恢复调度器 catch-and-continue -> FAIL，no-fallback 复核要求异常直接抛出。
- RED: 芋道源码/admin 只读复验 -> FAIL，缺少启用的 DCC 类别 `其他`，验证阶段不得修改芋道源码租户数据。
- RED: 身份映射保存真实 E2E -> FAIL，同 SID 已存在 `INACTIVE` 映射时保存映射触发 MySQL 唯一键冲突。

## GREEN Evidence

- GREEN: `python -X utf8 -m pytest script\tests\test_dcc_nas_acl_snapshot_restore_sql.py script\tests\test_dcc_directory_access_rule_subject_type_contract_sql.py -q` -> 3 passed。
- GREEN: `mvn -pl yudao-module-dcc -am '-Dtest=DccNasPrincipalMappingServiceTest,DccControlledFileNasTransferServiceTest,DccNasPermissionSnapshotCaptureServiceImplTest,DccNasPermissionSchemaTest,DccNasPermissionSnapshotControllerTest,DccNasPermissionSnapshotQueryServiceImplTest,DccNasPermissionRestoreServiceTest,DccNasPermissionRestoreExecutionServiceTest,DccNasPermissionRestoreExecutionSchedulerTest,DccNasPermissionRestoreControllerTest,DccDirectoryControllerTest,DccDirectoryAdminServiceImplTest' '-Dsurefire.failIfNoSpecifiedTests=false' test` -> 80 tests passed。
- GREEN: `mvn -f pom.xml -pl yudao-server -am -DskipTests package` -> PASS。
- GREEN: 测试租户真实 E2E -> `PASS: test-write taskId=42, restoreId=12, directories=2, rules=47, unmapped=0, savedMappings=0, blockers=0`。
- GREEN: 测试租户身份映射真实 E2E -> `PASS: test-mapping taskId=39, restoreId=10, directories=2, rules=47, unmapped=1, savedMappings=1, blockers=0`。
- GREEN: 测试租户 blocker 真实 E2E -> `PASS: test-blocker taskId=41, unmapped=0, blockers=1`。
- GREEN: 芋道源码/admin 只读 E2E -> `PASS: admin-readonly baseUrl=http://172.30.30.58:8081`。

## Verification

- 后端 SQL、单元/集成目标回归、构建、测试租户真实写路径、身份映射分支、blocker 分支、fixture 非污染复验与芋道源码/admin 只读验证已通过。

## Blockers

- 无。此前 `芋道源码/admin` 缺少启用的 DCC 类别 `其他`，已由 `20260527-dcc-other-category-runtime-apply` 补齐并完成 admin-readonly 复验。
