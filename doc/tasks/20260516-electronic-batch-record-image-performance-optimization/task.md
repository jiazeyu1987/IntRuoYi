# Task: Electronic Batch Record Image Performance Optimization

## Goal

Find and apply a faster `Codex CLI` recognition configuration for the exact electronic batch-record screenshot so the backend image-import path can complete more reliably within the service timeout budget.

## Scope

- Check the latest backend task status before starting this task.
- Create the task document and execution log before changing production code.
- Use the exact screenshot file as the only optimization benchmark.
- Run comparative `Codex CLI` experiments before changing backend defaults.
- Apply only the minimal backend configuration and prompt changes justified by the experiment results.
- Do not introduce fallback OCR engines or frontend changes in this task.

## Previous Task Check

- Previous backend task: `doc/tasks/20260515-electronic-batch-record-image-timeout-logging/task.md`
- Status before this task: completed.
- Impact: timeout handling and logs are already improved, so this task can focus on speed optimization.

## Milestones

- [x] M1: Confirm the previous backend task is completed and create this task document.
- [ ] M2: Record BDD scenarios and RED baseline for the current slow configuration.
- [ ] M3: Run comparative `Codex CLI` experiments on the exact screenshot file.
- [ ] M4: Apply the best-performing backend configuration.
- [ ] M5: Run targeted verification and create a scoped backend commit.

## Expected Verification

- direct `codex.cmd exec --image` comparisons on the exact screenshot file
- targeted backend regression tests after configuration changes

## Current Status

Blocked. 用户于 2026-05-16 明确切换优先级，先要求处理生产工单冻结展示排序相关问题；当前任务在 M2-M5 开始前暂停，待用户重新恢复后继续。

## Blocker And Impact

- Blocker: user reprioritized work toward production work-order freeze display behavior and ordering.
- Impact: 当前性能优化实验尚未继续执行；相关 `Codex CLI` 参数对比结果仍待后续恢复任务时补齐。
