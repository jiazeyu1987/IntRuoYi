# DCC 截图需求实现测试计划

## Task-Level Validation

### TC-01

- test_case_id: `TC-01`
- mapped_task_ids: [T1]
- mapped_acceptance_ids: [AC-01, AC-02]
- environment or setup: 后端单测，DCC submit service/controller。
- steps: 提交图纸源文件缺少 PDF、产品编号不合法、补齐合法字段。
- expected_result: 缺失或非法字段失败；合法字段通过并持久化。
- evidence: Maven RED/GREEN 命令与结果写入 `execution-log.md`。

### TC-02

- test_case_id: `TC-02`
- mapped_task_ids: [T1]
- mapped_acceptance_ids: [AC-03, AC-04, AC-05]
- environment or setup: 后端单测，DCC query/download service。
- steps: 构造 active 文件、待审批新版本、下载确认、留痕失败、`INT/RE` 文件。
- expected_result: 修改中标识正确；下载必须确认且同步留痕；体系记录下载权限只对 active 生效。
- evidence: Maven RED/GREEN。

### TC-03

- test_case_id: `TC-03`
- mapped_task_ids: [T2]
- mapped_acceptance_ids: [AC-01, AC-02, AC-03, AC-04, AC-05]
- environment or setup: 前端类型检查和可选组件测试。
- steps: 校验上传表单字段、列表 tag、下载确认弹窗。
- expected_result: 前端校验与后端契约一致，无类型错误。
- evidence: 前端验证命令输出。

### TC-04

- test_case_id: `TC-04`
- mapped_task_ids: [T3, T4]
- mapped_acceptance_ids: [AC-06, AC-07, AC-08, AC-09, AC-10]
- environment or setup: 后端单测 + 前端验证 + Playwright 冒烟。
- steps: 回退、转交、加签、申请人重提、第四节点培训记录和签章 PDF。
- expected_result: DCC/BPM 状态一致；缺材料 fail fast；页面可执行动作。
- evidence: RED/GREEN/E2E 记录。

### TC-05

- test_case_id: `TC-05`
- mapped_task_ids: [T5]
- mapped_acceptance_ids: [AC-11, AC-12, AC-13, AC-14, AC-15, AC-16]
- environment or setup: 后端单测、前端验证、测试租户。
- steps: 电子发放加签、纸质发放导出打印、流程打印模板、密码策略、外来文件评审。
- expected_result: 全部功能可用；弱密码/过期密码失败或强制改密。
- evidence: 单测、前端验证、E2E 证据。

## System-Level E2E

- 从 `http://localhost:8081` 使用测试租户真实账号登录。
- 申请人上传受控文件，走完整审批至发布。
- 普通用户下载体系记录，确认非受控提醒，核验下载日志。
- 节点负责人执行回退/转交/加签，申请人重提。
- 文控执行第四节点培训记录/受控章 PDF 上传。
- 文控维护纸质发放回收并导出/打印。
- 用户修改弱密码失败，合规密码成功；过期用户强制改密。

## Regression Checks

- 既有受控文件上传、查看、预览、审批、盖章、培训、发放路径不回退。
- 非 `INT/RE` 文件权限不扩大。
- 历史文件缺少新增字段仍能查询详情。
- 前端没有新增测试专用入口或 mock endpoint。
