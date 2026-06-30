INFO: experience-index -> matched `docs/worktree-memory.md`, `docs/login-access.md`, `docs/powershell-memory.md`
BDD: 灰色空白结构格自动成为规则候选 -> Given Word 导入后的结构化表格内存在灰色、空文本、应填写的骨架单元格 / When 后端生成 batchrecordreport JSON 与单元格规则候选 / Then 这些格子必须统一生成 fillForm 或等价规则候选，并出现在模板页 getCellRules 返回中。
BDD: 非填写占位格不得误识别 -> Given 表格中存在纯 /、静态标题、说明文本、纯装饰格或纵向 merge 覆盖从属格 / When 后端计算候选规则 / Then 这些格子不得被误生成为可填写单元格规则候选。
BDD: 模板页直接消费新增候选 -> Given getCellRules 已返回新增灰色空白格候选 / When 用户在电子批记录模板页打开 单元格规则 / Then 对应单元格必须可以看到、选中并进入编辑，不需要新增手工补录入口。
GREEN: experience-preflight -> PASS，已阅读 `experience-index/worktree-memory/login-access/powershell-memory`，允许创建 `edhr_table` 成对 worktree 并继续后续真实登录预检与本机导入验证。
