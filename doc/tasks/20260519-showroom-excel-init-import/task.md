# 任务：展厅 Excel 初始化导入

## 目标

将 `D:/ProjectPackage/Int/IntRuoyi/resource/展厅产品与描述清单.xlsx` 的数据一次性初始化为展厅管理与产品管理的正式业务数据，并保持现有前端接口契约不变。

## 范围

- 将 showroom 的 company/product/hall 读写改为数据库持久化。
- 提供一份可重复验证的 Excel seed 生成脚本。
- 导入 166 条产品、8 个展厅、15 个公司主数据及其映射关系。
- 保持 `GET /admin-api/showroom/product/page`、`GET /admin-api/showroom/hall/page`、`GET /admin-api/showroom/company/current` 的外部契约不变。

## 里程碑

- [ ] M1: 补齐 showroom 持久化数据对象、Mapper 和基础读取/写入能力。
- [ ] M2: 实现 Excel 解析与种子生成脚本。
- [ ] M3: 实现一次性初始化导入与完整回滚保护。
- [ ] M4: 补充测试并验证 API 和前端冒烟。
- [ ] M5: 记录验证结果并完成收尾。

## 预期验证

- `mvn -pl yudao-module-showroom test`
- 认证后 `GET /admin-api/showroom/product/page` 返回 166 条产品
- 认证后 `GET /admin-api/showroom/hall/page` 返回 8 个展厅
- 前端 `showroom-admin` 页面展示产品/展厅摘要计数

## 当前状态

阻塞。2026-05-19 因用户临时切换优先级，当前线程先处理中断后的“批量重置现有用户默认密码”任务；本任务保留现状，待用户恢复优先级后继续。

## 阻塞与影响

- 阻塞原因：当前线程优先级切换到用户密码批量重置，未继续投入本任务实现。
- 当前影响：展厅 Excel 初始化导入链路仍未完成，`showroom` 持久化导入、166 条产品/8 个展厅/15 个公司初始化数据以及对应 API/前端冒烟验证仍不能宣称完成。
