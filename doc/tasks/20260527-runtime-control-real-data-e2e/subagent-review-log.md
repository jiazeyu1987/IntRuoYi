# Subagent Review Log：运行控制台真实数据 E2E

## Frontend Reviewer

- Agent：`019e6822-9554-7802-b404-1d7c855fc6ae`
- 结果：PASS
- 原始结论摘要：
  - `runtime-control-real-data-all-features.e2e.js` 显式要求 `RUNTIME_CONTROL_E2E_BASE_URL` 和 `RUNTIME_CONTROL_E2E_ACTION_ORIGIN`。
  - Playwright 通过页面登录并进入 `/infra/monitors/runtime-control`。
  - AC-01 到 AC-11 均有定义并由主流程逐项执行。
  - 芋道源码/admin 复核阶段监听 `/admin-api/infra/runtime-control/*`，断言非 GET 请求数量为 0。
  - 复核阶段校验 alerts、owner-matrix、wizard、rollback、restore、business-health、probes、capacity、backup、incidents 等只读响应。
- 残余风险：
  - 只读断言按 HTTP 方法判断，不能证明某个 GET 接口在服务端没有副作用。
  - 测试租户 owner matrix 数据由 API 准备；AC-02 页面验证本身仍是 UI 和真实响应断言。

## Backend Reviewer Initial

- Agent：`019e682b-b2c5-73e1-a3f3-ab6764cfd15f`
- 结果：FAIL
- 原始结论摘要：
  - BDD 覆盖 AC-01 到 AC-11，RED/GREEN 记录存在。
  - SQL seed 能在模板完全不存在时补齐 `RUNTIME_OPS_ALERT`。
  - 失败点 1：文档缺少独立 subagent 原始输出和复审闭环证据。
  - 失败点 2：SQL seed 中 unconditional `UPDATE system_notify_template WHERE code = 'RUNTIME_OPS_ALERT'` 可能覆盖定制模板、重新启用被人工停用或删除的模板，且表结构没有 code 唯一约束时可能更新重复 code 行。
  - 失败点 3：`RuntimeControlNotifyTemplateSeedTest` 只做字符串包含断言，未覆盖无副作用约束。
- 修复动作：
  - 新增本文件记录 subagent 原始 review 结论和闭环。
  - SQL seed 改为 insert-only，只在完全不存在 `RUNTIME_OPS_ALERT` 时插入。
  - `RuntimeControlNotifyTemplateSeedTest` 增加 `action`、`WHERE NOT EXISTS`、精确 code scope、无 `UPDATE`、无 overwrite-style upsert 断言。
  - 重新运行 `mvn -pl yudao-module-infra -Dtest=RuntimeControlNotifyTemplateSeedTest test` -> PASS，2 tests passed。
