# 执行日志：统一电子签名页签后端聚合协议

BDD: 统一电子签名页签展示 DCC/eDHR 摘要 -> Given 当前账号具备统一电子签名页签权限 / When 打开统一电子签名页签 / Then 后端返回 DCC 与 eDHR 的授权状态、签名记录数、待处理数和正式入口路径。

BDD: 未授权签名必须显式暴露 -> Given 当前账号未开通电子签名授权 / When 请求统一电子签名页签摘要 / Then DCC/eDHR 模块状态显示未授权阻塞，不能把状态降级为正常。

BDD: 正式签名仍回模块执行 -> Given 当前账号在统一页签看到 DCC/eDHR 待处理项 / When 点击模块入口 / Then 前端跳转到 DCC 或 eDHR 正式签名页，而不是 BPM 通用审批按钮。

BDD: 新模块统一接入 -> Given 后续模块需要电子签名 / When 接入统一页签 / Then 只需实现统一聚合/展示协议，不再复制独立签名中心。

GREEN: worktree-setup -> PASS, backend `D:\ProjectPackage\Int\IntRuoyiWorktrees\sign2\ruoyi-vue-pro` and frontend `D:\ProjectPackage\Int\IntRuoyiWorktrees\sign2\yudao-ui-admin-vue3` both created on branch `codex/sign2`.

GREEN: experience-gate-read -> PASS, read `docs/worktree-memory.md`, `docs/login-access.md`, and `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`; high-risk E2E/startup actions still require `experience-preflight` before execution.

RED: `mvn -pl yudao-module-dcc "-Dtest=SignatureGovernancePortalServiceTest,SignatureGovernanceControllerTest" test` -> FAIL, expected missing unified portal service/adapter contract: `cn.iocoder.yudao.module.dcc.signature.service.portal` package does not exist.

GREEN: `mvn -pl yudao-module-dcc "-Dtest=SignatureGovernancePortalServiceTest,SignatureGovernanceControllerTest" test` -> PASS, 15 tests passed; unified portal service aggregates adapters and controller exposes `GET /signature-governance/portal/overview`.

GREEN: `mvn -pl yudao-module-mes -am "-DskipTests" compile` -> PASS, eDHR portal adapter compiles with DCC portal protocol in reactor.

GREEN: frontend-contract -> PASS, frontend `node scripts/signature-governance-page-contract.test.mjs` and `node tests/e2e/signature-governance-e2e-static.spec.js` both passed against `GET /signature-governance/portal/overview`.

BLOCKER: task-closeout-cleanup preview -> blocked, linked worktree cannot be fast-forward merged into `int_main` and main backend worktree is dirty; no cleanup or merge was applied.
