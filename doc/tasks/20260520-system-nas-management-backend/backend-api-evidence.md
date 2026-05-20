# Backend API Evidence: 系统管理 NAS 管理页签（后端）

## Scope

- Endpoint group:
  - `GET /infra/file/nas-config`
  - `PUT /infra/file/nas-config`
  - `POST /infra/file/nas-config/test`
  - `GET /infra/file/nas-files`
- Module: `yudao-module-infra`
- Responsibility: 管理 NAS 参数、测试 SMB 连接、驱动 NAS 浏览接口读取保存后的参数

## API Contract

- `GET /infra/file/nas-config`
  - Response:
    - `server: string`
    - `share: string`
    - `username: string`
    - `password: string`
- `PUT /infra/file/nas-config`
  - Body:
    - `server: string`
    - `share: string`
    - `username: string`
    - `password: string`
- `POST /infra/file/nas-config/test`
  - Body:
    - `server: string`
    - `share: string`
    - `username: string`
    - `password: string`
  - Response:
    - `rootPath: string`
    - `itemCount: number`
    - `message: string`
- `GET /infra/file/nas-files?path=`
  - Query:
    - `path: string`，可选
  - Response:
    - `currentPath: string`
    - `parentPath: string | null`
    - `rootPath: string`
    - `items: Item[]`

## Auth And Permission

- `infra:nas:query`
- `infra:nas:update`
- `infra:nas:test`

## Validation And Error Behavior

- NAS 参数缺失显式失败
- 测试连接失败显式失败
- 浏览接口在未保存参数时显式失败

## Required Config / Services / Fixtures

- `ConfigService` / 参数配置表
- SMBJ 依赖
- 菜单 SQL 补丁

## BDD

BDD: 读取已保存 NAS 参数 -> Given 系统已保存 NAS 服务器、共享名、用户名和密码 / When 页面加载调用读取接口 / Then 后端返回当前参数值供页面初始化

BDD: 保存 NAS 参数 -> Given 管理员在页面填写 NAS 参数 / When 调用保存接口 / Then 后端将参数持久化到配置存储，并供后续浏览接口读取

BDD: 测试 NAS 连接 -> Given 页面表单填写了一组 NAS 参数 / When 点击测试连接按钮 / Then 后端使用这组参数建立 SMB 会话并返回测试成功结果；如果认证失败或共享/路径异常则显式失败

BDD: NAS 浏览接口使用已保存参数 -> Given 已保存 NAS 参数 / When 调用 `/infra/file/nas-files` / Then 后端使用已保存配置建立 SMB 会话，而不是硬编码常量

## RED

RED: `mvn -pl yudao-module-infra "-Dtest=NasSettingsServiceTest,NasBrowserServiceImplTest,FileControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, 当前仓库尚不存在 NAS 参数读取/保存/测试接口、配置持久化服务和系统管理菜单挂接

## GREEN

GREEN: `mvn -pl yudao-module-infra "-Dtest=NasSettingsServiceTest,NasBrowserServiceImplTest,FileControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 13 tests green

GREEN: `python -m pytest ruoyi-vue-pro\script\tests\test_system_nas_menu_sql.py -q` -> PASS, 1 test green

## Verification

- `NasSettingsServiceTest`
  - 读取已保存参数
  - create/update 混合 upsert 保存
  - 未保存参数时显式失败
- `NasBrowserServiceImplTest`
  - 共享根目录浏览成功
  - 子目录标准化成功
  - 认证失败显式失败
  - 路径不存在显式失败
  - 测试连接成功返回根路径和条目数
- `FileControllerTest`
  - 控制器成功委托 `get/save/test/list`
- `test_system_nas_menu_sql.py`
  - 菜单 SQL 声明 `NAS管理` 页面和三条权限

## Blockers

- 当前无
