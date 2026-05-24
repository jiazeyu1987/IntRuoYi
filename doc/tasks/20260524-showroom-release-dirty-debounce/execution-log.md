# 执行日志：展厅 release 脏标记与防抖合并发布

BDD: 发布内容变更只标记 release 为脏 -> Given 产品或公司内容已成功发布到 current revision / When 发布入口完成业务发布 / Then 系统只记录 showroom release 为 dirty 并刷新最后变更时间，不立即重建全局 release

BDD: 无脏变更时 scheduler 不得重建 release -> Given 当前没有任何待同步的 showroom 脏变更 / When 后台定时任务执行检查 / Then 系统必须直接跳过，不得生成新 release、切换 pointer 或写入无意义快照

BDD: 防抖窗口内的多次发布应合并为一次全局 release -> Given 同一防抖窗口内连续有多个产品发布成功 / When scheduler 在窗口结束后执行 / Then 系统只应生成并切换一次新的 current release，吸收窗口内所有最新 live 内容

BDD: 未到防抖窗口时 scheduler 不得提前切换 current release -> Given showroom 已标记 dirty 但距离最后一次变更尚未超过防抖窗口 / When 后台定时任务执行检查 / Then 系统必须保持当前 release pointer 不变，并保留 dirty 状态等待下一轮

INVESTIGATION: 2026-05-24 -> 已确认当前 Website 自动识别的是 `/showroom/release/current` 返回的 `releaseId`，不是单产品 current revision。
INVESTIGATION: 2026-05-24 -> 已确认匿名 `GET /showroom/display/website-config` 依赖 current release pointer 对应的 legacy projection。
INVESTIGATION: 2026-05-24 -> 已确认现有 `ShowroomReleasePublisherService.publishRelease(...)` 会立即 resolve snapshot、materialize release、persist release 并切 current pointer，适合保留为“真正发布动作”。
INVESTIGATION: 2026-05-24 -> 已确认现有 showroom 定时任务与后台状态持久化模式可复用 `ConfigService + @Scheduled + TenantUtils` 实现。
RED: `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseAutoPublishServiceTest,ShowroomPersistentContentServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，新增 `ShowroomReleaseAutoPublishServiceTest` / `ShowroomPersistentContentServiceTest` 初始阶段无法编译，直接暴露缺少自动发布状态服务与内容发布后标脏接线。
GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseAutoPublishServiceTest,ShowroomPersistentContentServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，已验证 dirty 状态、防抖合并、立即发布清脏，以及产品发布后触发 `markDirty("PRODUCT_REVISION_PUBLISHED", operatorId)`。
GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleasePublisherServiceTest,ShowroomVersionCenterServiceTest,ShowroomReleaseAdminPublishIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，现有手工 release、release 组装与 version center 重发链路未被破坏。
GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest#productCoverImageShouldGenerateAndUploadAiCoverForApprovedProduct+batchGenerateProductNarrationAudioShouldProcessPublishedProductsAndExposeAutoCheckState+batchGenerateProductCoverImageShouldCreatePublishedRevisionAndSummarizeSkippedProducts" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，产品封面生成、批量语音自动补齐、批量封面续跑摘要等相邻 runtime 行为回归通过。
GREEN: `mvn -pl yudao-server -am -DskipTests package` -> PASS，自动发布改动已成功联编进 `yudao-server.jar`。
