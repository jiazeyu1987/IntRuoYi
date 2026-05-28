# Test Data：电子签名治理增强

## Purpose and Scope

本文定义后续测试所需真实数据。当前任务不创建或修改数据。

## Evidence Reviewed

- `docs/login-access.md`
- `docs/server-access.md`
- DCC 和 eDHR 历史 E2E 任务证据。

## Required Test Data

- 测试租户质量人员账号，具备签名治理审阅权限。
- 测试租户 DCC 受控文件，至少含一条 `VALID` 签名证据和一条可导出的证据包。
- 测试租户 eDHR 执行记录，覆盖字段审计、提交、审批通过、归档和下载 hash。
- 至少一个历史未绑定签名样例或迁移标记样例。
- Object Lock 测试 bucket 或可验证的隔离对象存储环境。
- 一个恢复点，包含数据库、对象、manifest、checksums 和演练报告。
- CSV 质量包样例 releaseId、owner、文档清单、培训记录和变更单引用。

## Reset Procedure

测试必须只修改测试租户数据。每次 E2E 生成的审阅批次、整改、导出、策略草稿应记录 task id 和可清理范围。不得清理正式证据，也不得删除任务文档和执行日志。

## Data Ownership

测试数据 owner、质量 owner、系统 owner、备份恢复 owner 和 release reviewer 必须在任务文档中记录。缺 owner 时，对应测试为 BLOCKED。

## Test Blockers

- 缺测试租户账号或签名密码。
- 缺可恢复样例归档或 DCC 签名证据。
- 缺 Object Lock 测试环境。
- 缺质量 owner 和 CSV 样例 releaseId。

