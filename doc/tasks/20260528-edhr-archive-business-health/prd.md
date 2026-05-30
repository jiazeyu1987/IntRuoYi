# eDHR 归档业务健康采集 PRD

## Purpose and Scope

为运行控制台新增 eDHR 归档业务健康检查项 `edhr-archive-integrity`，让运维人员在 `基础设施 / 监控中心 / 运行控制台` 的业务健康表格中看到 eDHR SEALED 归档、归档事件和 storageRetention metadata 的完整性状态。

该能力只读数据库，不读取文件内容，不调用存储 API，不修复数据，不依赖前置 storage-retention 未提交的 FileService retention API。

## Evidence Reviewed

- 用户请求: 新任务 `20260528-edhr-archive-business-health`。
- 前置任务状态: `doc/tasks/20260528-edhr-storage-retention-gate/task-state.json` 为 `blocked`。
- 前置任务测试报告: 本地代码门禁 PASS，真实 S3 verifier 与 Playwright E2E BLOCKED。
- 后端 runtime-control: `RuntimeOpsBusinessHealthCollector`、`RuntimeOpsBusinessHealthServiceImpl`、`RuntimeControlController`。
- 前端 runtime-control: `src/views/infra/runtime-control/index.vue`、`OpsBusinessHealthPanel.vue`、`src/api/infra/runtimeControl/index.ts`。
- MES 归档数据对象: `MesProBatchRecordExecutionArchiveDO`、`MesProBatchRecordExecutionArchiveEventDO`。

## Product Summary

运维人员打开运行控制台后，可以看到一行名为 `eDHR 归档完整性` 的业务健康项。该项对当前租户下的 eDHR 归档数据库记录进行只读采样和一致性检查，并用 `PASS`、`WARN` 或 `BLOCKED` 表示状态：

- `PASS`: SEALED 归档的 `ARCHIVE_SEAL` seal event 存在，且同一归档最新或对应 append-only 事件中的 storageRetention metadata 完整一致，没有失败归档。
- `WARN`: SEALED 归档完整性通过，但存在失败归档，需要业务处理或复核。
- `BLOCKED`: 任一 SEALED 归档缺少 seal 事件、缺少 storageRetention metadata、metadata 必需字段缺失、metadata 与归档主记录不一致，或只读查询无法完成。

## Target Users

- 运行控制台运维人员。
- eDHR/MES 业务支持人员。
- 发布和生产放行 reviewer。
- 独立验证 agent。

## First Version Scope

- 新增健康项 code: `edhr-archive-integrity`。
- 健康项 name: `eDHR 归档完整性`。
- 通过现有 `GET /infra/runtime-control/business-health` 返回，并通过前端 `/infra/monitors/runtime-control` 业务健康表格展示。
- 只读检查当前租户的 eDHR 归档主表和事件表。
- 检查 SEALED 归档和 `ARCHIVE_SEAL` 事件的关联完整性，`ARCHIVE_SEAL` 只承担 seal evidence 职责。
- 检查最新或对应的 append-only 归档事件 `metadata_json.storageRetention` 必需字段存在且与归档记录一致；当前已知来源是 `GENERATE_SUCCESS.metadataJson`。
- 明确验收两个独立事件职责：`ARCHIVE_SEAL` 只证明 seal event 存在；最新或对应的 storageRetention source event 证明存储证据已落库。
- 暴露失败归档数量和最近失败归档摘要。
- 缺真实 E2E 运行环境时任务状态必须 BLOCKED。

## Non-Goals

- 不新增 fallback、mock、默认成功或 silent skip。
- 不调用 `FileService#getFileContentWithStorageRetention(...)`、`FileService#verify...`、`StorageRetentionEvidence`、`StorageRetentionPolicy` 或 S3 retention API。
- 不生成、下载、覆盖、删除、修复 eDHR 归档。
- 不修改芋道源码租户数据。
- 不把 API-only 调用作为最终 E2E 替代。
- 不提交前置 storage-retention 未提交变更。

## User Flows

### Primary Flow: 运维查看 eDHR 归档健康

1. 运维人员使用测试租户账号登录前端。
2. 打开 `/infra/monitors/runtime-control`。
3. 页面请求 `/admin-api/infra/runtime-control/business-health`。
4. 业务健康表格展示 `eDHR 归档完整性`。
5. 运维人员根据状态和证据判断 eDHR 归档是否可用于生产放行。

