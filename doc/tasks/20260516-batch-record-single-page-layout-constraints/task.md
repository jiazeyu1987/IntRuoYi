# Task: Batch Record Single-Page Layout Constraints

## Goal

Constrain the currently generated electronic batch-record reports so each
recognized form fits within a single browser page view, while preserving the
ability to fill the report. The generated layout must therefore:

- cap effective row width / column width
- cap row height
- cap font size
- avoid oversized footer padding
- show a visible text placeholder in recognized empty cells so operators know
  where to type

## Scope

- Apply the layout constraint in the shared report-generation chain so it
  affects all currently generated routes.
- Keep the report editable in JimuReport after generation.
- Do not change unrelated repositories or unrelated dirty files.
- Do not attempt to solve Route `E` external Codex instability in this task;
  Route `E` should inherit the same shared layout rules once its recognition
  step succeeds again.

## Previous Task Check

- Previous backend task: `doc/tasks/20260516-six-route-report-doc-consistency-review/task.md`
- Status before this task: blocked by Route `E` external Codex image-recognition
  instability after the shared runtime, preview, and screenshot chain were
  repaired.
- Impact: the shared report-generation chain is available and stable enough to
  implement layout constraints for the currently generated forms.

## Milestones

- [x] M1: Create this task package and record the previous-task blocker status.
- [x] M2: Add RED tests for single-page constraints and visible placeholders.
- [x] M3: Implement shared layout and placeholder constraints in the batch-record report pipeline.
- [x] M4: Run focused tests and live screenshot verification for representative routes.
- [x] M5: Update task evidence and commit only task-scoped files after verification passes.

## Expected Verification

- Focused unit tests for:
  - compact single-page row/height/font constraints
  - visible placeholder text for recognized empty cells
  - removal of excessive legacy footer padding
- Live regeneration for representative routes such as `A/C/D/F`
- Clean `/jmreport/view` screenshots showing the constrained result on one page

## Current Status

Completed.

Current outcome:

- Shared report generation now uses a smaller capped font size, smaller capped
  row height, and reduced legacy blank-page padding.
- Recognized empty cells now render a visible `请填写` placeholder.
- Pure synthetic spacer rows remain blank so the page is not flooded with
  placeholder text.
- Fresh live regeneration and clean-view screenshots confirm that representative
  routes `A/B/C/D/F` now fit within a single browser page image:
  - `A`: `548 x 1638`
  - `B`: `548 x 1638`
  - `C`: `800 x 1556`
  - `D`: `728 x 1502`
  - `F`: `548 x 1638`
- Route `E` remains blocked by the external Codex image-recognition leg from
  the previous task, but this shared single-page constraint will apply to `E`
  automatically once `E` can regenerate again.

## Final Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package` -> PASS
- Live regeneration PASS for representative routes `A/B/C/D/F`
- Clean `/jmreport/view` screenshot verification PASS for representative routes `A/B/C/D/F`
