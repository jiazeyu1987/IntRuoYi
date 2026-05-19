# 任务：展厅后端 B2 内容与前台展示契约对齐

## 目标

对齐内容读取与前台展示相关的后端契约，使公司 current、产品/展厅分页、产品详情、版本历史、display payload 更贴近设计文档。

## 里程碑

- [ ] 记录 BDD 与 TDD 目标
- [ ] 对齐内容查询与 display 契约
- [ ] 运行测试
- [ ] 更新任务记录并提交

## 范围

- 可调整或拆分：
  - 内容查询相关 controller
  - display controller
  - `ShowroomApiRuntime` 中内容 / display 读取拼装逻辑
  - 内容读取 VO / DTO / facade
- 输出：
  - 正确的公司 current 返回体
  - 正确的产品/展厅分页/详情/历史返回体
  - 正确的 display payload、业务字段标签、预览图 URL 组装

## 非范围

- 不实现审批 reject / 指派 / 讨论 / 讲解后台接口
- 不实现 BPM runtime
- 不实现前端页面

## 写入边界

- `yudao-module-showroom/src/main/java/**/controller/display/**`
- `yudao-module-showroom/src/main/java/**/controller/admin/**` 中仅内容查询相关控制器
- `yudao-module-showroom/src/main/java/**/controller/ShowroomApiRuntime.java`
- `yudao-module-showroom/src/main/java/**/content/**`
- 相关测试
- `doc/tasks/20260519-showroom-remediation-b2-content-display-contract/**`

## 依赖

- 建议先合并 `B1`

## 预期验证

- `mvn -pl yudao-module-showroom -Dtest=ShowroomHttpApiIntegrationTest,ShowroomCompanyContentTest,ShowroomProductContentTest,ShowroomHallContentTest "-Dsurefire.failIfNoSpecifiedTests=false" test`

## 完成定义

- `/showroom/company/current` 返回体含文档要求的关键元数据。
- `/showroom/product/page`、`/showroom/hall/page` 不再是简化数组快照契约。
- display payload 不再直接回传字段码作为展示 label。

## 当前状态

blocked: 当前用户优先处理“菜单管理缺少展厅页签管理”缺口，本任务暂不继续推进。

## 阻塞与影响

- 阻塞原因：当前会话优先修复展厅菜单管理缺口，B2 内容/展示契约对齐顺延。
- 影响：`/showroom/company/current`、`/showroom/product/page`、`/showroom/hall/page` 的契约收敛延后。

## 无上下文 LLM 提示词

```text
你在仓库 D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro 工作。

先读：
1. D:\ProjectPackage\Int\IntRuoyi\AGENTS.md
2. 当前任务文档：
   D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260519-showroom-remediation-b2-content-display-contract\task.md
3. 设计文档：
   - D:\ProjectPackage\Int\IntRuoyi\doc\tasks\20260518-showroom-product-doc-package\docs\system\backend-api-design.md
   - D:\ProjectPackage\Int\IntRuoyi\doc\tasks\20260518-showroom-product-doc-package\docs\system\frontend-design.md
   - D:\ProjectPackage\Int\IntRuoyi\doc\tasks\20260518-showroom-product-doc-package\docs\product\prd.md

目标：
- 对齐内容查询和前台 display 契约。
- 必要时拆分 monolithic controller，但要保留原有 URL 契约。

写入边界：
- display controller
- 内容查询相关 admin controller
- ShowroomApiRuntime
- content 读取/组装相关代码
- 相关测试和 task 目录

要求：
- 严格 TDD。
- 不碰审批/指派/讨论/讲解工作流接口。
- 缺 B1 表结构时直接失败并记录 blocker。

完成后运行：
- mvn -pl yudao-module-showroom -Dtest=ShowroomHttpApiIntegrationTest,ShowroomCompanyContentTest,ShowroomProductContentTest,ShowroomHallContentTest "-Dsurefire.failIfNoSpecifiedTests=false" test
```
