# Worker T1：长期防篡改留存证据输出

## 检查过的证据

- `doc/tasks/20260528-signature-governance-docs/task.md` 和 `execution-log.md`：确认本轮是文档任务，不直接改生产业务代码、正式 bucket 或正式数据。
- `docs/adr/ADR-0002-edhr-controlled-final-archive-export.md`：确认 eDHR 归档设计要求服务端生成、封存签名、保存 SHA-256、下载前校验。
- `yudao-module-dcc/.../DccControlledFileSignatureEvidenceServiceImpl.java`：确认 DCC 签名证据已绑定源文件 hash、受控副本 hash 和 HMAC-SHA256 evidenceHash。
- `yudao-module-dcc/.../DccSignatureEvidenceProperties.java`：确认签名证据 HMAC secret 和 key version 缺失时 fail fast。
- `yudao-module-dcc/.../DccControlledFileSignatureDO.java`：确认签名表已有 hash、证据版本、key 版本、算法和状态字段。
- `yudao-module-mes/.../MesProBatchRecordExecutionArchiveServiceImpl.java`：确认 eDHR 归档生成、封存、事件记录和下载前 SHA-256 校验逻辑。
- `yudao-module-mes/.../MesProBatchRecordExecutionArchiveDO.java` 与 `MesProBatchRecordExecutionArchiveEventDO.java`：确认归档元数据和事件字段。
- `script/backup-ops/linux/backup_ops_linux.py`：确认 backup、restore、rehearsal 已有 manifest、checksums、rehearsal report、现场快照和样例文件下载校验。
- `yudao-module-infra/.../RuntimeBackupDrillServiceImpl.java`：确认缺 manifest、checksum、rehearsal report、现场快照时被判定为不可恢复。
- `rg "Object Lock|WORM|Versioning|retention"`：未发现当前已有 MinIO Object Lock/WORM/versioning/default retention 实现。

## 写入文件

- `doc/tasks/20260528-signature-governance-docs/docs/system/retention-recovery-design.md`
- `doc/tasks/20260528-signature-governance-docs/subagent-output/retention-recovery-worker.md`

## 未决 blocker

- 当前仓库证据未显示 MinIO Object Lock、Versioning、Default Retention 或 legal hold 已配置。
- 质量 owner 尚未确认 DCC/eDHR 各类证据的正式保留年限。
- 恢复演练样例缺固定 DCC 签名证据 ID 和 eDHR 归档 ID。
- 生产 WORM bucket 创建和 `COMPLIANCE` mode 使用必须后续变更审批，本文档明确不得直接修改正式存储桶或正式数据。

## Reviewer Decision 建议

可提交 reviewer。本文档已覆盖 MinIO Object Lock/WORM/Versioning/Retention、DCC 签名证据、eDHR 归档、恢复演练、hash 校验、下载/恢复失败行为、运维证据、后续代码任务和测试路径，并明确 No fallback/fail fast 与不触碰正式数据边界。
