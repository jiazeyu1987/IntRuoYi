# Bug Regression Evidence

## Bug Summary

展厅发布组装路径在 hall/product 物料异常时会记录日志并跳过异常内容，可能导致 release 发布成功但前台缺少最新展厅或映射产品。后端目标测试同时缺少租户上下文，导致 narration/release publisher 验证被 `TenantContextHolder 不存在租户编号！` 阻塞。

## Expected Behavior

- 发布组装遇到已映射 hall/product 的必需物料缺失或读取失败时必须 fail fast，并暴露明确异常。
- 后端单元/集成测试直接调用多租户 service 时必须显式设置测试租户上下文，并在测试后清理。

## Reproduction

- `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleasePublisherServiceTest#shouldFailFastWhenMappedProductNarrationIsMissing" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- RED 结果：新增测试期望缺少英文讲解的映射产品阻断发布，但旧实现没有抛异常；日志显示 `SHOWROOM_RELEASE_SKIP_PRODUCT ... P-104 ... live product EN narration not found`。

## Root Cause

- `ShowroomReleaseAssembler` 在 hall 没有映射、hall 预览物料读取失败、产品解析失败或映射产品无可发布内容时使用 `continue` 跳过，导致 release 可以在缺少目标内容时继续发布。
- `ShowroomPersistentNarrationServiceTest` 与 `AbstractShowroomReleaseDbTest` 直接调用多租户 service，但没有设置 `TenantContextHolder`，导致 mapper 调用 `getRequiredTenantId()` 时失败。
- 部分历史测试名称和断言仍要求跳过坏产品继续发布，和最新展厅目标及 no-fallback 规则冲突。

## Regression Test

- 新增 `ShowroomReleasePublisherServiceTest#shouldFailFastWhenMappedProductNarrationIsMissing`。
- 更新 `ShowroomReleaseAdminPublishIntegrationTest#publishReleaseShouldFailFastWhenMappedProductHasNoLiveRevision`。
- 更新 `ShowroomVersionCenterServiceTest#republishShouldFailFastWhenAnotherMappedLiveSourceIsBroken`。
- 为 `ShowroomPersistentNarrationServiceTest` 与 `AbstractShowroomReleaseDbTest` 增加测试租户上下文生命周期。

## RED Evidence

RED: `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleasePublisherServiceTest#shouldFailFastWhenMappedProductNarrationIsMissing" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, expected `IllegalStateException` but nothing was thrown.

RED: 审查前目标后端验证 -> FAIL, 同一模块目标集合 18 tests / 8 errors，失败原因为 `TenantContextHolder 不存在租户编号！`。

## GREEN Evidence

GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleasePublisherServiceTest#shouldFailFastWhenMappedProductNarrationIsMissing" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 1 test.

GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomProductContentTest,ShowroomCompanyContentTest,ShowroomHallContentTest,ShowroomVersionBundleServiceTest,ShowroomReleasePublisherServiceTest,ShowroomProductCoverImageServiceTest,ShowroomPersistentNarrationServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 19 tests.

GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomRelease*Test,ShowroomVersionCenter*Test,ShowroomPublicReleaseScopeContractTest,ShowroomReleaseAdminPublishIntegrationTest,ShowroomReleaseAutoPublishSchedulerTest,ShowroomVersionCenterControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 59 tests.

GREEN: `git diff --check` -> PASS.

## Verification

- 目标回归、release/版本中心宽回归和 whitespace 检查均已通过。

## Risk And Scope

- 影响范围限定为展厅 release 发布组装、release publisher 相关测试、narration persistence 测试租户上下文。

## Blockers

- 无已知外部阻塞。
