# Backend API Evidence：排产员工作台导入错误改为具体可定位报错

## Scope

- 后端服务范围：`MesProSchedulerWorkbenchFullConfigPackageServiceImpl.importPackage()`
- 后端服务范围：`MesProSchedulerWorkbenchRouteConfigPackageServiceImpl.importPackage()`
- 目标：让排产员工作台全量配置包导入失败时返回具体业务错误，而不是通用 500。

## Contract

- 全量配置包导入错误合同：
  - 空文件：`CONFIG_PACKAGE_FILE_EMPTY`
  - JSON / Base64 / 必填段非法：`CONFIG_PACKAGE_CONTENT_INVALID`
  - 版本不支持：`CONFIG_PACKAGE_FORMAT_UNSUPPORTED`
  - 目标环境引用缺失：`CONFIG_PACKAGE_REFERENCE_MISSING`
- 路线配置包导入错误合同：
  - 路线包 JSON 非法、`routes` 为空、资源字段缺失等归入 `CONFIG_PACKAGE_CONTENT_INVALID`
  - 目标路线、工位、设备、工序映射缺失归入 `CONFIG_PACKAGE_REFERENCE_MISSING`

## Validation

- 鉴权与原链路保持不变。
- 不再允许工作台导入服务向外抛未收口的 `IllegalArgumentException`。
- 不增加 fallback；引用缺失继续 fail fast，只是改为正式业务错误码。

## Required Config, Services, Fixtures, And Migrations

- 无新增配置
- 无新增数据库 schema / migration
- 依赖现有错误码：
  - `CONFIG_PACKAGE_FILE_EMPTY`
  - `CONFIG_PACKAGE_CONTENT_INVALID`
  - `CONFIG_PACKAGE_FORMAT_UNSUPPORTED`
  - `CONFIG_PACKAGE_REFERENCE_MISSING`

## BDD:

- 全量包格式非法时返回具体原因
- 目标环境引用缺失时返回具体业务键
- 前端沿用统一 axios 错误展示即可看到具体报错

## RED:

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes "-Dtest=MesProSchedulerWorkbenchFullConfigPackageServiceTest,MesProSchedulerWorkbenchRouteConfigPackageServiceTest" test`
- FAIL：受 `yudao-module-mes` 模块内既有无关测试编译错误阻塞；同时静态审查已确认本轮修改前这两条导入服务仍直接抛出 `IllegalArgumentException`。

## GREEN:

- `git -C D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro diff --check -- yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/schedulerworkbench/MesProSchedulerWorkbenchFullConfigPackageServiceImpl.java yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/schedulerworkbench/MesProSchedulerWorkbenchRouteConfigPackageServiceImpl.java yudao-module-mes/src/test/java/cn/iocoder/yudao/module/mes/service/pro/schedulerworkbench/MesProSchedulerWorkbenchFullConfigPackageServiceTest.java yudao-module-mes/src/test/java/cn/iocoder/yudao/module/mes/service/pro/schedulerworkbench/MesProSchedulerWorkbenchRouteConfigPackageServiceTest.java`
- PASS：本轮修改文件通过静态 diff 校验。
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system -Dtest=PostConfigPackageServiceImplTest,RoleConfigPackageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- PASS：10 条配置包测试通过，说明工作台导入对齐到现有配置包错误码体系后，未破坏岗位/角色包合同。

## Verification

- 工作台全量包导入已新增：
  - JSON 非法校验
  - `userRoleBindings` 缺失校验
  - 子包 Base64 非法校验
  - 用户不存在、角色编码不存在的引用缺失校验
- 路线配置包导入已新增：
  - `routes` 为空校验
  - 路线编码不存在校验
  - 工位编码不存在校验
  - 设备资源缺少 `machineryCode` 校验
- `yudao-module-mes` 目标用例仍需待主干恢复可编译后补跑。

## Observability Touchpoints

- 前端继续通过统一 axios 拦截器消费后端 `code/msg`。
- 本轮通过后端错误合同确保页面 toast 可以直接展示具体原因，无需新增前端特判。

## Blockers

- `yudao-module-mes` 当前存在与本任务无关的既有编译错误，阻塞目标 Maven 用例完整执行。
- 若要验证测试服务器页面效果，需要后续部署包含本修复的后端版本。
