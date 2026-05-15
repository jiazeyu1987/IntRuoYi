# Backend API Design

## Purpose and Scope

Define the backend module boundaries, endpoints, correction pipeline, and fail-fast contract for image-based batch-record template import that uses OCR or layout analysis for the draft stage and `Codex CLI` for structure correction.

This design targets the existing `batchrecord` template-import model, not the separate generated-report list API.

## Evidence Reviewed

- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/batchrecord/MesProBatchRecordTemplateImportController.java`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/batchrecord/MesProBatchRecordTemplateController.java`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/batchrecord/MesProBatchRecordTemplateServiceImpl.java`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/batchrecord/MesProBatchRecordWordComLegacyDocConverter.java`
- `ruoyi-vue-pro/yudao-module-ai/src/main/java/cn/iocoder/yudao/module/ai/framework/ai/core/model/codexcli/CodexCliChatModel.java`

## Modules

Recommended module ownership:

- Keep the feature inside `yudao-module-mes`.
- Reuse the existing package root `cn.iocoder.yudao.module.mes.service.pro.batchrecord`.
- Reuse `MesProBatchRecordTemplateImportController` as the import API surface.

Recommended new services:

- `MesProBatchRecordImageAnalyzeService`
  - Validates image input.
  - Calls the chosen OCR or layout engine.
  - Builds draft candidates.
- `MesProBatchRecordCodexCliCorrectionService`
  - Writes image and draft payload into a temp working directory.
  - Invokes `codex exec`.
  - Validates strict JSON output.
- `MesProBatchRecordImageImportFacade`
  - Coordinates import record creation, analyze, correct, failure recording, and commit readiness.

Recommended helper DTOs:

- `MesProBatchRecordImageAnalyzeResult`
- `MesProBatchRecordCodexCorrectionRequest`
- `MesProBatchRecordCodexCorrectionResult`
- `MesProBatchRecordCorrectionIssue`

Important reuse decision:

- Reuse the existing `commitImport` persistence pattern after the corrected candidates are written back into the import session.

## API Contracts

Recommended endpoints:

- `POST /mes/pro/batch-record-template/import/image/analyze`
  - multipart form field: `file`
  - response:
    - `importId`
    - `importNo`
    - `sourceFileName`
    - `sourceExtension`
    - `draftCandidates`
    - `draftSummary`
    - `analysisStatus`

- `POST /mes/pro/batch-record-template/import/image/correct`
  - request body:
    - `importId`
  - response:
    - `importId`
    - `correctionStatus`
    - `confidence`
    - `issues`
    - `diffSummary`
    - `candidates`

- `POST /mes/pro/batch-record-template/import/commit`
  - reuse existing request:
    - `importId`
    - `selectedTableIndexes`
  - additional rule:
    - image imports may commit only after correction status is success and confidence is above the configured threshold.

Recommended `Codex CLI` input contract:

```json
{
  "task": "correct-batch-record-layout",
  "importNo": "BRI1747300000000",
  "sourceImagePath": "C:/temp/mes-batch-record/BRI1747300000000/source.png",
  "draftCandidates": [
    {
      "sourceTableIndex": 1,
      "templateName": "粗洗工序生产记录",
      "sheetLayoutJson": "{...}",
      "metaJson": "{...}"
    }
  ],
  "ocrRawJsonPath": "C:/temp/mes-batch-record/BRI1747300000000/ocr.json",
  "rules": {
    "noHallucinatedFields": true,
    "preserveDetectedText": true,
    "detectMergedCells": true,
    "detectCheckboxes": true,
    "outputMustBeJson": true
  }
}
```

Recommended `Codex CLI` output contract:

```json
{
  "confidence": 0.93,
  "issues": [
    {
      "code": "LOW_CONFIDENCE_CHECKBOX",
      "message": "Header checkbox area is partially blurred",
      "severity": "WARN"
    }
  ],
  "diffSummary": [
    "Merged the top title row across 6 columns",
    "Split operator and reviewer signature blocks into separate cells"
  ],
  "candidates": [
    {
      "sourceTableIndex": 1,
      "templateName": "粗洗工序生产记录",
      "sheetLayoutJson": "{...}",
      "metaJson": "{...}"
    }
  ]
}
```

Strict output rule:

- The backend accepts only valid JSON with all required top-level fields.
- Blank output, malformed JSON, or missing `candidates` is a hard failure.

## Error Model

Recommended explicit errors:

- `PRO_BATCH_RECORD_IMAGE_FILE_EXTENSION_INVALID`
- `PRO_BATCH_RECORD_IMAGE_FILE_TOO_LARGE`
- `PRO_BATCH_RECORD_IMAGE_ANALYZE_FAILED`
- `PRO_BATCH_RECORD_IMAGE_NO_TABLE_DETECTED`
- `PRO_BATCH_RECORD_CODEX_COMMAND_MISSING`
- `PRO_BATCH_RECORD_CODEX_TIMEOUT`
- `PRO_BATCH_RECORD_CODEX_OUTPUT_INVALID`
- `PRO_BATCH_RECORD_CODEX_CONFIDENCE_LOW`
- `PRO_BATCH_RECORD_IMPORT_CORRECTION_REQUIRED`

Error handling rules:

- Persist the failed stage in the import record.
- Persist the error message for troubleshooting.
- Return a blocking business error. Do not downgrade to the `.doc` flow or to report-only generation.

## Transactions and Idempotency

Recommended transaction boundaries:

- `analyze`
  - create or update the import session
  - persist draft output and status
- `correct`
  - read the existing draft
  - invoke `Codex CLI`
  - persist corrected JSON, confidence, issues, and status
- `commit`
  - remain transactional as in the current template commit flow

Idempotency rules:

- `analyze` for the same uploaded file creates a new import session. It does not overwrite another session silently.
- `correct` for the same `importId` may be retried only when the import is in analyzed or correction-failed status.
- `commit` remains one-time for each import session.

## Open Questions

- Should the image analyzer be a local library, a separate service, or an AI vision endpoint already approved elsewhere in the organization?
- Should the correction endpoint support multiple retries with separate persisted run history in phase 1, or only store the latest correction result?
- Should the corrected output generate only local templates in phase 1, or also optionally generate Jimu reports after commit?

## Design Blockers

- The current repository has no chosen OCR or table-layout analyzer dependency.
- The existing `CodexCliChatModel` is useful as evidence for process invocation, but it is not itself a strict image-correction adapter with schema validation.
