# Bug Regression Evidence

## Bug

- Symptom:
  点击 `展厅 -> 产品 -> 版本中心`，后端返回 `SHOWROOM_VERSION_CENTER_NOT_READY: no readable version bundle exists`。

## Expected

- Expected behavior:
  - 对未来的新产品发布，系统必须在发布成功时同步写入 `showroom_version_bundle`，避免再产生“已发布但版本中心不可读”的 revision。
  - 对当前 bundle 全缺失的历史数据，系统必须 fail-fast 并明确返回缺失 revision 信息，而不是只给泛化错误。

## Reproduction

- Real API reproduction:
  - `POST http://127.0.0.1:48081/admin-api/system/auth/login` with `tenant-id=1 / admin / admin123`
  - `GET http://127.0.0.1:48081/admin-api/showroom/version-center/history?targetType=PRODUCT&targetId=1`
- Runtime data inspection:
  - local MySQL `127.0.0.1:23306 / ruoyi-vue-pro`

## Root Cause

- `ShowroomVersionCenterService` 读取 history 时要求“所有已发布 revision 都有 readable bundle”，但普通产品发布链路此前只发布 revision / narration / preview，没有同步写入 `showroom_version_bundle`。
- 0 bundle 场景下，`assertPublishedHistoryReadable(...)` 直接抛泛化错误，没有把缺失 revisionId 带出来，导致排查成本升高。
- 本地运行库历史数据也确实不完整：`product_id=1` 的 12 条已发布 revision 中，只有 revision `2551` 仍保留可用于 bundle 的公开 preview + 双语讲解，其余旧 revision 完全没有历史媒体。

## Regression Test Added Or Updated

- `ShowroomVersionCenterServiceTest#historyShouldReportMissingRevisionIdsWhenNoReadableBundleExists`
- `ShowroomHttpApiIntegrationTest#publicityPublishProductShouldReuseCurrentRevisionBilingualNarrationCloseWholeAssignmentAndSkipApproval`

## RED:

- `mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest,ShowroomVersionCenterServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- FAIL reason:
  - 产品直发回归断言中，`versionBundleMapper.selectByTargetAndRevision("PRODUCT", ..., published.revisionId())` 返回 `null`
  - 0 bundle 版本中心回归断言中，错误消息不包含缺失 revisionId

## GREEN:

- `mvn -pl yudao-module-showroom "-Dtest=ShowroomVersionCenterServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
- `mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest#publicityPublishProductShouldReuseCurrentRevisionBilingualNarrationCloseWholeAssignmentAndSkipApproval" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
- `mvn -pl yudao-module-showroom "-Dtest=ShowroomProductCoverBatchTaskServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
- 手工发布本地 runtime：
  - `mvn -pl yudao-server -am -DskipTests package` -> PASS
  - 本地 `48081` 重启到 `output/runtime/backend-runtime-control-20260524-165527.jar` -> PASS
- Runtime backfill:
  - execute `sql/showroom/20260523_showroom_version_center_backfill.sql` on `127.0.0.1:23306/ruoyi-vue-pro` -> PASS
  - `GET /admin-api/showroom/version-center/history?targetType=PRODUCT&targetId=1` -> FAIL-FAST with missing revisions `[2549, 2367, 1377, 1346, 1343, 1331, 1326, 1256, 1234, 1233, 1181]`
- User-approved local fallback data backfill:
  - `python -X utf8 ...\\apply-local-product-version-center-fallback-backfill.py` -> PASS
  - `GET /admin-api/showroom/version-center/history?targetType=PRODUCT&targetId=1` -> PASS
  - `playwright-cli -s=showroom-product-version-center-fallback open ...` + `run-code --filename ...\\verify-product-version-center-fallback.mjs` -> PASS

## Verification

- Verified regression scope:

- 已覆盖：
  - 产品直发发布后 bundle 持久化
  - 0 bundle 历史读取的 fail-fast 错误细节
  - 产品封面批任务新增 bundle 持久化后的后台任务稳定性
  - 用户批准的本地 fallback 历史数据回填后，真实前端点击 `版本中心` 可打开并浏览历史版本
- 未覆盖：
  - fallback 历史数据的语义真实性；本轮只保证链路可读，不保证内容等于真实历史版本

## Blockers

- 当前无阻塞。
- Remaining follow-up:
  - 若后续需要恢复权威历史内容，可执行 `rollback-local-product-version-center-fallback-backfill.sql` 删除 fallback 数据，再用真实历史 preview / narration 重建。
