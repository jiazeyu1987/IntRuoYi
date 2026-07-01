# Backend API Evidence：展厅产品资源包导入导出

## Scope

- Endpoint: GET /admin-api/showroom/product/export-excel
- Endpoint: POST /admin-api/showroom/product/import-excel
- Service/helper: ShowroomProductResourcePackage

## API Contract And Data Contract

- 产品导出现在返回 pplication/zip 资源包，文件名 showroom-product-resource-package.zip。
- 资源包包含：manifest.json、product-data.xlsx、ssets/narration/... 音频文件。
- product-data.xlsx 仍包含 产品列表、奖项、讲解音频、关键词中英对照 四个页签。
- 讲解音频 页签里的 音频地址 改为 package://assets/narration/...，音频文件ID 留空，避免跨环境依赖源环境文件 ID。
- 导入 zip 资源包时按 manifest 校验音频资产，并用包内音频二进制创建当前环境的新文件 ID。

## Auth Permissions Validation Errors

- 继续复用产品管理导入导出权限。
- zip 包缺少 manifest.json、product-data.xlsx 或音频资产时 fail fast。
- 非 zip 的 xls/xlsx 标准导入继续兼容；底表导入仍只走 xls/xlsx。

## BDD Scenarios

- BDD: 资源包导出携带音频文件 -> Given 展厅产品和奖项存在已发布讲解音频 / When 导出产品资源包 / Then 包内包含 manifest/json 和每条讲解对应音频文件。
- BDD: 资源包跨环境导入重建音频 -> Given 在另一环境导入资源包 / When 导入逻辑读取 manifest/json / Then 音频从包内二进制创建新文件 ID，不依赖源环境音频文件ID。
- BDD: 缺失包内音频快速失败 -> Given manifest/json 引用了音频资源但包内文件缺失 / When 导入资源包 / Then 导入失败并明确指出缺失资源路径。

## RED: Command

- mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldIncludeKeywordSheetAndBilingualNarrationAudioSheet" test -> FAIL，导出仍按单 Excel 合同校验且未打包音频二进制。

## GREEN: Command

- mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldIncludeKeywordSheetAndBilingualNarrationAudioSheet" test -> PASS。
- mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest" test -> PASS，42 个用例通过。

## Acceptance And Contract Verification

- 定向测试校验 zip 包内存在 manifest.json、product-data.xlsx、ssets/narration/product/...、ssets/narration/award/...。
- 全量产品 Excel 导入导出回归通过，确认 xlsx 标准导入、底表导入、奖项导入导出、关键词导入导出未被破坏。

## Observability

- 导入异常继续进入现有产品/奖项行级失败日志，资源包缺失 manifest/workbook/assets 时返回明确错误码前缀。

## Blockers

- 暂无。