# Test Report：运行控制台真实数据 E2E

## 结论

- 状态：PASS
- 测试入口：`http://127.0.0.1:8098`
- 后端入口：`http://127.0.0.1:48098`
- 功能执行租户：`测试租户/aoteman`
- 复核租户：`芋道源码/admin`
- 真实 DR：未执行，仅验证候选、门禁、只读证据。

## 覆盖矩阵

| AC | 功能点 | 证据 |
|---|---|---|
| AC-01 | 站内信告警 | `AC-01 PASS alerts=20`，告警列表和站内信状态通过 |
| AC-02 | 责任人矩阵 | `AC-02 PASS ownerRows=3`，存在必需责任人行 |
| AC-03 | 决策向导 | `AC-03 PASS scenarios=6`，推荐动作通过 |
| AC-04 | 回滚候选 | `AC-04 PASS rollbackCandidates=1`，候选选择器通过且无旧手填镜像标签 |
| AC-05 | 恢复候选 | `AC-05 PASS restoreCandidates=1`，候选选择器通过且无旧手填备份输入 |
| AC-06 | 巡检报告 | `AC-06 PASS checks=4`，检查项状态集合通过 |
| AC-07 | 业务健康 | `AC-07 PASS items=7`，七项健康检查通过 |
| AC-08 | 探针状态 | `AC-08 PASS probes=9`，backend/frontend 探针通过 |
| AC-09 | 日志与磁盘风险 | `AC-09 PASS status=WARN`，容量指标和风险状态通过 |
| AC-10 | 备份演练 | `AC-10 PASS backupPoints=1`，manifest 或 checksum 证据通过 |
| AC-11 | 事故闭环 | `AC-11 PASS incident=E2E事故-1779866553908`，创建、记录处置、关闭门禁拒绝通过 |

## 命令证据

- `node tests\e2e\runtime-control-real-data-all-features.e2e.js` -> PASS，包含 `TEST_TENANT_PASS` 和 `YUDAO_ADMIN_VERIFY_PASS`。
- `node tests\e2e\runtime-control-foolproof-static.spec.js` -> PASS。
- `node --check tests\e2e\runtime-control-real-data-all-features.e2e.js` -> PASS。
- `node --check tests\e2e\runtime-control-rollback-app.e2e.js; node --check tests\e2e\runtime-control-restore-data.e2e.js` -> PASS。
- `mvn -pl yudao-module-infra -Dtest=RuntimeControlNotifyTemplateSeedTest test` -> PASS，2 tests passed，确认 seed 存在且禁止覆盖、启用或复活已有模板。
- `python -X utf8 -m pytest script\tests\test_runtime_control_notify_sql.py -q` -> PASS，2 tests passed，满足 SQL 变更的脚本级 TDD 门禁。
- `mvn -pl yudao-module-infra "-Dtest=RuntimeControlNotifyTemplateSeedTest,RuntimeStorageGuardServiceImplTest,RuntimeProbeServiceImplTest" test` -> PASS，6 tests passed。

## 最终环境恢复证据

- Docker Desktop 引擎一度停止 `int-ruoyi-mysql` 和 `int-ruoyi-redis`，导致最终 E2E setup 登录前置接口返回 500。
- 已恢复 Docker Desktop、启动 `int-ruoyi-mysql` / `int-ruoyi-redis`，并确认后端健康 `status=UP`、前端入口 HTTP 200。
- 恢复后最终 E2E 重新 PASS，输出 `AC-01 PASS` 到 `AC-11 PASS`、`TEST_TENANT_PASS`、`YUDAO_ADMIN_VERIFY_PASS`。

## 数据与副作用

- 测试租户执行了真实功能路径：补齐测试租户操作权限、owner matrix 测试数据，创建 E2E 事故并验证关闭门禁拒绝。
- 芋道源码/admin 阶段脚本监听 `/admin-api/infra/runtime-control/*` 请求并断言没有非 GET 写请求。
- 已知残余风险：`GET /capacity/status` 当前会保存采样快照，超阈值时还可能生成容量告警；本次目标只证明芋道/admin 复核路径可用且没有显式写接口调用。
- `RUNTIME_OPS_ALERT` seed 已改为 insert-only；若目标库存在同 code 模板，无论其是否被定制、停用或删除，本 SQL 都不会覆盖或复活。
- 未执行真实 destructive DR。
