# Smart Release 测试计划

## 测试原则

- 每个阶段先写 RED，再实现 GREEN。
- 不使用 mock 成功掩盖发布失败。
- 测试必须覆盖 fail-fast，不只覆盖成功路径。
- 真实 E2E 通过 Runtime Control 和 Playwright 执行。
- 数据库和资源测试必须使用测试租户或受控测试环境，禁止误改正式数据。

## 1. Manifest Validator 测试

RED：

- 缺 `manifest.json`。
- manifest schema 版本不支持。
- manifest 声明 artifact 缺失。
- 包内存在未声明文件。
- `smart-release` 缺 `baselineManifestId`。
- manifest 中出现硬编码目标 IP。
- manifest 或包内出现密钥样式字符串。

GREEN：

- 合法 `full-release` manifest 通过。
- 合法 `smart-release` manifest 通过。
- 包完整性 checksum 通过。

## 2. Release Intake 测试

Schema RED：

- 本地新增字段但无 migration。
- 本地改字段类型但无 migration。
- migration 文件存在但 checksum 未写入 manifest。
- migration 顺序冲突。
- 本地 schema 与 migration 预期不一致。

Schema GREEN：

- 新增字段有版本化幂等 SQL。
- 已存在结构定义一致时记录 satisfied。
- 同版本 checksum 一致时允许已执行跳过。

Required-data RED：

- 本地新增菜单但无 registry。
- registry 缺 tenant scope。
- extractor 输出未声明字段。
- data SQL 尝试覆盖 forbidden 字段。
- 跨环境主键覆盖。

Required-data GREEN：

- 菜单、权限、字典、配置按自然键 upsert。
- verifySql readback 通过。
- 已执行且 checksum 一致记录 already_applied。

Resource RED：

- 新增文件引用缺 resourceSnapshot/resourceDelta。
- file_config 与 target storage profile 不匹配。
- URL 指向错误环境 domain。
- MinIO 缺对象。

Resource GREEN：

- resourceDelta 状态为 `completed_verified`。
- 目标 MinIO HEAD/stat 通过。
- size/sha256 校验通过。

## 3. Artifact Cache 测试

RED：

- cache artifact 缺失。
- artifact sha256 与 manifest 不一致。
- 同 digest 路径内容变化。
- 构建工具版本变化但仍尝试复用。
- 依赖闭包变化但仍尝试复用。

GREEN：

- 只改前端时复用后端 artifact。
- 只改 Website 时复用后端和管理前端 artifact。
- 只改 required-data 时复用全部应用 artifact。

## 4. Deploy Precheck 测试

RED：

- 目标 host 未配置。
- backup 目标路径不是 `/mnt/intruoyi-data/...` 的受控配置。
- MinIO 容器名不匹配。
- 数据盘挂载不匹配。
- schema history checksum drift。
- data history checksum drift。
- resourceDelta 未验证。

GREEN：

- test 目标配置通过。
- backup 目标配置通过。
- code-only 发布不要求资源 delta，但仍检查必要资源引用策略。
- with-data/data-release 发布执行 schema/data history 校验。

## 5. Deploy/Verify 测试

RED：

- 后端健康检查失败。
- 前端静态资源返回 404。
- Website bundle readback 不匹配。
- 菜单权限 readback 缺失。
- 文件代理返回 404。
- Playwright 核心路径失败。

GREEN：

- 后端健康 200。
- 管理前端 200。
- Website root/showroom 200。
- required-data readback 通过。
- resource readback 通过。
- Playwright 真实登录和核心页面通过。

## 6. Resource Delta 测试

RED：

- resource-index 未初始化却用于发布门禁。
- 初次索引中有失败对象。
- 相同 objectKey 不同 sha256。
- delta copy 后 size/sha256 不匹配。
- 恢复后 databaseReferenceSetHash 不一致。

GREEN：

- 10000 文件新增 3 个，仅 copy 3 个。
- 未变化对象 verify-only。
- tombstone 不物理删除。
- 恢复后所有数据库引用对象存在。

## 7. State Machine 测试

RED：

- `deployed_not_verified` 允许标记测试通过。
- `verify_failed` 允许 promote backup。
- `precheck_failed` 后继续 deploy。
- `smart-release cache miss` 自动 full-release。

GREEN：

- 每个失败状态禁用不允许按钮。
- 每个阻塞状态显示错误码、影响范围、下一步动作。
- rollback 后必须重新 verify。

## 8. 回归命令建议

第一阶段文档/校验器：

```powershell
python -X utf8 -m pytest script/tests/test_release_manifest_validator.py
```

发布脚本兼容：

```powershell
python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py
```

Runtime Control：

```powershell
mvn -pl yudao-module-infra -Dtest=RuntimeControlServiceImplTest test
```

真实路径：

```powershell
# 通过 Runtime Control UI 触发，Playwright 验证按钮、状态和日志。
```
