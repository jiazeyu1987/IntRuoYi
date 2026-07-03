# Frontend Feature Evidence - DCC项目代码关联文件数排序

## Feature Goal

在 DCC 项目代码基础数据列表展示“关联文件数”，并支持用户点击该列进行升序/降序排序。

## Entry Points / Owned Files

- Route/page: `src/views/dcc/controlled-file/basic-data/project-code/index.vue`
- Component: `src/views/dcc/controlled-file/basic-data/components/ProjectCodeTabPanel.vue`
- API type: `src/api/dcc/controlledFile/projectCodes.ts`
- Static contract: `tests/e2e/dcc-project-code-basic-data-static.spec.js`

## Acceptance

- DCC 项目代码列表展示“关联文件数”列。
- 用户点击“关联文件数”列后，前端传递 `fileCountSort=asc` 或 `fileCountSort=desc`。
- 未关联文件的项目代码展示为 0，不隐藏该项目。

## API Contract / Data States

- List row reads `associatedFileCount`; empty/null is displayed as `0`.
- Sorting maps Element Plus `ascending` / `descending` into backend `fileCountSort=asc|desc`.
- Clearing or changing away from the column clears `fileCountSort` and reloads the list.

## BDD

- BDD: 项目代码列表显示关联文件数 -> Given 项目代码 A 关联 2 个受控文件且项目代码 B 未关联文件, When 用户打开 DCC 项目代码列表, Then A 显示关联文件数 2 且 B 显示 0。
- BDD: 项目代码列表按文件数排序 -> Given 多个项目代码拥有不同关联文件数, When 用户按关联文件数升序或降序排序, Then 前端向列表接口传递排序参数。

## RED

- RED: `node tests/e2e/dcc-project-code-basic-data-static.spec.js` -> FAIL, expected reason: table missing “关联文件数” column and API type missing `fileCountSort`.

## GREEN

- GREEN: `node tests/e2e/dcc-project-code-basic-data-static.spec.js` -> PASS.

## UI / State Checks

- Keeps existing DCC basic-data table style and permissions unchanged.
- Adds only one sortable numeric column; no unrelated redesign.
- Loading/error behavior stays in the existing `getList` flow.

## Verification

- Static frontend contract passed: `node tests/e2e/dcc-project-code-basic-data-static.spec.js`.
- Backend targeted contract passed separately for response field and sorting behavior.
- UI keeps existing table style, permissions, loading flow, and operation column unchanged.

## Blockers

- None.
