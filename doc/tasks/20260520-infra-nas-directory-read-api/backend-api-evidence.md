# Backend API Evidence: Infra NAS 目录读取接口

## Scope

- Endpoint: `POST /infra/file/nas-directory-tree`
- Module: `yudao-module-infra`
- Responsibility: 读取服务器可访问目录或 UNC/NAS 路径，并返回目录结构

## API Contract

- Request:
  - Body JSON:
    - `path: string`，必填，表示服务器可访问的本地目录或 UNC/NAS 路径
- Response:
  - `rootName: string`
  - `rootPath: string`
  - `directoryCount: number`，包含根目录
  - `children: Node[]`
  - `Node`
    - `name: string`
    - `path: string`
    - `children: Node[]`

## Auth And Permission

- `@PreAuthorize("@ss.hasPermission('infra:file:query')")`

## Validation And Error Behavior

- `FILE_NAS_DIRECTORY_PATH_BLANK`：路径为空
- `FILE_NAS_DIRECTORY_PATH_INVALID`：路径字符串不合法
- `FILE_NAS_DIRECTORY_NOT_EXISTS`：路径不存在
- `FILE_NAS_DIRECTORY_NOT_DIRECTORY`：路径存在但不是目录
- `FILE_NAS_DIRECTORY_READ_FAILED`：遍历目录时出现 I/O 异常

## Required Config / Services / Fixtures

- Java NIO 文件系统访问
- 若需验证真实 NAS，则必须有当前机器可访问的 NAS 路径或 UNC 路径

## BDD

BDD: 读取可访问目录结构 -> Given 管理端传入一个服务器可访问的目录路径 / When 调用 NAS 目录读取接口 / Then 后端返回该根目录及其子目录结构，不伪造节点也不静默跳过错误路径

BDD: 缺少路径显式失败 -> Given 请求没有提供有效目录路径 / When 调用 NAS 目录读取接口 / Then 后端显式返回路径必填错误，不返回空树冒充成功

BDD: 路径不存在显式失败 -> Given 请求路径在服务器上不存在 / When 调用 NAS 目录读取接口 / Then 后端显式返回目录不存在错误

BDD: 路径不是目录显式失败 -> Given 请求路径指向一个普通文件 / When 调用 NAS 目录读取接口 / Then 后端显式返回“不是目录”错误

## RED

RED: `mvn -pl yudao-module-infra "-Dtest=NasDirectoryServiceImplTest,FileControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, 当前仓库尚不存在 NAS 目录读取服务、控制器接口、VO 与对应测试类

## GREEN

GREEN: `mvn -pl yudao-module-infra "-Dtest=NasDirectoryServiceImplTest,FileControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 5 tests green

## Contract / Integration Verification

- `NasDirectoryServiceImplTest`
  - 成功读取临时目录结构，返回 `rootName/rootPath/directoryCount/children`
  - 空路径、路径不存在、路径是文件时显式失败
- `FileControllerTest`
  - 控制器将请求体 `path` 委托给 `NasDirectoryService`

## Verification

- `Get-PSDrive -PSProvider FileSystem` -> 仅发现 `C:` / `D:`
- `net use` -> 无映射网络盘
- 结论：接口对真实可访问目录结构已通过后端测试验证；真实 NAS 联调仍缺少可访问 NAS 路径前置条件

## Observability

- 暂不新增日志噪音
- 读取失败通过现有 `ServiceException` 错误码向上抛出，不返回空树或默认成功

## Blockers

- 当前未发现本机已映射真实 NAS 路径；`Get-PSDrive -PSProvider FileSystem` 仅发现 `C:` / `D:`，`net use` 无映射网络盘
- 影响：本任务已确认接口对真实可访问目录结构有效，但若没有用户提供真实 NAS 路径，不能宣称已完成真实 NAS 联调验证
