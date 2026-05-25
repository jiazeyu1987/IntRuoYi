# Bug Regression Evidence

## Bug

测试服 Website runtime 在加载 current release 时失败，错误为 `SHOWROOM_RELEASE_ASSET_UNAVAILABLE`，示例资产 `product-10-audio-zh@fb4abbe683df5827c363be1477b9e66421944310f0910b115f263aaee838e315` 返回 HTTP `410 Gone`。Manifest 仍引用该资产，导致前台冷启动 fail-fast 中断。

## Expected

如果后续 release 再次引用同一 `assetId + contentHash`，发布 upsert 必须撤销该资产旧 tombstone，公开接口 `/showroom/assets/{assetId}/{contentHash}` 必须返回真实资产内容。未被新 release 复用的 purge 资产仍应返回 `410 Gone`。

## Reproduction

- `GET http://172.30.30.58:8083/showroom/release/current` -> release `20260525T050130Z-9db881bf232f`。
- `GET http://172.30.30.58:8083/showroom/release/20260525T050130Z-9db881bf232f/manifest` -> manifest 包含目标资产。
- `GET http://172.30.30.58:8083/showroom/assets/product-10-audio-zh/fb4abbe683df5827c363be1477b9e66421944310f0910b115f263aaee838e315` -> HTTP `410`。
- 音频资产 HEAD 扫描 -> `200=56`，`410=276`。

## Root Cause

Release purge 会给超出保留窗口的资产写入 `showroom_release_tombstone` 并逻辑删除资产行。后续 release upsert 相同 `assetId + contentHash` 时可以复活或复用资产行，但没有删除对应 asset tombstone。查询资产时 `ShowroomReleaseManifestQueryService.queryAsset` 先查 tombstone，因此即使资产行已被新 release 复用，公开资产接口仍返回 `410 Gone`。

## RED:

`mvn -pl yudao-module-showroom -Dtest=ShowroomReleasePurgeServiceTest test` -> FAIL。新增测试 `shouldClearAssetTombstoneWhenPurgedAssetIsReusedByNewRelease` 断言复用资产后 tombstone 应为空，但实际旧 tombstone 仍存在。

## GREEN:

- `mvn -pl yudao-module-showroom -Dtest=ShowroomReleasePurgeServiceTest test` -> PASS。
- `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleasePublisherServiceTest,ShowroomReleaseAssetApiTest,ShowroomReleaseManifestApiTest,ShowroomReleaseManifestQueryServiceTest" test` -> PASS。
- 修复后的测试服重新发布 release `20260525T061337Z-e03a7b68bf1a`，manifest `506` 个资产 HEAD 全量检查 failures `[]`。

## Verification

- `D:\ProjectPackage\Int\IntRuoyi\publish-int-ruoyi-to-test.bat default` -> PASS，发布 tag `20260525_135729`。
- Playwright 测试租户真实前端路径点击“手动发布展厅” -> release `20260525T061337Z-e03a7b68bf1a`。
- 原报错资产 `product-10-audio-zh@fb4abbe683df5827c363be1477b9e66421944310f0910b115f263aaee838e315` -> HTTP `200`。
- Playwright 在 Website 同源检查 `/showroom/release/current` 与 `/showroom/release/{releaseId}/manifest`，并对 manifest 全部 `506` 个资产执行 HEAD 检查 -> failures `[]`。

## Blockers

无剩余阻塞。注意：修复不会静默改写历史 tombstone；已有坏 release 需要在修复后的后端上重新发布 release 才会清理复用资产 tombstone。
