# Execution Log

BDD: 奖项页签导入 -> Given 上传的 Excel 同时包含 `产品列表` 与 `奖项` 页签，且奖项行具备序号、中文名和 E 列首图 / When 用户在产品管理执行导入 / Then 系统导入并发布奖项资料，返回奖项导入统计和额外图片 warning。

BDD: 奖项导入缺必要数据必须失败 -> Given `奖项` 页签缺失、奖项序号缺失、中文名缺失或 E 列首图缺失 / When 用户导入 Excel / Then 后端返回明确错误，不静默跳过、不生成默认封面。

BDD: 展柜可选择奖项 -> Given 产品和奖项均有已发布资料 / When 用户在展柜选择器保存展项 / Then 展柜保存 `PRODUCT` 与 `AWARD` 混合项，并按 `itemType + itemId` 拦截重复项。

BDD: 发布包含奖项详情 -> Given 展柜中包含奖项且奖项具备名称、封面、讲解、语音和布局 / When 用户发布展厅 / Then 发布快照输出混合 `items`，并生成奖项详情文档。

GREEN: mvn -pl yudao-module-showroom -DskipTests compile -> PASS。

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomHallContentTest,ShowroomHallMixedItemContentTest" test -> PASS。

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest" test -> PASS。

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseWebsiteIndexAssemblyTest,ShowroomReleaseProductDetailAssemblyTest,ShowroomReleaseDocumentApiTest,ShowroomReleaseDocumentErrorSemanticsTest" test -> PASS。

RED: mvn -pl yudao-module-showroom test -> FAIL, full module still has legacy integration fixtures without hall canvas layout and workflow/role-binding test prerequisites; strict release publishing now fails fast with `SHOWROOM_REQUIRED_FIELD_MISSING: hall canvas layout is required` instead of generating incomplete release.

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomAssignmentWorkflowTest" test -> PASS.

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomSchemaMapperContractTest" test -> PASS.

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomVersionCenterBackfillContractTest" test -> PASS.

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest" test -> PASS.

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomProductNarrationRegressionTest#productPublishShouldCarryForwardNarrationAudioWhenLatestDraftScriptIsUnchanged" test -> PASS.

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomProductNarrationRegressionTest#productRowGenerateNarrationAudioShouldCompleteEnglishDraftForLatestProductDraftBeforePublish" test -> PASS.

GREEN: mvn -pl yudao-module-showroom test -> PASS, 327 tests / 0 failures / 0 errors.

GREEN: docker exec int-ruoyi-mysql mysql ... < sql/showroom/20260613_showroom_award_and_hall_item_schema.sql -> PASS, local Docker schema now has `showroom_award`, `showroom_award_revision`, `showroom_hall_item`.

GREEN: Playwright real login/import -> PASS, `http://localhost:8081/login?redirect=/showroom/product` 使用测试租户 `aoteman` 真实登录，打开 `/showroom/product`，切换 `奖项` 页签，上传 `E:\QmS\产品资料修改版-补充产品资料.xlsx`；导入响应 `awardTotalRows=46`、`awardSuccessCount=46`、`awardFailureCount=0`，返回 9 条额外图片 warning。

GREEN: mvn -pl yudao-server -am "-Dmaven.test.skip=true" package -> PASS，停止锁定 `yudao-server\target\yudao-server.jar` 的本机 48081 旧进程后重新打包，并用 runtime copy 启动 `http://127.0.0.1:48081/actuator/health` -> `UP`。

GREEN: Playwright award audio UI -> PASS，真实登录测试租户后进入产品管理奖项页签，打开 `AWARD-001` 编辑弹窗，确认 `中文语音`、`英文语音` 和 `生成中英文语音` 控件可见。

BLOCKED: Playwright award audio generation -> BLOCKED，真实点击 `生成中英文语音` 后 `/admin-api/showroom/narration/generate-audio` 返回 HTTP 200 业务失败：`SHOWROOM_AUDIO_GENERATION_FAILED: aliyun_nls_tts_failed status=400 body={"task_id":"...","status":40000001,"message":"Meta:ACCESS_DENIED:The token '****' is invalid!"}`。本机只读配置查询显示 `infra_config.config_key='yudao.ai.tts.aliyun-nls.access-token'` 存在，长度 32，更新时间 `2026-06-06 13:03:03`，但已被阿里云拒绝。

BLOCKED: Playwright award publish -> BLOCKED，由于奖项中英文语音未生成，点击 `保存并发布` 只调用 `/showroom/award/draft` 保存草稿，没有调用 `/showroom/award/publish`；按奖项发布与 release 必需字段规则，缺语音时不得继续发布。

RED: mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseAdminPublishIntegrationTest#publishAwardEndpointShouldFailFastWhenAwardNarrationAudioMissing+publishAwardEndpointShouldPublishTheNarrationBackedDraftRevisionWithoutCreatingAnotherRevision" test -> FAIL，新增测试先暴露奖项发布请求缺少 `revisionId`，且发布流程会在保存奖项草稿后创建新修订版，无法绑定已生成语音的源修订版。

GREEN: mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseAdminPublishIntegrationTest#publishAwardEndpointShouldFailFastWhenAwardNarrationAudioMissing+publishAwardEndpointShouldPublishTheNarrationBackedDraftRevisionWithoutCreatingAnotherRevision" test -> PASS，奖项发布接口要求提交 `revisionId`，校验请求字段与该修订版一致，并要求 AWARD 中文/英文讲解均已有音频；通过后发布同一个语音来源修订版，不再生成新的未配音修订版。

BLOCKED: NLS credential recheck -> BLOCKED，`ALIYUN_NLS_ACCESS_TOKEN`、`ALIYUN_ACCESS_KEY_ID`、`ALIYUN_ACCESS_KEY_SECRET`、`ALIBABA_CLOUD_ACCESS_KEY_ID`、`ALIBABA_CLOUD_ACCESS_KEY_SECRET` 均未在进程/用户/机器环境变量中配置；真实库 `infra_config` 仍为 `yudao.ai.tts.aliyun-nls.access-token` 长度 32、掩码 `a86d****a02c`、更新时间 `2026-06-06 13:03:03`。本机 48081/48082 后端健康，但缺少有效 NLS token，无法完成奖项中英文语音生成和最终发布 E2E。