### Error Flow: SEALED 归档缺少 metadata

1. 运维人员打开运行控制台。
2. health collector 只读扫描 SEALED 归档。
3. 发现 `ARCHIVE_SEAL` 事件不存在，或同一归档没有任何 append-only 事件包含 `metadata_json.storageRetention`。
4. 健康项返回 `BLOCKED`，原因包含缺失类型、归档数量和可定位的 archiveId 摘要。

### Warning Flow: 存在失败归档

1. 运维人员打开运行控制台。
2. collector 发现 SEALED 归档完整性通过，但存在 `archive_status=FAILED` 归档。
3. 健康项返回 `WARN`，证据包含 sealed 检查数量、failed 数量和最近失败摘要。

## Functional Requirements

- FR-01: collector 必须实现 runtime-control business health collector contract，并返回 code `edhr-archive-integrity`。
- FR-02: collector 必须只读 DB，且所有 DB 访问必须在当前租户上下文内执行。
- FR-03: collector 必须检查每条被评估的 SEALED 归档至少存在一个 `ARCHIVE_SEAL` 事件；该事件只证明封存动作存在，不要求其 `metadataJson` 包含 `storageRetention`。
- FR-04: collector 必须从同一归档最新或对应的 append-only 事件 `metadataJson` 解析 `storageRetention`，当前已知来源是 `GENERATE_SUCCESS.metadataJson`；该 source event 检查必须独立于 `ARCHIVE_SEAL` 检查。
- FR-05: storageRetention 必需字段至少包括 `fileId`、`sha256`、`objectVersionId`、`retentionMode`、`retainUntil`、`legalHoldStatus`、`verifiedAt`，并在存在 `bucket`、`path`、`key` 时记录为证据。
- FR-06: metadata `fileId` 必须等于归档主记录 `fileId`，metadata `sha256` 必须等于归档主记录 `sha256`。
- FR-07: `objectVersionId`、`retentionMode`、`retainUntil`、`legalHoldStatus`、`verifiedAt` 不得为空。
- FR-08: collector 必须统计失败归档数量，并在状态或证据中暴露。
- FR-09: collector 查询失败、mapper 缺失、metadata JSON 解析失败或扫描覆盖不足时必须返回 `BLOCKED`。
- FR-10: 前端运行控制台必须真实展示该健康项，不允许前端写死、伪造或隐藏后端状态。

## Event Responsibilities

- `ARCHIVE_SEAL`: 证明 SEALED 归档存在封存事件；`metadataJson` 可以为 null，不作为 storageRetention 来源。
- `GENERATE_SUCCESS`: 当前已知的 storageRetention metadata 写入来源。
- `storageRetention` source event: 对同一 archiveId/executionId 查找最新或对应的 append-only 归档事件，只要其 `metadata_json` 包含 `storageRetention`，即可作为存储证据落库来源；实现不得硬性要求该来源必须是 `ARCHIVE_SEAL`。

## Business Rules

- BR-01: SEALED 归档完整性问题优先级高于失败归档警告；任一完整性问题都使健康项 `BLOCKED`。
- BR-02: 如果 SEALED 归档完整性通过但失败归档数大于 0，健康项为 `WARN`。
- BR-03: 如果 SEALED 归档数量为 0 且失败归档数量为 0，健康项可为 `PASS`，证据必须明确 `sealed=0, failed=0`。
- BR-04: 如果 collector 只能检查部分 SEALED 归档且不能证明全量覆盖，必须 `BLOCKED`，不能把部分扫描结果当作 PASS。
- BR-05: 任何异常都必须以诊断原因返回，不能吞异常、返回默认成功或改走其他数据源。

## States and Transitions

- `PASS`: 所有完整性规则通过且失败归档数为 0。
- `WARN`: 完整性规则通过，但存在失败归档。
- `BLOCKED`: 完整性规则失败、只读查询失败、metadata 解析失败、扫描覆盖不足或实现前置条件缺失。
- `NO_GO`: 由 runtime-control 聚合服务在存在 `BLOCKED` 项时汇总得出。

## Edge Cases

