# Backend API Evidence: DCC 培训执行补充文件名称字段

## Goal

- 为 training API 响应增加 `fileName` 字段，支撑前端培训执行表格新增 `文件名称` 列。

## Non-Goals

- 不修改 training 任务分配逻辑。
- 不调整 training 状态或权限校验。
- 不修改数据库结构。

## Scope

- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/training/vo/DccTrainingExecutionRespVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/training/vo/DccTrainingTaskRespVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccTrainingTaskServiceImpl.java`
- `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccTrainingTaskServiceTest.java`
- `doc/tasks/20260519-dcc-training-execution-file-name-field/**`

## Owned Files

- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/training/vo/DccTrainingExecutionRespVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/training/vo/DccTrainingTaskRespVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccTrainingTaskServiceImpl.java`
- `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccTrainingTaskServiceTest.java`
- `doc/tasks/20260519-dcc-training-execution-file-name-field/**`

## Contract

- Existing training responses keep their current fields.
- Add `fileName?: string` to training task/execution response payloads.

## BDD Scenarios

- `BDD: 培训执行列表必须返回文件名称字段 -> Given training execution row has controlled file fileName / When service builds response / Then response contains same fileName`
- `BDD: 我的培训任务详情也必须继续携带文件名称字段 -> Given training task row has controlled file fileName / When service builds response / Then response contains same fileName and keeps title`

## RED

RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc "-Dtest=DccTrainingTaskServiceTest" -Dsurefire.failIfNoSpecifiedTests=false test`
  - FAIL, because training response VOs did not yet expose `getFileName()`.

## GREEN

GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc "-Dtest=DccTrainingTaskServiceTest" -Dsurefire.failIfNoSpecifiedTests=false test`
  - PASS, tests verified `fileName` is copied from `DccControlledFileDO` into both task and execution responses.

## Failure / Auth / Downstream Notes

- No auth rule changes.
- No new downstream dependency.

## Validation

- Targeted unit verification uses `DccTrainingTaskServiceTest`.
- No schema migration or runtime config change is required.

## Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc "-Dtest=DccTrainingTaskServiceTest" -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS

## Blockers

- None yet.
