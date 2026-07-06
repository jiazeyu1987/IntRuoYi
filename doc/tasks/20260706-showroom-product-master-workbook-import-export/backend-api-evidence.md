# 后端 API 证据：展厅导入导出合并产品主数据

## Scope
- 展厅管理端导出：`GET /showroom/product/export-excel` 保持路径不变，zip workbook 增加 `产品主数据` sheet，`产品列表` 增加 `旧产品编号` 列。
- 展厅管理端导入：`POST /showroom/product/import-excel` 与 `POST /showroom/product/import-base-workbook` 保持路径不变，但要求 workbook 包含 `产品主数据` sheet。
- MDM 模块 API：新增展厅 workbook 专用导出和导入接口，供展厅模块内部调用。

## API Contract
- `MdmProductApi.exportForShowroomWorkbook(Collection<String> productCodes)`：按展厅产品编码导出可写入 `产品主数据` sheet 的行。
- `MdmProductApi.importFromShowroomWorkbook(List<MdmProductShowroomWorkbookRowDTO> rows)`：先校验并 upsert workbook 当前行，再返回 `productCode -> productMasterId`。
- `MdmProductShowroomWorkbookRowDTO` 固定列：`产品编码 / DCC产品编号 / 中文名称 / 英文名称 / 型号规格 / 产品分类`。

## Data Contract
- 不新增数据库字段。
- `旧产品编号` 使用既有 `showroom_product.legacy_product_code` 和 `ShowroomProductExcelVO.legacyProductCode`。
- 展厅导入保存产品时使用 MDM 返回的 `productMasterId`，产品编码和产品名称以启用的 MDM 产品主数据为准。

## Auth And Permissions
- 展厅导入导出接口路径、登录用户与既有权限模型不变。
- 本任务未新增公开接口权限点；MDM API 为模块内部调用。

## Validation And Errors
- 缺少 `产品主数据` sheet 或主数据导入失败时，导入整体失败。
- 产品列表行无法通过 `展品编码` 解析到已导入或已有的产品主数据 ID 时，返回 `SHOWROOM_PRODUCT_MASTER_DATA_MISSING`。
- MDM 展厅 workbook 导出发现展厅产品无法解析产品主数据时，返回 `MDM_PRODUCT_SHOWROOM_WORKBOOK_EXPORT_MISSING`。
- MDM 展厅 workbook 导入行校验失败时，返回 `MDM_PRODUCT_SHOWROOM_WORKBOOK_IMPORT_ROW_INVALID`，不做静默跳过或兼容降级。

## Config Services Fixtures Migrations
- Required services: `MdmProductApi`、展厅持久化服务、文件服务。
- Required fixtures: 展厅产品、展柜、奖项、讲解、关键词与 MDM 产品主数据测试桩。
- Migrations: 无新增生产字段；测试 H2 schema 同步既有 `showroom_product.frozen_flag / frozen_hall_count`，与当前 DO/Mapper 契约一致。

## BDD
- BDD: 导出展厅资源包包含旧产品编号 -> Given 展厅产品存在 legacyProductCode / When 导出展厅产品资源包 / Then 产品列表 sheet 包含旧产品编号列并写出正确值。
- BDD: 导出展厅资源包包含产品主数据 -> Given 展厅产品已绑定产品主数据 / When 导出资源包 / Then workbook 包含产品主数据 sheet 且行内容可用于再次导入。
- BDD: 导入先导入产品主数据再导入展厅数据 -> Given workbook 同时包含产品主数据和产品列表 / When 导入 / Then MDM 产品先 upsert，展厅产品再绑定 productMasterId 并保存旧产品编号。
- BDD: 主数据缺失时失败 -> Given 产品列表引用的展品编码不在产品主数据 sheet 或 MDM 中 / When 导入 / Then 返回明确错误且不写入展厅产品。

## RED
- RED: `mvn --% -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, expected reason: 新契约缺少 DTO、`产品主数据` sheet helper 与 `旧产品编号` 表头顺序。
- RED: `mvn --% -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, expected reason: MDM 产品详情测试桩缺失时内容服务 fail fast，不能保存展厅产品。

## GREEN
- GREEN: `mvn --% -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest#importBaseWorkbookShouldResolveLegacyProductCodeToCurrentIntProduct -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS。
- GREEN: `mvn --% -pl yudao-module-mdm -Dtest=MdmProductServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，4 tests passed。
- GREEN: `mvn --% -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，53 tests passed。
- GREEN: `mvn --% -pl yudao-module-mdm -Dtest=*Product*Import*,*Product*Excel* -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，1 test passed。
- GREEN: `mvn --% -pl yudao-module-showroom,yudao-module-mdm -DskipTests compile` -> PASS。

## Contract Verification
- `ShowroomProductExcelImportExportIntegrationTest` 验证资源包 workbook sheet 顺序、`旧产品编号` 表头、`产品主数据` sheet、导入先 MDM 后展厅绑定、资源包媒体/奖项/讲解/关键词回归。
- `importBaseWorkbookShouldResolveLegacyProductCodeToCurrentIntProduct` 验证底表旧展品编码导入时，MDM 返回 workbook 原始编码映射仍能绑定当前展厅产品主数据。
- `MdmProductServiceImplTest` 验证展厅 workbook 导入只 upsert 当前行，不执行 MDM 全量导入停用动作。

## Observability
- 导入行失败继续沿用 `ShowroomApiRuntime` 行级 warning 日志，错误码明确暴露到导入响应。
- MDM 主数据导入失败直接抛出明确错误码，不记录 mock 成功或默认成功值。

## Blockers
- 无。未操作服务器、未发布、未改正式或测试环境数据。
