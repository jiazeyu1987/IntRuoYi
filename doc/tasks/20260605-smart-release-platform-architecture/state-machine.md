# Smart Release 状态机设计

## 1. 发布包状态

```text
draft
  -> intake_running
  -> intake_failed
  -> intake_passed
  -> build_running
  -> build_failed
  -> built
  -> precheck_running
  -> precheck_failed
  -> deploy_running
  -> deploy_failed
  -> deployed_not_verified
  -> verify_running
  -> verify_failed
  -> verified
  -> tested
  -> promotable
  -> promoted_backup
  -> promoted_prod
  -> rollback_running
  -> rollback_failed
  -> rolled_back
```

## 2. 状态定义

### draft

发布请求已创建，但未开始 intake。

禁止：

- 不能部署。
- 不能标记测试通过。

### intake_running

正在捕获源码、schema、data、resource 引用变化。

失败进入：

- `intake_failed`

成功进入：

- `intake_passed`

### intake_failed

构建前门禁失败。

常见原因：

- 未声明 schema drift。
- required-data 缺 registry。
- 新增资源引用缺 resourceSnapshot/resourceDelta。
- 本地数据变化无法分类。

禁止：

- 不能构建。
- 不能部署。

### intake_passed

构建前变化已分类且门禁通过。

允许：

- 开始 build。

### build_running

正在构建变化组件或绑定缓存产物。

失败进入：

- `build_failed`

成功进入：

- `built`

### build_failed

构建或缓存复用失败。

常见原因：

- artifact cache miss。
- digest mismatch。
- Maven/Node/Docker 构建失败。
- 基础镜像 tar/digest 缺失。

禁止：

- 不能自动 full-release。
- 不能部署。

### built

发布包已构建，manifest 和 artifact 校验通过。

允许：

- 部署到测试服。
- 执行 resource-check-only。

### precheck_running

正在检查目标环境。

失败进入：

- `precheck_failed`

成功进入：

- `deploy_running`

### precheck_failed

目标环境门禁失败。

常见原因：

- 目标配置不匹配。
- schema/data history 冲突。
- MinIO 缺对象。
- resourceDelta 未验证。
- 磁盘、容器、端口、权限不满足。

禁止：

- 不能部署。

### deploy_running

正在部署应用、执行 SQL/data、启动容器。

失败进入：

- `deploy_failed`

成功进入：

- `deployed_not_verified`

### deployed_not_verified

部署动作完成，但尚未通过 verify。

禁止：

- 不能标记测试通过。
- 不能 promote backup/prod。

允许：

- 执行 verify。
- 执行 rollback。

### verify_running

正在执行健康检查、readback、Playwright 用户路径等验证。

失败进入：

- `verify_failed`

成功进入：

- `verified`

### verify_failed

部署后验证失败。

禁止：

- 不能标记成功。
- 不能标记测试通过。
- 不能 promote。

允许：

- 修复后重新 verify。
- rollback。

### verified

目标环境验证通过。

测试服 verified 后允许进入：

- `tested`

### tested

发布包已被运行控制台标记测试通过，并绑定测试结论和恢复集。

允许：

- promote backup/prod 的候选资格检查。

### promotable

发布包测试通过，恢复集可用，目标 precheck 可开始。

允许：

- promote backup。
- promote prod。

### promoted_backup / promoted_prod

目标环境上线并验证完成。

要求：

- 记录目标环境、manifest checksum、verify 证据。

### rollback_running / rollback_failed / rolled_back

回滚状态。

规则：

- rollback 后必须重新 verify。
- schema rollback 只能执行 manifest 声明的 rollback SQL。
- resource rollback 不物理删除对象。

## 3. 操作状态

每个按钮操作单独有 operation 状态：

```text
queued -> running -> succeeded
queued -> running -> failed
queued -> blocked
running -> cancelled
```

`blocked` 用于前置条件缺失，例如未测试通过、恢复集不可用、目标环境配置缺失。

## 4. 状态转换门禁

| From | To | 必要门禁 |
|---|---|---|
| `draft` | `intake_running` | 有 release request |
| `intake_running` | `intake_passed` | intake result pass |
| `intake_passed` | `build_running` | manifest draft valid |
| `build_running` | `built` | artifacts checksum valid |
| `built` | `precheck_running` | target selected |
| `precheck_running` | `deploy_running` | target precheck pass |
| `deploy_running` | `deployed_not_verified` | deploy steps complete |
| `deployed_not_verified` | `verify_running` | verify plan exists |
| `verify_running` | `verified` | verify pass |
| `verified` | `tested` | test conclusion and recovery set bound |
| `tested` | `promotable` | recovery set still available |
| `promotable` | `promoted_backup` | backup precheck/deploy/verify pass |
| `promotable` | `promoted_prod` | prod precheck/deploy/verify pass |

## 5. 不允许的转换

- `build_failed -> deploy_running`
- `precheck_failed -> deploy_running`
- `deployed_not_verified -> tested`
- `verify_failed -> tested`
- `tested -> promoted_backup` 且恢复集不可用
- `smart-release cache miss -> full-release`

## 6. Runtime Control 展示要求

每个状态必须展示：

- 当前阶段。
- 阻塞原因。
- 证据文件。
- 下一步允许操作。
- 不能操作的原因。

示例：

```text
状态：precheck_failed
原因：RESOURCE_DELTA_NOT_VERIFIED
影响：本次 required-data 引用 3 个新增 DCC 文件，但备份服 resourceDeltaId 未完成验证
下一步：先执行备份/恢复资源增量同步，状态达到 completed_verified 后重新部署
```
