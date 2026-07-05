# 展厅旧 product 编号到当前 INT 编号映射

## 任务目标
- 在展厅产品列表中补充旧底表编号 product_XXX 与当前 INT-* 产品编号的对应关系。
- 后续导入桌面 展厅讲解软件产品资料更新底表.xlsx 时，可以用 product_XXX 精确定位当前 INT-* 产品。
- 映射必须失败快：找不到、重复或冲突时导入失败并返回明确清单，不做猜测匹配。

## 经验门禁
- PowerShell/中文文件读写：已读取 docs/powershell-memory.md，中文文本必须显式 UTF-8。
- 后端/API变更：使用 BDD + 严格 TDD，先写失败测试再实现。
- 数据库/schema变更：如需新增字段/表，先核真实 schema 与迁移路径，并记录回滚风险。

## 里程碑
1. 定位产品列表、导入解析、产品持久化结构 - 已完成
2. 设计旧编号映射字段/契约与失败规则 - 已完成
3. 编写 RED 测试覆盖 product_XXX -> INT-* 导入 - 已完成
4. 最小实现并回归导入/列表接口 - 已完成
5. 归档验证并提交 - 已完成

## 预期验证
- 产品列表能看到或返回旧 product_XXX 映射。
- 导入旧底表时，product_XXX 能精确映射到当前 INT-* 产品。
- 未配置映射、重复映射、product_XXX 不存在时导入失败并给出清单。

## 设计约束检查
- 是否引入 fallback/降级/吞异常：否。
- 是否从根因和长期维护角度解决：是，采用显式映射，不猜测旧编号到新编号。
- 是否存在临时补丁或绕过：否。

## 当前状态
- 2026-07-05 18:32:29 +08:00：任务创建，开始定位现有产品导入/列表代码。
- 2026-07-05 19:30:28 +08:00：已完成旧编号字段、列表展示、旧底表导入映射与缺失映射失败规则；后端回归通过。
- 2026-07-05 19:34:00 +08:00：任务清理预览通过，无需删除临时产物；任务完成。
- 2026-07-05 20:36:30 +08:00：根据新增要求补强导入门禁：旧底表 `product_*` 不允许命中旧主产品，必须映射到当前 `INT-*`，保证导入后唯一 INT 数量与唯一 product 数量一致。

## 已完成工作
- 产品持久化模型新增 `legacyProductCode`，数据库新增 `legacy_product_code` 与租户内唯一索引。
- 产品列表、详情、草稿保存接口透出并保存旧底表编号，前端列表增加“旧产品编号”列。
- 桌面旧底表导入时，`product_XXX` 仅通过显式旧编号映射定位当前 `INT-*` 产品；缺失、重复或映射到非 `INT-*` 时失败快。
- 导出产品 Excel 保持原列顺序，不把内部映射字段写入旧底表列，避免破坏现有导入导出契约。

## 最终验证
- `mvn -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest#importBaseWorkbookShouldResolveLegacyProductCodeToCurrentIntProduct+importBaseWorkbookShouldFailWhenLegacyProductCodeHasNoMapping+exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns test` -> PASS。
- `mvn -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest#importBaseWorkbookShouldRejectOldProductCodeWhenItDoesNotResolveToCurrentIntProduct+importBaseWorkbookShouldResolveLegacyProductCodeToCurrentIntProduct+importBaseWorkbookShouldFailWhenLegacyProductCodeHasNoMapping+exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns test` -> PASS。
- `pnpm ts:check`（`NODE_OPTIONS=--max-old-space-size=8192`）-> PASS。

## 结论
- 已完成，可以做到：先在展厅产品列表维护 `product_XXX -> INT-*` 映射，后续导入桌面 `展厅讲解软件产品资料更新底表.xlsx` 时按该映射更新当前 `INT-*` 产品。
- 已补强：旧底表导入时唯一 `product_*` 必须解析到唯一当前 `INT-*`，不能直接命中旧 `product_*` 主产品导致导入后 `INT-*` 数量少于 `product_*` 数量。

## 名称一致映射收口（2026-07-05）

### 目标
- 按桌面 `展厅讲解软件产品资料更新底表.xlsx` 中的 `product_*` 名称，在当前 `INT-*` 产品中建立旧编号对应关系。
- 强约束：只允许 `product_*` 名称与 `INT-*` 当前产品名称一致的映射写入 `legacy_product_code`，不得按同编号 X 猜测。

### 当前结果
- 本地库已写入并验证通过：每个租户 {'1': 143, '122': 143} 条映射。
- 总写入映射行：286。
- 已接受映射类型：{'MATCH_FULL_NAME_UNIQUE': 246, 'MATCH_CN_UNIQUE': 32, 'MATCH_FULL_NAME_GROUP_ORDERED': 8}。
- 剩余未映射 product 行/租户：{'1': 13, '122': 13}。
- 剩余原因分类：{'UNMAPPED_NO_EXACT_CN': 18, 'UNMAPPED_NAME_CARDINALITY_CONFLICT': 8}。

