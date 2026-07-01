# Backend API Evidence：角色配置包导入错误具体化

## Scope

- 后端服务范围：
  - `RoleConfigPackageServiceImpl.importPackage()`
  - `PostConfigPackageServiceImpl.importPackage()`
  - `DccApprovalPositionConfigPackageServiceImpl.importPackage()`
- 目标：把导入校验失败从默认 500 改成明确业务错误码和具体原因输出。

## Contract

- 成功导入合同不变。
- 错误合同补强：
  - JSON 非法时返回 `CONFIG_PACKAGE_CONTENT_INVALID`
  - 版本不支持时返回 `CONFIG_PACKAGE_FORMAT_UNSUPPORTED`
  - 必填字段缺失时返回 `CONFIG_PACKAGE_CONTENT_INVALID`，并带具体字段/角色信息
  - 已存在的目标环境引用缺失继续返回原有精确错误

## Validation

- 权限模型不变；仍由原导入接口权限控制。
- 不做 fallback 到“系统异常”或默认成功。

## Required Config, Services, Fixtures, And Migrations

- 无新增配置
- 无新增数据库 schema / migration
- 依赖现有三类配置包服务与对应单元测试基座

## BDD:

- 权限角色配置包 JSON 非法时返回明确原因
- 权限角色配置包字段缺失时返回具体字段
- 组织角色与审批角色导入校验失败时也不再落到系统异常
- 目标环境引用缺失仍保留原有精确报错

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system,yudao-module-dcc -Dtest=RoleConfigPackageServiceImplTest,PostConfigPackageServiceImplTest,DccApprovalPositionConfigPackageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- FAIL：导入校验异常仍是 `RuntimeException / IllegalArgumentException`，未映射到业务错误码。

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system,yudao-module-dcc -Dtest=RoleConfigPackageServiceImplTest,PostConfigPackageServiceImplTest,DccApprovalPositionConfigPackageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- PASS：三类角色配置包导入在非法包场景下全部走 `ServiceException` 返回具体原因。

## Verification

- 角色配置包导入新增错误码：`CONFIG_PACKAGE_CONTENT_INVALID`
- 角色配置包导入保留错误码：`CONFIG_PACKAGE_FORMAT_UNSUPPORTED`、`CONFIG_PACKAGE_REFERENCE_MISSING`
- 定向测试命令已通过：`mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system,yudao-module-dcc -Dtest=RoleConfigPackageServiceImplTest,PostConfigPackageServiceImplTest,DccApprovalPositionConfigPackageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Observability Touchpoints

- 导入失败时，前端 toast、接口响应与后端日志都应能直接看到具体失败原因，不再只有“系统异常”。

## Blockers

- 无。
