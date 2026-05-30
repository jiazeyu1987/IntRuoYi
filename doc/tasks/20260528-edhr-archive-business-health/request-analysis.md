# eDHR 归档业务健康采集任务请求分析

## 基本信息

- task_id: `20260528-edhr-archive-business-health`
- workspace: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\ruoyi-vue-pro`
- planner role: 只写新任务文档，不修改生产代码、测试代码或 E2E 代码。
- 本轮写入范围: `doc/tasks/20260528-edhr-archive-business-health/*`
- 当前状态: planning revision ready for reviewer re-check。

## 用户目标

为 eDHR 归档新增 runtime-control business health collector，至少暴露健康项 `edhr-archive-integrity`。该健康项必须通过现有 `GET /infra/runtime-control/business-health` 后端接口，以及前端运行控制台真实用户路径 `/infra/monitors/runtime-control` 可见。

采集器必须只读 DB，检查 eDHR SEALED 归档、归档事件和 `metadata_json.storageRetention` 的完整性，暴露失败归档，以及 storageRetention metadata 缺失或不一致的问题。

## 已确认上下文

- 前置任务 `doc/tasks/20260528-edhr-storage-retention-gate/task-state.json` 当前为 `blocked`。
- 前置任务的 `test-report.md` 记录本地代码门禁 PASS，但真实 S3 verifier 和 Playwright 真实用户 E2E 因缺少 `EDHR_S3_*` 环境与凭证仍 BLOCKED。
- 当前后端 worktree 存在前置 storage-retention 未提交改动，包括 `FileService`、`FileClient`、`S3FileClient`、`StorageRetentionEvidence`、`StorageRetentionPolicy`、MES 归档服务、相关测试、脚本和 verifier。
- 本任务文档必须明确后续提交和暂存只包含本任务改动，不能混入前置 storage-retention 未提交文件。

## 现有代码证据

- 运行控制台后端已有 `RuntimeOpsBusinessHealthCollector` SPI。
- `RuntimeOpsBusinessHealthServiceImpl` 会聚合内置健康项和 Spring 注入的 collectors，并将 collector 异常转为 `business-health-collector-failed` BLOCKED 项。
- `RuntimeControlController` 已暴露 `GET /infra/runtime-control/business-health`，实际前端请求经 `/admin-api/infra/runtime-control/business-health` 代理。
- 前端 `src/views/infra/runtime-control/index.vue` 已调用 `getRuntimeControlBusinessHealth()`，并通过 `OpsBusinessHealthPanel.vue` 表格渲染健康项。
- MES 已有归档表对象 `MesProBatchRecordExecutionArchiveDO` 和归档事件表对象 `MesProBatchRecordExecutionArchiveEventDO`，事件表包含 `metadataJson` 字段。
- 当前未提交 storage-retention 实现中，MES 归档事件 metadata 使用 `storageRetention` 键记录 `fileId`、`bucket`、`path`、`key`、`objectVersionId`、`retentionMode`、`retainUntil`、`legalHoldStatus`、`verifiedAt`、`sha256` 等字段；当前已知写入来源是 `GENERATE_SUCCESS.metadataJson`。
- 当前实际归档实现中，`ARCHIVE_SEAL` 事件用于证明 seal event 存在，`ARCHIVE_SEAL.metadataJson` 可以为 null；本任务不得要求 `ARCHIVE_SEAL.metadataJson.storageRetention`。
- Reviewer 返修口径: seal evidence 与 storage evidence 是两类独立证据。SEALED 归档必须有 `ARCHIVE_SEAL` 事件；`storageRetention` 必须来自同一归档最新或对应的 append-only metadata 事件，当前已知来源是 `GENERATE_SUCCESS.metadataJson`。

## 长期方案评估

推荐方案是把 eDHR 归档业务健康采集实现为稳定的 runtime-control collector，但归档数据读取逻辑归属 MES 边界，避免在 infra 模块直接依赖 MES 表结构造成反向依赖。实现前必须由 T1 RED contract 明确最终落点：

- 优先在 `yudao-module-mes` 中实现 `RuntimeOpsBusinessHealthCollector`，由 Spring 注入到 infra 的聚合服务。
- 如果实际 Maven 依赖不允许 MES 直接引用该 SPI，必须先由 reviewer 确认可持续的模块边界方案，不能临时把 MES 表查询硬塞进 infra。
- 采集器只能读取 `mes_pro_batch_record_execution_archive` 与 `mes_pro_batch_record_execution_archive_event`，不能调用文件存储、S3、下载、上传、修复或生成归档逻辑。

## 强约束

- BDD + strict TDD: 先写 BDD 场景和 RED 测试，再实现，再回归。
- Subagent-driven: backend worker、frontend/E2E worker、independent verifier 分工执行，主 reviewer 放行每个阶段。
- No fallback/mock/silent skip: 缺 mapper、缺 DB、查询失败、真实 E2E 环境不可用时必须 BLOCKED 或 fail-fast。
- 只读 DB: collector 不得 insert/update/delete，不得触发归档生成、下载、文件读取、storage verifier 或修复逻辑。
- 不耦合未提交 FileService API: collector 不得 import 或调用前置任务新增的 `FileService` retention 方法、`StorageRetentionEvidence`、`StorageRetentionPolicy` 或 S3 retention client API。
- 真实 E2E: 最终 E2E 必须经 `http://localhost:8081/infra/monitors/runtime-control` 登录测试租户并观察业务健康项，API 只用于最终证据核验。
- 禁止写芋道源码租户: E2E 数据准备和验证只能使用独立测试租户；芋道源码/admin 至多用于只读复核且不能作为最终写路径证据。

## 首版范围

- 新增 `edhr-archive-integrity` 健康项。
- 检查 SEALED 归档是否存在对应 `ARCHIVE_SEAL` 事件，用于证明 seal evidence。
- 检查同一归档最新或对应的 append-only 归档事件 metadata 中是否存在 `storageRetention` 并包含必需字段；当前已知来源是 `GENERATE_SUCCESS.metadataJson`。
- 明确两类事件职责：`ARCHIVE_SEAL` 证明封存事件存在；包含 `storageRetention` 的事件证明存储证据已落库。
- 所有后续 AC、BDD、测试和实现都不得把 `storageRetention` 绑定到 `ARCHIVE_SEAL.metadataJson`。
- 检查 metadata 与归档主记录的 `fileId`、`sha256`、`archiveId`、`executionId`、归档状态等一致性。
- 检查失败归档数量并在健康项证据或原因中暴露。
- 经现有 runtime-control business health API 和前端运行控制台表格展示。

## 非目标

- 不实现归档修复、自动补 metadata、自动重跑归档、自动清理失败归档。
- 不读取对象存储内容，不验证真实 S3 Object Lock。真实存储 verifier 属于前置 storage-retention 任务，当前任务只检查 DB 中已记录的归档业务证据。
- 不依赖或提交前置 storage-retention 未提交 FileService API。
- 不新增 schema，除非 T1 证明现有表无法支持只读健康采集并由 reviewer 批准单独 schema 任务。

## 前置条件与阻塞策略

- 如果 reviewer 未批准 dev-plan，T1 不得开始写测试。
- 如果本地 `localhost:8081` 前端或当前代码后端服务不可用，最终 E2E 必须记录 BLOCKED，不能用 API-only 替代。
- 如果无法取得测试租户账号或真实运行控制台权限，E2E 必须 BLOCKED。
- 如果当前 worktree 的前置 storage-retention 未提交文件与本任务实现文件发生冲突，必须停止并报告，不能顺手暂存或提交无关改动。
