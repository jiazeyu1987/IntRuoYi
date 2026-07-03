# Bug Regression Evidence

## Bug Summary

点击 DCC 产品目录“注册证有效期”按钮后，列表中的 `2027.9.8` 与 NMPA 注册证页面中的 `2027-09-08` 表示同一天，但当前比对结果显示红色不一致。

## Expected Behavior

同一年月日即使使用 `.`、`-`、`/` 或中文年月日分隔，也必须归一化为 ISO 日期并返回 `MATCH`；前端按既有 `MATCH` 状态显示绿色。

## Reproduction

- 页面路径：DCC 基础数据 / 产品目录，点击“注册证有效期”。
- 样例：心脏瓣膜球囊扩张导管，NMPA 页面有效期 `2027-09-08`，列表有效期 `2027.9.8`。

## Root Cause

真实 NMPA 链接服务端抓取被站点拦截返回 `HTTP 412`，后端不会拿到可解析详情正文。现有后端日期归一化本身已支持 `2027.9.8` 与 `2027-09-08`；误报红色来自前端把 `FETCH_FAILED` 和 `MISMATCH` 共用红色样式。

## Regression Test

`DccProductCatalogRegistrationExpiryCompareServiceTest#compareRegistrationExpiryShouldReturnMatchForNmpaHyphenDateWhenLocalUsesDots`

## RED

RED: `mvn -pl yudao-module-dcc "-Dtest=DccProductCatalogRegistrationExpiryCompareServiceTest#compareRegistrationExpiryShouldReturnMatchForNmpaHyphenDateWhenLocalUsesDots" test` -> 未复现 FAIL；该聚焦测试首次即 PASS，证明“点分日期 vs 短横线日期”不是当前红色问题根因。

## GREEN

GREEN: `mvn -pl yudao-module-dcc "-Dtest=DccProductCatalogRegistrationExpiryCompareServiceTest#compareRegistrationExpiryShouldReturnMatchForNmpaHyphenDateWhenLocalUsesDots" test` -> PASS

## Verification

- 后端聚焦回归：`compareRegistrationExpiryShouldReturnMatchForNmpaHyphenDateWhenLocalUsesDots` -> PASS
- 前端静态契约：`node tests/e2e/dcc-basic-data-product-catalog-static.spec.js` -> PASS

## Risk And Regression Scope

- 风险范围：仅 DCC 产品目录注册证有效期比对接口的日期解析与状态返回。
- 不改动前端上色合同；前端仍按 `MATCH` 绿色、`MISMATCH/FETCH_FAILED` 红色。
- 不引入 fallback、mock 或异常吞并。

## Blockers And Follow-Up

- 阻塞仍在：NMPA 外站直接抓取当前返回 `HTTP 412`，若后续需要服务端真正判定绿色，需单独解决外站反爬或找到稳定公开详情接口。
