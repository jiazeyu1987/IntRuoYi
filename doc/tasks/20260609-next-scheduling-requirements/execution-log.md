# 下次排产任务需求文档整理执行日志

## 2026-06-09

- BDD: 产品路线主数据可支撑排产 -> Given 产品代码、规格型号、工艺路线和工序产能已维护 When 计划员选择订单参与排产 Then 系统能按产品找到有效路线，并按工序编号匹配设备或人工产能。
- BDD: 承诺交期驱动排产风险 -> Given 订单存在承诺交期和优先级 When 系统生成排产计划 Then 系统反推计划开始时间，并在无法满足承诺交期时提示延迟风险和可调整方向。
- BDD: 每日报工驱动重排看板 -> Given 前一天存在报工完成量和偏差 When 系统每日重算排产计划 Then 看板展示提前、准时、延迟订单及其原因。
- READONLY: 已检查现有 `docs/product/prd.md`、`docs/product/user-flows.md`、`docs/product/acceptance-criteria.md`，确认当前文档偏自动排产第一版，本次新增任务级下一轮需求，不直接覆盖既有总 PRD。
- GREEN: `python C:\Users\BJB110\.codex\skills\product-requirements-docs\scripts\validate_product_requirements.py --root doc\tasks\20260609-next-scheduling-requirements` -> PASS。
- GREEN: `rg --no-ignore -n "复制|路线编号|批量|反向查询|订单池|MAS|产能|优先级|金蝶|承诺交期|延迟风险|报工|其他出库" doc\tasks\20260609-next-scheduling-requirements` -> PASS，产品方主需求均有覆盖。
