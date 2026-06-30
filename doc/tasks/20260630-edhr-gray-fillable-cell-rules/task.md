# 任务：eDHR 灰色可填写空白单元格规则候选修复

- Task ID: `20260630-edhr-gray-fillable-cell-rules`
- Workspace: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`
- Created: `2026-06-30`
- Current Status: `in_progress`

## Task Goal

在新的 `edhr_table` 成对 worktree 中继续修复 eDHR Word 导入后的通用规则生成链路，让像截图里那种“灰色、应可填写”的空白单元格，能够被后端自动识别为可配置单元格规则候选，并在电子批记录模板页的 `单元格规则` 流程中直接可见、可选、可配置。

## Previous Task Check

- 上一个同仓 eDHR 任务：`D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260629-edhr-word-import-table-collapse-fix\task.md`
- 状态：`blocked`
- 处理说明：上一任务已完成组装Ⅰ导入结构恢复与比例修复，并把新的剩余问题“灰色可填写空白格候选缺失”显式交接到本任务；因此本任务作为新的后续需求继续推进。

## 经验门禁

- `D:\ProjectPackage\Int\IntRuoyi\docs\experience-index.md`
  - 本任务涉及真实 E2E、登录验证、PowerShell 中文路径、成对 worktree、真实 Word 导入链路，必须命中并执行 `login-preflight`、`experience-preflight`、UTF-8 PowerShell 读写约束。
- `D:\ProjectPackage\Int\IntRuoyi\docs\worktree-memory.md`
  - 必须创建前后端成对同名 worktree；根目录只协调，不在主工作区直接开发；必须登记 FE/BE 端口、worktree 路径、DB/Redis/文件服务目标和运行态归属。
- `D:\ProjectPackage\Int\IntRuoyi\docs\login-access.md`
  - 真实写入型 E2E 默认用 `测试租户/aoteman/111111`；`芋道源码/admin` 仅做最终只读复验；登录相关第一条正式命令必须先跑官方 `login-preflight.mjs`。
- `D:\ProjectPackage\Int\IntRuoyi\docs\powershell-memory.md`
  - PowerShell 5.1 下所有中文文件读取必须显式 UTF-8；中文内容写入优先 `apply_patch`；命令串联不得使用 `&&`。

## 设计约束检查

- `是否引入 fallback/降级/吞异常`：否。
- `是否从根因和长期维护角度解决`：是；修复通用“结构化空白填写格候选恢复算法”和模板页规则消费一致性，不对单个表硬编码。
- `是否存在临时补丁或绕过`：否。

## BDD 场景

- `BDD: 灰色空白结构格自动成为规则候选 -> Given Word 导入后的结构化表格内存在灰色、空文本、应填写的骨架单元格 / When 后端生成 batchrecordreport JSON 与单元格规则候选 / Then 这些格子必须统一生成 fillForm 或等价规则候选，并出现在模板页 getCellRules 返回中。`
- `BDD: 非填写占位格不得误识别 -> Given 表格中存在纯 /、静态标题、说明文本、纯装饰格或纵向 merge 覆盖从属格 / When 后端计算候选规则 / Then 这些格子不得被误生成为可填写单元格规则候选。`
- `BDD: 模板页直接消费新增候选 -> Given getCellRules 已返回新增灰色空白格候选 / When 用户在电子批记录模板页打开 单元格规则 / Then 对应单元格必须可以看到、选中并进入编辑，不需要新增手工补录入口。`

## Milestones

1. M1：补建任务文档、经验门禁、request-command-log 与上一任务交接。`completed`
2. M2：创建 `edhr_table` 前后端成对 worktree，并登记端口/路径/运行态目标。`pending`
3. M3：定位后端规则候选生成链路，补充 RED 定向测试。`pending`
4. M4：实现通用灰色空白填写格候选恢复算法，并统一 fillForm / suggestions 来源。`pending`
5. M5：验证前端模板页规则弹窗能直接消费新增候选，必要时做最小消费侧修正。`pending`
6. M6：在 `edhr_table` 运行态完成真实导入、模板页规则配置验证，并用 `芋道源码/admin` 只读复验。`pending`

## Worktree Ledger

- worktree 名称：`edhr_table`
- 后端分支：`codex/edhr_table`
- 前端分支：`codex/edhr_table`
- 后端 worktree：`待创建`
- 前端 worktree：`待创建`
- FE 端口：`8086`（规划）
- BE 端口：`48086`（规划）
- 前端 baseUrl：`http://127.0.0.1:8086`
- 后端 actuator：`http://127.0.0.1:48086/actuator/health`
- DB 目标：`本机 ruoyi-vue-pro（待运行态确认）`
- Redis 目标：`本机默认 Redis（待运行态确认）`
- 文件服务目标：`本机默认文件服务（待运行态确认）`
- 验证样本：`C:\Users\BJB110\Desktop\2\2\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc`
- 主验证页：`组装Ⅰ工序生产记录`

## Expected Verification

- 后端定向测试：
  - `mvn -f D:\ProjectPackage\Int\IntRuoyi-worktrees\edhr_table\ruoyi-vue-pro\pom.xml -pl yudao-module-mes "-Dtest=MesProBatchRecordReportJsonBuilderTest,MesProBatchRecordReportLayoutCalibratorTest" -Dsurefire.failIfNoSpecifiedTests=false test`
- 前端静态/定向验证：
  - 按实际代码路径补充 `getCellRules -> 单元格规则弹窗` 的静态或 Playwright 定向验证。
- 真实链路验证：
  - `node D:\ProjectPackage\Int\IntRuoyi\scripts\preflight\login-preflight.mjs --base-url http://127.0.0.1:8086 --tenant 测试租户 --username aoteman --password 111111 --target-path /mes/pro/batch-record-template`
  - 导入 Word -> 打开模板页 -> 进入 `单元格规则` -> 验证灰色空白格可配置。

## Completed Work

- 已确认前端模板页当前只消费 `getCellRules` 返回的 `rules/suggestions`，且缺少规则时会直接阻止模板展示，因此本问题根因优先在后端候选生成链路。
- 已确认现有后端测试已经覆盖部分空白格自动 `fillForm`，说明系统具备空白可填写格识别能力，但当前灰色格未命中通用候选规则。
