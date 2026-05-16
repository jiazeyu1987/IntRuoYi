# Backend API Evidence

## Scope

- Repository: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`
- Feature slice: DCC controlled-file upload historical-name option query for the upload form
- Owned files:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/DccControlledFileController.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileUploadNameOptionRespVO.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryService.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceImpl.java`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileUploadNameOptionApiTest.java`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileUploadNameOptionQueryServiceTest.java`

## API Contract

- Endpoint: `GET /admin-api/dcc/controlled-files/upload-name-options?categoryId=<id>`
- Permission: `dcc:controlled-file:submit`
- Response item:
  - `fileName: string`
  - `currentVersionNo: string | null`
- Data contract:
  - Query `dcc_controlled_file_master` by `category_id`
  - Map `current_active_controlled_file_id` to `dcc_controlled_file.version_no`
  - Return empty list when the category has no history
  - Do not infer fallback versions when a chain has no current active file

## Auth And Validation

- Controller stays behind submit permission instead of reusing the broader query page permission
- Service validates the category exists and is active
- Missing category fails with `FILE_CATEGORY_NOT_EXISTS`
- Disabled category fails with `CONTROLLED_FILE_CATEGORY_DISABLED`

## Config, Fixtures, And Migrations

- No schema change
- No new config or secret
- Runtime packaging required so the live `48081` backend loads the new endpoint

## BDD

- BDD: 历史文件名称可选联动 -> Given 上传人进入 DCC 上传页并先选中文件类别 When 前端请求该类别下的历史文件名称 Then 后端返回可选文件名称列表，并为每个名称带出当前版本号
- BDD: 无历史名称时空列表 -> Given 选中的文件类别下还没有任何受控文件主链 When 前端请求历史文件名称 Then 后端返回空列表，不返回 mock 或默认版本
- BDD: 已存在同名当前版本时可联动 -> Given 某文件类别下存在历史文件主链且已记录当前版本 When 前端选择该文件名称 Then 前端能够使用接口返回的当前版本号进行展示和后续编辑

## RED

RED:
- Command: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileUploadNameOptionQueryServiceTest,DccControlledFileUploadNameOptionApiTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: FAIL
- Expected reason: the new upload-name option contract was still missing, and test compile could not resolve `DccControlledFileUploadNameOptionRespVO`

## GREEN

GREEN:
- Command: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileUploadNameOptionQueryServiceTest,DccControlledFileUploadNameOptionApiTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: PASS
- Verification:
  - controller delegates `categoryId` to `queryService.listUploadNameOptions`
  - query service returns sorted names with mapped current versions
  - query service returns empty list when no history exists
  - missing category still fails fast

## Runtime Verification

## Verification

- Command: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package`
- Result: PASS
- Runtime switch: `restart-ruoyi.bat` was blocked by the local Docker Desktop daemon, so the live `48081` backend was manually restarted with the rebuilt jar and the same datasource/Redis overrides
- Live consumer proof: the frontend Playwright flow later used `GET /admin-api/dcc/controlled-files/upload-name-options` successfully to seed a real historical file name and version for the upload page

## Observability

- No new logging path
- Existing fail-fast error surfacing remains unchanged for invalid category and runtime transport failures

## Blockers And Follow-up

- Residual unrelated runtime issue: the old DCC controlled-file page API still hits a live schema mismatch on `distribution_medium`; this task avoided that unrelated endpoint and verified the new upload-name option path directly
