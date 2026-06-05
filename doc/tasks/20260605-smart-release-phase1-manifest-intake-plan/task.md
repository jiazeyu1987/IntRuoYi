# 任务：Smart Release Phase 1 实施任务包

## Goal

实现前的开发任务包目标：`Manifest v1 校验器 + release-intake report-only`。

## 任务目标

把长期 Smart Release 架构的第一阶段拆成可执行开发任务包：实现 `Manifest v1 校验器 + release-intake report-only`。本阶段只建立发布契约、只读差异报告和测试门禁，不改变当前 `build-release/deploy-release` 的实际执行路径。

## Scope

本阶段范围为发布契约校验和只读差异报告，不改变当前发布执行路径。

## 范围

- 定义 Manifest v1 精确契约和 validator 行为。
- 定义 `release-intake report-only` 输入、输出、错误码和报告文件。
- 定义 MySQL schema fingerprint 采集字段。
- 定义第一批 data ownership registry 范围。
- 定义第一版 resource reference manifest 字段。
- 定义测试计划、验收命令和任务状态。

## 非范围

- 不实现 artifact cache。
- 不实现 smart-release 真实缓存复用。
- 不阻断当前 build-release。
- 不执行数据库 schema/data migration。
- 不搬运 MinIO 大文件。
- 不改 Runtime Control UI，只定义第一阶段展示需求。
- 不修改发布脚本、后端代码、数据库或远程服务器。

## 设计约束检查

- `是否引入 fallback/降级/吞异常`：否；Phase 1 是 report-only，不改变执行路径，也不允许把 validator/intake 失败伪装为通过。
- `是否从根因和长期维护角度解决`：是；先建立 manifest 和 intake 契约，为后续 blocking 和 smart-release 缓存复用打基础。
- `是否存在临时补丁或绕过`：否；本任务只输出开发包文档，不做临时脚本补丁。

## BDD 场景

- BDD: Manifest v1 缺失字段报告失败 -> Given 一个发布包带有 Manifest v1 但缺少 `packageId` / When 运行 validator / Then validator 输出 failed，并指出缺失字段，不影响 legacy 发布执行。
- BDD: 包内文件未声明报告失败 -> Given 发布包存在 manifest 未声明文件 / When 运行 validator / Then validator 输出 failed，并列出未声明文件。
- BDD: smart-release 缺 baseline 报告失败 -> Given packageType 为 `smart-release` 且没有 `baselineManifestId` / When 运行 validator / Then validator 输出 failed。
- BDD: 本地 schema 手工变化被报告 -> Given 本地 MySQL 新增字段但没有绑定 migration / When 运行 release-intake report-only / Then `schema-change-report.json` 包含该字段 drift，并在 `intake-result.json` 标记 warning/blocker candidate，但不阻断当前 build-release。
- BDD: 必要数据变化进入分类报告 -> Given 第一批 registry 覆盖菜单/权限/字典/配置 / When 本地对应数据变化 / Then `data-change-manifest.json` 按 registry 输出 required-data 变化。
- BDD: 未归类数据变化不进入发布包 -> Given 本地业务表变化没有 registry / When 运行 release-intake report-only / Then 变化进入 `unclassified-local-change`，不进入 required-data。
- BDD: 新增文件引用进入资源引用报告 -> Given 本地数据引用新增 MinIO object / When 运行 release-intake report-only / Then `resource-reference-manifest.json` 记录 file config、bucket、object key、domain 和资源准备状态。

## 里程碑

## Milestones

- [x] M1：确认 Phase 1 开发范围和非范围。
- [x] M2：定义 Manifest v1 schema 和 validator 规则。
- [x] M3：定义 release-intake report-only 契约。
- [x] M4：定义 schema fingerprint、data registry、resource reference 第一版字段。
- [x] M5：定义测试计划、验收命令和任务状态。
- [x] M6：完成文档门禁、收尾预览和提交。

## 预期验证

## Expected Verification

- `prd.md`、`development-plan.md`、`test-plan.md`、`task-state.json` 存在。
- 文档明确 Phase 1 不改变现有发布执行路径。
- 文档明确 validator/intake 的 RED/GREEN 测试。
- 文档明确后续实现首批文件、命令和错误码。

## Blockers

- 后续实现前需要确认本地只读数据库连接配置文件路径和凭据管理方式。
- 后续实现前需要确认 baseline manifest 选择规则。
- data ownership registry 首批表字段 ownership 需要逐表确认。

## 完成证据

- PRD：`prd.md`。
- 开发计划：`development-plan.md`。
- 测试计划：`test-plan.md`。
- 任务状态：`task-state.json`。
- Manifest v1 契约：`manifest-v1-contract.md`。
- Release Intake report-only 规格：`release-intake-report-only-spec.md`。
- Roadmap node dev plan 校验通过。

## 当前状态

completed

## Current Status

completed
