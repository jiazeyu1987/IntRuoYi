# Backend API Evidence

## Acceptance

- Scope: MES production work order page query.
- API contract: `/mes/pro/work-order/page` accepts selected product candidate IDs in addition to existing `productId`.
- Data contract: all product filters resolve to `mes_pro_work_order.product_id`; no schema migration required.
- Auth and permissions: unchanged, still requires `mes:pro-work-order:query`.
- Validation and error behavior: conflicting product IDs produce an empty product ID set for the mapper, not a silent downgrade to one condition.
- Required services and fixtures: existing `MesProWorkOrderServiceImplTest` Mockito fixtures.
- Observability touchpoints: no new logging required for this query-only filter.

## Contract

- Request contract: `MesProWorkOrderPageReqVO` includes `productNameFilterId` and `productCodeFilterId`.
- Query contract: service resolves `productId`, `productNameFilterId`, and `productCodeFilterId` into one product filter; inconsistent IDs do not fall back to another product.
- Persistence contract: mapper continues filtering by `MesProWorkOrderDO.productId`; no table or migration changes.

## BDD

BDD: 候选产品 ID 过滤生产工单分页 -> Given 前端选择产品名称或产品编码候选 / When 调用 `/mes/pro/work-order/page` / Then 后端按候选产品 ID 过滤生产工单。

BDD: 多个产品过滤条件保持一致 -> Given 请求同时包含现有产品选择器和候选产品 ID / When 产品 ID 一致 / Then 后端按该产品 ID 查询；When 产品 ID 不一致 / Then 返回空结果，不静默改用某一个条件。

## RED

RED: `mvn.cmd -pl yudao-module-mes -Dtest=MesProWorkOrderServiceImplTest test` -> FAIL，分页 VO 缺少新增候选 ID setter。

## GREEN

GREEN: `node yudao-module-mes/src/test/js/workorder-product-candidate-filters-static.spec.cjs` -> PASS。

GREEN: `mvn.cmd -pl yudao-module-mes -DskipTests compile` -> PASS。

## Verification

- Verification: static backend contract plus main-code compile passed.
- Blockers: `MesProWorkOrderServiceImplTest` cannot currently be executed through Maven because unrelated `ThirdPartyFeedbackImportServiceImplTest` does not compile in this module.
