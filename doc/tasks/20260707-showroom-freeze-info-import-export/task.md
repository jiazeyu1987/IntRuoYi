# 展厅产品导入导出包含冻结信息

## 任务目标
- 展厅产品导出 zip / Excel 时包含产品冻结信息。
- 展厅产品导入 zip / Excel 时恢复产品冻结状态和冻结前展柜位置快照。
- 不引入兜底、不静默忽略冻结状态；冻结快照缺失或错配必须失败并提示。

## 里程碑
1. 梳理现有产品冻结模型与导入导出契约。
2. 编写冻结信息导入导出的 RED 回归测试。
3. 实现导出冻结信息、导入恢复冻结信息。
4. 运行针对性测试并记录证据。

## 期望验证
- 冻结产品导出后，包内工作簿包含冻结状态与冻结位置快照。
- 导入同一包后，产品仍处于冻结状态，冻结位置快照可用于后续解冻恢复展柜位置。
- 非冻结产品导入导出不写入虚假冻结快照。

## 经验门禁
- PowerShell/中文文件读写：已读取 `docs/powershell-memory.md`，后续中文日志与脚本使用 UTF-8 显式处理。
- 后端 API/导入导出契约：需记录 BDD、RED、GREEN，不吞异常，不做旧格式兼容兜底。

## 设计约束检查
- 是否引入 fallback/降级/吞异常：否。
- 是否从根因和长期维护角度解决：是，冻结状态与冻结快照进入产品导入导出正式契约。
- 是否存在临时补丁或绕过：否。

## 当前状态
- 已完成：产品 zip / Excel 导出导入已包含冻结状态与冻结展柜位置快照；导入时严格校验冻结状态、冻结展柜数与冻结信息 sheet 一致。

## 完成记录
- 里程碑 1：已梳理冻结模型，冻结状态位于产品主表，冻结前展柜布局快照位于产品冻结展柜映射表。
- 里程碑 2：已新增冻结导出与冻结导入恢复回归测试。
- 里程碑 3：已实现产品列表冻结状态列、`冻结信息` sheet、zip 包导出写入、导入读取校验与冻结快照恢复。
- 里程碑 4：已运行产品导入导出集成测试，结果通过。

## 最终验证
- `mvn -pl yudao-module-showroom '-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldIncludeFrozenProductAndFreezeInfoSheet,ShowroomProductExcelImportExportIntegrationTest#importProductExcelShouldRestoreFrozenProductSnapshotFromFreezeSheet' test` -> PASS。
- `mvn -pl yudao-module-showroom '-Dtest=ShowroomProductExcelImportExportIntegrationTest' test` -> PASS，56 个测试通过。
