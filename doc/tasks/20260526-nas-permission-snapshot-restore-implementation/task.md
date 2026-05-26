# NAS 权限快照与 DCC 恢复实施

## 任务目标

在独立后端 worktree 中按已评审设计文档实施 NAS 权限快照与 DCC 权限恢复能力。主 agent 作为 reviewer 控制阶段门禁，必须先完成 Gate1 NAS ACL 读取能力验证，再进入 Gate2 DCC 运行时权限 enforcement 验证；两个 gate 均通过后才允许拆分正式开发。

设计依据：

- `D:/ProjectPackage/Int/IntRuoyi/doc/tasks/20260526-nas-permission-snapshot-restore-design/backend-api-design.md`
- `D:/ProjectPackage/Int/IntRuoyi/doc/tasks/20260526-nas-permission-snapshot-restore-design/data-model.md`
- `D:/ProjectPackage/Int/IntRuoyi/doc/tasks/20260526-nas-permission-snapshot-restore-design/bdd-tdd-subagent-plan.md`
- `D:/ProjectPackage/Int/IntRuoyi/doc/tasks/20260526-nas-permission-snapshot-restore-design/review-report.md`

## 阶段门禁

- Gate1：验证 SMBJ / NAS 服务账号能读取目录 ACL/security descriptor/DACL/SID/继承标记。Gate1 不通过时停止，不进入 Gate2。
- Gate2：验证或补齐 DCC 运行时文件浏览、预览、下载对目录 `canQuery/canPreview/canDownload` 的 enforcement。Gate2 不通过时停止，不进入正式恢复开发。
- 正式开发：快照表和模型、NAS ACL 快照采集、身份映射、恢复预览、显式应用恢复、校验报告。

## 里程碑

- M1：创建 worktree 与任务文档，记录 BDD/TDD/Subagent 规则。
- M2：Gate1 RED 测试：先写 NAS ACL 读取能力失败测试。
- M3：Gate1 GREEN 实现：最小实现 ACL 能力检测/读取接口，无法读取时 fail fast。
- M4：Reviewer Gate1 审查：测试证据、代码边界、无 fallback。
- M5：Gate2 RED/GREEN 与审查。
- M6：正式开发分波次执行并由 reviewer 放行。

## 预期验证

- 每个阶段必须记录 `BDD:`、`RED:`、`GREEN:`、`REGRESSION:` 或 `BLOCKER:` 到 `execution-log.md`。
- 实现 agent 与测试 agent 分离；测试 agent 不写生产代码，实现 agent 不写自己的验收测试。
- 后端仓库提交只包含本任务相关文件。

## 当前状态

- 状态：in_progress。
- 当前阶段：正式开发第一波 T4 持久化/schema 已由 reviewer 放行，准备进入 T5 快照采集 service RED。
- 已完成：后端 worktree、任务文档、主管状态文件初始化；Gate1 RED、GREEN、独立复核、infra 模块回归和测试服真实 NAS ACL 读取验证已完成；Gate2 DCC 运行时详情、预览、下载目录权限 enforcement RED/GREEN 与 reviewer 复核已完成；T4 已补齐 NAS ACL 快照/恢复 8 张表、DO、Mapper、runtime/test schema，并通过 reviewer 复核。
- 阻塞：无。
