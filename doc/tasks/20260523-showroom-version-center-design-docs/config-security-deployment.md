# Config, Security, Deployment

## Purpose and Scope

定义版本中心在配置、权限、安全、部署和观测上的要求，确保“查看历史 / 一键 republish / 立即刷新 current release”在不引入 fallback 的前提下稳定上线。

## Evidence Reviewed

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\framework\security\config\SecurityConfiguration.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\controller\admin\ShowroomAdminController.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\controller\ShowroomApiRuntime.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomReleaseAssembler.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomReleasePublisherService.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomReleaseRegistryService.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomLegacyWebsiteConfigProjector.java`

## Configuration

- 不新增外部服务依赖
- 复用现有 showroom release 配置
  - `SHOWROOM_RELEASE_STORAGE_ROOT`
  - release current pointer / manifest / asset 相关配置
- 前端只新增隐藏后台路由，不新增环境变量
- 版本中心不允许通过前端配置开关绕过历史快照或 release 健康检查

## Permissions

- history/detail 查看权限
  - 公司：沿用现有公司页后台登录权限
  - 产品：沿用现有产品 visible scope
- republish 权限
  - 只允许现有最终发布角色执行
  - 与现有 `showroom_publicity` / `super admin` 对齐
- 无权限时行为
  - `history/detail` 可以返回
  - `republish` 必须返回 `SHOWROOM_VERSION_REPUBLISH_FORBIDDEN`

## Security Controls

- 所有版本中心接口保持后台鉴权，不开放匿名访问
- `republish` 必须再次校验
  - `targetType`
  - `targetId`
  - `sourceRevisionId`
  - 历史 bundle 完整性
  - 公司历史快照完整性
  - preview asset linkage 完整性
  - 当前用户角色
- 不允许客户端传任意 narration version id / preview asset version id
  - 服务端必须完全基于 bundle 与历史 snapshot 解析历史媒体
- 不允许客户端直接切 current release
  - release 切换只能经过 `ShowroomReleasePublisherService`

## Global Release Blocker Policy

- republish 对用户表现为“一步到位发布”
- 但真实实现里最终会调用 `ShowroomReleasePublisherService.publishRelease`
- `publishRelease` 会重新解析全量 live source snapshot，而不是只重建当前 target
- 因此以下无关 live source 问题都可能阻断 republish
  - 其他产品 live narration 缺失或 source revision mismatch
  - 其他产品 live preview asset 缺失或 source revision mismatch
  - hall 映射缺失
  - company preview asset 缺失
  - release self verify / legacy projection 校验失败
- 版本中心必须把这类失败归类为 `GLOBAL_RELEASE` scope blocker
- 不允许因为“本次重发目标本身健康”就跳过全局检查

## Deployment

- 上线顺序固定
  1. 发布 schema 变更：新增 `showroom_version_bundle`，扩展 `showroom_company_revision`
  2. 执行历史数据 backfill
  3. 执行 backfill 校验
  4. 执行 current release 健康校验
  5. 部署后端版本中心接口
  6. 部署前端版本中心页面和入口
  7. 执行后台与前台联合验证
- 阻断条件
  - 缺 bundle 的已发布 revision
  - pre-migration 公司历史缺 authoritative snapshot
  - 公司或产品 preview asset linkage 不可证明
  - active release 当前全局 source 不健康
- 不允许跳过 backfill 或跳过 current release 健康校验直接开放 UI

## Observability

- 新增结构化日志
  - `SHOWROOM_VERSION_CENTER_HISTORY`
  - `SHOWROOM_VERSION_CENTER_DETAIL`
  - `SHOWROOM_VERSION_CENTER_REPUBLISH`
  - `SHOWROOM_VERSION_CENTER_BLOCKER`
- 日志字段至少包含
  - `targetType`
  - `targetId`
  - `sourceRevisionId`
  - `selectedRevisionId`
  - `currentContentRevisionId`
  - `currentPublicRevisionId`
  - `releaseId`
  - `operatorUserId`
  - `durationMs`
  - `blockerScope`
  - `blockerCode`
- 指标建议
  - `version_center_history_fail_count`
  - `version_center_detail_fail_count`
  - `version_center_republish_success_count`
  - `version_center_republish_fail_count`
  - `version_center_republish_global_blocked_count`
  - `version_center_republish_duration_ms`

## Implementation Handoff Constraints

- 下一阶段实现必须按 `BDD + Strict TDD + Subagent-Driven Development` 执行
- 推荐子任务切分
  - `schema/backfill`
    - 新表与扩字段
    - 历史 bundle 回填
    - 公司 authoritative snapshot 阻断校验
  - `backend APIs/services`
    - history/detail/republish controller
    - bundle/service/assembler
    - global release blocker 与错误模型
  - `frontend workbench`
    - 静态隐藏路由
    - VersionCenterPage 三栏工作台
    - history/detail/republish UI 与 blocker 展示
- 每个子任务都必须在 `doc/tasks/<task-id>/execution-log.md` 记录证据
  - `BDD: <scenario name> -> Given/When/Then`
  - `RED: <command> -> FAIL, <expected reason>`
  - `GREEN: <command> -> PASS`
  - `REGRESSION: <command> -> PASS`
- 缺少真实历史快照、真实 preview linkage、真实 release 健康条件时必须 fail fast，不得 mock 成功

## Open Questions

- 无

## Design Blockers

- 无
