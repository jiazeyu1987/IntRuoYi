# execution-log

BDD: 旧底表 product 编号导入到当前 INT 产品 -> Given 当前展厅产品编号为 INT-* 且维护了旧编号 product_XXX 映射, When 导入桌面展厅讲解软件产品资料更新底表.xlsx 中 A 列 product_XXX 行, Then 系统应更新对应 INT-* 产品而不是创建或寻找 product_XXX 产品。
BDD: 旧编号映射缺失或冲突失败 -> Given 导入文件包含 product_XXX, When 系统找不到唯一 INT-* 映射, Then 导入失败并返回缺失/重复映射清单。
GREEN: experience-preflight -> PASS, 已读取 PowerShell 编码门禁并记录任务约束。
RED: mvn -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest#importBaseWorkbookShouldResolveLegacyProductCodeToCurrentIntProduct+importBaseWorkbookShouldFailWhenLegacyProductCodeHasNoMapping test -> FAIL, ShowroomProductDraft 尚无 legacyProductCode 构造入参，证明产品模型缺少旧编号映射层。
GREEN: mvn -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest#importBaseWorkbookShouldResolveLegacyProductCodeToCurrentIntProduct+importBaseWorkbookShouldFailWhenLegacyProductCodeHasNoMapping test -> PASS, 旧底表 product_012 可映射到 INT-12，product_999 缺失映射失败。
GREEN: mvn -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest#importBaseWorkbookShouldResolveLegacyProductCodeToCurrentIntProduct+importBaseWorkbookShouldFailWhenLegacyProductCodeHasNoMapping+exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns test -> PASS, 验证旧编号映射、缺失映射失败、导出列契约保持稳定。
GREEN: pnpm ts:check with NODE_OPTIONS=--max-old-space-size=8192 -> PASS, 前端列表/详情旧编号字段类型检查通过。
GREEN: task-closeout-cleanup preview -> PASS, keep task.md/execution-log.md, delete none, blocked none。
GREEN: python -X utf8 -m pytest script/tests/test_showroom_legacy_product_code_mapping_sql.py -q -> PASS, 新增 sql/mysql 迁移脚本契约测试，验证 legacy_product_code 字段、唯一索引和无破坏性 DML。
