# Task: Showroom Public Display Pure Frontstage Contract

## Goal

让 `D:\ProjectPackage\Website` 作为纯展示前端时，能够只依赖 `IntRuoyi` 的匿名公开展示接口读取公司、展厅、产品、详情与讲解数据，不再要求前端本地拼装业务文案或本地语音合成。

## Scope

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\main\java\**`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-showroom\src\test\java\**`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260521-showroom-public-display-pure-frontstage\**`

## Non-Scope

- 不引入 fallback、mock、默认成功或本地替代数据。
- 不修改数据库 schema。
- 不为匿名前台开放非展示管理接口。

## Milestones

1. 审计当前公开 display 接口与匿名权限缺口。
2. 先补 RED 契约测试，锁定前台纯展示所需匿名读取范围。
3. 最小实现匿名访问与必要 display 合同补充。
4. 跑通定向测试并回写证据。

## Expected Verification

- `mvn -pl yudao-module-showroom "-Dtest=ShowroomDisplayCompanyAnonymousContractTest,ShowroomHttpApiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260521-showroom-public-display-pure-frontstage\backend-api-evidence.md`

## Current Status

- Status: Blocked
- Completed work:
  - 已确认当前仅 `display/company` 与 `display/app-config` 支持匿名。
  - 已确认 Website 纯展示化还需要匿名读取 hall/product/narration 数据。
- Remaining blockers:
  - 2026-05-21 按当前用户优先级切换，先处理 `展厅公司 -> 生成语音` 的 `SHOWROOM_AUDIO_GENERATION_FAILED / aliyun_nls_tts_failed status=414` 缺陷；本任务在回归测试与最小合同实现前暂时阻塞。
  - 待恢复本任务时先补 RED 测试并实现最小后端合同放通。
