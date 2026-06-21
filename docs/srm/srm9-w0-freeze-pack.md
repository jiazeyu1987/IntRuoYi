# SRM srm9 W0 冻结包

## 1. 使用目的

本文件是 `srm9` worktree 中 SRM 后续开发的正式前置冻结包。它把当前文档规划拆成可由业务、接口方、测试和开发共同确认的输入表。

任何 W1-W5 生产代码任务启动前，必须先让对应冻结包从 `BLOCKED` 变为 `FROZEN`。否则不得写接口假实现、默认成功、静态看板、mock 联通或受控模拟改名。

按可落地程度排序的执行计划见 `docs/srm/srm9-landing-plan.md`。本文件负责冻结状态和输入模板，落地计划负责说明先做哪一类任务、何时可以开代码、如何测试和如何避免重复开发。

## 2. 总体门禁

| 冻结包 | 覆盖需求 | 当前状态 | 当前允许动作 | 禁止动作 |
| --- | --- | --- | --- | --- |
| W0-01 主数据集成 | `1/2` | `BLOCKED` | 补企业信息库/K3 接口、字段、样本、失败策略 | 开发企业回填或 K3 同步成功路径 |
| W0-02 询比价规则 | `4` | `BLOCKED` | 补模具价、阶梯价、审批规则样例 | 先建价格模型或审批流 |
| W0-03 绩效与看板 | `3/12` | `BLOCKED` | 补指标、权重、阈值、数据源、角色和移动端去向 | 静态图表、硬编码分数、截图看板 |
| W0-04 委外真实联通 | `7/8/9/10` | `BLOCKED` | 补 PDA/仓储/物流/质检/对账接口契约 | 把受控模拟改名为真实联通 |
| W0-05 付款真实联通 | `11` | `BLOCKED` | 补签章/财务接口、凭据、回执、失败策略 | 默认财务推送成功或跳过签章 |
| W0-06 回归基线 | `5/6` 和既有主链 | `FROZEN` | 作为回归保护输入 | 重复开发已符合主链 |

## 3. W0-01 主数据集成冻结

### 当前结论

`BLOCKED`。企业信息库供应商、授权方式、字段映射未冻结；K3 产品线、账套、FormId、写入字段和失败补偿未冻结。

### 必填冻结项

| 项目 | 冻结要求 | 状态 |
| --- | --- | --- |
| 企业信息库供应商 | 明确供应商、环境、网络、授权方式 | `BLOCKED` |
| 企业信息库查询键 | 明确统一社会信用代码、企业名称或其他唯一键 | `BLOCKED` |
| 企业信息库字段映射 | 明确 SRM 字段、外部字段、类型、必填、枚举 | `BLOCKED` |
| 企业信息库失败策略 | 明确超时、无结果、字段缺失、授权失败行为 | `BLOCKED` |
| K3 产品线/版本 | 明确 K3 Cloud/其他产品线、版本和接口包 | `BLOCKED` |
| K3 账套/测试环境 | 明确测试账套、租户、网络和写入授权 | `BLOCKED` |
| K3 FormId | 明确供应商主数据或其他目标业务对象 FormId | `BLOCKED` |
| K3 写入字段映射 | 明确 SRM 字段、K3 字段、类型、必填、枚举 | `BLOCKED` |
| K3 幂等与重推 | 明确幂等键、重试次数、人工重推入口和责任人 | `BLOCKED` |

### 字段映射模板

| SRM 字段 | 外部字段 | 方向 | 类型 | 必填 | 枚举/格式 | 来源 | 备注 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 待填写 | 待填写 | 企业信息库 -> SRM | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 |
| 待填写 | 待填写 | SRM -> K3 | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 |

### 进入 W1 条件

- 字段映射表完成且经业务和接口方确认。
- 企业信息库和 K3 都有测试环境、账号、样本和错误返回。
- 页面提示、接口返回、日志和人工处置策略完整。

## 4. W0-02 询比价规则冻结

### 当前结论

`BLOCKED`。模具价适用范围、阶梯价区间规则、比价表审批流和审批拒绝后的成交处理未冻结。

### 必填冻结项

| 项目 | 冻结要求 | 状态 |
| --- | --- | --- |
| 模具价适用范围 | 明确物料、项目、一次性/分摊、币种和税率 | `BLOCKED` |
| 阶梯价区间 | 明确数量区间、单位、边界包含关系和重叠处理 | `BLOCKED` |
| 报价附件规则 | 明确必须上传的附件类型、大小和审批可见性 | `BLOCKED` |
| 自动比价口径 | 明确含税/未税、运费、模具价、阶梯价参与方式 | `BLOCKED` |
| 比价表审批流 | 明确审批节点、角色、拒绝、退回和撤回规则 | `BLOCKED` |
| 成交阻断规则 | 明确审批未通过时能否定标、下单或生成合同 | `BLOCKED` |