- SEALED archive 有多个 `ARCHIVE_SEAL` 事件: 必须确认至少一个 seal event 存在，并在证据中说明事件数量。
- SEALED archive 缺少 seal 事件: `BLOCKED`。
- `ARCHIVE_SEAL.metadataJson` 为空: 不构成 storageRetention 缺失；继续查找最新或对应的 append-only storageRetention source event。
- 同一归档没有任何 append-only 事件包含 `storageRetention`: `BLOCKED`。
- storageRetention source event metadata 非 JSON 或 `storageRetention` 字段非法: `BLOCKED`。
- metadata 字段类型错误，例如 `fileId` 非数字或 `retainUntil` 非时间: `BLOCKED`。
- metadata `sha256` 与归档主表不一致: `BLOCKED`。
- metadata `fileId` 与归档主表不一致: `BLOCKED`。
- 失败归档存在但 SEALED 均完整: `WARN`。
- DB 查询超时或 mapper 未注入: `BLOCKED`。

## Acceptance Criteria

- AC-01: `GET /admin-api/infra/runtime-control/business-health` 返回的 `items` 中包含 code 为 `edhr-archive-integrity` 的健康项，name 为 `eDHR 归档完整性`，状态为 `PASS`、`WARN` 或 `BLOCKED` 之一。
- AC-02: collector 只读访问 eDHR 归档主表和归档事件表，不调用文件服务、对象存储、归档生成、归档下载或修复逻辑；代码和测试中不得 import 前置 storage-retention 未提交的 FileService API 或 `StorageRetention*` 类型。
- AC-03: 任一 SEALED 归档缺少 `ARCHIVE_SEAL` 事件时，`edhr-archive-integrity` 返回 `BLOCKED`，reason 包含缺失 seal 事件数量和可定位 archiveId 摘要；`ARCHIVE_SEAL` 只证明 seal event 存在，不得把 storageRetention metadata 事件当作 seal event 替代。
- AC-04: 任一 SEALED 归档缺少最新或对应的 append-only `metadata_json.storageRetention` 事件，或该 storageRetention 缺少必需字段时，健康项返回 `BLOCKED`，reason 包含缺失 storage evidence source event 或字段名；当前已知 storageRetention 来源是 `GENERATE_SUCCESS.metadataJson`，不得要求 `ARCHIVE_SEAL.metadataJson.storageRetention`。
- AC-05: metadata 中 `fileId`、`sha256` 与归档主记录不一致，或 `objectVersionId`、`retentionMode`、`retainUntil`、`legalHoldStatus`、`verifiedAt` 为空或非法时，健康项返回 `BLOCKED`。
- AC-06: SEALED 完整性通过但存在 `archive_status=FAILED` 归档时，健康项返回 `WARN`，evidence 或 reason 暴露 failed count 和最近失败归档摘要。
- AC-07: 没有 SEALED 或 FAILED 归档时，健康项返回 `PASS`，evidence 明确 `sealed=0, failed=0`，不得因为空数据走 mock 或默认隐藏。
- AC-08: DB/mappers 缺失、查询异常、JSON 解析异常或扫描无法证明覆盖所有待检查 SEALED 归档时，健康项返回 `BLOCKED`，不得 silent skip。
- AC-09: 前端 `/infra/monitors/runtime-control` 真实用户路径中，业务健康表格展示 `eDHR 归档完整性` 行，内容来自 `/admin-api/infra/runtime-control/business-health` 的真实响应。
- AC-10: E2E 必须使用测试租户真实登录路径；如 `localhost:8081` 前端或当前代码后端服务不可用，最终 E2E 记录 `BLOCKED`，不得用 API-only 替代。
- AC-11: BDD、RED、GREEN、REGRESSION 证据必须记录到本任务 `execution-log.md` 和 `test-report.md`；当前 planning pass 不得伪造任何测试已运行。
- AC-12: 后续暂存和提交必须只包含本任务产物，不能混入 `20260528-edhr-storage-retention-gate` 未提交代码、测试、脚本、工具或文档变更。

## Open Questions

- collector 最终放置在 MES 模块是否需要补充直接 Maven dependency 以引用 `RuntimeOpsBusinessHealthCollector`，需要 T1 先用编译和依赖检查确认。
- 真实 E2E 的测试租户账号、权限、后端端口和可用 eDHR 归档数据需按 `docs/login-access.md` 和当前运行环境确认。

## Product Blockers

- reviewer 未批准计划前不得进入 T1。
- 缺少当前代码后端服务或 `localhost:8081` 前端时，最终 E2E BLOCKED。
- 缺少测试租户账号或运行控制台权限时，最终 E2E BLOCKED。
