# Backend API Design

## Purpose and Scope

定义展厅后台“版本中心”后端接口、组装服务、发布事务和错误模型，使公司和产品的历史版本能被统一读取、对比，并一键重发为新的 `当前内容版本 + 当前线上版本`。范围覆盖 `ruoyi-vue-pro/yudao-module-showroom` 的后台接口与 release 触发链路，不改变前台公开读接口合同。

## Evidence Reviewed

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\controller\admin\ShowroomAdminController.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\controller\ShowroomApiRuntime.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomReleaseAssembler.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomReleasePublisherService.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomReleaseRegistryService.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\release\ShowroomLegacyWebsiteConfigProjector.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\content\service\ShowroomPersistentContentService.java`

## Modules

- `ShowroomVersionBundleService`
  - 版本中心历史 bundle 的唯一读写入口
  - 负责按 revision 查询 bundle、做完整性校验、输出 history/detail 聚合输入
- `ShowroomVersionCenterService`
  - 暴露 `history / detail / republish` 三条业务链路
- `ShowroomVersionCenterAssembler`
  - 负责把 bundle、master pointer、active release、release source snapshot 组装成前端合同
- `ShowroomVersionDiffAssembler`
  - 负责把 `selectedVersion` 与 `currentContentVersion` 组装成字段/图片/语音 diff
- `ShowroomVersionCenterController`
  - 新增管理后台 controller
  - 路由前缀固定为 `/showroom/version-center`
- 复用现有：
  - `ShowroomReleasePublisherService`
  - `ShowroomReleaseAssembler`
  - `ShowroomLegacyWebsiteConfigProjector`
  - `ShowroomNarrationOperations`
  - `ShowroomPreviewAssetOperations`
  - `ShowroomPersistentContentService`

## Semantic Rules

- `当前内容版本`
  - 公司：`showroom_company.current_revision_id`
  - 产品：`showroom_product.current_revision_id`
- `当前线上版本`
  - 只认 active showroom release
  - 公司：current release source snapshot 的 `companyRevisionId`
  - 产品：必须同时满足
    - revision 与 active release 中该产品实际进入 current release 的 revision 一致
    - 该产品真实出现在 current release 产品集合中
- `当前 release`
  - 只认 `showroom_release_pointer` 指向的 active release
  - 不允许把“某个 revision 已发布”解释成“已经在线上”
- `republish`
  - 语义是“复制历史版本为新的 published revision，并立即触发 publishRelease”
  - 不是“直接把旧 revision 重新标 live”
  - 最终成功条件不是单 target 自身通过，而是整个 showroom 全局 release 重建成功

## API Contracts

### `GET /showroom/version-center/history`

- Query
  - `targetType=COMPANY|PRODUCT`
  - `targetId=<long>`
- Success
  - `CommonResult<VersionCenterHistoryRespVO>`

```ts
interface VersionCenterHistoryRespVO {
  targetType: 'COMPANY' | 'PRODUCT'
  targetId: number
  currentContentRevisionId: number | null
  currentPublicRevisionId: number | null
  currentReleaseId: string | null
  items: VersionCenterHistoryItem[]
}

interface VersionCenterHistoryItem {
  revisionId: number
  revisionNo: number
  publishedAt: string | null
  publishedBy: number | null
  copiedFromRevisionId: number | null
  currentContent: boolean
  currentPublic: boolean
  selectable: boolean
  previewSummaryImageUrl: string | null
  diffSummary: string[]
}
```

- 行为
  - 只返回满足版本中心读取条件的已发布 bundle
  - history 响应必须直接给出 `currentContentRevisionId`、`currentPublicRevisionId`、`currentReleaseId`
  - 产品 `currentPublic` 判定不能只看 revision 是否 `PUBLISHED`；必须以 active release source snapshot / current release 产品集合为准

### `GET /showroom/version-center/detail`

- Query
  - `targetType=COMPANY|PRODUCT`
  - `targetId=<long>`
  - `revisionId=<long>`
- Success
  - `CommonResult<VersionCenterDetailRespVO>`

```ts
interface VersionCenterDetailRespVO {
  targetSummary: VersionCenterTargetSummary
  selectedVersion: VersionCenterSnapshotVO
  currentContentVersion: VersionCenterSnapshotVO | null
  currentPublicVersion: VersionCenterSnapshotVO | null
  currentRelease: VersionCenterReleaseSummary | null
  fieldDiffs: VersionCenterFieldDiffVO[]
  permissions: VersionCenterPermissionVO
  republishReadiness: VersionCenterRepublishReadiness
}

