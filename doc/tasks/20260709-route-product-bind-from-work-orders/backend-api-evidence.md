# Backend API Evidence: 生产订单补齐工艺路线关联产品

## Scope

- Endpoint: `POST /mes/pro/route-product/bind-from-work-orders`
- Permission: `mes:pro-route:update`
- Service: `MesProRouteProductService`
- Data contract: route name -> `mes_md_item.name` -> `mes_pro_work_order.product_id` -> `mes_pro_route_product.item_id`

## Contract

- Request: `{ "routeId": number }`
- Response: `{ routeId, routeName, matchedCount, existingCount, createdCount, itemCodes }`
- Validation: missing route, empty route name, no matched work order product, and product bound to another route fail fast.
- No fallback: no fuzzy matching, no status fallback, no mock success, no partial insert on conflict.

## BDD

- BDD: 按路线名称补齐生产订单产品 -> Given 当前工艺路线名称等于生产订单产品名称 / When 用户点击从生产订单补齐产品 / Then 系统将匹配产品编号补齐到当前路线关联产品。
- BDD: 无匹配生产订单产品时失败 -> Given 没有生产订单产品名称等于当前工艺路线名称 / When 用户点击补齐 / Then 接口返回明确错误且不新增关联产品。
- BDD: 产品已绑定其他路线时失败 -> Given 匹配产品已关联其它工艺路线 / When 用户点击补齐 / Then 接口返回冲突产品编码且本次不部分写入。
- BDD: 已有关联产品不重复新增 -> Given 匹配产品已关联当前路线 / When 用户点击补齐 / Then 系统计入已存在数量并只新增缺失产品。

## Evidence

- RED: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProRouteProductBindFromWorkOrdersTest" test` -> FAIL，缺少批量补齐 VO、service method、controller endpoint。
- GREEN: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProRouteProductBindFromWorkOrdersTest" test` -> PASS，4 tests。
- Verification: 新增接口 `POST /mes/pro/route-product/bind-from-work-orders` 使用 `mes:pro-route:update` 权限，按精确路线名称匹配生产订单产品，不做模糊匹配、状态 fallback 或部分写入。
- Blockers: 无。