### 规则样例模板

| 场景 | 输入 | 期望比价结果 | 审批要求 | 异常处理 |
| --- | --- | --- | --- | --- |
| 模具价一次性 | 待填写 | 待填写 | 待填写 | 待填写 |
| 模具价按数量分摊 | 待填写 | 待填写 | 待填写 | 待填写 |
| 阶梯价不重叠 | 待填写 | 待填写 | 待填写 | 待填写 |
| 阶梯价重叠/缺口 | 待填写 | 待填写 | 待填写 | 待填写 |

### 进入 W2 条件

- 模具价、阶梯价和审批口径均有业务确认样例。
- 拒绝、退回、撤回、审批未完成的阻断规则已确认。

## 5. W0-03 绩效与看板指标冻结

### 当前结论

`BLOCKED`。月度评分指标、权重、阈值、年度分级、管理层/采购员指标和移动端载体均未冻结。

### 必填冻结项

| 项目 | 冻结要求 | 状态 |
| --- | --- | --- |
| 月度评分指标 | 明确交付、质量、响应、价格、信用等指标定义 | `BLOCKED` |
| 指标权重 | 明确每项权重、总分公式、缺失数据处理 | `BLOCKED` |
| 年度分级阈值 | 明确 A/B/C 或优胜劣汰阈值和审批规则 | `BLOCKED` |
| 动态预警规则 | 明确触发条件、预警等级、责任人和关闭条件 | `BLOCKED` |
| 采购员看板指标 | 明确待处理订单、待确认交期、逾期列表等口径 | `BLOCKED` |
| 管理层看板指标 | 明确采购金额、准时率、合格率、成本节约口径 | `BLOCKED` |
| 移动端载体 | 明确 Web 响应式、独立移动端或延期独立立项 | `BLOCKED` |

### 指标字典模板

| 指标 | 定义 | 数据源 | 计算公式 | 刷新频率 | 权限范围 | 空数据策略 |
| --- | --- | --- | --- | --- | --- | --- |
| 待填写 | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 |

### 进入 W3 条件

- 指标字典、权重、阈值、数据源和权限全部确认。
- 移动端支持范围已明确。
- 空数据、缺失数据和异常数据展示规则已确认。

## 6. W0-04 委外真实联通冻结

### 当前结论

`BLOCKED`。真实 PDA、仓储、物流、质检、对账权威来源和差异确认规则未冻结。

### 必填冻结项

| 项目 | 冻结要求 | 状态 |
| --- | --- | --- |
| PDA 发料接口 | 明确端点、认证、请求/响应、错误码、幂等键 | `BLOCKED` |
| 库存扣减接口 | 明确权威系统、扣减时机、回滚策略、库存不足处理 | `BLOCKED` |
| 仓储收货接口 | 明确收货状态、数量、批次、时间、异常回写 | `BLOCKED` |
| 物流状态来源 | 明确供应商、物流接口或仓储接口的权威优先级 | `BLOCKED` |
| 质检移动端入口 | 明确质检系统、移动端认证、检验结果枚举 | `BLOCKED` |
| 退货闭环规则 | 明确退货单、补货、扣款、让步接收分支 | `BLOCKED` |
| 对账权威数据源 | 明确采购订单价、入库数量、合格数量来源 | `BLOCKED` |
| 差异确认流程 | 明确供应商确认、采购复核、争议关闭规则 | `BLOCKED` |

### 状态映射模板

| 外部系统 | 外部状态/事件 | SRM 状态 | 是否阻断下游 | 失败提示 | 备注 |
| --- | --- | --- | --- | --- | --- |
| PDA | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 |
| 仓储 | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 |
| 质检 | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 |
| 对账 | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 |

### 进入 W4 条件

- 所有接口协议和错误码已确认。
- 外部系统测试环境、账号和样本已确认。
- 受控模拟状态和真实联通状态在 UI、日志、验收证据中可区分。

## 7. W0-05 付款真实联通冻结

### 当前结论

`BLOCKED`。电子签章平台、财务接口、审批凭据、真实回执字段和失败重试策略未冻结。

### 必填冻结项

| 项目 | 冻结要求 | 状态 |
| --- | --- | --- |
| 电子签章平台 | 明确平台名称、环境、认证方式、签章凭据 | `BLOCKED` |
| 签章审批链 | 明确采购主管、生产总监、财务主管/经理等节点 | `BLOCKED` |
| 财务系统接口 | 明确端点、认证、请求/响应、回执字段、错误码 | `BLOCKED` |
| 付款计划来源 | 明确合同、付款条款、月结账期和比例规则 | `BLOCKED` |
| 失败重试策略 | 明确自动/人工重推、次数、间隔、责任人 | `BLOCKED` |
| 打印/归档规则 | 明确是否仍需打印、签章文件归档和审计留痕 | `BLOCKED` |