### 设计约束检查
- 是否引入 fallback/降级/吞异常：否。未按编号猜测，未把名称不一致数据强行映射。
- 是否从根因和长期维护角度解决：是。导入逻辑改为批量预构建名称一致映射，显式已有 legacy 映射优先；同名等量组按编号排序只在名称完全一致且两边数量一致时生效。
- 是否存在临时补丁或绕过：否。剩余名称不一致项以阻塞清单输出，不静默处理。

### 产物
- 映射明细：`doc/tasks/20260705-showroom-legacy-product-code-mapping/product-int-name-cardinality-mapping.csv`
- 未映射阻塞清单：`doc/tasks/20260705-showroom-legacy-product-code-mapping/product-int-name-unmapped-blockers.csv`
- 本地库验证：`doc/tasks/20260705-showroom-legacy-product-code-mapping/product-int-name-current-db-verification.json`
- SQL 回填脚本：`sql/mysql/20260705_showroom_legacy_product_code_name_backfill.sql`

### 当前状态
- 部分完成：名称一致且可证明一一对应的 `product_* -> INT-*` 已完成。
- 未完成：每租户 13 个 `product_*` 因名称不一致或同名数量冲突未自动映射，需业务确认是否改 INT 名称、改底表名称，或提供人工映射表。

## 剩余未映射人工确认模板（2026-07-05）

### 当前进展
- 已生成人工确认模板，用于处理严格名称规则下不能自动映射的剩余行。
- 唯一未映射 product 行数：24；按租户统计：{'1': 12, '122': 12}。
- 原因分类：{'UNMAPPED_NO_EXACT_CN': 18, 'UNMAPPED_NAME_CARDINALITY_CONFLICT': 6}。

### 模板产物
- Excel 模板：`doc/tasks/20260705-showroom-legacy-product-code-mapping/product-int-name-manual-decision-template.xlsx`
- CSV 模板：`doc/tasks/20260705-showroom-legacy-product-code-mapping/product-int-name-manual-decision-template.csv`
- 只读 SQL 注释模板：`sql/mysql/20260705_showroom_legacy_product_code_manual_decision_template.sql`

### 门禁结论
- 不自动写入剩余项：这些行要么名称不完全一致，要么同名候选数量无法证明唯一对应。
- 若继续完成全量目标，需要业务在模板的 `manual_decision_*` 列确认：目标 INT 编号、采用哪一侧名称作为最终一致名称、备注。

## 剩余未映射人工确认模板 v2（2026-07-05）

### 当前进展
- 已生成增强版人工确认模板，补充同编号候选、未占用候选、候选占用状态、底表重复编码诊断。
- 唯一未映射 product 行数：24；按租户统计：{'1': 12, '122': 12}。
- 决策分类：{'同 X 候选名称不一致，需确认改名方向后映射': 16, '多个未占用同名候选，必须人工选 INT': 4, '先处理底表重复 product_code，再决定映射': 2, '同名候选已被其它 product 占用，必须人工调整占用关系': 2}。
- 底表重复 product 编码：{'product_081': 2}。

### v2 产物
- Excel 模板：`doc/tasks/20260705-showroom-legacy-product-code-mapping/product-int-name-manual-decision-template-v2.xlsx`
- CSV 模板：`doc/tasks/20260705-showroom-legacy-product-code-mapping/product-int-name-manual-decision-template-v2.csv`
- JSON 摘要：`doc/tasks/20260705-showroom-legacy-product-code-mapping/product-int-name-manual-decision-template-v2.json`

### 继续门槛
- 这些剩余项仍未写库；必须先在 `manual_decision_*` 列确认目标 INT、最终一致名称和处理动作。
- 对名称不一致项，需要先确认是改底表名称、改 INT 当前产品名，还是业务指定不映射。
- 对重复 `product_081`，需要先消除或明确重复编码的业务含义，再生成正式回填 SQL。

## 人工确认 SQL 生成器（2026-07-05）

### 当前进展
- 已新增 `script/showroom_generate_manual_legacy_mapping_sql.py`。
- 生成器只读取人工确认表，不直接写数据库。
- 未填写 `manual_decision_*` 时阻塞：status=BLOCKED，blocker_count=24。
- 只有确认了目标 INT、最终一致名称和动作后，才会生成正式 SQL。

### 动作门禁
- `MAP_ONLY_NAMES_ALREADY_EQUAL`：候选 INT 当前名称必须已经等于 product 名称。
- `RENAME_INT_TO_PRODUCT_NAME_AND_MAP`：生成 SQL 会先把 INT 当前版本名称改成 product 名称，再写 `legacy_product_code`。
- 任一行最终中文名不等于 product 中文名时直接失败，不生成 SQL。
