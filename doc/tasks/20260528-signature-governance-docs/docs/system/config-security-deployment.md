# Config Security Deployment：电子签名治理增强

## Purpose and Scope

本文定义配置、安全、部署和可观测性边界。当前任务不修改生产配置。

## Evidence Reviewed

- `docs/recovery/*`
- `docs/releases/20260524-int-ruoyi-ops-go-no-go.md`
- 四份专题设计文档。

## Configuration

- `signature.governance.retention.enabled`
- `signature.governance.retention.bucket`
- `signature.governance.retention.minDays`
- `signature.governance.review.defaultPeriod`
- `signature.governance.review.ruleVersion`
- `signature.governance.policy.source`
- `signature.governance.policy.version`
- `signature.governance.csv.packageRoot`

缺配置时必须启动失败或接口返回 blocker，不得使用默认生产值。

## Secrets

Object storage credentials、签名证据 HMAC secret、IntAuth access token 和 webhook secret 必须走现有密钥管理，不得写入文档、日志、导出包或 Git。验证报告只能记录 secret key id 或 masked fingerprint。

## Permissions

- `signature-governance:retention:precheck`
- `signature-governance:recovery:rehearsal`
- `signature-governance:periodic-review:create`
- `signature-governance:periodic-review:collect`
- `signature-governance:periodic-review:sign`
- `signature-governance:csv:approve`
- `signature-governance:policy:activate`

质量审阅权限不得自动获得 DCC 授权变更权限。

## Security Controls

- 所有治理写动作必须记录操作者、原因、时间、租户、来源 IP 和证据 hash。
- 审阅签字必须重新认证。
- 恢复演练不得写正式租户业务数据。
- 导出包必须包含 manifest 和 hash。
- 失败报告必须保留，不能覆盖为成功。

## Deployment

后续部署分三步：只读 adapter 和文档包、测试环境治理表和页面、生产只读审阅与正式启用。每步都需要独立验证和回滚路径。Object Lock 等不可逆配置必须单独审批。

## Observability

记录 retention precheck、recovery rehearsal、review collect、review sign、policy activate、CSV approval 的成功和失败事件。告警覆盖恢复失败、hash mismatch、异常签名激增、逾期整改、策略 adapter 缺失。

## Open Questions

- 告警路由 owner 和 webhook 仍需确认。
- 生产 Object Lock 变更窗口和审批人需确认。

## Design Blockers

- 告警路由未启用时，不得声明生产运行闭环完成。
- 缺正式 owner 和变更审批时，不得开启不可逆存储配置。

