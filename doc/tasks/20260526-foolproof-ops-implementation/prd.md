# PRD

## Goal

把现有运行控制台升级为公司 IT 可按页面处理的“傻瓜式运维”能力集合。实现必须完整覆盖上一阶段文档的十项能力，并由子 agent 分波次开发、主 reviewer 独立放行。

## Scope

1. 站内信告警闭环。
2. 责任人、审批人、升级路径和操作确认矩阵。
3. 运行控制台决策向导。
4. 回滚镜像标签和恢复备份点自动候选选择。
5. 发布前检查、发布后观察和一键巡检。
6. 业务健康监控面板。
7. backend/frontend/website 外部探针或健康检查闭环。
8. 日志轮转、磁盘容量和日志增长防爆。
9. 备份、恢复演练和可恢复点状态可视化。
10. 事故记录、处置动作、验证结果和复盘闭环。

## Non-Goals

- 不接外部 webhook、短信、邮件、电话或钉钉。
- 不实现夜间无人登录的外部实时叫醒能力。
- 不删除现有发布、提升正式服、立即备份、回滚版本、恢复数据、日志查看能力。
- 不用 mock、默认值或旧缓存冒充当前成功状态。
- 不修改正式租户数据来完成测试。

## User or System Scenarios

- BDD: 站内信告警闭环 -> Given 备份失败、演练失败、磁盘容量超阈值或核心探针失败, When 运维监控任务识别异常, Then 系统向配置责任人发送站内信、记录发送状态和失败原因，不能静默成功。
- BDD: 责任人缺失阻断高危动作 -> Given 生产回滚或数据恢复缺少必填责任人, When IT 提交动作, Then 系统必须在脚本执行前阻断并返回缺失角色。
- BDD: 决策向导推荐安全动作 -> Given IT 只知道系统异常现象, When 选择应用异常或数据异常, Then 页面展示推荐动作、候选、证据和阻断条件，不自动执行高危动作。
- BDD: 候选不可手填未知值 -> Given 系统存在可回滚镜像和可恢复备份点, When IT 执行回滚或恢复, Then 只能选择服务端生成且已验证的候选。
- BDD: 巡检缺证据不能 PASS -> Given 发布前检查缺关键证据, When 系统生成报告, Then 报告必须是 BLOCKED 或 NO_GO。
- BDD: 事故关闭必须有验证证据 -> Given 事故处于待复核状态, When reviewer 尝试关闭但缺验证结果或剩余风险, Then 系统必须拒绝关闭。

## Functional Requirements

- 后端必须按 `review-report.md` 的 canonical contract 暴露接口。
- `rollback-app` 必须使用 `selectedImageCandidateId`，不能只依赖手填 `selectedImageTag`。
- `restore-data` 必须使用 `selectedBackupCandidateId`，不能只依赖手填 `selectedBackupId`。
- 所有状态必须显式表达 `PASS`、`WARN`、`BLOCKED`、`NO_GO`、`FAILED`、`SENT` 等枚举。
- 前端运行控制台必须拆分组件，避免继续把十项能力堆进单个大文件。
- 站内信由后端发送和记录，前端只展示摘要、状态和入口。

## Non-Functional Requirements

- 高危动作校验必须发生在脚本执行前。
- 采集和巡检默认只读。
- 失败必须 fail fast，不能 fallback。
- 测试和文档必须 UTF-8 安全。
- 前端文本遵循 `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`。

## Dependencies and Constraints

- 现有运行控制台服务、脚本和操作日志必须保持可用。
- 站内信能力依赖系统模块 `NotifyMessageSendApi`。
- E2E 依赖 `docs\server-access.md` 和 `docs\login-access.md` 中的真实入口与测试租户。
- 备份候选和演练状态依赖现有 backup-ops manifest、checksum、演练报告产物。

## Acceptance Criteria

- AC-01：运维异常生成站内信告警事件，发送状态 `SENT/FAILED/BLOCKED` 可追溯，发送失败不能伪成功。
- AC-02：责任人矩阵可查询和配置，缺必填责任人会阻断生产发布、生产回滚、数据恢复和告警关闭。
- AC-03：决策向导按场景返回推荐动作、所需证据、责任人和阻断原因。
- AC-04：回滚只能选择服务端生成且可验证的镜像候选，未知 candidateId 或自由文本 imageTag 必须失败。
- AC-05：恢复只能选择 manifest、checksum、演练状态均通过的备份候选，缺现场快照或数据责任人必须阻断。
- AC-06：发布前检查、发布后观察和一键巡检输出红黄绿报告；缺关键证据不能 PASS。
- AC-07：业务健康面板展示登录、ERP、MES、文件对象、API 错误、慢请求和任务失败状态；采集失败显示真实原因。
- AC-08：backend/frontend/website 探针记录状态码、耗时、错误和采样时间；达到阈值生成站内信告警。
- AC-09：日志增长和磁盘容量超阈值生成站内信预警；采集失败显示 BLOCKED。
- AC-10：备份演练面板展示备份点、manifest、checksum、演练报告、最近验证时间和可恢复原因。
- AC-11：事故记录可从告警或高危操作生成；关闭前必须校验验证结果、责任人、剩余风险、复盘状态和关闭人。
