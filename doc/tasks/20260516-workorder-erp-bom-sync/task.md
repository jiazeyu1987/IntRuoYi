# Task: 工单详情 ERP 同步 BOM 后端

## Goal

为 MES 生产工单提供工单级 `ERP同步BOM` 接口：按工单产品编号查询 Kingdee 已审核且唯一版本的 BOM，覆盖当前工单 BOM，并驱动物料需求随工单 BOM 一起刷新。

## Scope

- 在 `yudao-module-erp` 新增 Kingdee BOM 查询客户端、DTO 与 `bom.query-limit` 配置校验。
- 在 `yudao-module-mes` 新增工单级 ERP BOM 同步服务、控制器接口、响应 VO 与 fail-fast 校验。
- 仅复用现有工单 BOM 表；不新增数据库表。
- 真实运行时若缺少本地 MES 物料映射，必须直接失败并暴露缺失编码。

## Previous Task Check

- Previous backend task: `doc/tasks/20260515-electronic-batch-record-image-timeout-logging/task.md`
- Status before this task: completed.
- Impact: no unfinished latest backend task blocked this delivery.

## Milestones

- [x] M1: Create backend task directory, task doc, execution log, and evidence file.
- [x] M2: Record BDD scenarios and RED evidence for the BOM client and sync service.
- [x] M3: Implement Kingdee BOM query client, DTOs, and config validation.
- [x] M4: Implement MES work-order BOM sync service, endpoint, and fail-fast validations.
- [x] M5: Run targeted backend verification and update evidence.
- [ ] M6: Commit only backend files produced by this task.

## Expected Verification

- `mvn --% -pl yudao-module-erp -Dtest=ErpKingdeeBomClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- `mvn --% -pl yudao-module-mes -Dtest=MesKingdeeWorkOrderBomSyncServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Current Status

Completed for code delivery. The backend client, sync endpoint, fail-fast validations, and targeted tests are in place. Real-page invocation from the frontend reaches the endpoint and now fails for the sampled work order only because ERP child material codes `A002.09.001.000021` and `A002.11.001.000012` are not mapped to local MES items, which is the intended fail-fast behavior.

## Blocker And Impact

- Blocker: the sampled live ERP BOM still contains child material codes that do not exist in local MES item master data.
- Impact: the feature is implemented and verified through tests plus real UI request flow, but real sync success for that sampled work order is blocked until those MES items are created or synced locally.

## Final Verification Result

- RED: backend test-first stage initially failed because `ErpKingdeeBomClientImpl`, `ErpKingdeeBomLine`, `MesKingdeeWorkOrderBomSyncServiceImpl`, and `ErpKingdeeProperties#getBom()` did not exist.
- GREEN: `mvn --% -pl yudao-module-erp -Dtest=ErpKingdeeBomClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- GREEN: `mvn --% -pl yudao-module-mes -Dtest=MesKingdeeWorkOrderBomSyncServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- GREEN: live frontend request hit `/admin-api/mes/pro/work-order/903245/sync-erp-bom` and surfaced the missing-item blocker instead of silently downgrading.
