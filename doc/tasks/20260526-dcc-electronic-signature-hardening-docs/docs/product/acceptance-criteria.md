# Acceptance Criteria: DCC 电子签名强化

## Purpose and Scope

本文定义 DCC 电子签名强化功能的可验收行为。所有验收均要求真实用户、真实测试租户、真实 DCC 文件和真实前端路径。

## Evidence Reviewed

- `docs/product/prd.md`
- `docs/product/user-flows.md`
- `doc/tasks/20260516-dcc-electronic-signature-management/backend-api-evidence.md`
- `doc/tasks/20260516-dcc-electronic-signature-management/frontend-feature-evidence.md`
- `doc/tasks/20260520-dcc-electronic-signature-invisible/bug-regression-evidence.md`

## Acceptance Criteria

- AC-001：没有电子签名授权记录的用户提交 DCC 签名时，接口返回未授权错误，BPM 任务状态不变，签名成功表无新增记录。
- AC-002：授权停用用户提交 DCC 签名时，接口返回授权停用错误，BPM 任务状态不变。
- AC-003：授权启用用户提交正确密码时，审批通过或驳回成功，签名记录包含修订版本、版本号、源文件摘要、受控副本摘要、签名含义、证据摘要和签名时间。
- AC-004：签名记录详情页显示文件编号、版本、签名人、签名动作、签名含义、签名方式、密码验签结果、摘要短码、证据校验状态和签名意见。
- AC-005：授权启用、停用和解锁必须保存变更原因，并能在授权审计中查询。
- AC-006：密码错误时，前端在签名弹窗中显示密码错误，后端生成失败审计，不生成成功签名记录。
- AC-007：连续密码错误达到策略阈值后，用户进入锁定状态，继续签名被拒绝。
- AC-008：文件摘要、版本或证据摘要任一缺失时，签名失败并返回可诊断错误。
- AC-009：导出/归档材料包含签名证据清单，并且清单内容来自后端签名记录。
- AC-010：普通 BPM 审批入口继续拒绝 DCC 受控文件任务。
- AC-011：所有新增接口权限均绑定 DCC 电子签名管理或 DCC 审批权限。
- AC-012：E2E 用真实测试租户完成授权、签名、失败、锁定、导出和审计查询。

## Rejection Criteria

- 签名成功但未绑定文件版本或文件摘要。
- 未授权用户可以签名。
- 授权变更无审计原因或审计记录。
- 密码错误后仍提交审批。
- 证据摘要生成失败时仍创建成功签名。
- 前端隐藏错误或自动跳过签名。
- 使用 mock 数据、备份数据或接口直写代替真实用户路径。

## Product Blockers

- 授权默认模式切换和历史用户初始化策略未确认前，不得进入生产实现。
- 密码失败锁定策略未确认前，不得进入锁定功能实现。
