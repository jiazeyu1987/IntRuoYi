# Bug Regression Evidence: 修复 DCC 培训执行文件名称为空

## Bug

- `DCC培训 -> 培训执行` 列表中的 `文件名称` 列显示为空。

## Expected

- 该列必须显示上传时填写的 `文件名称` 业务字段。

## Reproduction

- Training API 当前直接返回 `DccControlledFileDO.fileName`。
- 当运行数据中 `fileName` 为空但 `title` 仍保存上传业务名称时，前端 `文件名称` 列会显示为空。

## Root Cause

- `DccTrainingTaskServiceImpl` 在构造 training task / execution 响应时只读取 `file.getFileName()`，没有按当前业务字段语义回落到同一次上传写入的 `title` 值。

## RED

RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc "-Dtest=DccTrainingTaskServiceTest" -Dsurefire.failIfNoSpecifiedTests=false test`
  - FAIL, because `getTrainingExecutionPage_usesTitleWhenFileNameIsBlank` expected `受控文件名称A` but the service returned an empty string.

## GREEN

GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc "-Dtest=DccTrainingTaskServiceTest" -Dsurefire.failIfNoSpecifiedTests=false test`
  - PASS, after `DccTrainingTaskServiceImpl` normalized training response `fileName` to prefer `fileName` and fall back to `title` when blank.

## Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc "-Dtest=DccTrainingTaskServiceTest" -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS

## Blockers

- None yet.
