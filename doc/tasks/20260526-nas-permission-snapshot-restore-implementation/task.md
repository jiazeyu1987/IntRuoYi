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
- 当前阶段：T10b Restore controller/API 已完成 reviewer round 2 放行，准备独立提交。
- 已完成：后端 worktree、任务文档、主管状态文件初始化；Gate1 RED、GREEN、独立复核、infra 模块回归和测试服真实 NAS ACL 读取验证已完成；Gate2 DCC 运行时详情、预览、下载目录权限 enforcement RED/GREEN 与 reviewer 复核已完成；T4 已补齐 NAS ACL 快照/恢复 8 张表、DO、Mapper、runtime/test schema，并通过 reviewer 复核；T5 RED 已补齐 DCC NAS ACL 快照采集契约/持久化测试；T6 已新增快照采集 service 契约与实现，并集成目录任务 ACL 读取、快照保存和 ACL 读取失败阻断；review-fix-loop 修复并复核通过 descriptor 去重、路径一致性、canonical path key、snapshot header 计数和 taskItem.nasPath 一致性；T7 RED 已补齐身份映射 service 契约测试；T8 已新增 DCC NAS 主体映射 service 契约与实现，完成显式映射保存、目标主体 system API 验证、冲突 fail fast、未映射主体清单汇总与指定回归验证；本轮按 reviewer blocker 新增 shared descriptor 未映射主体计数 RED 回归，并修复 `listUnmappedPrincipals` 按每个 SUCCESS directory snapshot 引用累计 ACE；独立 reviewer round 2 已确认逻辑层、易用性层和 UI 层均可放行；T9 已新增并按 reviewer 反馈修正恢复预览/应用 service RED 测试，覆盖 preview 只读、未映射 SID 阻断、DENY blocker、unsupported accessMask blocker、匹配最新 planHash 的显式应用、API 返回 WAITING 但计划持久化状态保持合法 READY；T10 已新增 `DccNasPermissionRestoreService` 契约与实现，恢复预览基于已保存 CAPTURED raw ACL snapshot 只读生成计划，apply 仅创建 READY 恢复计划与 WAITING 计划项队列，不写 restore log 或 `dcc_directory_access_rule`；本轮 replacement repair 已消除 restore plan 构建中的 identity mapping N+1 与 runtime directory rule N+1，补齐 restore 专用 `ServiceException` 错误码抛出，完成 `taskId + idempotencyKey` apply 幂等一致性校验，并修正执行日志中 T9 RED / T10 GREEN 顺序；T9/T10 round 2 独立 reviewer 已 PASS；T10b 已新增恢复预览/应用 HTTP controller、apply req/resp VO、preview resp VO，GET/POST 路径与后端设计一致，apply command 携带当前登录用户；T10b round 1 reviewer blocker 已修复，preview API 现在返回 `runtimeEnforcementReady=true` 与 `runtimeEnforcementBlocker=null`；T10b round 2 独立 reviewer 已 PASS，full DCC 回归与 backend API evidence 校验均已通过。
- 阻塞：暂无实现阻塞；本轮未改 SQL/schema、未改 frontend、未写运行时 `dcc_directory_access_rule`、未写 restore log。指定验证均已通过：controller 单测 3/0/0、恢复链路相邻回归 32/0/0、完整 DCC 模块 256/0/0、`git diff --check` PASS、backend API evidence valid。