interface VersionCenterTargetSummary {
  targetType: 'COMPANY' | 'PRODUCT'
  targetId: number
  title: string
  titleEn: string | null
  currentContentRevisionId: number | null
  currentPublicRevisionId: number | null
}

interface VersionCenterSnapshotVO {
  revisionId: number
  revisionNo: number
  publishedAt: string | null
  publishedBy: number | null
  copiedFromRevisionId: number | null
  currentContent: boolean
  currentPublic: boolean
  title: string
  titleEn: string | null
  companyType: string | null
  fields: VersionCenterFieldValueVO[]
  image: VersionCenterImageVO
  narrations: VersionCenterNarrationVO[]
}

interface VersionCenterFieldValueVO {
  fieldCode: string
  label: string
  labelEn: string
  order: number
  valueZh: string | null
  valueEn: string | null
}

interface VersionCenterImageVO {
  contentImage: {
    source:
      | 'COMPANY_REVISION_COVER_IMAGE'
      | 'PRODUCT_REVISION_COVER_IMAGE'
    url: string | null
    alt: string | null
    versionId: null
    fileId: null
  }
  releasePreviewAsset: {
    source:
      | 'COMPANY_PREVIEW_ASSET_VERSION'
      | 'PRODUCT_PREVIEW_ASSET_VERSION'
    url: string | null
    alt: string | null
    versionId: number | null
    fileId: number | null
    sourceRevisionId: number | null
  } | null
}

interface VersionCenterNarrationVO {
  language: 'ZH' | 'EN'
  versionId: number | null
  scriptText: string | null
  audioUrl: string | null
  duration: number | null
  voice: string | null
}

interface VersionCenterFieldDiffVO {
  fieldCode: string
  label: string
  labelEn: string
  order: number
  selectedValueZh: string | null
  selectedValueEn: string | null
  currentContentValueZh: string | null
  currentContentValueEn: string | null
  changed: boolean
}

interface VersionCenterReleaseSummary {
  releaseId: string
  manifestHash: string
  publishedAt: string
  companyRevisionId: number
  productInCurrentRelease: boolean | null
  productCurrentReleaseRevisionId: number | null
}

interface VersionCenterPermissionVO {
  canRepublish: boolean
  republishDisabledReason: string | null
}

interface VersionCenterRepublishReadiness {
  ready: boolean
  blockers: VersionCenterBlocker[]
}

