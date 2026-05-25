# Database Schema Evidence：复制芋道源码租户数据到瑛泰医疗租户

## Data Change Goal And Affected Entities

- 目标：将源租户 `芋道源码` 的租户内数据复制到目标租户 `瑛泰医疗`。
- 受影响实体：所有通过 `tenant_id` 隔离且属于可复制业务范围的表；具体表清单等待只读预检生成。
- 源租户保护：不得修改源租户数据。

## Database Engine And Migration Tool

- 数据库引擎：MySQL 8，本机隔离库容器 `int-ruoyi-mysql` 暴露在 `127.0.0.1:23306`。
- 执行工具：当前仅使用 PyMySQL 做只读预检；写入工具待确认。

## Schema, Migration, Fixture, Seed, Index, Or Constraint Changes

- 当前预期不改 schema。
- 数据复制方案等待预检后确定。

## Data Safety Analysis

- 风险 1：目标租户已有 1436 行 `tenant_id` 隔离数据，直接追加会造成用户、角色、token、日志等数据混杂。
- 风险 2：源租户 105 张非空租户表合计 104338 行；这些表均存在主键，简单保留主键复制会与现有源数据主键冲突。
- 风险 3：如果生成新主键，系统用户、角色、部门、ERP、MES、DCC、流程、文件等跨表引用需要系统性重映射；不能只替换 `tenant_id`。
- 风险 4：系统表、用户、角色、部门、菜单权限、流程、文件、DCC/MES/ERP、日志、消息、token、定时任务等模块范围不同，必须明确是否全部复制。
- 风险 5：生产或测试环境写入需要明确备份/回滚策略。
- 风险 6：26 个源侧非空租户表存在不含 `tenant_id` 的唯一索引；精确复制原值会违反唯一约束。该风险在删除目标数据后仍然存在，因为冲突对象是源租户现有行。

## Rollback Or Recovery Plan

- 待用户确认。未确认前不得写入目标租户。

## BDD Scenarios

- BDD: 租户数据复制预检 -> Given 源租户 `芋道源码` 与目标租户 `瑛泰医疗` 需要在同一明确数据库环境中唯一存在, When 执行只读预检, Then 输出租户编号、tenant_id 表清单、表级记录数和冲突风险，且不修改任何业务数据。
- BDD: 源租户保持只读 -> Given 源租户保存当前业务数据, When 执行复制任务, Then 源租户所有表级记录数与关键业务数据保持不变。
- BDD: 目标租户接收复制数据 -> Given 用户确认目标环境、目标已有数据处理策略和回滚方案, When 执行复制, Then 目标租户可通过真实登录和核心业务列表看到复制后的数据。

## RED Command And Expected Failure

- RED: `python -X utf8 -` 只读前置检查 -> FAIL，目标租户已有 1436 行 `tenant_id` 隔离数据；缺少覆盖/合并策略和回滚方案时，复制任务必须失败。
- RED: `python -X utf8 -` 唯一索引结构预检 -> FAIL，26 个源侧非空表存在不含 `tenant_id` 的唯一索引；精确复制会与源租户自身数据冲突。

## GREEN Command And Passing Result

- 待执行。

## Migration Verification

- 只读预检通过数据库连接与租户存在性检查。
- 写入前结构预检失败；未执行删除或复制。

## Blockers

- 已确认执行环境：本机隔离库 `127.0.0.1:23306/ruoyi-vue-pro`。
- 已确认目标租户已有数据处理策略：先清空目标租户数据后复制。
- 未确认复制语义下的 schema 处理：精确复制需要先让唯一约束具备租户隔离能力。
- 未确认复制范围：是否包含系统用户/角色/部门、流程、文件、DCC、MES、ERP、日志、消息、token、定时任务等全部 `tenant_id` 数据。
- 未确认主键与跨表引用重映射方案。
- 未确认备份/回滚方案。
