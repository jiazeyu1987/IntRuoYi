# Frontend Design：电子签名治理增强

## Purpose and Scope

本文定义后续前端实现入口和交互边界。当前任务不修改前端业务代码；后续实现需在独立前端任务中完成页面、组件、权限和 E2E。

## Evidence Reviewed

- DCC 签名管理页：`yudao-ui-admin-vue3/src/views/dcc/controlled-file/signatures/index.vue`
- eDHR 页面：`yudao-ui-admin-vue3/src/views/mes/pro/edhr`
- 周期审阅设计：`docs/system/signature-periodic-review-design.md`
- CSV 质量包：`docs/quality/csv-quality-system-package.md`

## Pages and Routes

- `/signature-governance/periodic-review`：周期审阅批次列表、创建、汇聚、签字、关闭。
- `/signature-governance/periodic-review/detail/:id`：审阅明细、异常、整改、例外、审阅签字。
- `/signature-governance/retention-recovery`：留存预检、恢复演练报告和样例 hash 校验。
- `/signature-governance/csv-package`：CSV 文档状态、追溯矩阵、培训和变更控制摘要。
- `/signature-governance/policy`：跨模块策略版本、动作字典、adapter 状态和例外审批。

## Components

- `ReviewBatchTable`：显示周期、范围、状态、owner、异常数、整改数、签字状态。
- `ReviewItemTable`：显示模块、业务对象、异常类型、证据状态、hash、责任人、整改状态。
- `RemediationPanel`：创建整改、上传关闭证据、复核、升级。
- `RetentionEvidencePanel`：展示 bucket 能力、归档样例、恢复点、hash 校验。
- `CsvTraceMatrix`：需求、设计、测试、证据、批准状态映射。
- `PolicyActionDictionary`：签名动作、含义、适用模块、失败行为和策略版本。

## State and Data Flow

页面只通过后端治理 API 获取批次快照，不直接查询生产表。审阅导出基于冻结快照，来源模块详情通过只读链接跳转。签字动作提交 batch hash、item count、整改摘要和密码/challenge，不允许前端自行生成成功状态。

## Error States

- 缺权限：显示后端错误并阻止页面动作。
- 缺 owner、周期、规则、数据源：创建或汇聚失败，显示 blocker。
- hash mismatch：标记为异常，不允许一键通过。
- 开放整改：签字按钮禁用，列出阻塞项。
- 后端返回 `BLOCKED`：页面保持当前状态并展示影响。

## Accessibility and Responsive Behavior

治理页面面向重复审阅和证据扫描，应采用表格、筛选、详情抽屉和导出按钮。按钮必须有明确状态，错误信息不能只靠颜色表达。小屏保留批次摘要和关键动作，复杂表格允许横向滚动。

## Open Questions

- 前端菜单挂在“质量管理”还是“系统管理 / 签名治理”需产品确认。
- 审阅签字弹窗复用 DCC 密码样式还是 IntAuth challenge 交互需架构确认。

## Design Blockers

- 没有质量审阅角色和权限编码前，不得实现可操作页面。
- 没有后端批次快照 API 前，前端不得直接拼接多模块生产接口形成审阅结果。

