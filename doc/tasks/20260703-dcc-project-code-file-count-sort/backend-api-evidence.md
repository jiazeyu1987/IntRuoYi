# Backend API Evidence - DCC项目代码关联文件数排序

## Scope

- Endpoint: `GET /dcc/project-codes/page`
- Service: `DccProjectCodeServiceImpl#getProjectCodePage`
- Data contract: response adds `associatedFileCount`; request accepts `fileCountSort=asc|desc`.

## Contract

- `associatedFileCount` counts `dcc_controlled_file` rows where `deleted=0` and `dcc_project_code_id = dcc_project_code.id`.
- Project codes with no associated controlled files return `associatedFileCount = 0`.
- Default sort remains existing DCC display order by 文控编号; only `fileCountSort` changes ordering.
- No schema migration is required; `associatedFileCount` is a non-table response field.

## Auth / Validation / Failure Behavior

- Existing permission remains `dcc:project-code:query`.
- Unknown or blank `fileCountSort` values do not introduce fallback behavior; they keep the existing default display order.
- No exception swallowing, mock success, compatibility shim, or silent data-source switch was introduced.

## BDD

- BDD: 项目代码列表显示关联文件数 -> Given 项目代码 A 关联 2 个受控文件且项目代码 B 未关联文件, When 用户打开 DCC 项目代码列表, Then A 显示关联文件数 2 且 B 显示 0。
- BDD: 项目代码列表按文件数排序 -> Given 多个项目代码拥有不同关联文件数, When 用户按关联文件数升序或降序排序, Then 后端分页结果按该数量正确排序。

## RED

- RED: `mvn -pl yudao-module-dcc -Dtest=DccProjectCodeServiceImplTest#pageShouldIncludeAssociatedFileCountAndSortByCount test` -> FAIL, expected reason: `DccProjectCodePageReqVO#setFileCountSort` and `DccProjectCodeDO#getAssociatedFileCount` missing.

## GREEN

- GREEN: `mvn -pl yudao-module-dcc -Dtest=DccProjectCodeServiceImplTest#pageShouldIncludeAssociatedFileCountAndSortByCount test` -> PASS.

## Observability / Performance

- Associated counts are loaded by one grouped query over the current filtered project-code result set, avoiding per-row `count` queries on large DCC lists.

## Verification

- Targeted backend test passed: `mvn -pl yudao-module-dcc -Dtest=DccProjectCodeServiceImplTest#pageShouldIncludeAssociatedFileCountAndSortByCount test`.
- Frontend contract test passed separately for API/UI alignment.
- Count query uses one grouped query for current filtered project-code result set.

## Blockers

- None.
