# 执行日志：20260605-smart-release-phase1-manifest-intake-plan

BDD: Manifest v1 缺失字段报告失败 -> Given 一个发布包带有 Manifest v1 但缺少 `packageId` / When 运行 validator / Then validator 输出 failed，并指出缺失字段，不影响 legacy 发布执行。

BDD: 包内文件未声明报告失败 -> Given 发布包存在 manifest 未声明文件 / When 运行 validator / Then validator 输出 failed，并列出未声明文件。

BDD: smart-release 缺 baseline 报告失败 -> Given packageType 为 `smart-release` 且没有 `baselineManifestId` / When 运行 validator / Then validator 输出 failed。

BDD: 本地 schema 手工变化被报告 -> Given 本地 MySQL 新增字段但没有绑定 migration / When 运行 release-intake report-only / Then `schema-change-report.json` 包含该字段 drift，并在 `intake-result.json` 标记 warning/blocker candidate，但不阻断当前 build-release。

BDD: 必要数据变化进入分类报告 -> Given 第一批 registry 覆盖菜单/权限/字典/配置 / When 本地对应数据变化 / Then `data-change-manifest.json` 按 registry 输出 required-data 变化。

BDD: 未归类数据变化不进入发布包 -> Given 本地业务表变化没有 registry / When 运行 release-intake report-only / Then 变化进入 `unclassified-local-change`，不进入 required-data。

BDD: 新增文件引用进入资源引用报告 -> Given 本地数据引用新增 MinIO object / When 运行 release-intake report-only / Then `resource-reference-manifest.json` 记录 file config、bucket、object key、domain 和资源准备状态。

GREEN: Phase 1 开发包文档落盘 -> PASS，已新增 task、PRD、development-plan、test-plan、task-state、manifest-v1-contract、release-intake-report-only-spec。

GREEN: roadmap-node-dev-plan validator -> PASS，`python C:\Users\BJB110\.codex\skills\roadmap-node-dev-plan\scripts\validate_node_dev_plan.py --task-dir D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260605-smart-release-phase1-manifest-intake-plan`。

GREEN: task-closeout-cleanup preview -> PASS，无阻塞；预览建议删除 PRD、开发计划、测试计划、契约和 task-state，但这些是本任务正式交付物，本次保留不删除。
