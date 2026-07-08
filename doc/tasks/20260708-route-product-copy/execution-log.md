# Execution Log: 工艺路线关联产品行复制

BDD: route_product_copy_clones_product_and_bom -> Given 用户在工艺路线编辑页打开关联产品 Tab / When 点击某行复制并选择新产品 / Then 新产品关联被创建，生产参数继承源行，源产品 BOM 配置同步复制到目标产品。

BDD: route_product_copy_rejects_invalid_target -> Given 用户复制关联产品 / When 未选择目标产品或目标产品已被其它路线关联 / Then 后端直接返回校验错误，前端不关闭弹窗且不伪造成功。

RED: `mvn -pl yudao-module-mes "-Dtest=MesProRouteProductServiceImplTest,MesProRouteVersionAndCopyTest" test` -> FAIL, `MesProRouteProductCopyReqVO` 和 `copyRouteProduct` 服务能力不存在，新增测试无法编译。

GREEN: `mvn -pl yudao-module-mes "-Dtest=MesProRouteProductServiceImplTest" test` -> PASS, 4 tests, 0 failures, 0 errors；覆盖成功复制产品+BOM、源关联不存在、目标产品重复、启用路线禁止复制。

GREEN: `mvn -pl yudao-module-mes "-Dtest=MesProRouteProductServiceImplTest" test` -> PASS, 6 tests, 0 failures, 0 errors；补充覆盖关联产品新增、修改与复制三条路径。

GREEN: `mvn -pl yudao-module-mes "-Dtest=cn.iocoder.yudao.module.mes.MesProRouteVersionAndCopyTest" test` -> PASS, 6 tests, 0 failures, 0 errors；原整条路线复制和版本复制回归未破坏。

CHANGE: 新增 `POST /mes/pro/route-product/copy`，请求体包含 `sourceRouteProductId`、`targetItemId` 与可选生产参数；服务层复制源产品关联并同步复制源产品在当前路线下的 BOM 配置到目标产品。

GREEN: task-closeout-cleanup preview -> PASS, 仅保留任务核心文档、正式测试和生产代码；无本任务临时产物需要清理。
