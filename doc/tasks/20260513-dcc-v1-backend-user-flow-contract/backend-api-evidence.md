# Scope

- Controlled-file submit contract
- Controlled-file detail/page response contract
- Controlled-file page directory filter
- DCC user-flow menu seed contract

## Contract

- Submit request must carry effective date and submit remark in addition to the existing file category, original file id, title, and version.
- Controlled-file detail/page responses must expose the new metadata fields so frontend upload, mine, and detail pages can render them.
- Controlled-file page requests must accept directory filtering for the future browser page.
- DCC user-flow menu seeds must expose upload, mine, approval tasks, and browser entry points.

## Validation

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest,DccBaseSchemaTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -am -Dmaven.test.skip=true package` -> PASS

## BDD:

- 提交人上传受控文件时提交必需业务元数据
- 受控文件浏览页按目录过滤记录
- DCC 用户流菜单具备可访问入口

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest,DccBaseSchemaTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, required backend contract fields and menu seeds did not exist yet.

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest,DccBaseSchemaTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc/tasks/20260513-dcc-v1-backend-user-flow-contract/backend-api-evidence.md` -> PASS

## Verification

- API contract changes were implemented in:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileSubmitReqVO.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileRespVO.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFilePageReqVO.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowServiceImpl.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/mysql/file/DccControlledFileMapper.java`
- Targeted tests now prove:
  - submit persists `effectiveDate` and `remark`
  - detail/page responses expose `effectiveDate` and `remark`
  - page requests accept `directoryId`
  - schema seeds `mine` and `approval-tasks` menu paths
- Relevant tests:
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowServiceImplTest.java`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/DccBaseSchemaTest.java`

## Blockers

- None at task start.
