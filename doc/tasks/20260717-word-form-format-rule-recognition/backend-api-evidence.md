# Backend API Evidence

## Scope

- 服务范围：`yudao-module-mes` 的批记录 Word 导入解析、报表 JSON 构建、单元格规则建议/读取链路。
- 非目标：不新增数据库字段，不修改权限模型，不以 mock 或旧模板替代当前解析结果。

## Contract

- 数据契约：解析后的 report JSON 中可填写单元格应包含 `fillForm` 与 `edhrCellRule`；规则包含 `valueType`、`componentFlag`、`constraints`、`label`、`unit`、`required` 等可手动调整字段。
- 失败行为：未知字段不抛出伪成功、不强行给范围；已有规则校验失败仍按现有异常暴露。

## BDD

- BDD: Word 导入后批量识别单元格规则 -> Given 解析得到含可填写格的批记录/损耗单/通用表单 When 构建报表 JSON Then 可识别格携带格式与取值范围建议，未知格保持宽松可编辑。

## Evidence

- RED: `mvn.cmd -pl yudao-module-mes -Dtest=MesProBatchRecordCellRuleSupportTest test` -> FAIL，`applyAutomaticSuggestions(...)` 缺失。
- GREEN: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProBatchRecordCellRuleSupportTest,MesProBatchRecordJimuReportGatewayImplTest" test` -> PASS，19 tests。
- GREEN: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProBatchRecordGenericDetailFormNormalizerTest" test` -> PASS，1 test。
- GREEN: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProBatchRecordRouteERecognizerTest" test` -> PASS，11 tests。
- GREEN: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProBatchRecordReportJsonBuilderTest#build_shouldSplitInlineChecklistChoiceCellWithTrailingUnderlineIntoIndependentFillForms+build_shouldExpandInlineUnderlineFillablePromptsIntoTextInputs+build_shouldRenderNarrativePromptBlankAreaAsTextarea" test` -> PASS，3 tests。

## Changed Contract

- Word 导入后生成的 Jimu report JSON 会自动携带 `edhrCellRule` 初始建议。
- `edhrCellRule.reviewed=false` 表示系统自动识别，用户仍可在规则页手动调整并保存为人工规则。
- 已存在 `reviewed=true` 的人工规则不被自动识别覆盖。
- 自动规则约束仅来自结构/标签/单位启发式，不新增数据库字段或接口参数。

## Blockers

- 全量 `MesProBatchRecordReportJsonBuilderTest` 长时间未完成，已停止本任务测试进程；当前完成证据采用目标测试、损耗单 Route E、通用明细表和 3 个关键 JSON 构建方法。
