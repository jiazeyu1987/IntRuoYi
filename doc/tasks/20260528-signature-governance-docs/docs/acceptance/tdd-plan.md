# TDD Plan：电子签名治理增强

## Purpose and Scope

本文定义后续代码实施的严格 TDD 顺序。当前文档任务只记录计划，不写生产代码。

## Evidence Reviewed

- `docs/acceptance/bdd-scenarios.md`
- `docs/system/backend-api-design.md`
- `docs/system/data-model.md`

## TDD Sequence

1. 留存预检和恢复演练合同。
2. 周期审阅批次和快照状态机。
3. CSV 质量包和发布门禁读取。
4. 跨模块策略源、动作字典和 adapter。
5. 前端页面契约和真实 Playwright 路径。

## RED Commands

- `mvn -pl yudao-module-dcc,yudao-module-mes -Dtest=SignatureRetentionPrecheckServiceTest test`
- `mvn -pl yudao-module-dcc,yudao-module-mes,yudao-module-showroom -Dtest=SignaturePeriodicReviewBatchServiceTest,SignaturePeriodicReviewCollectorServiceTest test`
- `mvn -pl yudao-module-system -Dtest=SignatureCsvPackageGateTest test`
- `mvn -pl yudao-module-dcc,yudao-module-mes,yudao-module-showroom -Dtest=UnifiedSignaturePolicyServiceTest test`
- `pnpm exec vitest src/views/signature-governance/**/*.test.ts`

## Expected Failures

- 留存预检服务、治理表、周期审阅页面、CSV 质量包 gate 和统一策略服务尚不存在。
- 缺 owner、策略源、Object Lock、恢复环境、测试数据时应失败关闭。

## GREEN Commands

- 同 RED 命令在最小实现后通过。
- `pnpm ts:check`
- `pnpm build:local`
- Playwright 使用测试租户完成周期审阅、整改、签字关闭、导出和只读正式验证。

## Refactor Checks

- 不把治理查询写入 DCC/eDHR 签名事务主路径。
- 不复制多模块全量 payload 到治理表。
- 不新增 fallback 签名方式。
- 不让质量审阅角色获得 DCC 授权变更能力。

## Evidence Log Template

```text
BDD: <scenario> -> Given/When/Then
RED: <command> -> FAIL, <expected reason>
GREEN: <command> -> PASS
REGRESSION: <command> -> PASS
```

## Test Blockers

- 缺真实测试数据、Object Lock 测试 bucket、恢复演练权限、签名密码、质量 owner 或跨模块策略源确认时，相关 GREEN 不能执行。

