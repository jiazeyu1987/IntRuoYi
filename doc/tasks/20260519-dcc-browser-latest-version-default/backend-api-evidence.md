# Scope

- `yudao-module-dcc` 受控文件分页请求 VO
- `DccControlledFileQueryServiceImpl` 浏览页专用最新版本聚合逻辑
- `versionHistory` 前端切换版本所需附加字段
- `DccControlledFileQueryServiceTest` 定向回归测试

## Contract

- 浏览页通过 `latestVersionOnly=true` 显式声明“按文件主链默认返回最新版本一行”。
- 未传该参数时保持旧的逐记录语义，避免影响“我的受控文件”等其它调用方。
- `versionHistory` 补充 `remark`、`canPreview`、`canDownload`，供前端历史版本切换使用。

## Validation

- Root cause: 原分页逻辑未区分浏览页与请求人记录页的查询目标，导致浏览页只能收到逐版本记录列表。
- Backend change: 在 `canAccessQuery` 过滤后、分页前，按 `masterId` 选出每个文件主链的最新可见版本，并保留其完整 `versionHistory`。
- Compatibility: 新参数默认不传时保持旧行为；本次未改数据库结构，也未引入兜底分支。

## BDD:

- Given 浏览页目录下同一文件主链存在多个版本 When 请求带 `latestVersionOnly=true` Then 返回结果只保留该主链的最新可见版本一行。
- Given 请求人页不传 `latestVersionOnly` When 同一主链存在多个修订版本 Then 结果仍按原始逐记录语义返回。

## RED:

- `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileQueryServiceTest" test`

## GREEN:

- `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileQueryServiceTest" test`

## Verification

- 定向测试通过，确认浏览页最新版本聚合与请求人页兼容语义同时成立。

## Blockers

- None.
