# Test Plan：傻瓜式运维十项能力

## Test Cases

### TC-01

- test_case_id: TC-01
- mapped_task_ids: T1
- mapped_acceptance_ids: AC-01, AC-02
- environment or setup: 后端单元测试，使用测试租户和测试用户。
- steps: 构造备份失败、演练失败、磁盘预警和探针失败事件；配置站内信接收人；执行告警发送。
- expected_result: 站内信发送记录为 sent；缺接收人或发送异常时状态为 failed/BLOCKED，不能返回默认成功。
- evidence: RED/GREEN 测试输出、站内信记录、告警事件记录。

### TC-02

- test_case_id: TC-02
- mapped_task_ids: T2
- mapped_acceptance_ids: AC-03, AC-04, AC-05
- environment or setup: 前后端联调，运行控制台真实页面。
- steps: 打开决策向导；选择应用异常、数据异常；分别查看回滚候选和恢复候选；尝试提交非法候选。
- expected_result: 只展示可验证候选；非法候选、缺 PROD、缺原因、缺责任人时被阻断并显示真实原因。
- evidence: 后端测试、前端组件测试、Playwright 截图或日志。

### TC-03

- test_case_id: TC-03
- mapped_task_ids: T3
- mapped_acceptance_ids: AC-06, AC-07, AC-08
- environment or setup: 测试服真实地址，只读巡检。
- steps: 执行发布前检查；读取 backend/frontend/website 探针、MySQL/Redis、API 错误、任务日志、ERP/MES/文件对象摘要。
- expected_result: 生成红黄绿报告；任一关键证据缺失时为 BLOCKED 或 NO-GO，不显示 PASS。
- evidence: 巡检报告 JSON、页面状态、执行日志。

### TC-04

- test_case_id: TC-04
- mapped_task_ids: T4
- mapped_acceptance_ids: AC-09, AC-10, AC-11
- environment or setup: 测试服或本地等效脚本报告，不修改正式数据。
- steps: 读取磁盘/日志增长、备份 manifest、演练报告；触发事故记录创建和关闭流程。
- expected_result: 阈值异常生成站内信；备份点状态可见；事故关闭前必须有验证结果、责任人和剩余风险结论。
- evidence: 单元测试、事故记录、站内信记录、前端 E2E。

## Task-Level Validation

- 每个后端行为先写 RED 测试，期望失败原因必须明确。
- 每个前端行为先写组件或 E2E RED，证明当前页面缺少该能力。
- 每个文档实现任务必须记录 BDD、RED、GREEN、REGRESSION。

## Integration Validation

- Playwright 登录测试租户，进入运行控制台。
- 查看站内信告警。
- 执行只读一键巡检。
- 打开向导，验证危险路径阻断。
- 查看备份演练和事故记录。

## Regression Checks

- 现有发布测试服、提升正式服、立即备份、回滚版本、恢复数据按钮仍保留权限与 PROD 确认。
- 现有运行控制台操作日志仍可查看。
- 站内信失败不会影响巡检报告读取，但会使告警发送结论为 failed/BLOCKED。
