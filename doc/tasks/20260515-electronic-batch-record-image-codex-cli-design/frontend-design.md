# Frontend Design

## Purpose and Scope

Define the user-facing entry, workflow, and UI states for importing a production-record image, triggering backend OCR plus `Codex CLI` correction, previewing corrected template candidates, and committing them into the MES electronic batch-record template model.

This design covers the first controlled UI entry only. It does not redesign Jimu's internal report-management page.

## Evidence Reviewed

- `yudao-ui-admin-vue3/src/views/mes/pro/batchrecordtemplate/index.vue`
- `yudao-ui-admin-vue3/src/views/mes/pro/batchrecordtemplate/DesignerWrapper.vue`
- `yudao-ui-admin-vue3/src/api/mes/pro/batchrecordreport/index.ts`
- `yudao-ui-admin-vue3/src/views/report/jmreport/index.vue`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/batchrecord/MesProBatchRecordTemplateImportController.java`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/batchrecord/MesProBatchRecordTemplateController.java`

## Pages and Routes

Recommended phase 1 route:

- Reuse `/mes/pro/batch-record-template` as the controlled entry page.

Recommended route behavior:

- `mode=list`: show the local template import and management page.
- `mode=designer`: open the existing designer or preview wrapper for a selected persisted artifact when needed.

Phase 1 UI decision:

- Do not add the image-import action into Jimu's `/jmreport/list` toolbar.
- Add the image-import action into the locally owned MES page toolbar beside the current document-import action.

Recommended toolbar actions:

- `导入 Word`
- `导入图片`
- `刷新`

## Components

Recommended new local components:

- `BatchRecordImageImportButton`
  - Triggers file chooser.
  - Accepts `.png`, `.jpg`, `.jpeg`, and optionally `.bmp`.
- `BatchRecordImageImportDialog`
  - Shows upload progress and original image preview.
  - Auto-starts `analyze` then `correct`.
- `BatchRecordImportCandidateTable`
  - Lists corrected template candidates.
  - Columns: source section index, template name, confidence, issue count, table size, commit selection.
- `BatchRecordCorrectionSummary`
  - Shows `confidence`, `issues`, and `diff` summary returned by the backend.

Existing page adaptation:

- Replace the current `batchrecordreport` API usage with `batchrecord` template-import APIs before adding image-specific actions.
- Preserve the IntPP-style dense toolbar and table shell.

## State and Data Flow

Recommended frontend flow:

1. Operator clicks `导入图片`.
2. Frontend validates file type and size before upload.
3. Frontend calls `POST /mes/pro/batch-record-template/import/image/analyze`.
4. Frontend immediately calls `POST /mes/pro/batch-record-template/import/image/correct` with the returned `importId`.
5. Frontend renders corrected candidates and correction summary.
6. Operator selects candidates and calls existing commit flow.
7. Frontend refreshes the local template list.

Recommended local state:

- `analyzeLoading`
- `correctLoading`
- `importSession`
- `candidates`
- `confidence`
- `issues`
- `diffSummary`
- `fatalError`

Phase 1 interaction rule:

- No manual cell editor is introduced.
- If correction fails or confidence is below threshold, the page shows the failure and stops. It does not silently open a manual-fix mode.

## Error States

Required explicit error states:

- Unsupported file type
- File too large
- OCR analyzer unavailable
- OCR returned no tables
- `Codex CLI` command missing
- `Codex CLI` timeout
- `Codex CLI` returned invalid JSON
- Correction confidence below threshold
- Commit blocked because corrected candidates are unavailable

Error treatment:

- Show one clear blocking alert in the page or dialog.
- Keep the failed `importId` visible in logs or detail text when possible.
- Do not fall back to the existing `.doc` flow for image uploads.

## Accessibility and Responsive Behavior

- The upload action must remain keyboard reachable.
- Loading and failure states must use text, not color alone.
- Candidate table must keep explicit column widths and ellipsis behavior to match the operations-console style.
- On mobile widths, the import dialog stacks the preview above the candidate summary instead of shrinking the image below legibility.

## Open Questions

- Should phase 1 accept a single image only, or a zipped set of page images for a multi-table batch record?
- Should low confidence block commit completely, or should commit be allowed only above a stricter threshold such as `0.90`?
- Should corrected templates be previewed only in the local page first, or also offer a one-click "生成报表预览" action after commit?

## Design Blockers

- The current frontend page is bound to `batchrecordreport` APIs instead of the `batchrecord` template-import APIs that better match the layout-preserving model.
- The red-box toolbar area in the user's screenshot belongs to Jimu's internal page, not to the local Vue component tree.
