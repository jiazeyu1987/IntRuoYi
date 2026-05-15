# Data Model

## Purpose and Scope

Define how image-import sessions, draft analysis output, corrected layout output, and persisted reusable templates should be represented using the existing MES batch-record model with the smallest necessary schema expansion.

## Evidence Reviewed

- `ruoyi-vue-pro/sql/mysql/20260512_mes_base_schema.sql`
- `ruoyi-vue-pro/sql/mysql/ruoyi-vue-pro.sql`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/batchrecord/MesProBatchRecordImportDO.java`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/batchrecord/MesProBatchRecordTemplateDO.java`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/batchrecord/MesProBatchRecordExecutionDO.java`

## Entities

### 1. `mes_pro_batch_record_import`

Reuse the existing import session table and extend it.

Existing useful fields already present:

- `id`
- `import_no`
- `source_file_name`
- `source_extension`
- `source_file_id`
- `parse_status`
- `table_count`
- `selected_count`
- `committed`
- `raw_parse_json`
- `error_message`

Recommended new fields:

- `source_kind`
  - values: `DOC`, `DOCX`, `IMAGE`
- `correction_status`
  - values: `NOT_REQUIRED`, `PENDING`, `SUCCESS`, `FAILED`
- `ocr_engine`
- `ocr_raw_json`
- `draft_layout_json`
- `corrected_parse_json`
- `codex_diff_json`
- `codex_confidence`
- `correction_issues_json`
- `correction_run_count`
- `preview_image_file_id`

Design intent:

- `raw_parse_json` remains the existing import preview payload for backward compatibility.
- `draft_layout_json` stores pre-Codex draft structure.
- `corrected_parse_json` stores the final corrected candidate payload used by commit.

### 2. `mes_pro_batch_record_template`

Reuse as the persisted target table.

Existing fields already fit the target model:

- `template_code`
- `template_name`
- `import_id`
- `sort`
- `status`
- `process_id`
- `process_name`
- `product_name`
- `source_table_index`
- `table_title`
- `sheet_layout_json`
- `meta_json`
- `remark`

No new phase 1 columns are required if correction metadata is stored at import-session level and relevant confidence details are embedded into `meta_json`.

### 3. `mes_pro_batch_record_execution`

No phase 1 schema change required.

Rationale:

- Once templates are committed, the existing execution model can continue to snapshot `sheet_layout_json` and `meta_json` from the template model.

## Relationships

- One `mes_pro_batch_record_import` row may produce many candidate templates.
- One committed import may create many `mes_pro_batch_record_template` rows.
- One `mes_pro_batch_record_template` row may later create many `mes_pro_batch_record_execution` rows.

## State Models

Recommended import-session state split:

- `parse_status`
  - `0 INIT`
  - `1 PARSE_SUCCESS`
  - `2 PARSE_FAILED`
  - `3 COMMITTED`
- `correction_status`
  - `0 NOT_REQUIRED`
  - `1 PENDING`
  - `2 SUCCESS`
  - `3 FAILED`

Phase 1 image-import flow:

1. create import row with `source_kind=IMAGE`, `parse_status=INIT`, `correction_status=PENDING`
2. analyzer succeeds -> `parse_status=PARSE_SUCCESS`
3. `Codex CLI` correction succeeds -> `correction_status=SUCCESS`
4. commit succeeds -> `parse_status=COMMITTED`

Hard commit rule:

- `source_kind=IMAGE` may commit only when `parse_status=PARSE_SUCCESS` and `correction_status=SUCCESS`.

## Migration Notes

Recommended schema strategy:

- Extend `mes_pro_batch_record_import` rather than creating a new image-only import table.
- Keep existing `.doc/.docx` import rows valid by defaulting:
  - `source_kind` from `source_extension`
  - `correction_status=NOT_REQUIRED`

Migration compatibility rules:

- Existing Word import logic continues to write `raw_parse_json`.
- New image logic writes both draft and corrected JSON fields.
- Existing commit flow should read:
  - `corrected_parse_json` first for `source_kind=IMAGE`
  - `raw_parse_json` for `DOC` or `DOCX`

## Data Integrity Rules

- `source_kind` must be non-null for all new rows.
- `corrected_parse_json` must be non-null before image-import commit.
- `codex_confidence` must be within `[0,1]`.
- `correction_issues_json` must be valid JSON when present.
- A committed import session cannot be corrected again.
- Template rows created from image import must preserve the final corrected `sheet_layout_json` exactly as committed.

## Open Questions

- Should correction run history be retained in a separate child table if repeated retries become common?
- Should `codex_confidence` also be copied into template `meta_json`, or remain only in the import session?
- Should multi-image imports reuse one `import_no` with page order metadata, or create one import session per page in phase 1?

## Design Blockers

- There is no existing schema field today for correction confidence, issues, or corrected JSON.
- The exact OCR raw-output shape is not chosen yet, so `ocr_raw_json` remains a generic JSON payload field until the engine is selected.
