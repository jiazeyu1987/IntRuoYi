# Backend API Evidence：权限角色配置包跨环境菜单标识正式修复

## Scope

- 后端服务范围：`RoleConfigPackageServiceImpl.exportPackage()` 与 `RoleConfigPackageServiceImpl.importPackage()`
- 目标：把角色配置包中的菜单引用从不稳定的 `menuIds` 数字主键升级为跨环境稳定的 `menuKeys` 业务标识。

## Contract

- 角色配置包版本升级：`packageVersion` 从 `1` 升级到 `2`
- `RoleConfigItem` 合同变化：
  - 移除 `menuIds`
  - 新增 `menuKeys`
- `menuKeys` 规则：
  - 有 `permission` 的菜单使用 `permission:<permission>`
  - 无 `permission` 的菜单使用 `route:<parentKey>|<type>|<path>|<component>|<componentName>|<name>` 递归稳定键

## Validation

- 权限模型未变化；仍由角色配置包导入入口原有权限控制。
- 校验行为变化：
  - `packageVersion != 2` 时 fail fast
  - `menuKeys == null` 时 fail fast
  - `menuKeys` 中任一标识在目标环境不存在时，抛出 `CONFIG_PACKAGE_REFERENCE_MISSING`
- 错误行为：
  - 不再静默接受错误的 `menuIds`
  - 不做 fallback 到旧版主键回放

## Required Config, Services, Fixtures, And Migrations

- 无新增配置
- 无新增数据库 schema / migration
- 依赖现有 `system_menu` 真实数据与 `PermissionService.assignRoleMenu(...)`

## BDD:

- 跨环境不同菜单 ID 仍可正确导入
- 导入包引用的菜单在目标环境缺失时明确失败
- 同环境往返导出导入保持可用

## RED:

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test`
- FAIL：`RoleConfigItem` 缺少 `menuKeys` 访问器，证明当前后端合同尚未升级。

## GREEN:

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system "-Dtest=RoleConfigPackageServiceImplTest" test`
- PASS：5 条定向测试全部通过。
- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes "-Dtest=MesProSchedulerWorkbenchFullConfigPackageServiceTest" test`
- PASS：工作台全量数据包服务 3 条定向测试全部通过。

## Verification

- 角色配置包导出后，菜单引用改为稳定业务键。
- 角色配置包导入时，不再接受旧版 `packageVersion=1` 包静默混用。
- 缺失菜单标识会被明确映射到 `CONFIG_PACKAGE_REFERENCE_MISSING`。
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260701-role-config-package-cross-env-menu-identity\backend-api-evidence.md` -> PASS

## Observability Touchpoints

- 导入失败时，错误信息会直接暴露缺失菜单标识，便于页面 toast、控制台和接口响应定位问题。

## Blockers

- 无代码阻塞；若要验证测试服务器真实导入结果，还需要把包含本修复的后端包部署到对应测试运行态。
