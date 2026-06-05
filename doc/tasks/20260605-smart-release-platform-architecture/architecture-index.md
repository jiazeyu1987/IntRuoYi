# Smart Release 架构文档索引

## 阅读顺序

1. `adr-0001-manifest-driven-release-platform.md`
   - 解释为什么选择 manifest 驱动发布平台，而不是继续补脚本或直接拆服务。

2. `system-design.md`
   - 定义平台边界、组件职责、失败模型、Runtime Control 集成和安全配置要求。

3. `domain-model-and-contracts.md`
   - 定义 ReleasePackage、ChangeSet、Artifact、SchemaMigration、RequiredDataSet、ResourceSnapshot、ResourceDelta 等领域对象和 manifest 契约。

4. `state-machine.md`
   - 定义发布包状态、操作状态、允许和禁止的状态转换。

5. `implementation-roadmap.md`
   - 定义从 report-only 到 blocking 再到 executor 接管的长期落地路线。

6. `test-plan.md`
   - 定义每阶段 RED/GREEN 测试和真实 E2E 验证方向。

7. `migration-plan.md`
   - 定义从当前 legacy 发布包和 PowerShell 脚本迁移到 manifest-driven v1 的方式。

8. `governance-and-open-decisions.md`
   - 定义治理规则、未决决策和后续批准点。

## 后续任务拆分建议

优先级 1：

- Manifest v1 schema 和 validator。
- Release Intake report-only。
- Schema drift report。

优先级 2：

- Release Intake blocking。
- data-ownership-registry。
- schema/data history。

优先级 3：

- immutable artifact cache。
- 组件级 smart-release。
- resource-reference precheck。

优先级 4：

- resource-index/resource-delta。
- Runtime Control 状态机 UI。
- manifest executor 接管。

## 文档维护规则

- ADR 只记录长期架构决策，不记录临时实现细节。
- system-design 记录组件边界和失败模型。
- domain-model-and-contracts 记录字段契约，字段变更必须同步更新。
- implementation-roadmap 记录阶段顺序，不能跳过 report-only 直接 blocking。
- test-plan 必须随每个新阶段补 RED/GREEN。
- migration-plan 必须记录 legacy 兼容和回退边界。
