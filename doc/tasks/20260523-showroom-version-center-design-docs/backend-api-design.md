# Backend API Design

## Purpose and Scope

定义展厅后台“版本中心”后端接口、组装服务、发布事务和错误模型，使公司和产品的已发布历史版本能够以统一 bundle 形式被读取、对比并一键重发为新的当前线上版本。范围覆盖 `ruoyi-vue-pro/yudao-module-showroom` 的管理后台接口与发布链路，不改变前台公开读合同。

## Evidence Reviewed

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\controller\admin\ShowroomAdminController.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\controller\ShowroomApiRuntime.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomReleasePublisherService.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomReleaseRegistryService.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\narration\ShowroomPersistentNarrationService.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\asset\ShowroomPersistentPreviewAssetService.java`

## Modules

- `ShowroomVersionBundleService`
  - bundle 的唯一写入口与读入口
  - 负责写入、查询、按 revision 回查、完整性校验
- `ShowroomVersionCenterService`
  - 负责 history/detail/republish 三条业务链路
- `ShowroomVersionDiffAssembler`
  - 负责把 `selected bundle` 与 `current bundle` 组装成字段差异、图片差异、语音差异
- `ShowroomVersionCenterController`
  - 新增管理后台 controller
  - 路由挂在 `/showroom/version-center`
- 复用现有：
  - `ShowroomReleasePublisherService`
  - `ShowroomContentOperations`
  - `ShowroomNarrationOperations`
  - `ShowroomPreviewAssetOperations`

## API Contracts

### `GET /showroom/version-center/history`

- Query：
  - `targetType=COMPANY|PRODUCT`
  - `targetId=<long>`
- Success：
  - `CommonResult<List<VersionCenterHistoryItem>>`
- `VersionCenterHistoryItem`：
  - `targetType`
  - `targetId`
  - `revisionId`
  - `revisionNo`
  - `publishedAt`
  - `publishedBy`
  - `copiedFromRevisionId`
  - `previewImageUrl`
  - `narrationReady`
  - `diffSummary`
  - `currentContent`
  - `currentPublic`
- 行为：
  - 只返回已存在 bundle 的已发布 revision
  - 返回前先做完整性校验：同一 target 若存在已发布 revision 没有 bundle，直接失败

### `GET /showroom/version-center/detail`

- Query：
  - `targetType=COMPANY|PRODUCT`
  - `targetId=<long>`
  - `revisionId=<long>`
- Success：
  - `CommonResult<VersionCenterDetailRespVO>`
- `VersionCenterDetailRespVO`：
  - `targetSummary`
    - `targetType`
    - `targetId`
    - `title`
    - `titleEn`
  - `selectedVersion`
    - `revisionId`
    - `revisionNo`
    - `publishedAt`
    - `publishedBy`
    - `copiedFromRevisionId`
    - `fields`
    - `image`
    - `narrationZh`
    - `narrationEn`
  - `currentVersion`
    - 与 `selectedVersion` 同结构
  - `fieldDiffs`
    - `fieldCode`
    - `label`
    - `selectedValue`
    - `currentValue`
    - `changed`
  - `imageDiff`
    - `selectedImageUrl`
    - `currentImageUrl`
    - `changed`
  - `narrationDiff`
    - `zhChanged`
    - `enChanged`
    - `audioZhChanged`
    - `audioEnChanged`
  - `releaseSummary`
    - `currentReleaseId`
    - `manifestHash`
    - `publishedAt`
  - `permissions`
    - `canRepublish`
    - `republishDisabledReason`
  - `republishReadiness`
    - `ready`
    - `blockers`
- 行为：
  - `selectedVersion` 和 `currentVersion` 都必须取自 bundle，不允许历史详情回退到 live narration/live preview

### `POST /showroom/version-center/republish`

- Request：
  - `targetType`
  - `targetId`
  - `sourceRevisionId`
- Success：
  - `CommonResult<VersionCenterRepublishRespVO>`
- `VersionCenterRepublishRespVO`：
  - `targetType`
  - `targetId`
  - `sourceRevisionId`
  - `newRevisionId`
  - `newRevisionNo`
  - `releaseId`
  - `manifestHash`
  - `publishedAt`
- 行为：
  - 统一采用“复制成新版本”语义
  - 不支持“直接激活旧 revision”
  - 成功后立即生成新 showroom release 并切 current pointer

## Error Model

- `SHOWROOM_VERSION_TARGET_TYPE_INVALID`
  - `targetType` 非 `COMPANY|PRODUCT`
- `SHOWROOM_VERSION_BUNDLE_NOT_FOUND`
  - 请求的 revision 没有 bundle
- `SHOWROOM_VERSION_CENTER_NOT_READY`
  - target 存在已发布 revision 但 bundle 未回填完整
  - `details.missingRevisionIds` 必须返回缺失 revision 列表
- `SHOWROOM_VERSION_BUNDLE_INCOMPLETE`
  - bundle 缺图片、中文讲解、英文讲解任一必需引用
- `SHOWROOM_VERSION_REPUBLISH_FORBIDDEN`
  - 当前用户无权执行一键重发
- `SHOWROOM_VERSION_REPUBLISH_SOURCE_MISMATCH`
  - `sourceRevisionId` 不属于 `targetId`
- `SHOWROOM_VERSION_REPUBLISH_RELEASE_FAILED`
  - 新 revision 和媒体版本已准备，但 release build 或 current pointer 切换失败
- 继续复用现有精确错误：
  - `SHOWROOM_TARGET_NOT_FOUND`
  - `SHOWROOM_SCRIPT_MISSING`
  - `SHOWROOM_AUDIO_GENERATION_FAILED`

## Transactions and Idempotency

- `history/detail` 为只读接口，不产生副作用
- `republish` 固定事务顺序：
  1. 校验权限、target、source revision、bundle 完整性
  2. 按 source revision 创建新的 content revision
  3. 复制并发布新的 narration version
  4. 产品场景复制并发布新的 preview asset version
  5. 创建新的 version bundle
  6. 发布新的 content revision
  7. 调用 `ShowroomReleasePublisherService.publishRelease`
  8. 返回新 revision 和新 release 信息
- 任一步失败，整个业务事务回滚
- 不提供幂等 token：
  - 重复点击若进入服务端，两次成功应产生两个不同的新 revision
  - 前端必须用 loading 态避免重复提交

## Open Questions

- 无

## Design Blockers

- 无

