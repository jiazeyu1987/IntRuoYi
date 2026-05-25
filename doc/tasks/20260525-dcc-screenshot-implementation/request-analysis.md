# DCC 截图需求实现请求分析

## User Goal

用户要求不再等待进一步业务确认，按当前 review 通过的开发文档和 Codex 合理理解实现 DCC 截图中的 14 条需求，让真实用户先可用、再基于试用反馈调整。

## Current System

- 后端仓库：`ruoyi-vue-pro`，实现分支：`task/20260525-dcc-screenshot-implementation`，基于已放行文档分支 `task/20260525-dcc-requirements-analysis`。
- 前端仓库：`yudao-ui-admin-vue3`，同名实现分支，基于已放行文档分支。
- 当前已有 DCC 受控文件上传、审批路线、BPM 流程、电子签名、下载/预览、水印、培训、分发、纸质确认、站内信、用户密码修改与系统用户管理能力。
- 后端当前四阶段状态为 `PENDING_DOC_CONTROL_REVIEW`、`PENDING_MATRIX_REVIEW`、`PENDING_MATRIX_APPROVAL`、`PENDING_DOC_CONTROL_APPROVAL`；前端生命周期定义已与之对齐。
- 当前提交 VO 只包含类别、原文件、文件名、编号、目录、版本、生效日期和备注；截图新增的产品编号、源文件/PDF、培训、会签选择、签章 PDF 等字段尚未实现。

## Constraints

- 严格按 IntRuoyi 仓库规则执行：先任务文档，再 BDD + strict TDD，缺少前置条件必须 fail fast。
- 不引入 fallback、默认成功、mock 成功、静默降级或独立系统。
- 所有实现必须复用现有 DCC/BPM/System 能力，在当前模块上扩展。
- E2E 必须使用真实测试租户、真实前端入口 `http://localhost:8081` 和 Playwright。
- 测试不得修改芋道源码租户数据；只能使用测试租户数据。
- 前端 UI 必须遵循 `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`。

## Unknowns

用户已授权由 Codex 采用合理默认规则推进。默认规则必须显式记录，后续可根据用户试用反馈调整；默认规则不得写成隐式 fallback。

## Adopted Defaults

- 第四节点：采用现有 `DOC_CONTROL_APPROVAL` / `PENDING_DOC_CONTROL_APPROVAL` 作为第四节点，处理角色沿用 DCC 类别审批路线中的 `APPROVE` 权限与文控批准节点。
- 培训触发：上传表单新增 `needTraining`，申请人选择是时必须在进入第四节点前上传培训记录附件；附件作为审批前置材料保存，不混入发布后培训阅读确认。
- 体系记录下载：以 `fileNumber` 前 6 位等于 `INT/RE` 作为首版规则，仅对 `ACTIVE` 文件开放所有登录用户下载；未发布文件仍拒绝。
- 密码策略：首版采用最小规则，新增/重置/修改密码必须长度至少 8 位且包含英文和数字；定期强制更新默认 90 天，但先落规则与字段，E2E 以测试租户验证。
- 产品编号：`productCode` 必须为 14 位字母数字组合；首版只做本地格式校验，不调用外部系统。
- 文件类别：优先复用现有 `dcc_file_category`；首版在表单中展示/校验三类业务标签：体系文件、技术文件-DHF、技术文件-DMR，不删除历史类别。
- 图纸 PDF：`dwg`、`sldprt`、`sldasm`、`slddrw` 源文件必须提供 PDF；首版一个源文件对应一个 PDF。
- 下载提醒：所有 DCC 文件下载入口统一二次确认，确认后后端下载接口必须同步记录下载人和下载时间；留痕失败则下载失败。
- 电子发放加签：首版解释为接收人追加接收/确认人员，复用现有 DCC 分发接收模型，不伪造 BPM 审批。
- 纸质发放：发放人/日期、回收人/日期由动作人和动作时间自动带出；接收人可由文控录入；导出使用 Excel，打印使用浏览器打印。
- 流程导出/打印：首版复用 BPM 打印数据和 DCC 详情数据；Word 模板上传先实现占位符校验后的模板管理接口，不创建独立打印引擎。
- 外来文件评审：首版作为 DCC 受控文件的 `EXTERNAL_REVIEW` 流程类型，复用 DCC 上传、类别、BPM 路线和审批记录。

## Risks

- 密码策略影响系统用户全局登录和自动化测试账号，需要先做单测和测试租户验证。
- 流程动作涉及 BPM 与 DCC 状态同步，必须以封装接口保护权限和电子签名，不允许前端直调 BPM 绕过 DCC。
- 数据迁移新增字段较多，必须保证历史数据可查询，但新提交严格校验。
- 电子发放加签、外来文件评审和 Word 模板属于首版业务默认，用户试用后可能调整；实现必须保持可修改而不污染既有审批路线。

## Validation Surface

- 后端单测：DCC submit validation、download audit、modifying flag、training gate、stamped PDF、paper distribution、BPM wrapper、password policy。
- 前端组件/类型检查：DCC 上传页、详情页、列表页、下载入口、发放页、密码页。
- E2E：测试租户真实账号完成上传、审批、回退/转交/加签、第四节点上传 PDF、下载、发放、打印和密码修改路径。

## Blocking Prerequisites

- 当前无业务确认 blocker；用户已授权按默认规则先做首版。
- 若本地缺少 Maven/Node/数据库/测试租户/前端入口，则对应验证必须 fail fast 记录为环境 blocker，不得用 mock 替代。