### 回执字段模板

| 字段 | 来源 | 类型 | 必填 | 成功示例 | 失败示例 | 备注 |
| --- | --- | --- | --- | --- | --- | --- |
| 待填写 | 签章平台 | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 |
| 待填写 | 财务系统 | 待填写 | 待填写 | 待填写 | 待填写 | 待填写 |

### 进入 W5 条件

- 签章和财务接口测试环境、凭据、字段和错误码全部确认。
- 审批节点、拒绝、撤回、重推和归档规则全部确认。
- 付款成功、失败和部分失败状态可在页面显式展示。

## 8. W0-06 回归基线冻结

### 当前结论

`FROZEN`。本项只作为回归保护输入，不作为新增开发范围。

### 后端回归命令

```powershell
mvn -pl yudao-module-srm -Dtest=SrmSupplierAccessRiskServiceTest,SrmSupplierPortalApplicationServiceTest,SrmNonBiddingProcurementServiceTest,SrmPurchaseOrderServiceTest,SrmOutsourceExecutionServiceTest,SrmPaymentExecutionServiceTest test
```

### 前端与 E2E 回归入口

| 范围 | 脚本 |
| --- | --- |
| 供应商门户 | `node tests/e2e/srm/supplier-portal-real-flow.e2e.js` |
| Phase 1 | `node tests/e2e/srm/supplier-phase1-real-flow.e2e.js` |
| Phase 1 admin 只读 | `node tests/e2e/srm/supplier-phase1-admin-readonly.e2e.js` |
| 非招标 | `npx playwright test tests/e2e/srm/non-bidding.spec.ts --project=chromium` |
| 非招标 admin 只读 | `npx playwright test tests/e2e/srm/non-bidding-admin-readonly.spec.ts --project=chromium` |
| 采购计划 | `npx playwright test tests/e2e/srm/procurement-plan.spec.ts --project=chromium` |
| 采购订单 | `node tests/e2e/srm/purchase-order-real-flow.e2e.js` |
| 订单变更 | `node tests/e2e/srm/purchase-order-change-real-flow.e2e.js` |
| Phase45 受控模拟 | `node tests/e2e/srm/phase45-simulated-real-flow.e2e.js` |

### 样本治理

| 项目 | 规则 |
| --- | --- |
| 写入租户 | 默认仅 `测试租户/aoteman/111111` |
| 只读复验 | `芋道源码/admin`，不得写入 |
| 样本占用 | 每次实现任务开始前刷新样本编号、状态和是否可复用 |
| 端口 | worktree 任务不得默认复用 `8081/48081` |
| 模拟标识 | Phase45 未真实联通前必须保留受控模拟标识 |

## 9. 下一步

业务/接口方按本文件补齐任一冻结包后，执行者需先更新对应状态为 `FROZEN`，再创建对应 W1-W5 实现任务。未达到 `FROZEN` 时继续编码应视为错误需求。

依赖和 blocker 获取清单见：

- `docs/srm/srm9-landing-plan.md`
- `docs/dependencies/srm9-blocker-manifest.json`
- `docs/dependencies/dependency-inventory.md`
- `docs/dependencies/launch-blockers.md`

## 10. 可执行门禁

本 worktree 提供 W0 冻结检查脚本：

```powershell
python -X utf8 script/srm/check_srm_w0_freeze_gate.py --freeze-pack docs/srm/srm9-w0-freeze-pack.md --wave W1
```

返回规则：

| 返回码 | 含义 |
| --- | --- |
| `0` | 目标波次对应冻结包为 `FROZEN`，或 W0 文件可读 |
| `1` | 目标波次对应冻结包仍为 `BLOCKED` 或 `DEFERRED` |
| `2` | 冻结包缺失、波次不支持或状态不可解析 |

当前示例：

- `--wave W1` -> `W1 blocked: W0-01 is BLOCKED`
- `--wave W0` -> `W0 freeze pack readable`
- `--wave W0-06` -> `W0-06 allowed: W0-06 is FROZEN`

机器 blocker manifest 一致性检查：

```powershell
python -X utf8 script/srm/check_srm_blocker_manifest.py --manifest docs/dependencies/srm9-blocker-manifest.json --freeze-pack docs/srm/srm9-w0-freeze-pack.md --landing-plan docs/srm/srm9-landing-plan.md
```
