# Verification Report: Route B Visual Consistency Review

## Scope

- Task: `20260516-six-route-report-doc-consistency-review`
- Route: `B`
- Review target: compare rendered source-document page images against live
  JMReport screenshots using visual layout evidence first.

## Evidence

- Source page images:
  `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260516-six-route-report-doc-consistency-review\artifacts\source-pages`
- Route B screenshots:
  `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260516-six-route-report-doc-consistency-review\artifacts\report-screenshots\B`
- Route B index:
  `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260516-six-route-report-doc-consistency-review\artifacts\route-report-index.json`

## Commands

- `Get-Content doc\tasks\20260516-six-route-report-doc-consistency-review\scripts\capture-route-report-screenshots.cjs`
- `Get-Content doc\tasks\20260516-six-route-report-doc-consistency-review\artifacts\route-report-index.json`
- `$env:NODE_PATH='C:\Users\BJB110\.cache\codex-runtimes\codex-primary-runtime\dependencies\node\node_modules'; & 'C:\Users\BJB110\.cache\codex-runtimes\codex-primary-runtime\dependencies\node\bin\node.exe' 'D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260516-six-route-report-doc-consistency-review\scripts\capture-route-report-screenshots.cjs' B`

## Result

- Verdict: `FAIL`
- Route B has visual mismatches in the captured screenshots.
- No Route B recognizer-owned code fix was applied.

## Findings

1. Every captured Route B screenshot includes JMReport designer/editor chrome,
   especially the right-side property panel, instead of a clean report-only
   surface.
2. Every captured Route B screenshot shows obvious blank-canvas area to the
   right and below the report body, visually compressing the report into the
   upper-left area compared with the source page images.
3. Spot checks on Route B report sheets `01`, `04`, and `13` show the table
   content and major merged sections still generally correspond to the source
   document, so the observed mismatch is not currently attributed to
   `MesProBatchRecordRouteBRecognizer`.

## Ownership Assessment

- Shared layer / screenshot path issue: yes
- Route B recognizer issue: no confirmed evidence in this review pass
