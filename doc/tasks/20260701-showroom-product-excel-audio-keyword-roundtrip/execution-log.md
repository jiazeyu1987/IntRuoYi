# 执行日志：展厅产品资料 Excel 导入导出补齐音频与关键词中英对照（后端）

- `BDD: 产品资料导出工作簿携带讲解与音频合同 -> Given 当前租户产品和奖项存在双语讲解稿与音频 / When 调用 /showroom/product/export-excel / Then 工作簿必须导出产品、奖项可回导的讲解稿、音频地址、时长和音色字段。`
- `BDD: 产品资料导出工作簿携带关键词中英对照页签 -> Given 当前租户存在关键词中英对照数据 / When 调用 /showroom/product/export-excel / Then 工作簿包含 关键词中英对照 Sheet，且按当前租户完整导出。`
- `BDD: 回导导出工作簿可重建讲解与关键词 -> Given 用户回导系统导出的完整工作簿 / When 调用 /showroom/product/import-excel / Then 产品、奖项讲解与音频以及关键词中英对照按工作簿内容生效，缺少必要字段时显式失败。`
- `GREEN: experience-preflight -> PASS，已按门禁读取 docs\experience-index.md、docs\powershell-memory.md，以及 backend-api-delivery / bug-regression-fix-loop 技能契约。`
- `RED: mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest" test -> FAIL，现有导出与模板仍只包含 [产品列表, 奖项] 两个 Sheet；新增断言要求的 [讲解音频, 关键词中英对照] 缺失。`
