# 回归证据：部署发布包到测试服后展厅图片返回 JSON

## Bug Summary And Expected Behavior

用户点击“部署发布包到测试服”后，发布脚本完成后端、前端、Website 健康检查，但最终展厅图片 smoke 失败。失败 URL 为 `http://172.30.30.58:8081/admin-api/infra/file/28/get/showroom/product/cover/20260530/product-product_164-imported-cover.png`，响应 HTTP 200 但 `Content-Type=application/json`。期望 code-only 发布包部署后，脚本仍能把 `infra_file_config.id=28` 绑定到测试服 MinIO 的正确 endpoint/domain/bucket 和访问凭据，使展厅图片通过前端代理返回 `image/*`。

## Reproduction

- 运行控制台部署操作：`51bd4b72-a2fc-4486-949a-7db64f018eb4`。
- 发布包：`26-06-04 00:14:46`，manifest 显示 `publishScope=code-only`。
- HTTP 只读复现：`Invoke-WebRequest http://172.30.30.58:8081/admin-api/infra/file/28/get/showroom/product/cover/20260530/product-product_164-imported-cover.png` -> HTTP 200，`Content-Type=application/json`，body 包含 S3 `Access Key Id you provided does not exist`。

## Root Cause

`deploy-release` 会重生成 target-bound `post-import.sql`，把 `infra_file_config.id=28` 重绑定到目标测试服 MinIO；但 code-only 发布包会设置 `SkipMinioSync=true`，旧脚本因此不读取远端 MinIO 凭据。生成的 SQL 在 `$accessKey` / `$accessSecret` 为空时又沿用旧配置值。由于同一 `post-import.sql` 前面刚写入 eDHR S3 配置，展厅文件配置最终保留 eDHR accessKey/accessSecret，用错误凭据访问测试服 MinIO，触发 S3 403。

## Regression Test Added Or Updated

- 更新 `script/tests/test_publish_int_ruoyi_to_test_tooling.py`，要求非 `build-release` 的后端部署都读取远端 MinIO 凭据用于目标文件配置重绑定。
- 更新同一测试，要求 `New-ShowroomFileStoragePostImportSql` 显式写入目标 MinIO accessKey/accessSecret，不得用 `COALESCE` 沿用旧配置凭据。

## RED

RED: `python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -k "deploy_release_reads_remote_minio_credentials_for_showroom_file_rebind or publish_script_auto_rebinds_and_verifies_showroom_file_storage_after_restore" -q` -> FAIL，预期原因：当前脚本仍把远端 MinIO 凭据读取绑定到 `-not $SkipMinioSync`，且 SQL 仍可能沿用旧配置凭据。

## GREEN

GREEN: `python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -k "deploy_release_reads_remote_minio_credentials_for_showroom_file_rebind or publish_script_auto_rebinds_and_verifies_showroom_file_storage_after_restore" -q` -> PASS，`2 passed, 51 deselected`。

GREEN: `python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -q` -> PASS，`53 passed`。

Verification: `git diff --check -- script/deploy/publish-int-ruoyi.ps1 script/tests/test_publish_int_ruoyi_to_test_tooling.py doc/tasks/20260604-test-deploy-showroom-image-json` -> PASS，仅提示 Git 将在下次触碰时把 LF 替换为 CRLF，无 whitespace error。

## Risk And Regression Scope

范围限于发布脚本的目标 MinIO 凭据读取和 target-bound 展厅文件配置 SQL。不会自动同步 MinIO 数据，不新增 fallback，不吞掉 smoke 失败，不改前端、后端业务 API 或数据库 schema。

## Blockers And Follow-Up Actions

- 未重跑真实“部署发布包到测试服”，因为该操作会写入受保护的 `infra_file_config.id=28`。
- 后续需要用户明确授权后，重新点击/执行“部署发布包到测试服”验证该发布包或新发布包的 smoke 是否通过。
