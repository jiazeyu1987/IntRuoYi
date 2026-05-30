# DCC 本地验证报告

## 结论

PASS。按用户要求，本轮未发布到服务器；验证范围限定为本地 `127.0.0.1` 前后端、Docker 本地依赖和本地测试租户数据。

## 需求覆盖

- 底层文件直链绕过 DCC 控制：后端 `FileControllerTest`、`FileServiceImplTest`、`DccFileDirectLinkAccessGuardTest` 已覆盖；本地 E2E `TC-E2E-002`、`TC-E2E-016` 通过。
- OnlyOffice 受控浏览：`DccOnlyOfficeControlledPreviewTest` 覆盖 tokenized proxy 与配置 fail-fast；本地 E2E `TC-E2E-005` 通过。
- 上传污染、孤儿文件和大小策略：上传票据、临时文件生命周期、大小策略服务测试已覆盖；本地 E2E `TC-E2E-006` 至 `TC-E2E-009` 通过。
- 水印追溯与审计证据：访问事件、水印追溯、审计查询测试已覆盖；本地 E2E `TC-E2E-003`、`TC-E2E-004`、`TC-E2E-013`、`TC-E2E-015` 通过。
- 下载后自动加密与失败关闭：AES-GCM 网关、合同校验、READY/ALLOWED 审计失败测试已覆盖；本地 E2E `TC-E2E-010`、`TC-E2E-011`、`TC-E2E-012` 通过。

## 本地运行态

- 本地依赖：`int-ruoyi-mysql`、`int-ruoyi-redis`、`docker-minio-1`、`onlyoffice`。
- 后端：`http://127.0.0.1:48081/actuator/health` -> `UP`，运行当前主仓 `yudao-server.jar`。
- 前端：`http://127.0.0.1:8081/` -> 200，显式指向 `http://127.0.0.1:48081`。
- 本地测试数据：测试租户 `122` 补齐 `CODEX_E2E_SYSTEM_SOURCE_LOCAL_20260530` 上传大小策略，`max_bytes=20000`，只用于本地 E2E。

## 验证命令

- `python -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py script\tests\test_dcc_sql_scripts.py script\tests\test_dcc_controlled_file_protection_sql.py script\tests\test_edhr_protected_storage_publish_tooling.py -q` -> PASS, 45 passed。
- `powershell -NoProfile -ExecutionPolicy Bypass -File script\tests\test_dcc_download_encryption_runtime_config.ps1` -> PASS。
- `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileUploadApiTest,DccUploadTicketServiceTest,DccUploadSizePolicyServiceTest,DccUploadTemporaryFileCleanupSchedulerTest,DccControlledFileAccessAuditServiceTest,DccControlledFileAuditQueryServiceTest,DccControlledFilePreviewDownloadApiTest,DccControlledFileQueryServiceTest,DccOnlyOfficeControlledPreviewTest,DccControlledFilePreviewProtectionTest,DccFileDirectLinkAccessGuardTest,DccViewerTokenErrorCodeContractTest,DccDownloadPolicyServiceTest,DccAesGcmDownloadEncryptionGatewayTest,DccDownloadEncryptionContractValidatorTest,DccProtectionSchemaTest,DccUploadSizePolicyControllerTest,DccControlledFileAuditControllerTest,DccControlledPreviewAccessServiceTest,DccControlledFileFinalizationServiceImplTest,DccExternalFileReviewServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 139 tests。
- `mvn -pl yudao-module-infra -am "-Dtest=FileControllerTest,FileServiceImplTest,S3FileClientTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 48 tests run, 6 skipped。
- `mvn -pl yudao-server "-Dtest=UploadMultipartLimitConfigTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 2 tests。
- `node tests\e2e\dcc-controlled-file-protection.e2e.js` with local `DCC_E2E_BASE_URL=http://127.0.0.1:8081` and `DCC_E2E_API_BASE_URL=http://127.0.0.1:48081` -> PASS, TC-E2E-001 至 TC-E2E-017。

## 证据文件

- `D:\ProjectPackage\Int\IntRuoyi\output\runtime\int_main\dcc-local-e2e-20260530-234856.out.log`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\test-results\dcc-controlled-file-protection\summary.json`

## 剩余风险

- 本轮未做服务器发布、未做服务器健康检查；这是用户明确要求的范围收缩，不作为本地放行阻塞。
- 本地测试租户上传大小策略为验证数据，不是生产配置变更。
