# Execution Log

BDD: 奖项页签导入 -> Given 上传的 Excel 同时包含 `产品列表` 与 `奖项` 页签，且奖项行具备序号、中文名和 E 列首图 / When 用户在产品管理执行导入 / Then 系统导入并发布奖项资料，返回奖项导入统计和额外图片 warning。

BDD: 奖项导入缺必要数据必须失败 -> Given `奖项` 页签缺失、奖项序号缺失、中文名缺失或 E 列首图缺失 / When 用户导入 Excel / Then 后端返回明确错误，不静默跳过、不生成默认封面。

BDD: 展柜可选择奖项 -> Given 产品和奖项均有已发布资料 / When 用户在展柜选择器保存展项 / Then 展柜保存 `PRODUCT` 与 `AWARD` 混合项，并按 `itemType + itemId` 拦截重复项。

BDD: 发布包含奖项详情 -> Given 展柜中包含奖项且奖项具备名称、封面、讲解、语音和布局 / When 用户发布展厅 / Then 发布快照输出混合 `items`，并生成奖项详情文档。
