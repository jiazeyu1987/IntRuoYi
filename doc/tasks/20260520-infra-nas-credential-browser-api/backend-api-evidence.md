# Backend API Evidence: Infra 带账号密码的 NAS 浏览接口

## Scope

- Endpoint: `GET /infra/file/nas-files`
- Module: `yudao-module-infra`
- Responsibility: 用后端内置 NAS 服务器/共享/用户名/密码建立 SMB 会话并列出目录

## API Contract

- Request:
  - Query:
    - `path: string`，可选，表示共享根目录下的相对路径；为空时列出共享根目录
- Response:
  - `currentPath: string`
  - `parentPath: string | null`
  - `rootPath: string`
  - `items: Item[]`
  - `Item`
    - `name: string`
    - `path: string`
    - `dir: boolean`
    - `size: number`
    - `modifiedAt: number | null`

## Auth And Permission

- `@PreAuthorize("@ss.hasPermission('infra:file:query')")`

## Validation And Error Behavior

- path 允许为空，表示共享根目录
- NAS 认证失败显式失败
- 共享不存在显式失败
- 路径不存在显式失败
- 目录读取异常显式失败

## Required Config / Services / Fixtures

- Java SMB 客户端依赖
- 后端内置 NAS 服务器、共享名、用户名、密码
- 本次实现依赖 `com.hierynomus:smbj`

## BDD

BDD: NAS共享根目录浏览 -> Given 后端持有 NAS 服务器、共享名、用户名和密码 / When 调用 NAS 浏览接口且 path 为空 / Then 后端建立 SMB 会话并返回共享根目录下的文件夹与文件列表

BDD: NAS子目录浏览 -> Given path 指向 NAS 共享下的相对子目录 / When 调用 NAS 浏览接口 / Then 后端返回该子目录内容，并给出 currentPath、parentPath 和 rootPath

BDD: NAS认证失败显式失败 -> Given NAS 用户名或密码错误 / When 后端建立 SMB 会话失败 / Then 接口显式返回 NAS 认证失败错误，不返回空列表冒充成功

BDD: NAS路径不存在显式失败 -> Given 请求 path 对应的共享内路径不存在 / When 后端读取目录 / Then 接口显式返回路径不存在错误

## RED

RED: `mvn -pl yudao-module-infra "-Dtest=NasBrowserServiceImplTest,FileControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, 当前仓库尚不存在带账号密码的 NAS 浏览服务、依赖、VO、错误码与控制器接口

## GREEN

GREEN: `mvn -pl yudao-module-infra "-Dtest=NasBrowserServiceImplTest,FileControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 6 tests green

GREEN: `Test-NetConnection 172.30.30.4 -Port 445` -> PASS, `TcpTestSucceeded=True`

## Verification

- `NasBrowserServiceImplTest`
  - 共享根目录浏览成功
  - 子目录路径标准化成功
  - NAS 认证失败显式失败
  - NAS 路径不存在显式失败
- `FileControllerTest`
  - 控制器成功委托 `listNasFiles(path)`
- `Test-NetConnection 172.30.30.4 -Port 445`
  - 当前机器到目标 NAS 的 SMB 端口可达

## Blockers

- 当前未做真实目录内容级联调调用；本次以定向测试与 `445` 端口可达性为主
