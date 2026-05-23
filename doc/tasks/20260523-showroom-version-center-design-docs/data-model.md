# Data Model

## Purpose and Scope

定义版本中心所需的数据实体、关系、状态与迁移规则。范围包含现有 revision / narration / preview asset / release 表的使用方式，以及新增 `showroom_version_bundle` 的设计与回填策略。

## Evidence Reviewed

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\showroom\20260519_showroom_v1_schema.sql`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\showroom\20260523_showroom_release_delivery_v1_schema.sql`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\content\ShowroomCompanyRevisionDO.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\content\ShowroomProductRevisionDO.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\narration\ShowroomNarrationVersionDO.java`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\cn\iocoder\yudao\module\showroom\dal\dataobject\asset\ShowroomPreviewAssetVersionDO.java`

## Entities

### Existing Entities Reused

- `showroom_company`
  - 公司主表，维护当前 revision 指针
- `showroom_company_revision`
  - 公司内容历史表
- `showroom_product`
  - 产品主表，维护当前 revision 指针
- `showroom_product_revision`
  - 产品内容历史表
- `showroom_narration_version`
  - 讲解文本与音频版本表
- `showroom_preview_asset_version`
  - 产品/展柜公开预览图版本表
- `showroom_release*`
  - 公共前台 release 快照体系

### New Entity

- `showroom_version_bundle`
  - 定义：一个“已发布 revision + 已发布媒体引用 + 首次发布时间”的不可变展示包
  - 建议字段：
    - `id`
    - `target_type`
    - `target_id`
    - `revision_id`
    - `revision_no`
    - `preview_asset_version_id`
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
  - 索引：
    - `uk_showroom_version_bundle_revision (target_type, target_id, revision_id)`
    - `uk_showroom_version_bundle_no (target_type, target_id, revision_no)`
    - `idx_showroom_version_bundle_published_at (target_type, target_id, published_at desc)`

## Relationships

- `showroom_company.current_revision_id -> showroom_company_revision.id`
- `showroom_product.current_revision_id -> showroom_product_revision.id`
- `showroom_version_bundle.revision_id -> showroom_company_revision.id | showroom_product_revision.id`
- `showroom_version_bundle.preview_asset_version_id -> showroom_preview_asset_version.id`
- `showroom_version_bundle.narration_zh_version_id -> showroom_narration_version.id`
- `showroom_version_bundle.narration_en_version_id -> showroom_narration_version.id`
- `showroom_narration_version.source_revision_id`
  - 必须与 bundle 所属 revision 一致
- `showroom_preview_asset_version.source_revision_id`
  - 产品 bundle 必须与 bundle 所属 revision 一致

## State Models

### Content Revision

- 保持现有状态模型：
  - `DRAFT`
  - `PUBLISHED`
- 版本中心只消费 `PUBLISHED`

### Narration Version

- 保持现有状态模型：
  - `DRAFT`
  - `PENDING_SUPERVISOR_REVIEW`
  - `PENDING_GAOXIN_APPROVAL`
  - `APPROVED`
  - `PUBLISHED`
- version center bundle 只允许引用 `PUBLISHED`

### Preview Asset Version

- 保持现有状态模型：
  - `DRAFT`
  - `PENDING_SUPERVISOR_REVIEW`
  - `PENDING_GAOXIN_APPROVAL`
  - `APPROVED`
  - `PUBLISHED`
- 产品 bundle 只允许引用 `PUBLISHED`

### Version Bundle

- 不新增状态字段
- bundle 创建成功即视为不可变、可读
- “是否当前内容版本”来自 master 表当前 revision 指针
- “是否当前线上版本”来自 master 当前 revision 指针 + 当前 active release

## Migration Notes

### Schema Change 1

- 新增 `showroom_version_bundle`

### Schema Change 2

- 扩展 `showroom_company_revision`
  - 新增 `display_name_snapshot`
  - 新增 `display_name_en_snapshot`
  - 新增 `company_type_snapshot`
- 原因：
  - 当前公司名称与公司类型只存在 master 表，不存在 revision 表
  - 若不补 snapshot，历史公司版本无法做到“完整恢复”

### Backfill Strategy

- 新增一份幂等 backfill SQL：
  - 遍历 `showroom_company_revision.status='PUBLISHED'`
  - 遍历 `showroom_product_revision.status='PUBLISHED'`
  - 仅当匹配到：
    - 同 `source_revision_id` 的已发布中文 narration
    - 同 `source_revision_id` 的已发布英文 narration
    - 产品场景下同 `source_revision_id` 的已发布 preview asset
  - 才插入 `showroom_version_bundle`
- 缺失媒体的历史 revision：
  - 不写 bundle
  - 不允许前端部分显示
  - 由版本中心在读取时以 `SHOWROOM_VERSION_CENTER_NOT_READY` 显式报出缺失 revision

## Data Integrity Rules

- 一个 `revision_id` 最多对应一个 bundle
- bundle 中的媒体 version 必须属于同一 target
- bundle 中 narration 的 `source_revision_id` 必须等于 bundle 的 `revision_id`
- 产品 bundle 的 preview asset `source_revision_id` 必须等于 bundle 的 `revision_id`
- 公司 bundle 的 `preview_asset_version_id` 必须为空
- 产品 bundle 的 `preview_asset_version_id` 必填
- 任何历史详情与重发流程都只能以 bundle 为唯一历史媒体来源
- 不允许在版本中心读取时退回 `live narration` 或 `live preview`

## Open Questions

- 无

## Design Blockers

- 无

