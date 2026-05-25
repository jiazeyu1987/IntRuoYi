# Backend API Delivery Evidence

## Scope

本任务修复展厅 release 发布链路中的资产注册一致性问题，涉及 `ShowroomReleaseRegistryService` 和 `ShowroomReleaseTombstoneMapper`。公开读取接口保持不变：`GET /showroom/assets/{assetId}/{contentHash}` 继续按 tombstone、资产行和 hash 规则 fail-fast。

## Contract

- 发布新 release 时，若同一 `assetId + contentHash` 被当前 release 引用，资产 registry 必须保证对应 asset tombstone 不再存在。
- 已 purge 且未被当前 release 重新引用的资产仍保持 `410 Gone`。
- 公开 asset API 不新增 fallback，不从其他资产、默认音频或 mock 数据补齐。
- 管理发布接口仍需真实登录和 `showroom_publicity` 权限。

## Validation

验证点覆盖：

- 复用已 purge 资产时 tombstone 被清理，公开资产查询成功。
- 未复用的 purge 资产仍按 Gone 处理。
- release 发布、asset API、manifest API 回归测试通过。
- 测试服真实发布后，current manifest 中全部 `506` 个资产公开 HEAD 检查 failures `[]`。

BDD: 复用已 purge 资产必须撤销资产 tombstone -> Given release A 的资产因超出保留窗口被 purge 并写入 tombstone, When release B 再次引用相同 `assetId + contentHash` 且发布成功, Then `/showroom/assets/{assetId}/{contentHash}` 必须返回该资产内容而不是 `410 Gone`。

BDD: 未复用的 purge 资产仍保持 Gone -> Given 某资产只属于已 purge release, When 前台请求该旧资产, Then 资产接口继续返回 `410 Gone`，不得从其他资源静默补齐。

## RED:

`mvn -pl yudao-module-showroom -Dtest=ShowroomReleasePurgeServiceTest test` -> FAIL，新增测试复现复用资产仍被旧 tombstone 判 Gone。

## GREEN:

- `mvn -pl yudao-module-showroom -Dtest=ShowroomReleasePurgeServiceTest test` -> PASS。
- `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleasePublisherServiceTest,ShowroomReleaseAssetApiTest,ShowroomReleaseManifestApiTest,ShowroomReleaseManifestQueryServiceTest" test` -> PASS。

## Verification

- 发布：`D:\ProjectPackage\Int\IntRuoyi\publish-int-ruoyi-to-test.bat default` -> PASS，发布 tag `20260525_135729`。
- 真实发布：Playwright 测试租户 `aoteman` 在管理前端点击“手动发布展厅” -> release `20260525T061337Z-e03a7b68bf1a`。
- Runtime current：`GET http://172.30.30.58:8083/showroom/release/current` -> release `20260525T061337Z-e03a7b68bf1a`。
- Asset scan：current manifest `506` 个资产 HEAD 检查 failures `[]`。
- 定点验证：原 `410` 资产 `product-10-audio-zh@fb4abbe683df5827c363be1477b9e66421944310f0910b115f263aaee838e315` -> HTTP `200`。

## Blockers

无剩余阻塞。历史坏 release 不做静默数据迁移；必须通过真实 release 发布路径触发 tombstone 清理。
