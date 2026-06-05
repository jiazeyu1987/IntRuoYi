# 放行审查报告：Smart Release 长期方案

## Objective

验证子 agent 重新设计的长期发布方案是否可以作为后续实施基线，并按用户要求确认三项放行条件：

- 根据文档实现后，能支撑更快打包，且构建/部署不会因表结构、必要数据、资源数据、大文件/多文件变化在中途频繁失败。
- 文档采用 BDD + TDD + Subagent Driven 的形式组织。
- 逻辑自洽，接口清晰，没有明显副作用或隐藏 fallback。

## Verdict

PASS，允许作为后续长期 Smart Release 实施基线。

放行范围仅限“设计与实施计划放行”，不代表当前系统已经具备这些能力。当前 `publish-int-ruoyi.ps1` 仍包含 legacy 全库 dump、数据库 reset、MinIO mirror 等 v0 行为；这些行为在新方案中被明确标为 legacy/迁移对象，不能作为 v1 Smart Release 成功条件。

## Requirement Checklist

| 检查项 | 结论 | 证据 |
|---|---|---|
| 更快打包 | PASS | `prd.md` AC-01 到 AC-04；`dev-plan.md` SR-D03；`test-plan.md` TC-SR-03 到 TC-SR-05。 |
| 构建发布包行为 | PASS | `prd.md` FR-01 到 FR-04；`dev-plan.md` SR-D01、SR-D02、SR-D03；`test-plan.md` TC-SR-01 到 TC-SR-05。 |
| 部署发布包行为 | PASS | `prd.md` FR-08 到 FR-10；`dev-plan.md` SR-D06、SR-D07、SR-D08；`test-plan.md` TC-SR-11 到 TC-SR-15。 |
| 数据库表结构变化 | PASS | `prd.md` FR-05；`subagent-data-resource-strategy.md` 第 3 节；`test-plan.md` TC-SR-06。 |
| 必要数据变化 | PASS | `prd.md` FR-06；`subagent-data-resource-strategy.md` 第 4 节；`test-plan.md` TC-SR-07。 |
| 大文件/多文件资源变化 | PASS | `prd.md` FR-07；`subagent-data-resource-strategy.md` 第 5 到 6 节；`test-plan.md` TC-SR-08 到 TC-SR-10。 |
| 备份/恢复和 rollback | PASS | `prd.md` FR-10；`dev-plan.md` SR-D08；`test-plan.md` TC-SR-14。 |
| 目标环境不写死 IP | PASS | `prd.md` AC-17、AC-18；自动检查未发现测试服、正式服、备份服具体目标 IP。 |
| BDD + TDD + Subagent Driven | PASS | `execution-log.md` 记录 BDD；`test-plan.md` 包含 RED/GREEN/REGRESSION 证据模板；`dev-plan.md` SR-D11；`prd.md` AC-27 到 AC-30。 |
| 接口清晰 | PASS | `subagent-build-deploy-strategy.md` 定义 build-release、package-builder、artifact-cache、deploy-precheck、manifest-executor、post-verify 接口；`subagent-data-resource-strategy.md` 定义 SchemaMigration、RequiredData、ResourceReference、ResourceIndex、ResourceSnapshot、ResourceDelta。 |
| 无隐藏副作用 | PASS | 方案禁止 cache miss 自动 full-release、自动 URL 改写、全库覆盖、全桶 mirror、mock success、静默降级；这些禁止项映射到 AC-30 和 TC-SR-17。 |

## Automated Review Evidence

命令：

```powershell
python -X utf8 <inline validation script>
```

结果：

```text
VALIDATION_ERRORS 0
```

覆盖：

- 必需文件存在：`request-analysis.md`、`prd.md`、`dev-plan.md`、`test-plan.md`、`task-state.json`、`execution-log.md`、`test-report.md`。
- `request-analysis.md` 必需章节齐全。
- `prd.md` 必需章节齐全，AC-01 到 AC-30 全部存在。
- `dev-plan.md` SR-D01 到 SR-D11 全部包含 `task_id`、`title`、`objective`、`dependency_ids`、`affected_paths`、`write_scope`、`acceptance_ids`、`validation_steps`、`done_definition`。
- `test-plan.md` TC-SR-01 到 TC-SR-17 全部包含 `test_case_id`、`mapped_task_ids`、`mapped_acceptance_ids`、`environment or setup`、`steps`、`expected_result`、`evidence`。
- `test-plan.md` 覆盖 AC-01 到 AC-30。
- 任务包未出现正式服、测试服、备份服具体目标 IP。

## Side Effect Review

方案本身只修改文档，不改生产代码、不改发布脚本、不操作数据库、不操作 MinIO/NAS、不操作服务器，因此当前任务没有运行时副作用。

后续实现的副作用控制已写入设计：

- v1 `smart-release` cache miss 必须失败，不自动全量构建。
- schema/data/resource 缺少契约或证明时必须 fail fast，不通过全库覆盖或全桶同步掩盖。
- deploy-precheck 必须在任何远程写操作前完成。
- manifest-executor 必须绑定 passed precheck，不允许脚本自行决定数据和资源范围。
- post-verify 失败时状态为 `deployed_not_verified`，不得 mark-tested 或 promote。

## Remaining Blockers Before Implementation

以下不是当前设计放行阻塞，但会阻塞后续生产实现：

- artifact cache 的介质、权限、不可变写入、保留策略未定。
- target config 的 schema、存储、权限和 Runtime Control 管理入口未落地。
- schema migration 工具或自定义 history 表方案未定。
- 第一批 data ownership registry 需要业务确认。
- resource-index 首次建立、resource-delta 执行位置、proof 文件格式和恢复演练证据未落地。
- 现有 v0 with-data 全库 dump/MinIO mirror 必须按 SR-D10 迁移，不能直接宣称为 v1 能力。

## Final Gate

主 agent 放行结论：PASS。

下一步应从 `dev-plan.md` 的 SR-D01 开始实施 Manifest v1/schema/package validation 契约；不得跳过 SR-D01 直接实现缓存、数据库迁移、资源 delta 或 executor 接管。