interface VersionCenterBlocker {
  blockerCode: string
  message: string
  affectedRevisionIds: number[]
  scope:
    | 'SELECTED_VERSION'
    | 'CURRENT_CONTENT'
    | 'CURRENT_RELEASE'
    | 'GLOBAL_RELEASE'
}
```

- 关键约束
  - `selectedVersion.fields` 必须已排好序，前端不再猜顺序
  - `selectedVersion.fields` 的每一行代表一个逻辑字段，必须同时给出中英文标签和中英文值，不允许前端自行按 `_en` 字段名重组
  - `selectedVersion.image.contentImage`
    - 公司固定来自 company revision `cover_image`
    - 产品固定来自 product revision `cover_image`
  - `selectedVersion.image.releasePreviewAsset`
    - 产品来自 bundle 中绑定的 published preview asset version
    - 公司用于表达“公开 release 预览资产”，不是内容图片本身；若历史公司 revision 没有 authoritative preview linkage，可返回 `null` 并通过 blocker 阻断 republish
  - `currentRelease.companyRevisionId` 和 `productCurrentReleaseRevisionId`
    - 用于前端明确区分 `当前线上版本` 与 `当前内容版本`
  - 详情不允许退回当前 live narration/live preview 兜底历史内容

### `POST /showroom/version-center/republish`

- Request

```ts
interface VersionCenterRepublishReqVO {
  targetType: 'COMPANY' | 'PRODUCT'
  targetId: number
  sourceRevisionId: number
}
```

- Success

```ts
interface VersionCenterRepublishRespVO {
  targetType: 'COMPANY' | 'PRODUCT'
  targetId: number
  sourceRevisionId: number
  newRevisionId: number
  newRevisionNo: number
  releaseId: string
  manifestHash: string
  publishedAt: string
}
```

- 行为
  - 固定采用“复制历史版本为新 published revision”语义
  - 成功后立即触发 `ShowroomReleasePublisherService.publishRelease`
  - 因为最终要重建全局 showroom release，所以 republish 可能被与当前 target 无关的 live source 不健康阻断

## Current Public Resolution

- 公司
  - `currentPublic = selected.revisionId == currentRelease.companyRevisionId`
- 产品
  - `currentPublic = true` 需要同时满足：
    - active release 的产品集合里存在该 productId
    - active release 里该 productId 绑定 revisionId 与 selected.revisionId 相同
  - 不能只用 `showroom_product.current_revision_id`
  - 也不能只用 `showroom_product_revision.status == PUBLISHED`

## Error Model

- `SHOWROOM_VERSION_TARGET_TYPE_INVALID`
  - `targetType` 非 `COMPANY|PRODUCT`
- `SHOWROOM_VERSION_BUNDLE_NOT_FOUND`
  - 请求的 revision 没有版本中心 bundle
- `SHOWROOM_VERSION_CENTER_NOT_READY`
  - target 存在已发布 revision，但缺版本中心可读 bundle 或缺必要媒体
- `SHOWROOM_VERSION_COMPANY_SNAPSHOT_MISSING`
  - pre-migration 公司历史 revision 缺 authoritative `display_name / display_name_en / company_type` snapshot
  - 不允许默认回退当前 master 值
- `SHOWROOM_VERSION_CURRENT_PUBLIC_UNRESOLVED`
  - active release 存在，但无法解析当前 target 是否真实进入 current release
- `SHOWROOM_VERSION_REPUBLISH_FORBIDDEN`
  - 当前用户无权执行 republish
- `SHOWROOM_VERSION_REPUBLISH_SOURCE_MISMATCH`
  - `sourceRevisionId` 不属于 `targetId`
- `SHOWROOM_VERSION_REPUBLISH_GLOBAL_RELEASE_BLOCKED`
  - 源 revision 自身可复制，但全局 `publishRelease` 因无关 live source 不健康失败
  - `details.blockers[]` 必须给出 `scope='GLOBAL_RELEASE'`
- `SHOWROOM_VERSION_REPUBLISH_RELEASE_FAILED`
  - 新 revision 已生成，但 release 持久化 / pointer 切换 / self verify 失败
- 继续复用现有精确错误
  - `SHOWROOM_TARGET_NOT_FOUND`
  - `SHOWROOM_SCRIPT_MISSING`
  - `SHOWROOM_AUDIO_GENERATION_FAILED`
  - `SHOWROOM_RELEASE_BROKEN`
  - `SHOWROOM_RELEASE_UNAVAILABLE`

## Transactions and Idempotency

- `history/detail`
  - 只读
  - 不产生副作用
- `republish`
  - 固定事务顺序：
    1. 校验权限、target、source revision、bundle 完整性、公司历史快照完整性
    2. 预检查 `republishReadiness`，包括全局 release 健康阻断项
    3. 按 source revision 复制新的 content revision
    4. `COMPANY` 场景必须把历史 snapshot 中的 `display_name_snapshot / display_name_en_snapshot / company_type_snapshot` 同步回放到新的 draft 与新的 master 状态，不允许继续沿用当前 `showroom_company` 值
    5. 复制并发布新的 narration version
    6. 复制并发布新的 preview asset version
    7. 写入新的 version bundle
    8. 发布新的 content revision，使其成为新的 master current revision pointer
    9. 调用 `ShowroomReleasePublisherService.publishRelease`
    10. 返回新 revision 与新 release
- 一步到位发布说明
  - API 对前端呈现为单按钮单事务
  - 但最终成功依赖全局 release 重建，不是局部轻量更新
- 不提供幂等 token
  - 同一 source revision 连续成功两次，应产生两个新 revision
  - 前端用 loading 防重

## Open Questions

- 无

## Design Blockers

- 无
