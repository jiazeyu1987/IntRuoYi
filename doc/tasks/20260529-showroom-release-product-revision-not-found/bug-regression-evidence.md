# Bug Regression Evidence: 展厅发布产品版本缺失阻塞

## Bug

展厅发布失败，接口返回 `SHOWROOM_RELEASE_PRODUCT_BLOCKED: hallId=10 hallCode=hall_01 productId=252 productCode=product_001 reason=SHOWROOM_TARGET_NOT_FOUND: product revision not found`。

## Expected

测试租户 `122` 发布 `yingtai-showroom / TEST` 时，`hall_01` 绑定的 `product_001` 必须能解析到同租户的 current product revision、PUBLIC ZH/EN narration 和版本包；若缺失必须 fail-fast，不能跳过产品或生成残缺发布。

## Reproduction

`POST http://127.0.0.1:48081/admin-api/showroom/release/publish`，请求体 `{"siteKey":"yingtai-showroom","stage":"TEST"}`，请求头 `tenant-id=122`，登录用户 `aoteman/admin123`。修复前返回上述 `SHOWROOM_RELEASE_PRODUCT_BLOCKED`。

## Root Cause

`showroom_product.id=252` 属于测试租户 `122`，`current_revision_id=4574`；但 `showroom_product_revision.id=4574`、对应 narration `4203/4204`、version bundle `1353` 和 20 条 version audit 行被写在非法 `tenant_id=0`。租户隔离下发布器在 `tenant-id=122` 读取不到 current revision，因此报 `product revision not found`。

## RED:

- `POST /admin-api/showroom/release/publish` -> FAIL，返回 `SHOWROOM_RELEASE_PRODUCT_BLOCKED ... product revision not found`。
- `SELECT ... productId=252/current_revision_id=4574` -> FAIL，product tenant 为 `122`，revision tenant 为 `0`。
- `SELECT COUNT(*) current_revision_tenant_mismatch` -> FAIL，返回 `1`。

## GREEN:

- 精确数据修复事务 -> PASS，更新产品 revision 1 行、narration 2 行、version bundle 1 行、version audit 20 行到 `tenant_id=122`。
- `POST /admin-api/showroom/release/publish` -> PASS，返回 `releaseId=20260529T023815Z-2c8e98f943b3`、`documentCount=166`、`assetCount=506`。

## Verification

- `showroom_release_pointer` 中 `tenant_id=122 / yingtai-showroom / TEST / current` 已指向 `20260529T023815Z-2c8e98f943b3`。
- `current_revision_tenant_mismatch=0`。
- `showroom_product_revision`、`showroom_narration_version`、`showroom_version_bundle`、`showroom_version_audit` 的活跃 `tenant_id=0` 行均为 `0`。

## Blockers

当前无。本次为本地测试租户数据修复，没有生产代码变更；未运行 Maven 单元测试。
