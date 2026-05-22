# 任务：吹球囊成型工作站补数

## Goal

为工序 `900331 / 吹球囊成型` 补齐工作站主数据，并尽量使其满足排产预览的实际前置条件。

## Scope

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260522-balloon-forming-workstation-data-fix\**`
- 本地运行态真实数据：
  - `mes_md_workstation`
  - `mes_md_production_line`
  - `mes_pro_capacity_plan`

## Non-Scope

- 不修改仓库生产代码。
- 不修改前端页面。
- 不用 mock 数据替代真实主数据。

## Previous Task Check

- Previous same-repo task record: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260522-showroom-product-batch-publish-button\task.md`
- Status before this task: `Completed`
- Impact: 上一任务已完成，不阻塞本次 MES 主数据补数。

## Repository Status Check

- Repository: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`
- Current state: 仓库存在并行未提交改动。
- Impact: 本任务优先通过真实接口/数据库补数，不覆盖无关代码改动。

## Milestones

1. 建立任务文档并核对当前工序/工作站/产线现状。
2. 明确“仅新增工作站”与“让预览真正可排产”之间的前置条件差异。
3. 按用户确认的目标执行真实数据补数。
4. 验证工作站数据与排产预览结果。

## Expected Verification

- 真实接口或数据库校验新增结果
- 若目标是解除预览阻塞，则复验 `POST /admin-api/mes/pro/auto-schedule/preview`

## Current Status

Blocked.

## Blocker

- 阻塞原因：用户已明确切换目标，不再只处理 `吹球囊成型` 单工序工作站补数，而是要求把当前工作站设置里的工作站全部改到 `车间1`。
- 影响：本任务暂停在“现状核对”阶段，不继续执行单工序补数，避免与新的全量车间归属调整混在一起。

## Current Findings

- 工序 `900331 / 吹球囊成型` 当前仅剩 1 条有效工作站：`900056 / WS-B010 / 吹球囊成型-工位`
- 该工作站 `production_line_id = NULL`
- `车间1 / 900011` 当前没有任何有效产线
- 系统当前唯一有效产线是 `900040 / AUTO-LINE-01`，但它属于 `workshop_id = 900010`
- 该产线当前仅存在一条计划产能：`2026-05-13 / shift 900031 / 720 分钟`

## Risk Note

- 仅新增一条“无产线绑定”的工作站，无法消除当前预览阻塞。
- 若要让排产预览真正通过，除了工作站本身，还至少需要同车间可用产线；在当前数据下，很可能还需要补该产线的产能计划。
