# 20260702-edhr-jingxi-table-structure Execution Log

## 2026-07-02

- INFO: worktree -> created backend and frontend paired worktrees at `D:\ProjectPackage\Int\IntRuoyiWorktrees\edhr_table_jingxi`.
- INFO: experience-index -> matched `docs/powershell-memory.md` and `docs/worktree-memory.md`.
- GREEN: experience-preflight -> PASS, current phase is local parser/unit-test work only; no login, server write, E2E, merge, cleanup, database change, or remote operation is being executed yet.
- BDD: jingxi table structure fidelity -> Given the real DOC `RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc` contains the source `精洗工序生产记录` Word table, When Route A parsing, layout calibration and JSON building produce the recognized table, Then the output table structure must match the source table in row count, column count, cell placement, rowSpan, colSpan, column-width vector, table width, and must not expose right-side phantom blank columns.

## 2026-07-03

- INFO: resume -> continued in backend worktree `D:\ProjectPackage\Int\IntRuoyiWorktrees\edhr_table_jingxi\ruoyi-vue-pro` on branch `codex/edhr_table_jingxi`.
- RED: `mvn -pl yudao-module-mes '-Dtest=MesProBatchRecordJingxiTableStructureVerificationTest,MesProBatchRecordReportJsonBuilderTest' test` -> FAIL, anchor test passed but JSON regression exposed 3 failures: source row-height preservation, wide template landscape budget, and detection-page over-compression.
- GREEN: `mvn -pl yudao-module-mes '-Dtest=MesProBatchRecordJingxiTableStructureVerificationTest,MesProBatchRecordReportJsonBuilderTest#build_shouldPreferSourceRowHeightsForFixedRouteANonPagedProcessRows+build_routeAT13_shouldUseLandscapeA4ForFixedWideTemplate+build_shouldNotOverCompressFixedRouteADetectionPageIntoLargeBottomWhitespace' test` -> PASS, 4 tests, 0 failures, finished 2026-07-03T02:21:06+08:00.
- REGRESSION: after removing temporary debug probes, `mvn -pl yudao-module-mes '-Dtest=MesProBatchRecordJingxiTableStructureVerificationTest,MesProBatchRecordReportJsonBuilderTest,MesProBatchRecordCodexCliImageParserTest' test` -> PASS, 81 tests, 0 failures, finished 2026-07-03T02:44:53+08:00.
- IMPLEMENTATION: parser now derives source visual column widths from Word rows, uses source visual widths for source-grid process segments, and resolves segment-local widths otherwise.
- IMPLEMENTATION: layout calibration now preserves source-grid tables, skips semantic row rewrites that would alter Word grid geometry, keeps wide operation-matrix pages on landscape width, and retains row-height rhythm boundaries.
- IMPLEMENTATION: JSON builder now honors fixed source column widths, skips overflow visual blank cells, avoids right-side phantom blank columns, preserves source-backed row heights, and only expands low-column complete process pages when needed for visual page height.
- CLEANUP: removed temporary debug tests `MesProBatchRecordDebugProbeTest` and `MesProBatchRecordHeightDebugProbeTest`; no debug probe remains in the test tree.
- BLOCKER: frontend Playwright E2E not executed in this local parser phase because current worktree FE/BE runtime is not started or registered. Per worktree gate, cannot use default main-workspace ports as evidence.

- VERIFY: independent-verification-gate -> wrote verification-report.md; backend parser/JSON structural fidelity PASS, frontend E2E remains NOT VERIFIED because worktree runtime ownership is not established.
