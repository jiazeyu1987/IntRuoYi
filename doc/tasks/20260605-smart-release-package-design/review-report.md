# Smart Release 方案放行评审

## 评审范围

- worker 草案：`proposal-worker-draft.md`
- 事实调研：当前 `publish-int-ruoyi.ps1`、Runtime Control 发布包链路、最近备份服发布执行日志、服务器访问约束。
- 用户目标：更快打包；表结构、必要数据、资源引用变化不再导致测试服/备份服频繁发布失败；大文件、多文件场景必须增量处理。

## 第一轮结论

`final_decision=fail`

阻塞项：

- 本地数据库手工改表/改数据的捕获机制不够明确。
- required-data 可发布边界缺少可执行 ownership registry。
- 发布不搬真实大文件时，缺少 resourceSnapshot/resourceDeltaPrepared 前置门禁。
- 大文件 hash 策略不够具体，可能仍导致 10000 文件全量 hash。
- 未随包携带产物的缓存来源不够明确。

## 修订后复审

`logic_status=pass`

理由：

- 新增 `release-intake`，把本地 DB schema fingerprint、schema change report、data-change-manifest 纳入构建前门禁。
- schema 差异未绑定版本化 SQL 时构建失败，符合 fail-fast 原则。
- `data-ownership-registry` 明确了模块、表、自然键、租户范围、发布系统拥有字段和禁止覆盖字段。
- 发布不搬真实大文件时，新增文件引用必须绑定已验证的 `resourceSnapshotId` 或 `resourceDeltaId`。
- 大文件增量使用 resource-index、metadata、size、etag、lastModified、prior sha256 识别候选变化对象，只对候选对象重算 sha256。
- 缓存复用限定为 NAS/制品库 immutable artifact cache，禁止依赖本地缓存或目标残留。

`usability_status=pass`

理由：

- 方案按阶段落地，先做 manifest 和 release-intake，再做缓存、数据迁移、资源引用、备份恢复 delta，实施顺序可控。
- Runtime Control 后续可展示 changeSet、复用产物、缺失 SQL/数据/资源门禁和资源 delta 状态。

`ui_status=pass`

理由：

- 本任务是发布方案设计，不涉及 UI 改动；后续 Runtime Control UI 集成已作为实施阶段要求。

## 必须保留的放行条件

- `smart-release` 不得自动降级为 `full-release`。
- 缺 migration、缺 registry、缺 resource manifest、缺 resourceSnapshot/resourceDelta 时必须构建或部署前失败。
- 目标 IP、MinIO 密钥、数据库密码不得写入发布包。
- 发布阶段默认不搬真实大文件；资源实体增量属于备份/恢复链路。
- 10000 文件场景必须使用 resource-index/delta，不得每次全量复制。

## 最终结论

`final_decision=pass`

该设计符合本次讨论目标，可作为后续开发 `smart-release`、`release-intake`、数据发布包和资源增量备份恢复的实施基线。
