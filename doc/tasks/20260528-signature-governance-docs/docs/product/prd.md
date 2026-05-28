# PRD：电子签名治理增强

## Purpose and Scope

本文定义电子签名治理增强的产品需求入口，汇总长期防篡改留存证据、签名周期性审阅、CSV/质量体系材料、跨模块统一策略四个专题文档。范围限定为后续实施依据和验收门禁，不在本任务直接修改正式存储桶、正式租户数据、生产权限或业务代码。

## Evidence Reviewed

- `request-analysis.md`：当前 DCC、eDHR、Showroom、IntAuth 签名能力和未知项。
- `docs/system/retention-recovery-design.md`：Object Lock/WORM/Retention、恢复演练和 hash 校验设计。
- `docs/system/signature-periodic-review-design.md`：审阅批次、整改闭环、签字关闭和异常升级设计。
- `docs/quality/csv-quality-system-package.md`：URS/FRS/IQ/OQ/PQ、追溯矩阵、SOP、培训、变更控制。
- `docs/system/cross-module-signature-policy.md`：统一策略源、动作字典、adapter、迁移和例外审批。

## Product Summary

电子签名治理增强不是新增一个孤立签名按钮，而是把已存在的 DCC、eDHR、Showroom、IntAuth 签名链路纳入统一治理。产品必须能证明签名证据和归档长期可恢复，质量人员能周期性复核签名风险，CSV 材料能支撑发布门禁，跨模块签名策略不会漂移。

## Target Users

- 质量人员：复核签名权限、失败、锁定、异常证据并签字关闭审阅批次。
- 系统管理员：配置签名策略、权限、存储留存和恢复演练入口。
- CSV owner：维护 URS/FRS、风险、IQ/OQ/PQ、追溯矩阵、SOP、培训和变更控制。
- 研发与测试人员：按 BDD/TDD 实施和验证治理增强。
- 发布 reviewer：只根据证据判定 GO、NO-GO 或 BLOCKED。

## First Version Scope

- 定义 Object Lock/WORM/Retention 预检、归档留存、恢复演练报告和下载 hash 校验行为。
- 定义签名周期性审阅批次、快照、审阅明细、整改项、异常升级和审阅签字。
- 定义 CSV 质量包目录、状态、owner、批准字段、追溯矩阵和证据引用规则。
- 定义跨模块统一策略源、签名动作字典、授权校验、失败审计、证据 hash、adapter 和迁移边界。

## Non-Goals

- 不声明系统已通过法规认证。
- 不在文档任务中执行生产 Object Lock、恢复、正式数据写入或正式权限变更。
- 不把普通备份降级写成 WORM 成功证据。
- 不允许缺策略源、缺 owner、缺测试数据时默认通过。
- 不替换现有 DCC/eDHR 主流程中的签名能力。

## Functional Requirements

- FR-01：系统必须在启用防篡改留存前验证 bucket versioning、retention、对象锁、写入权限、读取权限和演练环境。
- FR-02：系统必须保存签名证据、归档文件、hash、版本、恢复点、演练报告和失败原因的可追溯引用。
- FR-03：系统必须支持质量人员创建周期审阅批次并冻结数据快照。
- FR-04：审阅批次必须覆盖授权、锁定、失败、异常证据、历史未绑定证据和策略例外。
- FR-05：审阅异常必须进入整改、例外批准或升级路径，不能直接标为通过。
- FR-06：CSV 质量包必须定义 URS/FRS、风险、IQ/OQ/PQ、追溯矩阵、SOP、培训、变更控制和发布批准。
- FR-07：跨模块签名策略必须定义动作字典、授权接口、失败行为、证据 hash 和模块 adapter。

## Business Rules

- 缺少策略、owner、权限、存储能力、恢复环境、测试数据或批准证据时，系统行为为 fail fast。
- 工程测试通过不等于质量批准；发布门禁必须读取质量包状态和 owner 签字证据。
- 历史未绑定签名只能标为历史风险，不得补造成新签名证据。
- 审阅批次导出必须基于冻结快照，不得实时重查覆盖审阅证据。
- 跨模块例外必须有 owner、有效期、批准记录和移除策略。

## States and Transitions

- 留存配置：`DRAFT -> PRECHECK_PASSED -> ENABLED -> SUSPENDED`，任一预检失败进入 `BLOCKED`。
- 恢复演练：`PLANNED -> RUNNING -> VERIFIED -> FAILED`，失败必须保留报告。
- 审阅批次：`DRAFT -> COLLECTED -> READY_FOR_REVIEW -> REMEDIATION_OPEN -> READY_FOR_SIGNATURE -> SIGNED -> CLOSED`。
- CSV 文档：`DRAFT -> IN_REVIEW -> APPROVED -> OBSOLETE`。
- 策略版本：`DRAFT -> ACTIVE -> SUPERSEDED -> RETIRED`。

## Edge Cases

- Object Lock 不支持或无法验证时，不得降级为普通备份成功。
- 恢复演练能恢复数据库但不能恢复归档对象时，演练失败。
- 审阅批次中出现 hash mismatch 时，必须创建整改或例外，不得忽略。
- IntAuth 与 DCC 策略源不一致时，必须记录策略例外和迁移 blocker。
- 正式环境只读验证不得修改正式租户数据。

## Acceptance Criteria

- AC-01：长期留存设计可支撑 Object Lock/WORM/Retention、hash 校验、恢复演练和失败关闭。
- AC-02：周期审阅设计可支撑审阅批次、快照、整改、签字关闭和异常升级。
- AC-03：CSV 质量包设计可支撑 URS/FRS/IQ/OQ/PQ、追溯矩阵、SOP、培训和变更控制。
- AC-04：跨模块策略设计可支撑统一策略源、动作字典、adapter、迁移和例外审批。
- AC-05：四份专题文档均包含 BDD、RED/GREEN/REGRESSION 和后续 subagent-driven 拆分。
- AC-06：reviewer gate 必须明确 PASS 或 BLOCKED，并记录证据和阻塞项。

## Open Questions

- 正式 MinIO 是否允许启用 Object Lock、Versioning 和 Retention。
- 质量 owner、审阅周期、审阅签字方式和升级路径需业务确认。
- IntAuth 与 DCC 谁作为长期统一策略权威源需架构确认。
- CSV 模板、批准人、培训记录存放位置和变更单系统需质量体系确认。

## Product Blockers

- 缺质量 owner 或发布 reviewer 时，CSV 与审阅闭环不能上线。
- 缺 Object Lock 能力或恢复演练权限时，长期防篡改留存不能声明完成。
- 缺跨模块策略源决策时，只能先设计 adapter，不能强行迁移生产签名链路。

