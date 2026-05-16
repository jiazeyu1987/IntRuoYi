# Backend API Evidence

## Scope

- Align electronic batch record import controller permissions with the existing menu permission `mes:pro-batch-record-template:import`.

## Contract

- `POST /mes/pro/batch-record-template/import/parse`
- `POST /mes/pro/batch-record-template/import/commit`
- Response bodies remain unchanged; only the permission string on both endpoints changes from `create` to `import`.

## Validation

- Import endpoints must require `mes:pro-batch-record-template:import`.
- Existing local import parse and commit behavior must remain unchanged.

BDD: 导入接口权限对齐 -> Given 用户具有 `mes:pro-batch-record-template:import` 权限, When 调用本地模板导入 `parse` 或 `commit`, Then 请求通过权限校验并保持原有响应结构。
BDD: 无导入权限时快速失败 -> Given 用户缺少 `mes:pro-batch-record-template:import` 权限, When 调用本地模板导入 `parse` 或 `commit`, Then 接口被拒绝且不执行导入逻辑。

## RED

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -Dtest=MesProBatchRecordTemplateControllerTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: FAIL
- Expected reason: controller annotation still required `mes:pro-batch-record-template:create` instead of the menu-aligned `mes:pro-batch-record-template:import`.

## GREEN

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -Dtest=MesProBatchRecordTemplateControllerTest,MesProBatchRecordTemplateServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: PASS
- Evidence:
  - `MesProBatchRecordTemplateControllerTest` passed with the new `import` permission string on both `parse` and `commit`.
  - `MesProBatchRecordTemplateServiceImplTest` passed, proving local template import parse/commit behavior remained unchanged.

## Verification

- Targeted backend regressions passed.
- Response contracts for local template import `parse` and `commit` remained unchanged.

## Blockers

- None for the backend-owned scope after the permission change.
