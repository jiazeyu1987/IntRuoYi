# Bug Regression Evidence：角色配置包导入错误具体化

## Bug

- 角色配置包导入在 JSON 非法、版本不支持、字段缺失等场景下直接抛 `IllegalArgumentException`，被 `GlobalExceptionHandler.defaultExceptionHandler(...)` 收敛为 `500/系统异常`，前端无法从响应里直接定位具体错误位置。

## Expected

- 角色配置包导入在校验失败时应返回明确业务错误码和具体失败原因，例如“配置包版本不支持”“配置包引用缺失”“角色【xxx】缺少 menuKeys”等，而不是笼统的系统异常。

## Reproduction

- RED 命令：`mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system,yudao-module-dcc "-Dtest=RoleConfigPackageServiceImplTest,PostConfigPackageServiceImplTest,DccApprovalPositionConfigPackageServiceImplTest" -Dsurefire.failIfNoSpecifiedTests=false test`

## Root Cause

- `RoleConfigPackageServiceImpl`、`PostConfigPackageServiceImpl`、`DccApprovalPositionConfigPackageServiceImpl` 的导入前置校验仍使用 `IllegalArgumentException`。
- 全局异常处理器只会把 `ServiceException` 原样返回前端；原生异常会落到默认兜底分支，最终统一变成 `INTERNAL_SERVER_ERROR/系统异常`。

## Regression Test Added Or Updated

- 更新：
  - `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-system\src\test\java\cn\iocoder\yudao\module\system\service\permission\RoleConfigPackageServiceImplTest.java`
  - `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-system\src\test\java\cn\iocoder\yudao\module\system\service\dept\PostConfigPackageServiceImplTest.java`
  - `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-dcc\src\test\java\cn\iocoder\yudao\module\dcc\service\position\DccApprovalPositionConfigPackageServiceImplTest.java`
- 新增/扩展用例：
  - `importPackage_shouldReturnBusinessErrorWhenJsonInvalid`
  - `importPackage_shouldReturnBusinessErrorWhenVersionUnsupported`
  - `importPackage_shouldReturnBusinessErrorWhenRoleCodeMissing`
  - `importPackage_shouldReturnBusinessErrorWhenPostCodeMissing`
  - `importPackage_shouldReturnBusinessErrorWhenPositionCodeMissing`

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system,yudao-module-dcc -Dtest=RoleConfigPackageServiceImplTest,PostConfigPackageServiceImplTest,DccApprovalPositionConfigPackageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- FAIL：
  - `RoleConfigPackageServiceImplTest.importPackage_shouldReturnBusinessErrorWhenJsonInvalid` 期望 `ServiceException`，实际抛 `RuntimeException`
  - `RoleConfigPackageServiceImplTest.importPackage_shouldReturnBusinessErrorWhenVersionUnsupported` 期望 `ServiceException`，实际抛 `IllegalArgumentException`
  - `RoleConfigPackageServiceImplTest.importPackage_shouldReturnBusinessErrorWhenRoleCodeMissing` 期望 `ServiceException`，实际抛 `IllegalArgumentException`
  - `PostConfigPackageServiceImplTest.importPackage_shouldReturnBusinessErrorWhenPostCodeMissing` 期望 `ServiceException`，实际抛 `IllegalArgumentException`

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system,yudao-module-dcc -Dtest=RoleConfigPackageServiceImplTest,PostConfigPackageServiceImplTest,DccApprovalPositionConfigPackageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- PASS：12 条定向测试全部通过，说明三类角色配置包导入在非法包场景下都已返回明确业务错误，不再落到系统异常。

## Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system,yudao-module-dcc -Dtest=RoleConfigPackageServiceImplTest,PostConfigPackageServiceImplTest,DccApprovalPositionConfigPackageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS

## Risk And Regression Scope

- 影响范围限定在三类角色配置包导入服务的错误映射，不改变成功导入合同。
- 目标环境引用缺失等已有精确业务错误必须保持不退化。

## Blockers

- 若要在测试服务器上看到新的具体错误提示，还需要把包含本修复的后端版本部署到对应测试运行态。
