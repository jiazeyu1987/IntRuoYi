# Bug Regression Evidence：排产员工作台导入错误改为具体可定位报错

## Bug

- 排产员工作台导入全部数据包时，后端导入服务把格式错误、引用缺失和回放失败大量抛为 `IllegalArgumentException` 或运行时异常。
- 这些异常未被收口为正式业务异常，最终由 `GlobalExceptionHandler.defaultExceptionHandler(...)` 统一包装成 500，前端只能显示“系统异常”，无法定位具体失败位置。

## Expected

- 导入失败时应返回正式 `ServiceException`，并给出具体、可执行的错误原因。
- 格式错误应指出缺少哪段配置包、哪一段 Base64 非法或 JSON 非法。
- 引用缺失应指出缺失的用户名、角色编码、路线编码、工位编码或设备编码。

## Reproduction

- 路径：`/mes/pro/scheduler-workbench/full-config/import`
- RED 命令：`mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes "-Dtest=MesProSchedulerWorkbenchFullConfigPackageServiceTest,MesProSchedulerWorkbenchRouteConfigPackageServiceTest" test`
- 复现测试：
  - `importPackage_shouldFailFastWhenUserRoleBindingsMissing`
  - `importPackage_shouldExposeSpecificErrorWhenSubPackageBase64Invalid`
  - `importPackage_shouldExposeSpecificErrorWhenUserMissing`
  - `importPackage_shouldExposeSpecificErrorWhenRoleCodeMissingAfterImport`
  - `importPackage_shouldFailFastWhenRoutesMissing`
  - `importPackage_shouldExposeSpecificErrorWhenRouteMissing`
  - `importPackage_shouldExposeSpecificErrorWhenWorkstationMissing`

## Root Cause

- `MesProSchedulerWorkbenchFullConfigPackageServiceImpl` 与 `MesProSchedulerWorkbenchRouteConfigPackageServiceImpl` 在导入校验和目标环境解析过程中直接抛出 `IllegalArgumentException`。
- 这些异常不会进入 `serviceExceptionHandler(...)`，而是落入默认 500 处理，最终前端只看到“系统异常”。
- 同时，全量包在子包 Base64 非法时也会直接抛出解码异常，缺少正式错误合同。

## Regression Test Added Or Updated

- 更新 `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-mes\src\test\java\cn\iocoder\yudao\module\mes\service\pro\schedulerworkbench\MesProSchedulerWorkbenchFullConfigPackageServiceTest.java`
- 更新 `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-mes\src\test\java\cn\iocoder\yudao\module\mes\service\pro\schedulerworkbench\MesProSchedulerWorkbenchRouteConfigPackageServiceTest.java`
- 新增/扩展用例：
  - 全量包缺少 `userRoleBindings`
  - 全量包子包 Base64 非法
  - 用户不存在
  - 角色编码不存在
  - 路线包 `routes` 为空
  - 路线编码不存在
  - 工位编码不存在

## RED:

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes "-Dtest=MesProSchedulerWorkbenchFullConfigPackageServiceTest,MesProSchedulerWorkbenchRouteConfigPackageServiceTest" test`
- FAIL：先被 `yudao-module-mes` 仓库内既有无关测试编译错误阻塞（如 `MesKingdeeProductionMaterialListControllerTest`、`MesKingdeeProductionMaterialListSyncServiceImplTest`、`MesKingdeeProductionOrderSyncServiceImplTest`）；同时代码审查已确认工作台导入服务仍大量抛 `IllegalArgumentException`，是本轮症状根因。

## GREEN:

- `git -C D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro diff --check -- yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/schedulerworkbench/MesProSchedulerWorkbenchFullConfigPackageServiceImpl.java yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/schedulerworkbench/MesProSchedulerWorkbenchRouteConfigPackageServiceImpl.java yudao-module-mes/src/test/java/cn/iocoder/yudao/module/mes/service/pro/schedulerworkbench/MesProSchedulerWorkbenchFullConfigPackageServiceTest.java yudao-module-mes/src/test/java/cn/iocoder/yudao/module/mes/service/pro/schedulerworkbench/MesProSchedulerWorkbenchRouteConfigPackageServiceTest.java`
- PASS：本轮修改文件无空白或补丁格式问题。
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system -Dtest=PostConfigPackageServiceImplTest,RoleConfigPackageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- PASS：10 条既有配置包测试全部通过，说明本轮对配置包错误码体系的对齐未破坏现有合同。

## Verification

- 已静态确认排产员工作台全量包与路线包导入服务不再向外抛未收口的 `IllegalArgumentException`。
- 已将工作台全量包和路线包导入失败统一收口到：
  - `CONFIG_PACKAGE_FILE_EMPTY`
  - `CONFIG_PACKAGE_CONTENT_INVALID`
  - `CONFIG_PACKAGE_FORMAT_UNSUPPORTED`
  - `CONFIG_PACKAGE_REFERENCE_MISSING`
- `yudao-module-mes` 目标 Maven 用例仍被仓库内既有无关编译错误阻塞，需待主干恢复可编译后补跑本轮新增工作台导入用例。

## Risk And Regression Scope

- 影响范围限定在排产员工作台全量配置包导入及其子包路线配置导入的错误合同。
- 本轮不修改前端错误展示逻辑；前端继续复用统一 axios 拦截器显示后端 `msg`。
- 若测试服务器运行态尚未包含本修复，页面仍可能继续显示旧的“系统异常”。

## Blockers

- `yudao-module-mes` 当前存在大量与本任务无关的既有编译错误，阻塞定向 Maven 用例完整执行。
- 测试服务器页面效果仍需后续发布包含本修复的后端版本后复核。
