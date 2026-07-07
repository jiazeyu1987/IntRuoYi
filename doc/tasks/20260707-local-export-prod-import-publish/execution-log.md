# 执行日志：本机导出正式服导入并手动发布

BDD: 本机导出正式服导入并发布 -> Given 本机 `芋道源码/admin` 有当前展厅产品资料 / When 导出 zip 并在正式服导入后点击“手动发布展厅” / Then 正式服发布成功并 Website 运行新 release。

GREEN: freeze-info rollback -> PASS，已提交反向提交 `b45fbb87af`，导入导出契约不包含冻结信息，`ShowroomProductExcelImportExportIntegrationTest` 54 tests PASS。

GREEN: experience-preflight -> PASS，已读取 PowerShell、server-access、login-access、release-backup-restore；正式服导入与手动发布为用户当前目标明确授权。

GREEN: local-admin-export -> PASS，芋道源码/admin 单请求导出 zip，文件 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260707-local-export-prod-import-publish\evidence\showroom-products-local-admin-20260707T021235Z.zip，大小 599585042 bytes；包含 manifest/product-data.xlsx，未发现冻结信息。

## 2026-07-07 11:05 恢复冻结功能
- BDD: 正式服无冻结字段仍可加载产品列表 -> Given 正式服 showroom_product 表没有 frozen_flag/frozen_hall_count, When 打开展厅产品页和导入 zip, Then 后端不得查询冻结字段且前端不得显示冻结/解冻入口。
- RED: mvn -pl yudao-module-showroom '-Dtest=ShowroomProductExcelImportExportIntegrationTest,ShowroomApiRuntimeProductPageTest' test -> FAIL, ProductDetailRespVO/ProductPageRespVO record 构造器因移除 frozen 后递归。
- GREEN: mvn -pl yudao-module-showroom '-Dtest=ShowroomProductExcelImportExportIntegrationTest,ShowroomApiRuntimeProductPageTest' test -> PASS, Tests run: 57, Failures: 0, Errors: 0, Skipped: 0。
- GREEN: showroom-admin freeze residue scan -> PASS, 展厅前后端产品冻结 API、按钮、frozen 响应字段、frozen_flag/frozen_hall_count 查询残留均已清除。
- GREEN: pnpm exec vue-tsc --noEmit with NODE_OPTIONS=--max-old-space-size=8192 -> PASS for showroom-admin scoped check; 全量仍有其它模块既有 TS 错误，本任务展厅路径无新增错误。- GREEN: ShowroomApiRuntimeProductPageTest.productPagePayloadShouldNotExposeFreezeState -> PASS, 产品页 ProductPageRespVO/ProductDetailRespVO 不再暴露 frozen 字段。