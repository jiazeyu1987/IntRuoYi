# DCC 电子签名芋道源码/admin 修复执行日志

## BDD

- BDD: 测试环境 DCC 后端可启动 -> Given 部署模板包含 DCC 签名证据 HMAC secret 和 key version When 测试环境启动后端 Then `/actuator/health` 必须返回健康且日志中不得出现 signature evidence configuration missing。
- BDD: 电子签名 schema 可供新接口读取 -> Given 目标数据库应用 DCC 电子签名加固迁移 When 查询授权、签名证据和策略表字段 Then 授权接口必须包含 authorizationState/locked 等字段，签名表必须包含 evidence_hash/evidence_status 等字段。
- BDD: 测试租户签名证据可验证 -> Given 仅在测试租户准备或生成 DCC 签名记录 When 查询签名记录和导出证据 Then 至少存在一条 `VALID` 证据记录且导出校验为 `VALID`。
- BDD: 芋道源码/admin 只读验证通过 -> Given 使用 `芋道源码/admin` 登录生产前端 When 通过真实页面查看 DCC 电子签名授权、签名记录和证据状态 Then 页面/API 数据符合新契约且验证过程不发送 DCC 写请求。

## Evidence

- 2026-05-27：芋道源码/admin 只读 E2E 失败。生产环境登录成功，但签名记录为 0，授权接口仍缺少 `authorizationState`、`locked` 等新字段，签名记录摘要为空。
- 2026-05-27：测试/生产数据库检查显示 `dcc_electronic_signature_authorization` 缺少 `authorization_state`，`dcc_controlled_file_signature` 缺少 `evidence_hash`，签名与授权数据仅存在于测试租户 `tenant_id=122`。
- 2026-05-27：测试环境后端日志显示 `DccSignatureEvidenceProperties.validateRuntimeConfig` 抛出 `DCC electronic signature evidence configuration is missing`，后端健康检查不可用。

## TDD

- RED: `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> FAIL, expected reason: compose missing `--dcc.signature.evidence.*` args and publish env missing `DCC_SIGNATURE_EVIDENCE_*` keys.
- GREEN: `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> PASS, output `DCC_DEPLOY_CONFIG_PASS`.
- GREEN: `python -X utf8 -m pytest script\tests\test_dcc_sql_scripts.py -q` -> PASS, 4 tests.
- GREEN: `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureManagementServiceTest" test` -> PASS, 29 tests.
GREEN: `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> PASS, output `DCC_DEPLOY_CONFIG_PASS`.

GREEN: `python -X utf8 -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py -q` -> PASS, 27 passed.

NOTE: 2026-05-27 用户要求提交当前残留改动后删除 `worktrees/20260527-dcc-admin-e2e-repair`。本日志记录保存点；测试环境 schema/健康恢复、测试租户 E2E 与芋道源码/admin DCC 只读验证仍需在后续任务或保留分支上继续。
