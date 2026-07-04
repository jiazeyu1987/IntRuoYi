# Bug 回归证据：迁移包产品编码字段取错

## Bug 摘要

本地导出的 DCC 识别迁移包可以被导入预览接口加载，但预览结果被产品主数据校验阻塞。阻塞原因是迁移包 `产品编码` 列导出了识别记录中的项目短码 `PTCABC`，而导入端需要使用 MDM 产品主数据的 14 位 `dcc_product_code`。

## Expected

迁移包用于跨环境迁移识别归属，`产品编码` 列必须携带正式服可解析的 MDM 14 位 DCC 产品编号。导入预览应基于该稳定编号解析产品主数据，而不是基于测试服识别短码。

## Reproduction

- 本地后端：`http://127.0.0.1:48081`
- 租户/账号：`测试租户 / aoteman`
- 导出文件：`outputs/dcc-recognition-migration-local-check/recognition-migration-20260704-230109.xlsx`
- 回传接口：`/dcc/controlled-files/recognition-records/migration-import-preview`
- 复现结果：`total=1, applicable=0, blocked=1`
- 失败原因：`正式服产品校验失败: MDM_PRODUCT_DCC_CODE_INVALID: 产品主数据缺少合法 14 位 DCC 产品编号`

## Root Cause

`DccControlledFileRecognitionMigrationExportExcelVO.from(...)` 直接使用 `record.getRecognizedProductCode()` 写入迁移包产品编码列。当前识别记录中的 `recognized_product_code` 来自 DCC 项目编码/别名识别结果，可能是 `PTCABC` 这类项目短码，不满足 MDM 产品主数据 `dcc_product_code` 的 14 位字母数字规则。

## RED:

- RED: local migration export/import-preview -> FAIL，本机导出 `recognition-migration-20260704-230109.xlsx` 后回传预览，`total=1, applicable=0, blocked=1`，失败原因 `MDM_PRODUCT_DCC_CODE_INVALID`。

## 修复

迁移包导出阶段根据受控文件的 `productMasterId` 查询 MDM 产品主数据，优先将 `MdmProductRespDTO.dccProductCode` 写入迁移包 `产品编码` 列；产品名称同步使用 MDM 产品中文名。若文件没有产品主数据，仍保留原识别记录字段用于失败行追踪。

## 回归测试

- 更新 `DccControlledFileMetadataImportExportServiceTest.recognitionMigrationExport_containsStableKeysAndProjectFields`
- 测试将识别记录产品编码设为短码 `P-001`，并断言迁移包产品编码列导出 `PRD20260604001`

## Verification

- GREEN: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileMetadataImportExportServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，10 tests。
- GREEN: 本机重启后端后重新导出 `recognition-migration-after-fix-20260704-231853.xlsx` 并回传导入预览 -> PASS，`total=1, applicable=1, blocked=0, failedRecognition=0`。

## Blockers

- 无阻塞。正式服若缺少对应 MDM 14 位 DCC 产品编号，导入预览仍会按设计阻塞并展示原因。

## 风险与范围

- 影响范围：仅 DCC 识别结果迁移包导出字段来源。
- 不改变普通识别记录导出。
- 不绕过导入端 MDM 产品校验；正式服缺少对应 MDM 产品主数据时仍会显式阻塞。
