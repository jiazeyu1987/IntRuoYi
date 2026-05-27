# Acceptance Criteria：电子签名治理增强

## Purpose and Scope

本文列出电子签名治理增强的产品验收标准和拒收标准。验收对象为本任务文档和后续实施计划，不代表生产功能已上线。

## Evidence Reviewed

- `prd.md`
- `docs/system/retention-recovery-design.md`
- `docs/system/signature-periodic-review-design.md`
- `docs/quality/csv-quality-system-package.md`
- `docs/system/cross-module-signature-policy.md`
- `reviewer-gate.md`

## Acceptance Criteria

- AC-01：长期留存设计必须定义 Object Lock/WORM/Retention、归档保留、hash 校验、恢复演练、失败关闭、迁移和停用策略。
- AC-02：周期审阅设计必须定义审阅批次、快照、异常判定、整改项、例外批准、签字关闭、报表导出和升级路径。
- AC-03：CSV 质量包必须定义 URS/FRS、风险、IQ/OQ/PQ、追溯矩阵、SOP、培训、变更控制、发布批准和证据归档。
- AC-04：跨模块策略必须定义统一策略源、动作字典、adapter、授权/验签、失败审计、证据 hash、迁移边界和例外审批。
- AC-05：四份专题文档必须包含 BDD 场景、RED/GREEN/REGRESSION 路径、后续子任务拆分和独立测试入口。
- AC-06：主 reviewer 必须完成 gate 审查，结论为 PASS 或 BLOCKED，且记录验证命令和剩余 blocker。

## Rejection Criteria

- 文档要求直接修改正式数据或正式存储桶作为验证前置。
- 文档把普通备份、只读页面或口头承诺写成防篡改留存、质量批准或生产放行。
- 文档缺少 BDD/TDD、接口、权限、状态、失败行为或副作用说明。
- 跨模块策略默认迁移现有业务签名链路，但没有 owner、例外审批和回滚路径。
- 结构校验或 reviewer gate 失败。

## Product Blockers

- 质量 owner、CSV 模板、审批人、培训证据、变更单系统未确认。
- Object Lock/Retention 权限和恢复演练环境未确认。
- 统一策略权威源未确认。
- 真实测试租户数据和权限不足以跑完整 E2E 时，后续实现不能上线。

