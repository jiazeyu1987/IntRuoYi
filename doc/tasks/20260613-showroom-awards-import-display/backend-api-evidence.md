# Backend API Evidence

## Scope

- 发布装配：`ShowroomReleaseAssembler` 奖项详情文档与 manifest `contentHash`。
- 发布查询：`ShowroomReleaseManifestQueryService` 将 `award-detail` manifest entry 输出为 `awardId`，不输出 `productId`。
- 管理 API：奖项发布要求绑定生成语音的来源 `revisionId`，缺少中文或英文语音时 fail fast。

## Contract

- `award-detail` manifest entry 必须包含 `documentId`、`kind=award-detail`、`awardId`、`contentHash`、`bytes`。
- `award-detail` manifest entry 不得包含 `productId`。
- 奖项详情文档必须输出 Website 奖项详情所需字段：`awardId`、`nameCn`、`nameEn`、`descriptionZh`、`descriptionEn`、`issuer`、`awardDateText`、`audioZh`、`audioEn`。
- 奖项详情 `contentHash` 按 Website `createDocumentIntegrityPayload` 的字段顺序计算，不把扩展字段纳入完整性负载。

## Auth And Validation

- 管理端发布仍走登录用户与租户上下文。
- 缺少奖项发布版本、名称、讲解、语音、展柜布局或发布文档时继续 fail fast。
- 不引入 mock 音频、默认 hash、默认详情文档或 hash mismatch 忽略逻辑。

## BDD

- BDD: 发布包含奖项详情 -> Given 展柜中包含已发布且具备中英文语音的奖项 / When 用户发布展厅 / Then manifest 输出 `awardId`，奖项详情文档可被 Website 完整性校验通过。
- BDD: 奖项缺语音不可发布 -> Given 奖项缺少中文或英文语音 / When 用户发布奖项 / Then 后端返回明确错误，不生成可发布修订版。

## Evidence

- RED: Website release document integrity -> FAIL，release `20260614T051818Z-cdf9733a057e-c9c87d12d97a` 报 `SHOWROOM_RELEASE_DOCUMENT_HASH_MISMATCH`，后端奖项详情 hash 口径大于 Website 正式完整性负载。
- GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseAdminPublishIntegrationTest#publishReleaseShouldExposeAwardDocumentFieldsRequiredByWebsiteRuntime" test` -> PASS。
- GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomHallMixedItemContentTest,ShowroomReleaseAdminPublishIntegrationTest#publishReleaseShouldExposeAwardDocumentFieldsRequiredByWebsiteRuntime+publishAwardEndpointShouldFailFastWhenAwardNarrationAudioMissing+publishAwardEndpointShouldPublishTheNarrationBackedDraftRevisionWithoutCreatingAnotherRevision" test` -> PASS，5 tests。
- GREEN: `mvn -pl yudao-server -am "-Dmaven.test.skip=true" package` -> PASS。
- GREEN: 真实发布 release `20260614T055216Z-cdf9733a057e-21bd7d57e98a`，公开 manifest 中 `award-detail-1` 使用 `awardId=1` 且 hash `bd6bcfadc9eda0a87e19c072ad7c7ed385b8a321fef929b2babc62d0895324b8` 与 Website 算法一致。

## Observability

- 前台 Playwright 控制台未出现 `SHOWROOM_RELEASE_DOCUMENT_HASH_MISMATCH`。
- 后端仍通过结构化错误码暴露缺少语音、缺少字段和发布读回失败，不吞异常。

## Verification

- 后端目标测试、服务端打包、公开 manifest hash 复算和 Website 真实前台 Playwright 均已通过。
- 管理端真实发布未拦截 `/admin-api/showroom/release/publish`，使用测试租户真实数据发布到公开 release。

## Blockers

- 无剩余阻塞。
