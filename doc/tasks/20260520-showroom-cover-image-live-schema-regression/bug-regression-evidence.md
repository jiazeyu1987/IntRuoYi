# Bug Regression Evidence: showroom cover_image live schema regression

## Bug

showroom 产品管理页查询 `showroom_product_revision` 时再次出现 `Unknown column 'cover_image' in 'field list'`。

## Expected Behavior

真实运行库中的 `showroom_product_revision` 必须包含 `cover_image` 列，与源码中的数据对象、Mapper 和 SQL baseline 保持一致；产品管理页和产品分页接口不得因该字段缺失报错。

## Reproduction

- 历史真实运行日志 `D:\ProjectPackage\Int\IntRuoyi\output\runtime\backend-20260519-232741.out.log` 在 2026-05-19 23:32:00、23:39:46、23:39:51 记录了 `/admin-api/showroom/product/page` 触发的 `Unknown column 'cover_image' in 'field list'`。
- 当前调查时点再次使用真实后端 `http://127.0.0.1:48081` 登录并调用 `/admin-api/showroom/product/page?pageNo=1&pageSize=20&keyword=`，该错误已不再复现。

## Root Cause

- 历史故障的根因是 live `showroom_product_revision` 与源码 schema 基线曾发生漂移，查询 `cover_image` 时真实库缺列。
- 但在本次调查执行时，当前运行库 `127.0.0.1:23306/ruoyi-vue-pro` 已经包含 `cover_image`；说明这条 SQL 故障已在更早时点被修复，本次无需再次执行 `ALTER TABLE`。
- 浏览器当前停留在登录页的原因并非 `cover_image`，而是无关的前端错误：`ReferenceError: Cannot access 'remainingRouter' before initialization`。

## RED

- RED: `Select-String -Path D:\ProjectPackage\Int\IntRuoyi\output\runtime\backend-20260519-232741.out.log -Pattern "Unknown column 'cover_image'" -Encoding utf8 | Select-Object -Last 20` -> FAIL，历史真实日志明确存在 `showroom_product_revision` 的 `cover_image` 缺列错误。

## GREEN

- GREEN: PyMySQL `SHOW COLUMNS FROM showroom_product_revision` on `127.0.0.1:23306/ruoyi-vue-pro` -> PASS，结果包含 `cover_image`。
- GREEN: `POST http://127.0.0.1:48081/admin-api/system/auth/login` with `tenant-id: 1`, `admin/admin123` -> PASS，返回 `code=0`。
- GREEN: `GET http://127.0.0.1:48081/admin-api/showroom/product/page?pageNo=1&pageSize=20&keyword=` with bearer token -> PASS，返回 `code=0` 与真实产品数据。
- GREEN: 运行日志回查 -> PASS，`/admin-api/showroom/product/page` 在 2026-05-20 00:43:52、00:45:20、00:47:26 已连续成功完成。

## Risk

- 如果其他环境或其他本地 MySQL 实例尚未同步 `cover_image` 列，仍会复现同样的 SQLSyntaxErrorException。
- 当前 dev 前端另有 `remainingRouter` 初始化错误，会阻塞浏览器层面的产品页验证；它需要作为独立前端问题处理，不能再归因到 `cover_image`。

## Verification

- `SHOW COLUMNS FROM showroom_product_revision` on `127.0.0.1:23306/ruoyi-vue-pro` includes `cover_image`
- `POST http://127.0.0.1:48081/admin-api/system/auth/login` with `tenant-id: 1`, `admin/admin123` returns `code=0`
- `GET http://127.0.0.1:48081/admin-api/showroom/product/page?pageNo=1&pageSize=20&keyword=` returns `code=0`
- `output/runtime/backend-20260519-232741.out.log` shows `/admin-api/showroom/product/page` success at 2026-05-20 00:43:52, 00:45:20, and 00:47:26 Asia/Shanghai

## Blockers

- Unrelated frontend blocker: Playwright real-browser login reaches successful backend auth calls, but the dev frontend currently throws `ReferenceError: Cannot access 'remainingRouter' before initialization` and stays on the login page.
