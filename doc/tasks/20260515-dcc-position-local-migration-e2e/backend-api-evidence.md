# Backend API Evidence

## Scope

- Live runtime contract: `GET /dcc/approval-positions`
- Live one-time import contract: `POST /dcc/approval-positions/import-intauth`
- Source contract used only during migration: `GET /internal/quality-system/positions`

## Contract

- Normal position listing reads local `dcc_approval_position` only.
- Migration imports IntAuth current positions into local MySQL and preserves `INTAUTH:<id>` source markers.
- The live `source='E2E'` seed row is removed from the runtime database as part of this migration.
- IntAuth assignment members are not migrated because current local assignment schema cannot losslessly store UUID user ids.

## Validation

- Live login uses `POST /admin-api/system/auth/login` with header `tenant-id: 1`.
- Live import reuses the existing backend contract `POST /dcc/approval-positions/import-intauth`.
- Live IntAuth access reuses the current DCC configuration path `yudao.dcc.int-auth.*`.
- This task does not introduce a fallback write path or direct custom import semantics outside the existing DCC import endpoint.

BDD: DCC 岗位列表只读本地岗位主数据 -> Given live 后端 `GET /dcc/approval-positions` 已经按设计只读取本地 `dcc_approval_position` / When live 本地库已经导入 IntAuth 当前岗位主数据 / Then 列表接口返回本地 `INTAUTH:*` 岗位而不是运行时调用 IntAuth。

BDD: 管理员一次性导入 IntAuth 当前岗位到本地 -> Given live 后端已加载 `POST /dcc/approval-positions/import-intauth` 实现且 IntAuth 内部岗位契约可用 / When 管理员触发导入 / Then 本地库新增或复用当前 IntAuth 31 条岗位，并保留本地 `INTAUTH:<id>` 来源语义。

BDD: live 本地测试脏数据被清理 -> Given live 本地库存在 `source='E2E'` 的测试岗位和对应分配 / When 本次迁移执行完成 / Then 该测试岗位及其 `dcc_position_assignment` 数据被删除，不再干扰本地岗位一致性口径。

RED: `python D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260515-dcc-position-local-migration-e2e\scripts\inspect_position_alignment.py` -> FAIL, live local MySQL had only one `E2E` position row and zero active `INTAUTH:*` rows.

RED: `python D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260515-dcc-position-local-migration-e2e\scripts\migrate_positions_via_live_api.py` before restart -> FAIL, import returned `IntAuth position sync config is missing`.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -DskipTests package` -> PASS, rebuilt the live backend jar with current DCC import logic.

GREEN: `$env:INTERNAL_SERVICE_TOKEN='intkb-local-internal-token'; cmd /c D:\ProjectPackage\Int\IntRuoyi\restart-ruoyi.bat` -> PASS, restarted live `48081` backend with the shared IntAuth token.

GREEN: `python D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260515-dcc-position-local-migration-e2e\scripts\migrate_positions_via_live_api.py` -> PASS, `createdCount=31`, `deletedE2EPositionIds=[900301]`.

GREEN: `python D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260515-dcc-position-local-migration-e2e\scripts\inspect_position_alignment.py` after migration -> PASS, counts and name-set diff are fully aligned.

## Verification

- Pre-migration live alignment inspection completed and recorded.
- Live backend jar rebuilt successfully.
- Live backend/frontend restart completed successfully.
- Live import endpoint executed successfully against `127.0.0.1:48081`.
- Post-migration live local MySQL verification confirmed:
  - active `INTAUTH:*` rows = `31`
  - `missingInLocal=[]`
  - `extraInLocal=[]`
  - `source='E2E'` rows removed
  - `dcc_position_assignment` row count = `0`

## Blockers

- No blocker remains for the scoped local-position migration.
- IntAuth assignment members remain intentionally out of scope because the source UUID user identifiers do not fit the current local `bigint` assignment model without an additional mapping design.
