# Backend API Evidence: 产品预览图统一使用封面

## Scope

- 服务范围：展厅后端发布组装、前台展示配置、版本中心 bundle、产品封面批任务。
- 触达类：`ShowroomReleaseAssembler`、`ShowroomApiRuntime`、`ShowroomVersionBundleService`、`ShowroomVersionCenterService`、`ShowroomProductCoverBatchTaskService`。
- 非范围：数据库结构、历史 PRODUCT preview asset 数据清理、前端文案。

## Contract

- 产品前台 `previewImageUrl` 的数据契约统一为产品修订字段 `cover_image`。
- 产品缺少 `cover_image` 时发布包生成、网站配置和产品展示必须失败并暴露明确错误，不再读取 PRODUCT preview asset 作为替代。
- 新建或重建 PRODUCT 版本 bundle 时 `releasePreviewAssetVersionId` 允许为空，版本可读性依赖产品修订 `cover_image` 和双语讲解。
- COMPANY/HALL 等非产品对象继续使用独立 preview asset，契约不变。

## Validation

- 缺产品封面：抛出 `SHOWROOM_REQUIRED_FIELD_MISSING: product cover_image is required...` 或版本中心 `SHOWROOM_VERSION_CENTER_NOT_READY: product cover_image is required`。
- 缺产品 preview asset：不再作为 PRODUCT 发布、展示、bundle 构建失败条件。
- 缺双语讲解：仍按既有版本中心规则失败，不新增降级。
- 权限、租户、数据库 schema、接口路由均未修改。

## BDD Scenarios

BDD: 产品前台预览图直接使用封面 -> Given 已发布产品存在 `cover_image` / When 发布展厅前台配置 / Then 产品卡片和详情的 `previewImageUrl` 来自该封面。

BDD: 产品缺封面不得使用 preview asset 兜底 -> Given 已发布产品没有 `cover_image` 但存在 PRODUCT preview asset / When 发布展厅前台配置 / Then 发布失败并提示产品 `cover_image` 缺失。

BDD: 产品版本中心不要求单独 preview asset -> Given 已发布产品有封面和双语讲解 / When 创建产品版本 bundle / Then bundle 可创建且 `releasePreviewAssetVersionId` 为空。

## RED

RED:

- `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleasePublisherServiceTest,ShowroomVersionCenterServiceTest" test`
- 结果：FAIL。预期失败原因是旧逻辑允许产品缺封面但有 preview asset 时发布成功，并且产品 bundle 仍写入 PRODUCT preview asset version。

## GREEN

GREEN:

- `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleasePublisherServiceTest,ShowroomVersionCenterServiceTest" test` -> PASS, 12 tests。
- `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseSourceSnapshotSelectionTest,ShowroomProductCoverBatchTaskServiceTest" test` -> PASS, 10 tests。
- `mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest" test` -> PASS, 68 tests。
- `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleasePublisherServiceTest,ShowroomVersionCenterServiceTest,ShowroomReleaseSourceSnapshotSelectionTest,ShowroomProductCoverBatchTaskServiceTest,ShowroomReleaseAdminPublishIntegrationTest" test` -> PASS, 27 tests。

## Verification

- 目标回归覆盖发布包生成、运行时网站配置、展示卡片、版本中心 republish/bundle、封面批任务。
- 额外执行 `mvn -pl yudao-module-showroom test`，结果 FAIL：218 tests run, 19 errors。失败原因集中在非本任务前置问题：精简 Spring 测试缺少 `ShowroomImagePromptVersionService` 或 `ShowroomVersionBundleService` Bean；backfill 合约测试从模块工作目录读取 `sql/showroom/20260523_showroom_version_center_backfill.sql` 失败。

## Observability

- 保留既有发布跳过、版本中心 blocker 日志。
- 产品缺封面改为 fail-fast 错误，不记录为静默跳过。

## Blockers

- 前端文案调整被 `yudao-ui-admin-vue3/doc/tasks/20260525-showroom-company-editable-fields` 未完成任务阻塞，本次未触碰前端。
- 全模块测试存在非本任务阻塞，需独立修复测试夹具 Bean 导入与 backfill SQL 工作目录问题。
