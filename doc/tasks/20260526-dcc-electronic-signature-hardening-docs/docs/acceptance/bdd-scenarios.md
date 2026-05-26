# BDD Scenarios: DCC 电子签名强化

## Purpose and Scope

本文将 DCC 电子签名强化需求转为可执行 Given/When/Then 场景。范围覆盖授权、签名、证据摘要、失败审计、锁定、导出和绕过防护。

## Evidence Reviewed

- `docs/product/prd.md`
- `docs/product/acceptance-criteria.md`
- `docs/system/backend-api-design.md`
- `docs/system/frontend-design.md`
- `docs/system/data-model.md`
- `docs/acceptance/subagent-driven-plan.md`

## Feature Scenarios

### Scenario 1: 授权用户完成绑定版本的电子签名

Given 测试租户中存在已授权的 DCC 审批人和待审核受控文件  
When 审批人在 DCC 文件详情页输入正确密码并提交审核通过  
Then 系统审批任务通过，并新增包含文件版本、文件摘要、签名含义和证据摘要的签名记录

### Scenario 2: 管理员启用电子签名授权并记录审计

Given 管理员拥有 `dcc:controlled-file:signature:manage` 权限  
When 管理员为目标用户启用电子签名授权并填写原因  
Then 用户授权状态变为已启用，并生成包含操作人、目标用户、前后状态和原因的审计记录

### Scenario 3: 管理员停用电子签名授权并阻止后续签名

Given 用户已启用电子签名授权  
When 管理员停用该用户授权并填写原因  
Then 用户授权状态变为停用，后续签名请求被拒绝，历史签名记录仍可查询

### Scenario 4: QA 校验签名证据

Given 文件已有成功签名记录  
When QA 在签名记录详情中点击校验证据  
Then 系统返回证据校验通过，并显示证据摘要、文件摘要和签名版本

### Scenario 5: 导出材料包含签名证据

Given DCC 文件已完成审批并生成签名记录  
When 用户导出受控副本或归档证据  
Then 导出材料包含签名人、签名时间、签名含义、文件版本、文件摘要和证据摘要

## Failure Scenarios

### Scenario 6: 未授权用户不能签名

Given 用户没有 DCC 电子签名授权记录  
When 用户提交 DCC 审批签名  
Then 系统拒绝签名，BPM 任务状态不变，成功签名记录不新增

### Scenario 7: 密码错误记录失败审计

Given 用户已启用电子签名授权  
When 用户输入错误密码提交签名  
Then 系统拒绝签名，记录失败审计，不创建成功签名记录

### Scenario 8: 连续密码错误触发锁定

Given 一期签名失败锁定策略为 15 分钟窗口内连续 5 次密码错误锁定 30 分钟
When 用户在 15 分钟内连续 5 次输入错误密码提交 DCC 签名
Then 用户电子签名状态进入锁定，30 分钟内后续签名请求被拒绝，管理员可带原因解锁

### Scenario 9: 文件摘要缺失时签名失败

Given 待签名受控文件缺少必需的文件摘要  
When 用户提交正确密码签名  
Then 系统拒绝签名并返回证据前置条件缺失错误，不提交 BPM 审批

### Scenario 10: 普通 BPM 审批不能绕过 DCC 签名

Given 当前 BPM 任务属于 DCC 受控文件流程  
When 用户从普通 BPM 审批接口提交通过或驳回  
Then 系统拒绝请求并提示返回 DCC 文控中心完成电子签名

## Boundary Scenarios

### Scenario 11: 历史签名记录展示为未绑定证据

Given 历史签名记录缺少版本和摘要字段  
When 用户查看签名记录详情  
Then 页面显示历史记录未绑定证据，并禁止显示为校验通过

### Scenario 12: 授权停用不影响历史查询

Given 用户签名后被管理员停用授权  
When QA 查询该用户历史签名记录  
Then 历史记录仍可查询，且展示签名时的用户快照

### Scenario 13: 授权变更原因为空

Given 管理员打开授权变更对话框  
When 管理员未填写原因直接提交  
Then 前端阻止提交，后端也拒绝无原因请求

## Delivery Control Scenarios

### Scenario 14: Reviewer blocks missing RED/GREEN evidence

Given Worker A、Worker B2、Worker C、Worker D 或 Worker E 提交 DCC 电子签名强化相关变更
When `execution-log.md` 缺少 `BDD: ... -> Given/When/Then`、`RED: <command> -> FAIL, <expected reason>` 或 `GREEN: <command> -> PASS` 证据
Then Reviewer 必须阻塞放行，要求对应 Worker 只修复自己归属文件并重新归档验证证据

### Scenario 15: Reviewer blocks mock-based E2E

Given E2E 需要验证授权、签名、失败审计、锁定或导出证据
When 测试租户、真实用户、真实 DCC 文件、真实前端入口或真实任务缺失
Then Worker 必须记录阻塞和影响，不得用 mock、备份数据、接口直写或测试专用 UI 代替真实用户路径

## Open Questions

- 一期默认方案：`ARCHIVE_SEAL` 只限 DCC 电子签名强化范围；MES/eDHR 若要复用或拆分签名含义，必须通过后续变更另行更新场景和测试。
- 一期默认方案：历史授权初始化按 PRD `PHASE1_FAIL_CLOSED_INITIALIZATION` 策略验收；没有授权记录的用户在初始化后保持 `UNAUTHORIZED`。
- 一期默认方案：锁定策略按 15 分钟窗口、连续 5 次密码错误、锁定 30 分钟验收。

## Test Blockers

- 无阻塞本 BDD 文档包放行的未决验收问题。
- 后续实现/E2E 若缺少测试租户用户密码、真实 DCC 文件、真实审批任务、真实前端入口或 Playwright 脚本，应记录为实现前置条件，不得用 mock E2E、备份数据、接口直写或测试专用 UI 替代。
