# 20260613 展厅奖项导入与展柜展示

## 任务目标

在展厅产品管理中支持从 `E:\QmS\产品资料修改版-补充产品资料.xlsx` 的 `奖项` 页签导入奖项资料，奖项可编辑中英文名称、讲解、封面和语音，并可作为展柜展项与产品一起发布到展厅前台。

## 前置任务检查

- 最近后端任务：`20260612-runtime-control-server-host-defaults`。
- 状态：`COMPLETED`。
- 结论：允许开始本任务。

## 里程碑

1. M1 审计：确认现有产品导入、展柜映射、发布快照和 Website 协议。
2. M2 RED：新增奖项导入、奖项模型、混合展项和发布失败路径测试。
3. M3 GREEN：实现奖项持久化、导入、管理 API、展柜混合项、发布和 Website 配置输出。
4. M4 REGRESSION：运行 showroom 模块目标测试和必要编译检查。
5. M5 收尾：记录证据、运行 task-closeout-cleanup 预览并提交本任务改动。

## 预期验证

- 后端 showroom 目标 Maven 测试通过。
- 缺少 `奖项` 页签、奖项序号、中文名或首图封面时明确失败。
- 产品与奖项可同时绑定展柜并输出到发布快照。

## 设计约束检查

- `是否引入 fallback/降级/吞异常`：否；缺少必要页签、字段、封面、发布版本或布局时直接失败。
- `是否从根因和长期维护角度解决`：是；新增正式奖项模型和混合展项模型，不用产品字段或临时 JSON 绕过。
- `是否存在临时补丁或绕过`：否。

## 当前状态

- 状态：BLOCKED_FINAL_E2E。
- 已完成：奖项导入、奖项模型、混合展项、发布快照、租户字段修复、发布讲解音频复用规则修复、奖项语音管理入口、奖项发布 `revisionId` 绑定与中英文语音门禁、showroom 全模块回归。
- 验证证据：`mvn -pl yudao-module-showroom test` 通过，327 tests / 0 failures / 0 errors；`mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseAdminPublishIntegrationTest#publishAwardEndpointShouldFailFastWhenAwardNarrationAudioMissing+publishAwardEndpointShouldPublishTheNarrationBackedDraftRevisionWithoutCreatingAnotherRevision" test` 通过，2 tests / 0 failures / 0 errors；本机 Docker 库已执行 `sql/showroom/20260613_showroom_award_and_hall_item_schema.sql` 后确认 `showroom_award`、`showroom_award_revision`、`showroom_hall_item` 存在；Playwright 真实登录测试租户成功，导入 `E:\QmS\产品资料修改版-补充产品资料.xlsx` 后奖项统计为 46 行、46 成功、0 失败、9 条额外图片 warning。
- 剩余阻塞：最终写入型 Playwright E2E 未完成在奖项语音生成阶段。真实点击 `生成中英文语音` 调用阿里云 NLS 返回 `SHOWROOM_AUDIO_GENERATION_FAILED: aliyun_nls_tts_failed status=400 ... ACCESS_DENIED:The token '****' is invalid!`；本机 `infra_config` 中 `yudao.ai.tts.aliyun-nls.access-token` 为 2026-06-06 保存的旧 token。按无 fallback 策略，缺少有效 NLS token 时不得伪造语音、不得跳过语音发布继续前台发布。
- 阻塞复核：2026-06-14 再次确认 `ALIYUN_NLS_ACCESS_TOKEN`、阿里云 AK/SK 环境变量均缺失；真实库 `infra_config` 仍为旧 access-token（长度 32，更新时间 `2026-06-06 13:03:03`），后端 48081/48082 健康但无法完成真实 TTS。
