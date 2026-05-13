# Scope

- DCC-specific original file upload endpoint
- Original file id response contract for the DCC upload page

## Contract

- Backend must expose one DCC endpoint that accepts a multipart original file upload.
- The endpoint must create the file through the existing infra file service and return the resulting `infra_file` id.
- The endpoint must fail fast when the uploaded file is missing or cannot be resolved into a persisted file record.

## Validation

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileUploadApiTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc/tasks/20260513-dcc-v1-backend-original-upload-contract/backend-api-evidence.md` -> PASS
- Direct API verification against isolated backend `48082` -> PASS, `upload-original` returned `{"code":0,"msg":"","data":{"fileId":2216,"fileName":"dcc-sample.pdf"}}`

## BDD:

- 提交人通过 DCC 专用上传接口得到原始文件编号

## RED:

- `mvn --% -f D:\wt\dccred\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileUploadApiTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, because `HEAD` did not yet contain `yudao-module-dcc`, so the reactor could not resolve the selected project.

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileUploadApiTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `curl.exe -s -X POST "http://127.0.0.1:48082/admin-api/dcc/controlled-files/upload-original" -H "Authorization: Bearer <fresh-admin-token>" -F "file=@.../dcc-sample.pdf;type=application/pdf"` -> PASS, returning `fileId` and `fileName`

## Verification

- The endpoint is present in `DccControlledFileController`.
- The upload service persists through `FileService.createFile(...)` and resolves the created `infra_file` row before returning.
- The targeted backend test passes.
- The isolated runtime endpoint now returns a concrete `infra_file` id for the sample PDF.

## Blockers

- Code blocker: none.
- Runtime prerequisite observed during verification: the isolated validation environment originally pointed `infra_file_config.master` to an external S3 configuration that returned `403`. Verification passed only after the isolated runtime switched its master file config to an accessible local MinIO bucket (`id=28`, bucket `yudao`). This was an environment fix, not a production-code fallback.
