# Bug Regression Evidence：权限角色配置包跨环境菜单标识正式修复

## Bug

- 权限角色配置包跨环境导入时，菜单权限仍依赖 `menuIds` 数字菜单 ID。导出环境与目标环境菜单主键不一致时，导入会错绑菜单、丢失菜单，或者在缺失菜单时无法给出明确的业务级失败信息。

## Expected

- 角色配置包应使用跨环境稳定的菜单业务标识导出与导入；目标环境主键不同但业务标识一致时仍能正确回放，目标环境缺菜单时必须 fail fast 并明确指出缺失标识。

## Reproduction

- RED 命令：`mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test`
- 复现测试：
  - `exportPackage_shouldIncludeStableMenuKeys`
  - `importPackage_shouldFailFastWhenMenuKeyMissingInTargetEnv`
  - `importPackage_shouldResolveMenuByStableKeyInsteadOfSourceMenuId`

## Root Cause

- `RoleConfigPackageServiceImpl` 历史上直接导出 `permissionService.getRoleMenuListByRoleId(...)` 返回的 `menuIds` 集合，并在导入时原样回放到 `assignRoleMenu(...)`。
- `menuIds` 是数据库主键，不是跨环境稳定合同；只要目标环境菜单 ID 与导出环境不同，角色权限回放就会不正确。
- 旧结构也缺少显式引用校验，导致目标环境缺菜单时不能从“角色配置包引用缺失”的角度给出明确失败。

## Regression Test Added Or Updated

- 更新 `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-system\src\test\java\cn\iocoder\yudao\module\system\service\permission\RoleConfigPackageServiceImplTest.java`
- 新增/扩展用例：
  - `exportPackage_shouldIncludeStableMenuKeys`
  - `importPackage_shouldFailFastWhenMenuKeyMissingInTargetEnv`
  - `importPackage_shouldResolveMenuByStableKeyInsteadOfSourceMenuId`

## RED:

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test`
- FAIL：编译错误显示 `RoleConfigItem` 不存在 `getMenuKeys/setMenuKeys`，证明现有配置包合同仍停留在 `menuIds` 数字主键层。

## GREEN:

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test`
- PASS：5 条测试全部通过，说明角色配置包已切到 `menuKeys` 稳定菜单标识，并且目标环境缺菜单时会显式报 `CONFIG_PACKAGE_REFERENCE_MISSING`。

## Verification

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test` -> PASS
- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes "-Dtest=MesProSchedulerWorkbenchFullConfigPackageServiceTest" test` -> PASS
- `python C:\Users\BJB110\.codex\skills\bug-regression-fix-loop\scripts\validate_bug_regression.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260701-role-config-package-cross-env-menu-identity\bug-regression-evidence.md` -> PASS

## Risk And Regression Scope

- 影响范围限定在 `RoleConfigPackageServiceImpl` 的导出/导入合同。
- 本次把角色配置包版本从 `1` 升级到 `2`；旧 `packageVersion=1` 角色包将明确视为不支持，而不是静默按错误菜单 ID 回放。
- 非角色配置包链路不受影响，`PermissionController`、租户套餐、系统配置包等仍保持原有合同。

## Blockers

- 若要关闭测试服务器现场异常，还需将包含本修复的 `ruoyi-vue-pro` 后端发布到测试服务器并重新导入验证。
