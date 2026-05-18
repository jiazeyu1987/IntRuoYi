# Bug Regression Evidence: DCC 文件类别要求分发和要求培训全量开启

## Bug

- DCC 运行库里的大多数文件类别真实 `distributionRequired`、`trainingRequired` 都是关闭。
- `createCategory` 在请求未传这两个字段时没有补默认值。
- `importCategoriesFromIntAuth` 新建本地类别时显式把两个字段写成 `false`，导致后续导入类别持续制造同类脏数据。

## Expected

- 新建 DCC 文件类别时，若调用方未显式传入要求开关，后端必须默认保存为 `true`。
- IntAuth 首次导入新类别时，后端必须默认保存 `distributionRequired=true` 和 `trainingRequired=true`。
- 运行库历史脏数据需要通过现有更新接口完成一次性补齐，避免前端展示和真实值继续错位。

## Root Cause

- `DccFileCategoryAdminServiceImpl#createCategory` 直接 `BeanUtils.toBean` 后入库，没有给两个要求开关补默认值。
- `DccFileCategoryAdminServiceImpl#createImportedCategory` 把 `distributionRequired` 和 `trainingRequired` 明确写死为 `Boolean.FALSE`。

## Reproduction

- Backend service: `DccFileCategoryAdminServiceImpl#createCategory`
- Backend import path: `DccFileCategoryAdminServiceImpl#importCategoriesFromIntAuth`
- Failing test class: `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/category/DccFileCategoryAdminServiceImplTest.java`

## Verification

- `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/category/DccFileCategoryAdminServiceImplTest.java`

RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccFileCategoryAdminServiceImplTest,DccCategoryDistributionRuleAdminServiceImplTest,DccCategoryTrainingRuleAdminServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> FAIL, `importCategoriesFromIntAuth_createsMissingLocalCategory` 与 `createCategory_missingRequirementFlags_defaultsToTrue` 两个断言都得到 `false`。

GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccFileCategoryAdminServiceImplTest,DccCategoryDistributionRuleAdminServiceImplTest,DccCategoryTrainingRuleAdminServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> PASS

## Risk And Regression Scope

- 本次后端代码只调整要求开关默认值，不改变现有规则接口或审批矩阵逻辑。
- 历史运行库数据补齐通过现有更新接口完成，真实补齐动作由前端真实回归脚本执行并验证。

## Blockers

- None.
