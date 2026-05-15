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
- [x] M2: Record BDD scenarios and RED baseline for the current slow configuration.
- [x] M3: Run comparative `Codex CLI` experiments on the exact screenshot file.
- [x] M4: Apply the best-performing backend configuration.
- [x] M5: Run targeted verification and create a scoped backend commit.

## Expected Verification

- direct `codex.cmd exec --image` comparisons on the exact screenshot file
- targeted backend regression tests after configuration changes

## Current Status

Completed. The exact screenshot benchmarks showed that repo-root `-C` was not a safe optimization for this parser, while adding `--ephemeral` to the existing temp-directory execution path preserved valid structured JSON and reduced elapsed time from about `313537 ms` to about `210810 ms`. The backend parser now uses the faster `--ephemeral` mode and the targeted MES regression suite passes.

## Blocker And Impact

- Blocker: none for the scoped parser/test change.
- Impact: the backend image-recognition path keeps the same fail-fast JSON contract but avoids unnecessary session persistence overhead on the benchmark image.

## Final Verification Result

- temp-dir baseline without repo `-C` and without `--ephemeral`
  - Result: valid structured JSON after about `313537 ms`.
- temp-dir run with repo-root `-C D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`
  - Result: no final structured message; process exited after about `178121 ms` with unexpected repo-task/tool errors in stderr, so this option was rejected.
- temp-dir run with `--ephemeral` and no repo `-C`
  - Result: valid structured JSON after about `210810 ms` with `confidence=0.78`.
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordCodexCliImageParserTest,MesProBatchRecordReportControllerTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Result: PASS, `Tests run: 15, Failures: 0, Errors: 0, Skipped: 0`.
