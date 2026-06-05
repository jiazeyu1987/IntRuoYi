# Smart Release Platform 系统设计

## 1. 系统边界

Smart Release Platform 是一组发布契约、状态机、校验器和执行器，不是单个 PowerShell 脚本。

边界内：

- `release-intake`：构建前捕获源码、schema、required-data、资源引用变化。
- `manifest-builder`：生成发布包 manifest 和子 manifest。
- `artifact-cache`：保存不可变构建产物。
- `package-builder`：按 manifest 构建或复用产物。
- `deploy-precheck`：部署前目标环境门禁。
- `manifest-executor`：执行发布包声明的部署动作。
- `post-verify`：部署后校验。
- `rollback-coordinator`：应用回滚、数据补偿和资源引用回滚。
- `resource-delta-service`：备份/恢复中的大文件资源增量。
- Runtime Control：状态展示、按钮操作、证据查看、阻塞原因解释。

边界外：

- 不负责把所有本地业务数据自动复制到目标环境。
- 不负责在普通发布阶段搬运 DCC/展厅所有真实文件。
- 不负责绕过缺 SQL、缺配置、缺资源导致的失败。
- 不替代数据库备份和灾备恢复。

## 2. 高层流程

```text
change detected
  -> release-intake
  -> manifest validation
  -> build or reuse artifacts
  -> package assembly
  -> precheck target
  -> deploy
  -> verify
  -> mark tested / promote
  -> history and evidence
```

失败边界：

- `release-intake` 失败：不生成发布包。
- manifest 校验失败：不构建、不部署。
- artifact cache 校验失败：`smart-release` 失败，要求显式 `full-release`。
- precheck 失败：不部署到目标环境。
- verify 失败：状态为 `deployed_not_verified`，不允许标记成功。

## 3. 组件设计

### 3.1 release-intake

职责：

- 计算源码 changeSet。
- 读取本地数据库 schema fingerprint。
- 对比 baseline schema manifest。
- 运行 data ownership extractor。
- 抽取资源引用 manifest。
- 生成 intake report。

输入：

- Git commit、dirty 文件摘要。
- 上一份已验证 baseline manifest。
- 本地数据库只读连接。
- migration SQL 目录。
- data ownership registry。
- resource registry。

输出：

- `change-set.json`
- `local-schema-fingerprint.json`
- `schema-change-report.json`
- `data-change-manifest.json`
- `resource-reference-manifest.json`
- `intake-result.json`

门禁：

- 未声明 schema drift 阻断。
- 本地数据变化无法归类阻断。
- 新增资源引用缺 resourceSnapshot/resourceDelta 阻断。

### 3.2 manifest-builder

职责：

- 把 intake 结果、构建决策和目标要求写入版本化 manifest。
- 生成各子 manifest。
- 计算 checksum 和签名摘要。

关键约束：

- manifest 是唯一可信入口。
- 包内文件必须全部被 manifest 声明。
- manifest 不写密钥，不写死目标 IP。

### 3.3 artifact-cache

职责：

- 保存后端 jar、backend image tar、frontend image tar、Website dist、基础镜像 tar 等不可变产物。
- 用 digest 路径存储，禁止覆盖。

缓存 key：

```text
componentName
+ sourceHash
+ dependencyClosureHash
+ buildToolchainHash
+ environmentIndependentBuildArgsHash
```

门禁：

- 产物缺失阻断。
- digest 不匹配阻断。
- 同 digest 路径内容变化阻断。

### 3.4 package-builder

职责：

- 对变化组件执行构建。
- 对未变化组件从 artifact-cache 绑定产物。
- 生成 `build-decisions.json`。

规则：

- 不允许自动 full-release。
- 不允许跳过 checksum。
- 不允许未变化组件依赖目标服务器残留文件。

### 3.5 deploy-precheck

职责：

- 读取目标环境受控配置。
- 校验 manifest、artifact、schema/data history、resource reference、磁盘、容器、MinIO、端口。

目标环境配置：

- 使用 `environmentCode`、`serverConfigId`、`storageProfileId`、`dockerProfileId`。
- 实际 IP、endpoint、容器名、路径只存在于服务器侧配置和运维文档中。

### 3.6 manifest-executor

职责：

- 执行 manifest 声明的部署步骤。
- 记录每一步 status、开始时间、结束时间、日志路径、checksum。

过渡阶段可以继续调用现有 PowerShell 脚本，但脚本必须逐步变成 executor，不再自行决定发布内容。

### 3.7 post-verify

职责：

- 后端健康检查。
- 管理前端和 Website 静态资源 readback。
- schema/data history readback。
- 权限、菜单、字典、配置 readback。
- resource reference readback。
- Playwright 真实用户路径验证。

### 3.8 resource-delta-service

职责：

- 建立 resource-index。
- 根据 source resource-manifest 和 target resource-index 生成 delta。
- 复制新增/变化对象。
- 验证 size/sha256。
- 记录 tombstone/orphaned/conflict。

普通发布只消费 resource delta 状态，不直接执行大文件同步。

## 4. Runtime Control 集成

Runtime Control 后续应展示：

- 发布包类型和 manifest 版本。
- changeSet：代码、schema、data、resource。
- 构建决策：build/reuse/skip，复用产物 digest。
- intake 结果：schema drift、data classification、resource references。
- precheck 结果：目标配置、SQL、data、resource、cache。
- deploy 状态机。
- verify 证据。
- rollback plan 和可逆性。

按钮行为：

- `构建发布包`：先运行 release-intake，再构建或复用产物。
- `部署发布包到测试服`：先 precheck，再部署，再 verify。
- `标记测试通过`：必须绑定测试结论和恢复集。
- `上线备份服务器`：必须确认发布包 tested 且资源 delta/恢复集仍可用。

## 5. 失败模型

失败必须可解释：

- `INTAKE_SCHEMA_DRIFT_UNDECLARED`
- `INTAKE_DATA_UNOWNED`
- `RESOURCE_DELTA_NOT_VERIFIED`
- `ARTIFACT_CACHE_MISS`
- `ARTIFACT_DIGEST_MISMATCH`
- `TARGET_PROFILE_MISMATCH`
- `MIGRATION_CHECKSUM_CHANGED`
- `REQUIRED_DATA_SCOPE_MISSING`
- `VERIFY_FAILED`

每个错误必须包含：

- 缺失或冲突对象。
- 影响范围。
- 当前阶段。
- 下一步人工动作。

## 6. 安全与配置

- 发布包不携带密钥。
- manifest 不写死目标 IP。
- 目标配置由服务器侧 Runtime Control 配置管理。
- MinIO access key、数据库密码、SSH 凭据只在目标执行时从受控配置或运行中容器读取。
- 禁止把正式服数据直接覆盖测试服或备份服。

## 7. 可观测性

每个发布操作记录：

- operationId
- packageId
- manifest checksum
- environmentCode
- requestedBy
- step status
- log path
- startedAt / finishedAt
- result summary

历史记录必须能回答：

- 这次为什么重建了后端？
- 哪些模块被复用？
- 哪些 SQL 执行了？
- 哪些 required-data 更新了？
- 哪些资源引用被检查？
- 为什么部署前阻塞？

## 8. 未决问题

- artifact cache 最终使用 NAS 目录、独立制品库还是两者组合。
- release-intake 的本地数据库只读账号如何标准化。
- resource-index 首次建立由哪个运维流程触发。
- Runtime Control UI 是否新增独立“发布包详情”页面。
- schema migration 是否沿用自定义 SQL 还是引入 Flyway/Liquibase。
