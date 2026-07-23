# Execution Log

BDD: cell-level Word recognition parity -> Given `批记录压力泵.doc` 中存在组装Ⅰ与光固Ⅰ原始 Word 表单, When 当前批记录识别算法解析这两个表单, Then 识别结果应在每个单元格的文本、合并结构、填写控件、checkbox/输入框语义上与原 Word 基本一致。

BDD: largest-difference diagnosis -> Given 识别结果与 Word 原表存在差异, When 运行单元格级对比工具, Then 输出差异评分最高的单元格、差异类型和可定位根因，供算法通用修复。

BDD: no single-form patch -> Given 组装Ⅰ或光固Ⅰ出现识别差异, When 优化算法, Then 不得按表单名称、单元格坐标或固定文本写特例补丁。

BDD: checkbox choice group contract -> Given Word 单元格中存在 `□符合要求` 与 `□不符合要求` 这类互斥 checkbox 文本, When 自动生成 eDHR 填写规则和执行快照字段, Then 后端输出一个可被前端渲染为选项组的通用字段契约，而不是只能作为普通布尔 checkbox 填写。

INFO: experience-index -> matched `docs/powershell-memory.md`, `docs/worktree-memory.md`, BDD/TDD, no-fallback, real-file evidence.

GREEN: experience-preflight -> PASS, PowerShell UTF-8 bootstrap and worktree memory read before write/build/E2E actions.

RED: mvn -pl yudao-module-mes -Dtest=MesProBatchRecordCellRuleSupportTest -Dsurefire.failIfNoSpecifiedTests=false test -> FAIL, 单模块使用旧 BPM 本地依赖时 `getBpmProcessDefinitionKey` override 编译失败；改用 `-am` 验证上游源码。
RED: mvn -pl yudao-module-mes -am -Dtest=MesProBatchRecordCellRuleSupportTest -Dsurefire.failIfNoSpecifiedTests=false test -> FAIL, 多选项 checkbox 初版将组标签取成左侧长描述或上方 checkbox 文本。
GREEN: mvn -pl yudao-module-mes -am -Dtest=MesProBatchRecordCellRuleSupportTest -Dsurefire.failIfNoSpecifiedTests=false test -> PASS, 21 tests, Failures 0, Errors 0; 多选项 checkbox 输出 STRING/radio-group、selectionMode=single、options，并同步 fillForm.options。

GREEN: 2026-07-23 recheck `mvn -pl yudao-module-mes -am "-Dtest=MesProBatchRecordCellRuleSupportTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 21 tests, Failures 0, Errors 0; 选项组后端契约保持有效。

GREEN: 2026-07-23 option-group label normalization `mvn -pl yudao-module-mes -am "-Dtest=MesProBatchRecordCellRuleSupportTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 21 tests, Failures 0, Errors 0; 泛化 `结果 + 符合要求/不符合要求` 为 `检测结果`，后端输出 `STRING/radio-group/single/options`。
