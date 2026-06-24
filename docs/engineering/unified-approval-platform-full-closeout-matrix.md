# 统一审批平台 Phase9 全量接入矩阵

## 结论

Phase9 将统一审批平台收口状态分为 `已完成`、`半完成`、`阻塞`、`已退役`。`/approval-center` 继续作为跨模块审批任务列表唯一正式入口；业务模块继续保留正式处理页、业务校验、特殊签名、发布、归档、生效和领域回调。

本矩阵不把所有业务详情页强行合并为一个页面，也不把普通业务状态动作伪装成审批任务。缺少业务分类、真实数据、权限、SLA 或外部依赖时，状态必须保持 `阻塞` 或 `半完成`，不得 mock 成功、fallback 或静默降级。

## 全量接入矩阵

| 分类 | 对象 | 状态 | 证据 | 缺口 / 边界 | 后续动作 |
| --- | --- | --- | --- | --- | --- |
| 模块 | BPM | 已完成 | `bpm-native-approval` provider；`ApprovalModuleCode.BPM`；统一中心待办/已办/我发起/抄送 | 无 | 季度复核 provider、菜单和真实查询 |
| 模块 | DCC | 已完成 | `dcc-controlled-file-approval` provider；DCC 正式页 `/dcc/controlled-file/detail` | 业务动作保留 DCC 正式页 | 保持特殊签名、发布回调和证据账本在 DCC 域内 |
| 模块 | EDHR | 半完成 | `edhr-work-task-approval` provider 覆盖工作任务审批 | 统一变更、作废、重开、补充审批、发布审批仍需分类 sourceTaskType | 冻结业务边界后扩展 EDHR provider 或拆独立 source task type |
| 模块 | SHOWROOM | 已完成 | `showroom-approval` provider；正式页 `/showroom/approval` | 审批动作保留 Showroom 正式页 | 继续防止 Showroom 自建跨模块审批中心 |
| 模块 | SRM | 半完成 | `srm-supplier-portal-approval` provider 覆盖供应商门户审核 | supplier-access、procurement-plan、tender expert 等审批语义需分类 | 分类后决定进入统一平台或标记为普通领域状态动作 |
| 模块 | MES_FEEDBACK | 半完成 | `mes-feedback-approval` provider；真实 E2E 证明统一中心跳 `/mes/pro/feedback` | 未声明 `REMINDER`、`SIGNATURE_AUTHORIZATION`、`EVIDENCE_LEDGER`、`NOTIFICATION`；不得宣称已具备这些能力 | 业务冻结 SLA/催办/签名规则后再按 RED/GREEN 扩展 |
| 模块 | CRM_BACKLOG | 阻塞 | `src/views/crm/backlog/index.vue` 存在待办语义 | 产品未分类是否包含审批任务 | 分类 CRM backlog、合同和回款审核；审批任务必须进入统一中心 |
| 模块 | ERP_APPROVAL_ACTIONS | 阻塞 | 迁移清单记录 ERP 审核/反审核动作 | 可能是普通业务状态动作，不可误接入 | 业务确认是否形成审批人待办 |
| 页面 | `/approval-center` | 已完成 | `src/views/approval-center/index.vue` | 无 | 唯一跨模块审批任务列表入口 |
| 页面 | DCC `approval-tasks` | 已退役 | Phase5 retirement SQL 和退休清单 | 作为菜单入口隐藏，领域详情页保留 | 升级后复查菜单不恢复 |
| 页面 | eDHR `feedback/edhr-approval` | 已退役 | Phase5 retirement SQL 和退休清单 | 作为任务列表隐藏，正式处理页保留 | 升级后复查菜单不恢复 |
| 页面 | Showroom 内部审批中心 | 已退役 | 退休清单标记隐藏菜单 | 正式 `/showroom/approval` 页面保留 | 只作为统一中心跳转目标 |
| 接口 | `/approval-center/tasks/page` | 已完成 | `ApprovalCenterController` | provider 失败必须暴露 | 加入稳定期监控 |
| 接口 | `/approval-center/tasks/timeline` | 已完成 | `ApprovalCenterController` | 未声明 `TIMELINE` 的模块必须失败 | 空轨迹作为异常处理 |
| 接口 | CRM 合同/回款审核接口 | 阻塞 | 前端存在提交审核、待审核数量语义 | 审批任务边界未冻结 | 分类后接入或标记非审批状态动作 |
| 菜单 | `bpm/task/todo/index` | 已退役 | `20260624_unified_approval_phase5_retire_legacy_menus.sql` | 无 | 防止升级恢复旧菜单 |
| 菜单 | `controlled-file/approval-tasks` | 已退役 | `20260624_unified_approval_phase5_retire_legacy_menus.sql` | 无 | 防止升级恢复旧菜单 |
| 脚本 | `script/unified_approval/governance_scan.py` | 已完成 | Phase9 v2 输出 closeout inventory | 无 | CI/review/季度审计固定运行 |
| 脚本 | `script/tests/test_unified_approval_phase9_closeout.py` | 已完成 | Phase9 回归测试 | 无 | 阻断 DTO/bridge/private center 回归 |

## 稳定期阻塞项

- `CRM_BACKLOG`：待办语义未分类，不能声明完成。
- `ERP_APPROVAL_ACTIONS`：审核/反审核动作是否属于审批任务未确认，不能接入 provider。
- `EDHR` 扩展审批：统一变更、作废、重开、补充和发布审批仍需 sourceTaskType 设计。
- `SRM` 扩展审批：除供应商门户审核外的审批语义需按真实任务边界分类。
- `MES_FEEDBACK`：已接统一摘要和轨迹，但未声明通知、签名授权、证据账本、SLA/催办；稳定期只能按已声明能力运营。

## Fail-Fast 闭环

- 新增私有审批中心、私有待办、重复审批 DTO 或兼容桥接时，`governance_scan.py` 必须返回非零并输出 BLOCKER。
- 新模块涉及审批能力但缺 `ApprovalModuleCode`、`ApprovalModuleIntegrationDeclarations`、`ApprovalTaskProvider`、正式处理页或真实 E2E 时，不得上线审批能力。
- 任何模块声明 `REMINDER`、`SIGNATURE_AUTHORIZATION`、`EVIDENCE_LEDGER` 或 `NOTIFICATION` 前，必须先有真实实现、测试和运行证据。
