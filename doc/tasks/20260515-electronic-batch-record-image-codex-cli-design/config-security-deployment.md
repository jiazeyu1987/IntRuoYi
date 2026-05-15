# Config, Security, and Deployment

## Purpose and Scope

Define the runtime prerequisites, configuration, permission behavior, security controls, deployment assumptions, and observability requirements for an image-import pipeline that executes OCR or layout analysis first and `Codex CLI` correction second.

## Evidence Reviewed

- `ruoyi-vue-pro/yudao-module-ai/src/main/java/cn/iocoder/yudao/module/ai/framework/ai/core/model/codexcli/CodexCliChatModel.java`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/batchrecord/MesProBatchRecordWordComLegacyDocConverter.java`
- `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/batchrecord/MesProBatchRecordTemplateImportController.java`
- `ruoyi-vue-pro/yudao-module-report/src/main/java/cn/iocoder/yudao/module/report/framework/security/config/SecurityConfiguration.java`

## Configuration

Recommended new MES properties:

- `yudao.mes.batch-record.image-import.enabled`
- `yudao.mes.batch-record.image-import.max-file-size-mb`
- `yudao.mes.batch-record.image-import.allowed-extensions`
- `yudao.mes.batch-record.image-import.ocr-engine`
- `yudao.mes.batch-record.image-import.confidence-threshold`
- `yudao.mes.batch-record.image-import.temp-dir`

Recommended `Codex CLI` properties:

- `yudao.ai.codex-cli.command`
- `yudao.ai.codex-cli.working-directory`
- `yudao.ai.codex-cli.timeout-ms`
- `yudao.ai.codex-cli.model`

Additional phase 1 requirement:

- The image-correction service should use a dedicated temp working directory per `importNo`.
- The prompt and payload files should be generated in that temp directory and deleted after success when policy allows.

## Secrets

Phase 1 design assumes:

- The backend host already has a non-interactive `Codex CLI` login or token context available for the service account.
- The application does not store the `Codex CLI` secret directly in business tables.

Fail-fast rule:

- If `Codex CLI` is not installed, not logged in, or cannot run under the backend service account, the correction endpoint must fail immediately with a clear configuration error.

## Permissions

Recommended phase 1 permission behavior:

- Reuse `mes:pro-batch-record-template:create` for `image/analyze`, `image/correct`, and `commit`.

Optional later refinement:

- Split image import into dedicated permissions if AI-assisted import must be governed separately.

Important routing note:

- Do not expose the feature through open `/jmreport/**` endpoints.
- Keep image import behind the standard authenticated admin API path under `/admin-api/mes/**`.

## Security Controls

Required controls:

- Accept only approved image extensions and MIME types.
- Enforce file-size limit before persistence and before OCR.
- Write uploaded images only to trusted temp or file-storage locations.
- Pass sanitized JSON and file paths into the `Codex CLI` process.
- Reject any `Codex CLI` output that is not strict JSON.
- Do not let the application accept hidden free-text correction results.

Prompt-safety rule:

- The correction prompt must explicitly forbid hallucinated fields, hidden fallback assumptions, or silent omission of uncertain regions.

Data-handling rule:

- If the image contains regulated production data, deployment owners must confirm that the configured `Codex CLI` execution path is approved for that data classification.

## Deployment

Recommended deployment assumptions:

- Windows runtime is acceptable because the repository already includes Windows-specific Word conversion behavior.
- The OCR analyzer and `Codex CLI` must both be present on the same backend host or on explicitly integrated worker hosts.

Phase 1 deployment pattern:

- Synchronous request-response flow is acceptable for one-image imports if timeout limits are controlled.
- If correction frequently exceeds the request timeout budget, move the correction stage to an async job in a later phase.

## Observability

Required logs and metrics:

- `importNo`
- `sourceKind`
- analyzer start and end time
- `Codex CLI` start and end time
- `Codex CLI` exit code
- candidate count before and after correction
- confidence value
- failure stage and business error code

Recommended audit artifacts:

- store `codex_diff_json`
- store `correction_issues_json`
- keep `error_message` populated on failure

## Open Questions

- Should the phase 1 implementation keep the entire OCR raw JSON indefinitely, or should retention be shortened after commit?
- Does the production deployment require a dedicated worker node for `Codex CLI` and OCR due to resource or compliance constraints?
- Is synchronous correction latency acceptable for the expected image complexity and page count?

## Design Blockers

- The repository contains process-invocation evidence, but there is no final operational decision yet on how `Codex CLI` authentication will run under the backend service identity.
- The OCR engine has not yet been selected, so deployment and secret requirements for that stage remain unresolved.
