# Execution Log：DCC 项目别名映射识别

- BDD: 已确认文件名别名优先 -> Given 文件名命中已确认项目别名但不包含标准项目名称 / When 执行基础信息识别 / Then 使用别名绑定的 DCC 项目代码主键，识别方式记录为别名规则，且不调用 Codex。
- BDD: 已确认目录别名优先于标准目录规则 -> Given 文件名未命中且目录路径命中已确认项目别名 / When 执行基础信息识别 / Then 使用目录别名绑定的 DCC 项目代码主键，并记录目录命中证据。
- BDD: 未确认或禁用别名不得生效 -> Given 文件名或目录仅命中待确认/禁用别名 / When 执行基础信息识别 / Then 不使用该别名，继续执行既有文件名、目录、Codex 链路。
- BDD: 识别记录可追溯别名 -> Given 文件通过别名识别成功 / When 导出或查看识别记录 / Then 可看到别名 ID、别名文本和命中来源。

- RED: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileProjectCodeRecognitionServiceTest#recognizeProjectCode_confirmedFileNameAliasWinsBeforeStandardRulesAndCodex" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，expected reason: `DccProjectCodeAliasMappingDO` / `DccProjectCodeAliasMappingMapper` 不存在，当前实现缺少持久化别名映射层。
- GREEN: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileProjectCodeRecognitionServiceTest#recognizeProjectCode_confirmedFileNameAliasWinsBeforeStandardRulesAndCodex,DccBaseSchemaTest#mysqlSchemaShouldSupportDccProjectCodeAliasMappingRecognition" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，2 tests, 0 failures。
- GREEN: `python -X utf8 -m pytest script/tests/test_dcc_sql_scripts.py -q` -> PASS，7 passed。
- GREEN: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileMetadataImportExportServiceTest#recognitionRecordExport_containsSharedLedgerRows" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，1 test, 0 failures。
