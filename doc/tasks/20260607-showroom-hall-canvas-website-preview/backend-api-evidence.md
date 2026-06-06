# Backend API Evidence：展柜画布候选产品补充封面图字段

## Summary

`GET /showroom/hall/product-options` 现在返回 `previewImageUrl`，供管理端画布 `Website 预览` 模式直接显示产品封面。

## RED

- 变更前 `HallProductOptionRespVO` 只有 `productId/productCode/nameCn/revisionNo/incomplete/hallIds`，没有封面字段。

## GREEN

- `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomHttpApiIntegrationTest#hallProductOptionsShouldReturnCandidateRowsWithHallIdsInSingleCall" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS

## Verification

- 有封面时：接口返回产品当前展示版本 `cover_image` 对应的 `previewImageUrl`。
- 无封面时：接口返回空字符串，由前端显式占位。
- `updateHallCanvasLayout` 请求响应契约未变。

## Notes

- 曾尝试运行整个 `ShowroomHttpApiIntegrationTest` 类，但当前仓库存在与本任务无关的既有失败，不能作为本任务回归结论。
