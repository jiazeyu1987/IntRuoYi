# Task: PTCA ERP MES Search Difference Analysis

## Goal

Analyze why searching `PTCA球囊` returns different result sets on the ERP product page and the MES item page, covering the path from Kingdee material import through local persistence to page-level filtering.

## Scope

- Compare the ERP product sync path and the MES item sync path.
- Compare the local tables and page query conditions used by the two pages.
- Identify whether the difference comes from source import, deduplication, status/category filtering, or stale local sync state.
- Record the analysis and evidence in the task directory.
- Do not change production code in this task unless a minimal probe is strictly required.

## Previous Task Check

- Previous backend task: `doc/tasks/20260515-dcc-runtime-seed-garbled-names/task.md`
- Status before this task: completed.
- Impact: no blocker from the previous backend task.

## Milestones

- [x] M1: Confirm previous repo task status and create this task document before analysis.
- [x] M2: Trace ERP and MES Kingdee import flows and note structural differences.
- [x] M3: Trace ERP and MES page query filters and note search-condition differences.
- [x] M4: Summarize the end-to-end cause candidates and the most likely explanation for the screenshot mismatch.
- [x] M5: Update task status and record final verification notes.

## Expected Verification

- Clear statement whether MES reads ERP-imported products or syncs Kingdee independently.
- Clear comparison of the two local persistence targets and deduplication behavior.
- Clear comparison of the two page filters for `PTCA球囊`.
- A concrete explanation for why one page can show 22 rows while the other shows 5 rows.

## Current Status

Completed. The ERP import paths, MES import path, page query conditions, and live local database rows were compared, and the PTCA mismatch has been explained.

## Final Verification Result

- Code trace confirmed the ERP page reads `erp_product` while the MES page reads `mes_md_item`.
- Code trace confirmed MES does not read ERP-imported products downstream; both pages sync Kingdee independently through separate services.
- Live database verification on `127.0.0.1:23306/ruoyi-vue-pro` showed:
  - ERP exact `PTCA球囊` count: `22`
  - MES exact `PTCA球囊` count: `8`
  - MES exact `PTCA球囊` enabled count: `5`
- Live database verification matched the screenshot totals and isolated the codes missing from the MES enabled view.
