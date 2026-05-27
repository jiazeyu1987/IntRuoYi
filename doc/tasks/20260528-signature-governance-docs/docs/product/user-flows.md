# User Flows：电子签名治理增强

## Purpose and Scope

本文描述电子签名治理增强的用户路径，覆盖质量人员、系统管理员、CSV owner、研发测试和发布 reviewer。路径用于后续页面、API 和 E2E 设计，不直接执行正式环境变更。

## Evidence Reviewed

- `docs/system/retention-recovery-design.md`
- `docs/system/signature-periodic-review-design.md`
- `docs/quality/csv-quality-system-package.md`
- `docs/system/cross-module-signature-policy.md`

## Primary User Flows

1. 长期留存预检：系统管理员选择测试环境和目标 bucket，执行 Object Lock/Versioning/Retention 预检，系统输出能力矩阵、缺失项和风险。
2. 恢复演练：运维人员选择已批准的恢复点，在验证环境恢复数据库和对象，系统校验 DCC 签名证据、eDHR 归档、hash 和下载路径。
3. 周期审阅：质量人员创建审阅批次，选择周期、模块、规则版本和 owner，系统汇聚 DCC/eDHR/Showroom/IntAuth 快照。
4. 审阅整改：质量人员处理异常明细，创建整改项或例外批准，责任人关闭整改后质量人员复核。
5. 审阅签字关闭：所有阻塞项关闭后，质量人员输入签名凭据，系统绑定批次 hash、明细数、整改状态并关闭批次。
6. CSV 包批准：CSV owner 维护 URS/FRS、风险、IQ/OQ/PQ、追溯矩阵、SOP、培训、变更控制，发布 reviewer 根据批准状态判定。
7. 策略版本发布：架构 owner 创建统一策略版本，模块 owner 完成 adapter 校验，reviewer 批准后进入 ACTIVE。

## Alternate Flows

- 若正式环境不能执行写入验证，先在测试租户/验证环境完成演练，再在正式环境执行只读证据核对。
- 若 IntAuth 暂不能作为权威源，DCC 可作为临时策略源，但必须记录 owner、有效期和迁移条件。
- 若历史签名缺少完整证据，系统保留为 `HISTORICAL_UNBOUND`，进入周期审阅风险项。

## Error Flows

- 缺 Object Lock 或 retention 权限：预检失败，禁止把普通备份标为防篡改留存。
- 恢复后 hash 不匹配：演练失败，保留失败报告和恢复点，不得自动改用其他恢复点。
- 审阅批次缺 owner、周期或规则版本：创建失败或进入 `BLOCKED`。
- 审阅签字前仍有开放整改：拒绝签字并列出阻塞明细。
- 策略动作未注册：对应模块签名请求失败，不允许默认通过。

## Out-of-Scope Flows

- 生产 Object Lock 开启操作。
- 正式租户写入式验证。
- 法规认证提交。
- 旧系统签名数据自动补造成新证据。

## Open Questions

- 首个审阅周期按月、季度还是发布前批次执行。
- 治理模块审阅签字采用 DCC 密码签名、IntAuth challenge 还是新增治理签名策略。
- CSV 质量包最终存储在当前仓库、DMS、NAS 还是质量系统。

