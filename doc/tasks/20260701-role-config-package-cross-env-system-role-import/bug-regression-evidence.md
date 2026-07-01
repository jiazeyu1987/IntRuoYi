# Bug Regression Evidence：权限角色配置包跨环境导入系统异常修复

## Bug

- 在本机导出 `权限角色配置包.json` 后，导入测试环境时报“系统异常”。

## Expected

- 合法导出的角色配置包跨环境导入时，即使目标环境还没有包内的系统类型角色，也应成功创建角色并导入菜单权限，而不是触发系统内置角色更新禁令。

## Reproduction

- 代码复现路径：`RoleConfigPackageServiceImpl.importPackage(...)`
- 复现用例：`importPackage_shouldCreateMissingSystemRoleWithoutCallingDataScopeMutation`
- 复现命令：`mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test`

## Root Cause

- `2026-06-29` 的历史修复只覆盖了“目标环境已存在同 code 的系统类型角色”分支。
- 当前 `RoleConfigPackageServiceImpl.importPackage(...)` 在 `existing == null` 时，会先创建 `type=SYSTEM` 的角色，再无条件调用 `permissionService.assignRoleDataScope(...)`。
- `assignRoleDataScope(...)` 最终进入 `RoleServiceImpl.updateRoleDataScope(...)`，而该方法会通过 `validateRoleForUpdate(...)` 拒绝操作系统内置角色，因此跨环境新增系统角色时会抛异常。

## Regression Test Added Or Updated

- 更新 `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-system\src\test\java\cn\iocoder\yudao\module\system\service\permission\RoleConfigPackageServiceImplTest.java`
- 新增用例：`importPackage_shouldCreateMissingSystemRoleWithoutCallingDataScopeMutation`

## RED:

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test`
- FAIL：Mockito 断言发现 `PermissionService.assignRoleDataScope(...)` 在新增 `tenant_admin` 系统角色时被错误调用，调用点为 `RoleConfigPackageServiceImpl.importPackage(RoleConfigPackageServiceImpl.java:66)`。

## GREEN:

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test`
- PASS：新增与更新两条 system type 角色导入路径都已跳过 `assignRoleDataScope(...)`，测试共 2 条全部通过。

## Verification

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test` -> PASS
- 本次修复仅调整 `RoleConfigPackageServiceImpl` 中“新增 system type 角色”导入分支，非系统角色的数据权限回放逻辑保持不变。

## Risk And Regression Scope

- 影响范围限定在角色配置包导入服务 `RoleConfigPackageServiceImpl`。
- 非系统角色的导入行为未改变，仍会回放数据权限。
- 系统角色的菜单权限、基础字段、`data_scope` / `data_scope_dept_ids` 字段仍会写入 `RoleDO`；本次只移除会触发系统内置角色更新禁令的二次服务调用。

## Blockers

- 无代码阻塞；若要验证测试服务器实际回导结果，还需要把包含本修复的后端包部署到对应测试运行态。
