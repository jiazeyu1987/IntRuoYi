# Frontend Design

## Purpose and Scope

定义展厅后台“版本中心”前端方案，使 `公司信息` 与 `产品管理` 都能在独立工作台里完成历史版本浏览、当前内容版本对比、当前线上版本确认与一键重发。范围只覆盖 `yudao-ui-admin-vue3` 的后台管理界面，不改写 `Website` 前台公开页面。

## Evidence Reviewed

- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\showroom-admin\company\CompanyWorkbench.vue`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\showroom-admin\product\ProductDetailDialog.vue`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\showroom-admin\components\ProductListTable.vue`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\showroom-admin\history\CompanyHistoryWorkbench.vue`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\showroom-admin\product\ProductHistoryDrawer.vue`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\router\modules\showroom.ts`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\api\showroom-admin\index.ts`

## Route Decision

- 不采用 `/showroom/version-center/:targetType/:targetId` 这种动态路径。
- 最终定案为两个静态隐藏路由，共用同一页面组件 `src/views/showroom-admin/version-center/VersionCenterPage.vue`：
  - `/showroom/company/version-center/:companyId(\\d+)`
  - `/showroom/product/version-center/:productId(\\d+)`
- 固定 route name：
  - `ShowroomAdminCompanyVersionCenter`
  - `ShowroomAdminProductVersionCenter`
- 固定 meta：
  - 公司路由：`activeMenu: '/showroom/company'`
  - 产品路由：`activeMenu: '/showroom/product'`
  - 两条路由都带 `hidden: true`、`noCache: true`
  - 两条路由都写死 `meta.versionTargetType`，分别为 `COMPANY` 和 `PRODUCT`
- 返回行为写死：
  - 公司版本中心顶部“返回”只回 `/showroom/company`
  - 产品版本中心顶部“返回”只回 `/showroom/product`
  - 从 `ProductDetailDialog` 进入版本中心时，先关闭弹窗再切换到独立路由；返回后回产品列表页，不要求恢复旧弹窗态
- 这样做与当前系统匹配：
  - 现有菜单高亮依赖 `meta.activeMenu`
  - 当前产品详情是弹窗态，不是独立详情路由，不能设计成“依赖浏览器后退恢复旧弹窗”

## Entry Points

- `CompanyWorkbench`
  - 保留 `当前版本` 摘要
  - 新增按钮 `进入版本中心`
- `ProductListTable`
  - 行操作新增 `版本中心`
- `ProductDetailDialog`
  - 不再承担主历史浏览职责
  - 仅保留 `当前版本` 文本和 `进入版本中心` 快捷入口
- 旧入口处理：
  - `CompanyHistoryWorkbench` 退为待删除旧入口，不再作为主交互
  - `ProductHistoryDrawer` 退为待删除旧入口，不再作为主交互

## Version Semantics in UI

- `当前内容版本`
  - 来源：master current revision pointer
  - 公司取 `showroom_company.current_revision_id`
  - 产品取 `showroom_product.current_revision_id`
- `当前线上版本`
  - 来源：active showroom release source snapshot
  - 公司以当前 release 的 `companyRevisionId` 为准
  - 产品不能只看 revision 是否 `PUBLISHED`，也不能只看 product master 指针；必须同时满足：
    - revision 与 active release 中该产品实际进入当前 release 的 revision 一致
    - 产品确实出现在 current release 的产品集合里
- `当前 release`
  - 来源：`showroom_release_pointer` 指向的 active release
  - 头部展示 `releaseId`、`manifestHash`、`publishedAt`
- 头部显示规则：
  - 永远显示 `当前内容版本`
  - 若存在 current public，则同时显示 `当前线上版本`
  - 永远显示 `当前 release`
- 左侧历史 tag 规则：
  - `当前内容` 只标记 master current revision pointer 对应的历史项
  - `当前线上` 只标记 active release source snapshot 对应的历史项
  - 同一 revision 同时满足两者时并列显示两个 tag
  - `当前 release` 不在左栏做第三个 tag，只在头部和右侧摘要显示
- 右侧 diff 基线：
  - 固定使用 `当前内容版本`
  - 不把 `当前线上版本` 作为右侧主 diff 基线，避免“选中版本 vs 当前内容版本”和“选中版本 vs 当前线上版本”混在同一面板
  - 若 `当前线上版本` 与 `当前内容版本` 不一致，在右侧额外显示“当前线上摘要”卡片说明差异来源
- 首屏默认选中优先级：
  1. 路由 query 指定的 `revisionId`
  2. `当前线上版本`
  3. `当前内容版本`
  4. 最新一个可读历史 bundle

## Components

- `VersionCenterPage.vue`
  - 页面根组件
  - 负责解析静态路由、首屏加载、返回行为、刷新与发布动作协调
- `VersionCenterHeader.vue`
  - 显示标题、`当前内容版本`、`当前线上版本`、`当前 release`
- `VersionHistoryList.vue`
  - 左侧历史版本列表
  - 只展示满足版本中心读取条件的已发布 bundle
- `VersionSnapshotPreview.vue`
  - 中间主预览区
  - 展示所选版本的文字、内容图片、公开 release 预览资产摘要、双语语音
- `VersionDiffPanel.vue`
  - 右侧主对比区
  - 固定做“所选版本 vs 当前内容版本”
  - 若存在 `当前线上版本 != 当前内容版本`，补一块只读线上摘要
- `RepublishConfirmDialog.vue`
  - 展示一步到位发布说明、全局 release 重建提醒、阻断项
- `contracts.ts`
  - 固定定义 `VersionCenterHistoryItem`、`VersionCenterDetailRespVO`、`VersionCenterReleaseSummary`、
    `VersionCenterRepublishReadiness`、`VersionCenterBlocker`

## State and Data Flow

- 首屏加载流程：
  1. 从静态路由解析 `targetType` 与 `targetId`
  2. 调用 `GET /showroom/version-center/history`
  3. 根据 `query.revisionId > currentPublic > currentContent > firstItem` 选中左栏项
  4. 调用 `GET /showroom/version-center/detail`
- 历史列表必须直接返回首屏决策所需字段：
  - `revisionId`
  - `revisionNo`
  - `publishedAt`
  - `publishedBy`
  - `copiedFromRevisionId`
  - `currentContent`
  - `currentPublic`
  - `selectable`
  - `previewSummaryImageUrl`
  - `diffSummary`
- 详情接口作为右侧单一数据源，至少包含：
  - `targetSummary`
  - `selectedVersion`
  - `currentContentVersion`
  - `currentPublicVersion`
  - `currentRelease`
  - `fieldDiffs`
  - `permissions`
  - `republishReadiness`
- 图片展示规则必须与当前主系统对齐：
  - 公司内容图片区只认 company revision `cover_image`
  - 公司 current release 仍要单独展示 `company preview asset` 摘要，因为 release 构建强依赖它
  - 产品内容图区优先显示 revision `cover_image`
  - 产品公开展示预览仍显示 published preview asset，因为前台公开卡片与 release 资产都依赖它
- 发布流程：
  1. 用户点击 `发布为当前线上版本`
  2. 打开确认弹窗
  3. 弹窗明确提示“这是一步到位发布，但最终会触发全局 showroom release 重建”
  4. 弹窗展示本 target 阻断项和全局 release 阻断项
  5. 调用 `POST /showroom/version-center/republish`
  6. 成功后刷新 history + detail，不离开页面
- 桌面布局固定三栏：
  - 左栏：版本列表
  - 中栏：所选版本预览
  - 右栏：当前内容 diff + 当前 release 摘要 + 发布动作

## Error States

- 历史列表加载失败：
  - 阻断 alert
  - 不显示“空历史成功态”
- 目标对象存在已发布 revision 但缺版本中心可读 bundle：
  - 显示 `SHOWROOM_VERSION_CENTER_NOT_READY`
  - 明确列出缺失 revision 或缺失历史快照原因
- pre-migration 公司历史 revision 缺 authoritative snapshot：
  - 显示 `SHOWROOM_VERSION_COMPANY_SNAPSHOT_MISSING`
  - 不允许前端用当前 master 名称/类型兜底渲染
- 详情加载失败：
  - 左栏保留
  - 中右区显示错误面板
- 无权限发布：
  - 仍允许查看 history/detail
  - `发布为当前线上版本` 按钮禁用并展示原因
- republish 失败：
  - 弹窗保留失败原因
  - 若是全局 release 重建被无关 live source 阻断，错误面板必须展示 `GLOBAL_RELEASE` scope blocker

## Accessibility and Responsive Behavior

- 左栏历史项支持键盘聚焦与回车切换
- 内容图片和 preview asset 都必须带 `alt`
- 中英文语音使用原生 `<audio controls>`
- `当前内容`、`当前线上`、`当前 release` 不能只靠颜色区分，必须有文本标签
- 最小设计宽度 `1280px`

## Implementation Handoff Constraints

- 下一阶段实现必须按 `BDD + Strict TDD + Subagent-Driven Development` 执行
- 推荐前端子任务只负责：
  - 静态隐藏路由与入口切换
  - 版本中心三栏工作台
  - history/detail/republish UI 和 blocker 展示
- 前端实现开始前必须先写 BDD 场景：
  - 历史列表默认选中优先级
  - 当前内容版本与当前线上版本双标记
  - 历史版本预览与当前内容 diff
  - 一步到位 republish 后刷新当前 release
- 前端实现执行顺序固定为：
  - `BDD`
  - `RED`
  - `GREEN`
  - `REGRESSION`
- 若后端合同字段不足以直接落 `contracts.ts`，必须先回写设计文档，不允许前端临场猜 shape

## Open Questions

- 无

## Design Blockers

- 无
