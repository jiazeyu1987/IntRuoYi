# Test Plan

## Task-Level Tests

### TC-01

- test_case_id: TC-01
- mapped_task_ids: [T1]
- mapped_acceptance_ids: [AC-01, AC-05]
- environment or setup: 文档文件已生成。
- steps: 检查长期留存文档章节、BDD/TDD、无正式数据修改要求、fail-fast 前置条件。
- expected_result: 文档能指导后续实现防篡改留存和恢复演练，且不引入副作用。
- evidence: `reviewer-gate.md` T1 审查记录。

### TC-02

- test_case_id: TC-02
- mapped_task_ids: [T2]
- mapped_acceptance_ids: [AC-02, AC-05]
- environment or setup: 文档文件已生成。
- steps: 检查周期审阅文档的审阅对象、页面/报表、批次、签字、整改和异常升级。
- expected_result: 审阅闭环可实施，非只读列表。
- evidence: `reviewer-gate.md` T2 审查记录。

### TC-03

- test_case_id: TC-03
- mapped_task_ids: [T3]
- mapped_acceptance_ids: [AC-03, AC-05]
- environment or setup: 文档文件已生成。
- steps: 检查 CSV 质量材料是否包含 URS/FRS/IQ/OQ/PQ、风险、追溯矩阵、SOP、培训、变更控制。
- expected_result: CSV 包定义清晰，工程测试与质量批准边界清楚。
- evidence: `reviewer-gate.md` T3 审查记录。

### TC-04

- test_case_id: TC-04
- mapped_task_ids: [T4]
- mapped_acceptance_ids: [AC-04, AC-05]
- environment or setup: 文档文件已生成。
- steps: 检查跨模块策略源、动作字典、接口、失败行为、迁移边界和例外审批。
- expected_result: DCC/eDHR/Showroom/IntAuth 策略一致性可实现且不破坏现有链路。
- evidence: `reviewer-gate.md` T4 审查记录。

### TC-05

- test_case_id: TC-05
- mapped_task_ids: [T5]
- mapped_acceptance_ids: [AC-06]
- environment or setup: 所有主题文档已生成。
- steps: 运行产品、系统、验收结构校验和静态标记检查。
- expected_result: 校验通过；若失败，明确失败文档和影响。
- evidence: `test-report.md`。

## Integration Validation

- 验证四份主题文档引用的状态、动作、接口、owner 和证据类型不互相冲突。
- 验证后续代码任务可以按任务图拆分，不要求同一个任务同时修改无关模块。
- 验证缺失外部条件被列为 blocker，而不是被写成默认成功。

## Regression Checks

- 不改生产业务代码，回归范围为文档结构、静态一致性和 git diff 范围。
- 若后续进入代码实现，必须另开实施任务并重新执行 BDD/TDD。

