# Data Model

## Purpose and Scope

定义版本中心所需的数据实体、关系、状态与迁移规则。范围包含现有 content revision / narration / preview asset / release 表的使用方式，以及新增版本中心 bundle 与公司历史快照约束。

## Evidence Reviewed

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\showroom\20260519_showroom_v1_schema.sql`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\showroom\20260523_showroom_release_delivery_v1_schema.sql`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\content\ShowroomCompanyDO.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\content\ShowroomCompanyRevisionDO.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\content\ShowroomProductRevisionDO.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\narration\ShowroomNarrationVersionDO.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\asset\ShowroomPreviewAssetVersionDO.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\release\ShowroomReleaseSourceSnapshotDO.java`

## Existing Entities Reused

- `showroom_company`
  - 公司 master 表
  - authoritative `display_name / display_name_en / company_type`
  - authoritative `current_revision_id`
- `showroom_company_revision`
  - 公司内容历史表
  - 当前只保存内容字段与 `cover_image`
  - 旧数据不保存 `display_name / display_name_en / company_type` 历史快照
- `showroom_product`
  - 产品 master 表
  - authoritative `current_revision_id`
- `showroom_product_revision`
  - 产品内容历史表
  - 保存 `name_cn / name_en / fields / cover_image`
- `showroom_narration_version`
  - 讲解稿与音频版本表
- `showroom_preview_asset_version`
  - 公开 preview 资产版本表
  - release 构建依赖它，而不是依赖 revision `cover_image`
- `showroom_release`
  - release 主表
- `showroom_release_pointer`
  - active release 指针
- `showroom_release_source_snapshot`
  - 当前 active release 的 source snapshot
  - 已记录 `company_revision_id`
  - 已记录 `product_revision_ids_json`
  - 已记录 `preview_asset_version_ids_json`
  - 已记录 `narration_version_ids_json`
- `showroom_release_document`
  - current release 的 website-index / product-detail 文档
  - 是“产品是否真实进入 current release” 的落地证据之一

## New Entity

- `showroom_version_bundle`
  - 定义：一个“可供版本中心读取与重发的发布包”
  - 一个 bundle 绑定
    - 一个已发布 content revision
    - 两个已发布 narration version
    - 一个公开 release preview asset version
    - 首次发布时间与复制来源
  - 建议字段
    - `id`
    - `target_type`
    - `target_id`
    - `revision_id`
    - `revision_no`
    - `release_preview_asset_version_id`
    - `narration_zh_version_id`
    - `narration_en_version_id`
    - `copied_from_revision_id`
    - `published_by`
    - `published_at`
    - `creator`
    - `create_time`
    - `updater`
    - `update_time`
    - `deleted`
    - `tenant_id`
  - 索引
    - `uk_showroom_version_bundle_revision (target_type, target_id, revision_id)`
    - `uk_showroom_version_bundle_no (target_type, target_id, revision_no)`
    - `idx_showroom_version_bundle_published_at (target_type, target_id, published_at desc)`

## Company Snapshot Extension

- 扩展 `showroom_company_revision`
  - `display_name_snapshot`
  - `display_name_en_snapshot`
  - `company_type_snapshot`
- 原因
  - 当前真实实现里 `displayName/displayNameEn/companyType` 只保存在 `showroom_company`
  - `ShowroomCompanySnapshot` 读的是 master 当前值
  - 若版本中心直接读取旧 revision 再回头套当前 master，会伪造历史

## Relationships

- `showroom_company.current_revision_id -> showroom_company_revision.id`
- `showroom_product.current_revision_id -> showroom_product_revision.id`
- `showroom_version_bundle.revision_id -> showroom_company_revision.id | showroom_product_revision.id`
- `showroom_version_bundle.release_preview_asset_version_id -> showroom_preview_asset_version.id`
- `showroom_version_bundle.narration_zh_version_id -> showroom_narration_version.id`
- `showroom_version_bundle.narration_en_version_id -> showroom_narration_version.id`
- `showroom_narration_version.source_revision_id`
  - 必须与 bundle `revision_id` 一致
- `showroom_preview_asset_version.source_revision_id`
  - 产品 bundle 必须与 bundle `revision_id` 一致
  - 公司 preview asset 在当前主系统 release 链路中不以 `source_revision_id` 作为 authoritative 约束；版本中心只能在存在额外审计证据时记录其历史 linkage
- `showroom_release_source_snapshot.company_revision_id`
  - authoritative 当前线上公司 revision
- `showroom_release_document`
  - authoritative 当前线上产品集合与 product detail existence

## State and Semantics

### Content Revision

- 维持现有状态
  - `DRAFT`
  - `PUBLISHED`
- 版本中心只消费 `PUBLISHED`

### Narration Version

- 维持现有状态
  - `DRAFT`
  - `PENDING_SUPERVISOR_REVIEW`
  - `PENDING_GAOXIN_APPROVAL`
  - `APPROVED`
  - `PUBLISHED`
- bundle 只允许引用 `PUBLISHED`

### Preview Asset Version

- 维持现有状态
  - `DRAFT`
  - `PENDING_SUPERVISOR_REVIEW`
  - `PENDING_GAOXIN_APPROVAL`
  - `APPROVED`
  - `PUBLISHED`
- 版本中心语义必须区分两类图片
  - 内容图片：revision `cover_image`
  - 公开 release 预览资产：`showroom_preview_asset_version`
- 当前主系统对齐规则
  - 公司内容图片来自 company revision `cover_image`
  - 但 release source snapshot 仍强依赖 company preview asset 存在
  - 当前 release assembler 对 company preview asset 只校验“存在可发布 live preview asset”，不校验其 `source_revision_id` 与 company revision 一致
  - 产品公开展示 preview 一直依赖 published preview asset

### Version Bundle

- 不再写成“公司 bundle 永远不需要 preview asset”
- 真实可实现语义是：
  - `release_preview_asset_version_id`
    - 产品：必填
    - 公司：只有在存在额外审计证据可唯一恢复历史公开 preview linkage 时才写入
    - 对于 pre-migration 历史公司 revision，如无法证明当时 preview asset linkage，可为空，但此时只允许浏览内容，不允许 republish
- `当前内容版本`
  - 来自 master current revision pointer
- `当前线上版本`
  - 来自 active release，而不是 master pointer
- `当前 release`
  - 来自 `showroom_release_pointer`

## Current Public Resolution Model

- 公司
  - `currentPublicRevisionId = showroom_release_source_snapshot.company_revision_id`
- 产品
  - `currentPublic` 不能只看 `showroom_product.current_revision_id`
  - 也不能只看 revision `PUBLISHED`
  - 必须结合
    - active release 当前产品集合
    - 该产品在 active release 中对应的 revision

## Migration Notes

### Schema Change 1

- 新增 `showroom_version_bundle`

### Schema Change 2

- 扩展 `showroom_company_revision`
  - `display_name_snapshot`
  - `display_name_en_snapshot`
  - `company_type_snapshot`

## Backfill Strategy

- 新增一份幂等 backfill
- 遍历 `showroom_company_revision.status='PUBLISHED'`
- 遍历 `showroom_product_revision.status='PUBLISHED'`
- 仅当同时匹配到下列 authoritative 证据时才插入 bundle
  - 中文 narration published version，且 `source_revision_id = revision_id`
  - 英文 narration published version，且 `source_revision_id = revision_id`
  - 产品场景下 published preview asset version，且 `source_revision_id = revision_id`
  - 公司场景下 authoritative `display_name_snapshot / display_name_en_snapshot / company_type_snapshot`
- pre-migration 公司历史限制
  - 当前旧 company revisions 没有 `display_name / type` 历史快照
  - backfill 不能用当前 master 值兜底补写
  - 如果缺 authoritative snapshot，就不写 bundle，并在版本中心返回阻断
- 公司 preview asset 历史限制
  - 若历史 company revision 无 authoritative release preview asset linkage，bundle 可以保留 `release_preview_asset_version_id = null`
  - 这种 revision 可浏览内容，但 republish 必须阻断，直到补齐 authoritative preview linkage
  - 不允许因为当前 `showroom_release` 仍要求 company live preview asset 存在，就反向假设历史 company revision 一定能唯一绑定某个 `source_revision_id`

## Data Integrity Rules

- 一个 `revision_id` 最多对应一个 bundle
- bundle 中 narration 的 `source_revision_id` 必须等于 bundle `revision_id`
- 产品 bundle 的 `release_preview_asset_version_id` 必填，且其 `source_revision_id` 必须等于 bundle `revision_id`
- 公司 bundle 的 `contentImage` 永远来自 revision `cover_image`
- 公司 bundle 若 `release_preview_asset_version_id` 为空，说明只能浏览，不能 republish
- 任何历史详情与 republish 都只能以 bundle + 历史 snapshot 为唯一来源
- 不允许读取时回退当前 master company name/type
- 不允许读取时回退 live narration / live preview 去伪造历史

## Open Questions

- 无

## Design Blockers

- 无
