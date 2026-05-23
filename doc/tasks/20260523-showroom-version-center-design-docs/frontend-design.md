# Frontend Design

## Purpose and Scope

定义展厅后台“版本中心”前端方案，使 `公司信息` 与 `产品信息` 在一个独立工作台内完成已发布历史版本浏览、当前版本对比、版本重发和前台发布结果确认。范围只覆盖 `yudao-ui-admin-vue3` 的展厅后台管理界面，不覆盖 `Website` 端展示逻辑重写。

## Evidence Reviewed

- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\showroom-admin\company\CompanyWorkbench.vue`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\showroom-admin\product\ProductDetailDialog.vue`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\showroom-admin\components\ProductListTable.vue`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\showroom-admin\history\CompanyHistoryWorkbench.vue`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\router\modules\showroom.ts`
- `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\api\showroom-admin\index.ts`

## Pages and Routes

- 新增隐藏管理路由：`/showroom/version-center/:targetType/:targetId`
- 路由命名：
  - `ShowroomVersionCenterCompany`
  - `ShowroomVersionCenterProduct`
- 路由组件固定为一个页面组件：`src/views/showroom-admin/version-center/VersionCenterPage.vue`
- 页面不嵌入现有 `CompanyWorkbench` 或 `ProductDetailDialog` 弹窗内部，必须独立承载，避免用户在详情页与版本页之间来回切换
- 入口位置：
  - `CompanyWorkbench` 顶部摘要区保留 `当前版本`，新增按钮 `进入版本中心`
  - `ProductListTable` 行操作新增 `版本中心`
  - `ProductDetailDialog` 不再承担主版本浏览职责，只保留 `当前版本` 文本与 `进入版本中心` 快捷入口
- 现有版本入口调整：
  - `CompanyWorkbench` 内联历史表降级为简要摘要或移除
  - `ProductDetailDialog` 当前 revision 下拉选择器移除
  - `CompanyHistoryWorkbench` 和 `ProductHistoryDrawer` 退为可删除旧入口，不再作为主交互

## Components

- `VersionCenterPage.vue`
  - 页面根组件
  - 负责路由参数解析、首屏加载、权限判断、发布动作协调
- `VersionCenterHeader.vue`
  - 显示目标对象标题、当前 revision、当前线上 release、是否可发布
- `VersionHistoryList.vue`
  - 左侧历史版本列表
  - 只展示已发布版本 bundle，不混入草稿 revision
- `VersionSnapshotPreview.vue`
  - 右侧主预览区
  - 展示选中历史版本的文字、图片和双语语音
- `VersionDiffPanel.vue`
  - 展示“选中历史版本 vs 当前版本”的差异
  - 差异分为字段差异、图片差异、语音差异
- `RepublishConfirmDialog.vue`
  - 承载“发布为当前线上版本”的确认与阻断信息
- `contracts.ts`
  - 统一定义 `VersionCenterHistoryItem`、`VersionCenterDetailRespVO`、`VersionCenterRepublishRespVO` 等前端类型

## State and Data Flow

- 首屏加载流程：
  1. 从路由读取 `targetType` 和 `targetId`
  2. 调用 `GET /showroom/version-center/history`
  3. 默认选中 `currentRevisionId` 对应的历史项；若不存在则选第一条
  4. 调用 `GET /showroom/version-center/detail`
- 历史列表返回的数据必须足以首屏渲染：
  - `revisionId`、`revisionNo`
  - `publishedAt`、`publishedBy`
  - `copiedFromRevisionId`
  - `previewImageUrl`
  - `narrationReady`
  - `diffSummary`
  - `currentContent`
  - `currentPublic`
- 详情接口返回的数据作为右侧单一数据源：
  - `selectedVersion`
  - `currentVersion`
  - `fieldDiffs`
  - `imageDiff`
  - `narrationDiff`
  - `releaseSummary`
  - `permissions`
  - `republishReadiness`
- 发布流程：
  1. 用户点 `发布为当前线上版本`
  2. 打开确认弹窗
  3. 弹窗展示：来源版本、新版本号规则、媒体完整性、将触发整包 release 重建
  4. 调用 `POST /showroom/version-center/republish`
  5. 成功后刷新 history + detail，不离开页面
  6. 头部当前版本标记与 release 信息立即刷新
- UI 固定三栏布局：
  - 左栏：版本列表，固定宽度
  - 中栏：选中版本预览
  - 右栏：当前版本对比和发布动作
- 移动端不是目标；后台桌面端最小宽度按 `1280px` 设计，小于该宽度时降为上下双列，不设计手机单独布局

## Error States

- 历史列表加载失败：
  - 显示阻断 alert，不展示空白成功态
- 当前 target 已发布 revision 数量与 bundle 数量不一致：
  - 显示 `SHOWROOM_VERSION_CENTER_NOT_READY`
  - 明确列出缺 bundle 的 revision 号
- 详情读取失败：
  - 保留左栏历史列表
  - 右侧展示错误面板，不切回当前 live 数据
- 无权限发布：
  - 仍允许看历史与对比
  - `发布为当前线上版本` 按钮禁用并显示原因
- 重发失败：
  - 弹窗保留失败原因
  - 页面状态不做局部乐观更新

## Accessibility and Responsive Behavior

- 左栏历史列表项支持键盘聚焦与回车切换
- 图片预览区必须带对象名 alt 文本
- 中英文语音都使用原生 `<audio controls>`，不自建无障碍差的播放器
- 对比区字段名、旧值、新值保持固定列顺序，支持键盘滚动
- 颜色标识不作为唯一信息来源，`当前版本 / 当前线上 / 来源版本` 还需有文本标签

## Open Questions

- 无

## Design Blockers

- 无

