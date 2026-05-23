# Config, Security, Deployment

## Purpose and Scope

定义版本中心在配置、权限、安全、部署和观测上的要求，确保“查看历史 / 重发历史版本 / 一步到位发布前台”在不引入 fallback 的前提下稳定上线。

## Evidence Reviewed

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\framework\security\config\SecurityConfiguration.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomReleasePublisherService.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomLegacyWebsiteConfigProjector.java`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\api\showroom-admin\index.ts`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\api\showroom-frontstage\index.ts`

## Configuration

- 不新增外部服务依赖
- 复用现有 showrom release 配置：
  - `SHOWROOM_RELEASE_STORAGE_ROOT`
  - release current pointer / manifest / asset 相关配置
- 前端新增隐藏后台路由，不新增环境变量
- 若实现人需要前端路由常量，直接定义在 `showroom.ts`，不新增运行时配置开关

## Secrets

- 不新增 secret
- 版本中心重发只复用现有后台登录态和现有发布链路，不持有单独前台发布凭证

## Permissions

- 历史查看权限：
  - 公司：沿用现有进入公司管理页的登录权限
  - 产品：沿用现有 product visible scope
- 重发权限：
  - 只允许现有最终发布角色执行
  - 推荐与现有 `showroom_publicity` / `super admin` 绑定
- 无权限时行为：
  - `history/detail` 允许返回
  - `republish` 直接返回 `SHOWROOM_VERSION_REPUBLISH_FORBIDDEN`

## Security Controls

- 所有版本中心接口保持管理后台鉴权，不开放匿名访问
- `republish` 必须再次校验：
  - `targetType`
  - `targetId`
  - `sourceRevisionId`
  - bundle 完整性
  - 当前用户角色
- 不允许客户端传入任意媒体 version id；服务端必须完全基于 bundle 解析历史媒体
- 不允许“前端直接切 current release”；release 切换只能经服务端 `ShowroomReleasePublisherService`

## Deployment

- 上线顺序：
  1. 发布 schema 变更：新增 `showroom_version_bundle`，扩展 `showroom_company_revision`
  2. 执行历史数据 backfill SQL
  3. 执行 backfill 校验 SQL，确认不存在缺 bundle 的已发布 revision
  4. 部署后端版本中心接口
  5. 部署前端版本中心页面和入口
  6. 执行后台与前台联合验证
- 不允许跳过 backfill 就直接开放版本中心 UI
- 若 backfill 校验发现缺媒体历史 revision：
  - 阻断上线
  - 先补齐对应媒体，再重新执行 backfill

## Observability

- 新增结构化日志：
  - `SHOWROOM_VERSION_CENTER_HISTORY`
  - `SHOWROOM_VERSION_CENTER_DETAIL`
  - `SHOWROOM_VERSION_CENTER_REPUBLISH`
  - `SHOWROOM_VERSION_CENTER_BLOCKER`
- 日志字段至少包含：
  - `targetType`
  - `targetId`
  - `sourceRevisionId`
  - `newRevisionId`
  - `releaseId`
  - `operatorUserId`
  - `durationMs`
- 指标建议：
  - `version_center_history_fail_count`
  - `version_center_detail_fail_count`
  - `version_center_republish_success_count`
  - `version_center_republish_fail_count`
  - `version_center_republish_duration_ms`
- 版本重发成功后，必须在后台日志中同时记录：
  - 新 revision
  - 新 bundle
  - 新 releaseId

## Open Questions

- 无

## Design Blockers

- 无
