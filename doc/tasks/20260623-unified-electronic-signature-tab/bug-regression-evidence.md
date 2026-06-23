# Bug Regression Evidence: 统一电子签名策略源缺失

## Bug

sign2 真实数据 E2E 进入统一电子签名页签后，`portal/overview` 与 `policies/current` 均返回 `POLICY_SOURCE_MISSING`，页面无法达到 `READY`。DCC 与 eDHR 真实入口、签名记录和待处理摘要都存在，但缺少权威策略源导致策略治理被正确阻断。

## Expected

DCC、eDHR、Showroom、IntAuth 必须通过正式配置声明权威电子签名策略源。配置完整时，统一电子签名页签真实 E2E 应返回 `READY/PASS`；配置缺失时必须显式暴露阻断码，不能 fallback、mock 或默认放行。

## Reproduction

- 运行态：前端 `http://127.0.0.1:8086`，后端 `http://127.0.0.1:48086`，测试租户 `测试租户/aoteman`。
- 复现命令：`SIGNATURE_GOVERNANCE_E2E_* node tests/e2e/signature-governance-policy.e2e.js`。
- 复现结果：`portal overview must return READY` 失败，真实返回 `BLOCKED`，阻断码为 `POLICY_SOURCE_MISSING`。

## Root Cause

`ConfigurableSignatureGovernancePolicySourceProvider` 只从 `signature.governance.policy.modules` 读取权威策略源；`application-local.yaml` 与 `application-dev.yaml` 未声明 DCC、EDHR、SHOWROOM、INTAUTH 的 `source-code`、`policy-version`、`authority-confirmed`、`owner` 和 `approval-ref`，因此服务按设计返回缺失策略源阻断。

## Regression Test

新增 `yudao-server/src/test/java/cn/iocoder/yudao/server/SignatureGovernancePolicySourceConfigTest.java`，直接解析 `application-local.yaml` 与 `application-dev.yaml`，断言四个模块的权威策略源字段完整且 `authority-confirmed=true`。

## RED

RED: `mvn -pl yudao-server -Dtest=SignatureGovernancePolicySourceConfigTest test` -> FAIL，配置文件缺少 `signature.governance.policy.modules`。

## GREEN

GREEN: `mvn -pl yudao-server -Dtest=SignatureGovernancePolicySourceConfigTest test` -> PASS，1 test passed。

GREEN: `mvn -pl yudao-server -am -DskipTests package` -> PASS，可执行 Boot jar 已重新生成。

GREEN: `SIGNATURE_GOVERNANCE_E2E_* node tests/e2e/signature-governance-policy.e2e.js` -> PASS，真实浏览器登录测试租户后，统一电子签名策略页签返回 `READY/PASS`。

## Verification

- `http://127.0.0.1:48086/actuator/health` -> `{"status":"UP"}`。
- `node D:\ProjectPackage\Int\IntRuoyi\scripts\preflight\login-preflight.mjs --base-url http://127.0.0.1:8086 --tenant 测试租户 --username aoteman --password ****** --target-path /signature-governance --target-text 刷新电子签名` -> PASS。
- `test-results/signature-governance/policy.json` -> `status=PASS`。

## Risk and Regression Scope

影响范围为统一电子签名策略源配置与真实 E2E 验收。配置不改业务签名证据表，不替代 DCC/eDHR 正式签名执行页，不新增降级路径。后续模块接入时必须继续补齐同一配置契约。

## Blockers

当前无未解决 blocker。此前 `POLICY_SOURCE_MISSING` 已通过正式配置修复；旧的主工作区脏状态与 worktree 快进合并阻塞不影响 sign2 worktree 内真实 E2E 放行，但后续合并仍需按 worktree 规则处理。
