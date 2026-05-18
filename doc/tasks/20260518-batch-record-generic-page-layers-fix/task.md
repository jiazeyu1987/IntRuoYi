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

In progress. 这轮 4 层共享修复已经进入 live Route B 运行时，重点结果如下：

- `页型识别层` 现在会把固定源第 1 张信息汇总表锚到 `装配及包装信息 / 过程放行信息` 尾段，而不是继续把整页代表性落回 `产品信息`
- `行类型识别层 + 版式求解层` 现在会按 `TITLE / FIELD / LONG_DESCRIPTION / TABLE_HEADER / DETAIL_DATA / SUMMARY / FOOTER` 做共享高度预算，并优先压缩普通字段/明细行
- `视觉渲染层` 已同步收紧单页高度预算，新的 live 预览首屏能带出更多下半页内容

Latest live verification:

- 新 fixed source `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 已经在重启后的 `48082` runtime 上成功重生
- `recognize-fixed?routeKey=B` 返回 `importedCount=15`, `updatedCount=15`
- live Route B 第 1 张报表标题已从 `产品信息` 切换为 `装配及包装信息`
- 新抓到的 live 图中，`1.png` 已经能对上 `装配及包装信息 + 过程放行信息` 页型；`2/3/4` 的下半页完整度也继续提升，但 `粗洗 / 清洁` 仍未完全达到目标截图完整度

## Review Notes

- 页型识别层现在不再只做“识别短标题”，而是会为多短标题信息汇总表选出更能代表目标页的共享锚点
- 行类型识别层现在不仅参与列宽分配，也参与单页高度预算和压缩优先级
- 这轮没有引入按 `粗洗 / 精洗 / 清洁 / 装配` 名称写死的分支，规则仍保持在共享标题/共享行类型层

## Open Questions

- 是否需要继续把 `MesProBatchRecordSharedPageTitleRules` 扩展为显式“页锚点 + 页主体范围”模型，减少后续 route 之间的重复接线
- 如果后续还要继续压 `2/4` 的下半页，可考虑在不改模板数的前提下继续细化共享首屏高度预算，而不是恢复按工序名特判
