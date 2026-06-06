# Backend API Evidence：发布展柜产品矩形布局

## Scope

- 后端服务范围：showroom 手动发布包组装与 Website index 输出契约。

## Contract

- 展柜产品发布条目必须包含 `layoutX`、`layoutY`、`layoutWidth`、`layoutHeight`。
- 缺失或非法布局必须 fail fast，不得生成默认网格。

## Evidence

- BDD: 手动发布携带展柜矩形布局 -> Given 展柜产品已保存合法矩形布局 / When 用户执行手动发布展厅 / Then 发布输出中的对应产品包含 `layoutX/layoutY/layoutWidth/layoutHeight`。
- BDD: 发布阶段拒绝非法布局 -> Given 展柜产品布局字段缺失、非数字或宽高无效 / When 后端组装 Website 发布包 / Then 发布失败并指出非法布局，不得输出默认布局。
- RED: `mvn -pl yudao-module-showroom -Dtest=ShowroomReleaseWebsiteIndexAssemblyTest test` -> FAIL，旧发布包不携带布局且缺失布局未阻断发布。
- GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseWebsiteIndexAssemblyTest,ShowroomReleasePublisherServiceTest,ShowroomReleaseDocumentApiTest" test` -> PASS，13 tests passed。

## Validation

- Auth/permissions：未改变发布接口权限；本次改动在发布服务组装和 Website 输出契约内。
- Required config/services：沿用现有 `siteKey/stage` 发布作用域与已发布素材 fixture。
- Migrations：无数据库迁移。
- Observability：沿用发布阶段异常链，非法布局通过 `SHOWROOM_RELEASE_HALL_BLOCKED` 暴露。

## Verification

- `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseWebsiteIndexAssemblyTest,ShowroomReleasePublisherServiceTest,ShowroomReleaseDocumentApiTest" test` -> PASS。
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc\tasks\20260606-showroom-publish-hall-layout\backend-api-evidence.md` -> PASS。

## Blockers

- 无阻塞。未执行管理端真实点击发布；本次后端行为由真实发布服务测试覆盖。

## Error Behavior

- `showroom_hall_product` 任一布局字段缺失、越界、宽高非正、重叠或不能覆盖完整画布时，发布阶段抛出 `SHOWROOM_RELEASE_HALL_BLOCKED`，不生成默认布局。

## Changed Contract

- Website index 与 legacy projection 的每个产品条目新增 `layoutX`、`layoutY`、`layoutWidth`、`layoutHeight`。
