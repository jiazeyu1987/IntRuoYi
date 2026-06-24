# 统一审批平台迁移清单

## 状态定义

- `Integrated`：已接入统一审批平台，并通过 provider、摘要、轨迹或明确能力合同。
- `Allowed Domain Page`：模块正式处理页，允许保留业务动作，但不得成为跨模块审批中心。
- `Candidate`：存在审批或审核行为，尚需判断是否接入统一平台。
- `Blocked`：缺真实数据、权限、业务定义或上游依赖，不能用 mock 成功。

## 已接入基线

| 优先级 | 模块 | 状态 | 当前边界 |
| --- | --- | --- | --- |
| P0 | BPM 原生审批 | Integrated | 统一中心展示我发起的/抄送我的，正式页为 BPM 流程详情 |
| P0 | DCC 受控文件审批 | Integrated | 统一中心展示摘要和轨迹，正式页为 DCC 文件详情 |
| P0 | eDHR 工作任务审批 | Integrated | 统一中心展示摘要和轨迹，正式页为 eDHR 工作任务页 |
| P0 | Showroom 变更单审批 | Integrated | 统一中心展示摘要和轨迹，正式页为 `/showroom/approval` |
| P0 | MES 报工审批 | Integrated | 统一中心展示待办、已办、我发起的摘要和轨迹，正式页为 `/mes/pro/feedback?feedbackId=...`；报工审批动作仍由 MES 正式页执行 |

## 允许保留的领域页

| 优先级 | 模块 | 状态 | 原因 |
| --- | --- | --- | --- |
| P0 | DCC 审批任务/工作台页面 | Allowed Domain Page | 承载 DCC 特殊签名、文控校验、发布回调 |
| P0 | eDHR 审批详情页 | Allowed Domain Page | 承载批记录快照、签字格、归档和返工校验 |
| P0 | Showroom 审批工作台 | Allowed Domain Page | 承载差异预览、主管/企宣签名、发布回调 |
| P0 | MES 报工页面 | Allowed Domain Page | 承载报工审批、检验完成、任务/工单状态校验和领域回调 |

## 待迁移候选

| 优先级 | 模块 | 当前迹象 | 下一步 |
| --- | --- | --- | --- |
| P1 | eDHR 统一变更/作废/重开/补充审批 | 存在多个 `approve` 控制器与签名证据 | 评估是否扩展现有 EDHR provider 的 sourceTaskType |
| P1 | eDHR 发布审批 | 存在 release approve 与证据字段 | 评估是否进入 EDHR provider 或独立 EDHR source task type |
| P2 | ERP 出入库审批/反审批 | 前端存在审批/反审批动作 | 先确认是否属于审批平台待办，避免把普通状态动作误接入 |
| P2 | CRM 回款审核 | 存在提交审核和待审核数量 | 先确认业务归属、审批人来源和正式处理页 |

## 禁止事项

- 不得新增私有跨模块审批中心。
- 不得将候选模块用空 provider、mock 轨迹或默认成功接入。
- 不得把业务详情页强行并入统一审批中心。
- 不得把业务特殊签名和发布/归档/生效回调改造成 BPM 通用按钮。
