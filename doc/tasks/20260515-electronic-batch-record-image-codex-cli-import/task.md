# Task: Electronic Batch Record Image Import With Codex CLI Correction

## Goal

Implement the backend portion of image-based electronic batch-record report import so the system can analyze a production-record image, run `Codex CLI` structured recognition on the image, and fail fast when the image, recognition result, or prerequisites are invalid.

## Scope

- Check the latest backend task status before starting this task.
- Create the task document and execution log before editing production code.
- Verify `Codex CLI` and image-analysis prerequisites before writing behavior changes.
- Implement the minimal backend image-import report slice only in the MES generated-report module.
- If a prerequisite fails, record the exact blocker and impact.
- Do not introduce fallback or silent downgrade to the `.doc` flow.

## Previous Task Check

- Previous backend task: `doc/tasks/20260515-electronic-batch-record-image-codex-cli-design/task.md`
- Status before this task: completed.
- Impact: the implementation task can use the confirmed design baseline.

## Milestones

- [x] M1: Confirm the previous backend task is completed and create this task document.
- [x] M2: Verify `Codex CLI` and image-analysis prerequisites and record the result.
- [x] M3: Record BDD and RED evidence for the backend correction flow.
- [x] M4: Implement the minimal backend image-import and correction slice.
- [x] M5: Complete GREEN verification, update evidence, and create a scoped backend commit.

## Expected Verification

- `codex.cmd --version`
- `codex.cmd exec --json --skip-git-repo-check --dangerously-bypass-approvals-and-sandbox -i <image> --output-schema <schema.json> "<prompt>"`
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportControllerTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Current Status

Completed. The backend now exposes a dedicated image-import report endpoint backed by `Codex CLI --image` structured JSON output, and the targeted MES report controller/service regression tests pass.

## Blocker And Impact

- Blocker: `PaddleOCR` can be imported in Python but fails at runtime on this workstation with a OneDNN `fused_conv2d` error.
- Impact: this slice intentionally uses the verified `Codex CLI --image + output-schema` path directly instead of depending on the broken local PaddleOCR runtime.

## Final Verification Result

- `codex.cmd --version` -> PASS, local command available as `codex-cli 0.128.0`.
- `python -c "from paddleocr import PaddleOCR; print('PaddleOCR import ok')"` -> PASS, importable.
- direct PaddleOCR runtime probe on a generated sample image -> FAIL, `OneDnnContext does not have the input Filter`.
- `codex.cmd exec --json --skip-git-repo-check --dangerously-bypass-approvals-and-sandbox -i D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.image\MySQL.jpg --output-schema D:\ProjectPackage\Int\IntRuoyi\tmp\codex-schema-test.json "根据图片返回 JSON。summary 用一句中文描述主体。"` -> PASS, returned structured JSON through `item.completed`.
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportControllerTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, `Tests run: 10, Failures: 0, Errors: 0, Skipped: 0`.
