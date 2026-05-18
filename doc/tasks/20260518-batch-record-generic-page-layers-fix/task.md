# Task: 批记录通用页型与版式分层修复

## Goal

用 4 个子 agent 继续修复批记录生成链路，但不针对某一张表格硬编码。
本任务把共享能力拆成 4 层：
- 页型识别层
- 行类型识别层
- 版式求解层
- 视觉渲染层

目标是让同一套规则能同时改善 `信息汇总页`、`工序记录页`、`重复明细页`，
并避免把 `装配及包装信息` 误当成 `产品信息`。

## Scope

- 使用 4 个子 agent 并行处理 4 个修改层
- 不新增单模板分支，不按具体表格名写特例
- 优先复用已有共享规则与共享 calibrator/json/style 链路
- 若缺少固定样本、运行时、测试依赖，必须失败并记录阻塞

## Previous Task Check

- Previous backend task:
  `doc/tasks/20260516-six-route-report-doc-consistency-review/task.md`
- Status before this task: blocked
- Impact: 共享通用修复已进入第一批，但 live 重生仍被固定源合同和无关编译问题阻塞

## Milestones

- [x] M1: 建立任务包并完成 4 个子 agent 分工
- [x] M2: 落地共享页型识别层
- [x] M3: 落地共享行类型识别层
- [x] M4: 落地共享版式求解与视觉渲染层
- [x] M5: 跑通聚焦测试并记录验证证据

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\worktrees\batch-record-print-fidelity-phase2\pom.xml -pl yudao-module-mes -am -Dtest=<focused tests> test`
- 相关共享规则的单元测试
- 至少一轮实际样本/实际运行态复核

## Current Status

In progress. 这轮 4 层共享修复已经进入 live Route B 运行时，并且又完成了一轮“4 个子 agent 分项优化 + 主线程 review”收口，当前重点结果如下：

- `页型识别层` 仍稳定把固定源第 1 张信息汇总表锚到 `装配及包装信息 / 过程放行信息` 尾段，没有退回 `产品信息`
- `版式求解层 + JSON 构建层` 现在统一使用预算后的渲染列宽，避免首张概览页在 builder 中被二次压窄
- `共享高度预算` 现在同时覆盖通用工序页和粗洗固定布局，并增加了更贴近 viewer 首屏的 preferred viewport budget
- `共享行类型 / shape / style` 现在能更好地区分勾选结果列、长说明区和密集重复明细区，减轻 `精洗 / 清洁` 页的挤压与重复明细可读性问题

Latest live verification:

- 新 fixed source `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 已经在重启后的 `48082` runtime 上成功重生
- `recognize-fixed?routeKey=B` 持续返回 `importedCount=15`, `updatedCount=15`
- live Route B 第 1 张报表标题仍保持为 `装配及包装信息`
- 新一轮 live 对比中，`3.png` 的改进最明显；`2.png / 4.png` 的首屏完整度继续改善；`1.png` 页型依旧正确，但纸面占比和右侧留白问题仍未完全收敛

## Review Notes

- 页型识别层现在不再只做“识别短标题”，而是会为多短标题信息汇总表选出更能代表目标页的共享锚点
- 行类型识别层现在不仅参与列宽分配，也参与单页高度预算和压缩优先级
- 这轮没有引入按 `粗洗 / 精洗 / 清洁 / 装配` 名称写死的分支，规则仍保持在共享标题/共享行类型/共享 shape/style 层
- 子 agent 回传里最值得保留的是“builder 二次压宽修复”“粗洗固定布局接入共享首屏预算”“勾选列语义宽度保护”“密集重复明细轻量缩字”，这些都已通过主线程 review

## Open Questions

- 是否需要继续把 `MesProBatchRecordSharedPageTitleRules` 扩展为显式“页锚点 + 页主体范围”模型，减少后续 route 之间的重复接线
- 如果后续还要继续压 `2/4` 的下半页，可考虑在不改模板数的前提下继续细化共享首屏高度预算，而不是恢复按工序名特判
- `1.png` 目前仍然更多像“viewer 里纸面占比不足”而不只是表内结构问题，后续可能要继续看 report canvas 与 screenshot clipping 的耦合，而不一定全在 backend 模板 JSON
