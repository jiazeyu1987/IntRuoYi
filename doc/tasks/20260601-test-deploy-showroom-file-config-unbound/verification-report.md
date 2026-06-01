# 测试服展厅封面与音频复核报告

## Verdict

PASS。

本次没有重跑完整发布包恢复流程，只做轻量复核。结论是：测试服当前文件配置、产品封面、产品中英音频均可访问；用户截图中的 `加载失败` 状态在当前测试服真实页面未复现。

## Objective

确认 `172.30.30.58` 测试服展厅产品页不再因为文件存储配置错误导致公司/产品封面或声音加载失败。

## Evidence

| 检查项 | 结果 |
| --- | --- |
| 文件配置 | `infra_file_config.id=28` 的 `endpoint=http://host.docker.internal:9000`，`domain=http://172.30.30.58:9000/yudao`，`has_localhost=0` |
| 封面 HTTP 抽样 | `product_003` 封面 `http://172.30.30.58:8081/admin-api/infra/file/28/get/...png` 返回 `HTTP/1.1 200`，`Content-Type: image/png` |
| 音频 HTTP 抽样 | `product_001` 至 `product_008` 的最新中英音频共 14 条，代理地址全部 `HTTP/1.1 200` / `audio/vnd.wave`，MinIO 直连全部 `HTTP/1.1 200 OK` / `audio/x-wav` |
| 真实浏览器页面 | Playwright 登录 `http://172.30.30.58:8081/showroom/product` 后，页面 `加载失败` 数量为 `0`，可见封面图片 `20` 张，失败图片 `0`，封面请求失败数 `0` |

## Audio Sample Detail

| 产品 | 语言 | 文件 ID | 时长秒 | 代理结果 | 直连结果 |
| --- | --- | ---: | ---: | --- | --- |
| product_001 | EN | 9198110021400 | 228 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_001 | ZH | 9198110021399 | 78 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_003 | EN | 4394 | 170 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_003 | ZH | 4393 | 57 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_004 | EN | 4396 | 233 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_004 | ZH | 4395 | 68 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_005 | EN | 4398 | 550 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_005 | ZH | 4397 | 146 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_006 | EN | 4400 | 139 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_006 | ZH | 4399 | 45 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_007 | EN | 4402 | 384 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_007 | ZH | 4401 | 95 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_008 | EN | 4404 | 209 | `200 audio/vnd.wave` | `200 audio/x-wav` |
| product_008 | ZH | 4403 | 60 | `200 audio/vnd.wave` | `200 audio/x-wav` |

## Browser Evidence

Playwright 真实页面复核摘要：

```json
{
  "url": "http://172.30.30.58:8081/showroom/product",
  "loadFailedCount": 0,
  "visibleCoverImages": 20,
  "badImages": [],
  "imageResponseCount": 20,
  "failedRequests": []
}
```

## Residual Risk

未执行完整发布包恢复流程，因为用户明确指出完整测试耗时较长。本次结论只覆盖当前测试服运行状态与关键媒体访问链路；完整发布流程仍由已提交的发布脚本回归测试与下一次实际发布闸门保障。
