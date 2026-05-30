# Backend API Evidence：DCC 删除父文件夹

## Scope

- Endpoint: `POST /dcc/directories/{id}/delete-subtree`
- Service: DCC directory admin service
- Permission: `dcc:controlled-file:directory:manage`

## API Contract

- Request body: `{ "confirmText": "PROD" }`
- Success response: deletion summary containing directory, controlled file, master, and infra file counts.
- Failure behavior: fail fast for missing directory, invalid confirmation, cross-directory master chain, target-external infra file reuse, or missing infra file prerequisite.

## BDD Scenarios

- BDD: 删除父目录完整子树 -> Given 用户拥有目录管理权限且目录树下存在受控文件 / When 输入 `PROD` 调用删除接口 / Then 删除目录子树、文件依赖、受控文件、master 和底层文件。
- BDD: 确认文本错误时失败 -> Given 目录和文件数据存在 / When 确认文本不是大小写敏感的 `PROD` / Then 后端失败且数据不变。
- BDD: 跨目录引用时失败 -> Given master 版本链跨出目标目录子树或底层文件被外部引用 / When 输入 `PROD` 删除 / Then 后端失败且不删除。

## Validation

- Exact confirmation validation trims input and requires case-sensitive `PROD`.
- Preflight validates directory subtree, full master chains, infra file existence, and target-external file reuse before deletion.
- Deletion runs in the directory service boundary and removes dependent DCC records before controlled file, master, and directory logical deletes.

## RED Evidence

- RED: `mvn -pl yudao-module-dcc '-Dtest=DccDirectoryAdminServiceImplTest,DccDirectoryControllerTest' test` -> FAIL before implementation because delete-subtree request/response VO, result DTO, service/controller contract, and error codes were missing.

## GREEN Evidence

- GREEN: `mvn -pl yudao-module-dcc '-Dtest=DccDirectoryAdminServiceImplTest,DccDirectoryControllerTest' test` -> PASS, 10 tests passed.
- GREEN: `mvn -pl yudao-server -am -DskipTests package` -> PASS.
- GREEN: Playwright E2E with current backend/frontend on `http://127.0.0.1:8099` -> PASS for test-tenant parent/child directory creation and `PROD` delete flow; backend returned delete summary with 2 directories and 0 files for the directory-only fixture.
- Implementation deletes the directory subtree after exact `PROD` confirmation, validates complete master chains, validates infra file existence and target-external reuse, deletes dependent DCC records, deletes scoped masters/directories, and delegates bottom-file deletion to `FileService.deleteFileList`.

## Verification

- Targeted backend tests passed.
- Current backend jar build passed.
- Directory-level real frontend E2E passed; full approved-file E2E remains blocked by missing task-scoped real controlled-file prerequisite in test tenant.
- Backend evidence validator passed.
- Task closeout cleanup preview passed with no delete candidates.

## Blockers

- Full real-file upload/approval/delete E2E was not executed because no task-scoped approved controlled-file prerequisite was available; this path was not mocked.
