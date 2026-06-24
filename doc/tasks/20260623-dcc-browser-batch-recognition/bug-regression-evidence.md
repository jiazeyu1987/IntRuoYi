# DCC 批量识别候选去重与目录上下文缺陷回归证据

## Bug Summary

测试服 `芋道源码/wangsiyu` 对 `质量管理/2.DHF` 发起 `15644` 条批量识别时，前几条失败样本主要是通用检验报告和附录文件，例如：

- `VER-FDAIK-001（A 0）Inspection Procedure for Product Performance.docx`
- `07 Compatibility (RE-VER-CR-43).pdf`

这些文件本身产品信息弱，但其目录祖先包含明确产品上下文 `一次性使用导管鞘套装（FDA) IKFDA`。与此同时，测试服启用中的 `dcc_project_code` 候选共 `248` 条，其中按 `(project_code, project_name)` 聚合后有 `124` 组精确重复。现状会导致：

- 发送给 Codex 的候选集被完全重复污染；
- 即使 Codex 命中 `IKFDA`，服务层也会因“同编码重复两条”判成歧义；
- 通用检验/附录类文件没有把目录路径送进提示词，模型缺少关键产品上下文。

## Expected

期望行为：

- 精确重复的 DCC 候选应在识别前折叠为单一逻辑候选；
- 对内容泛化但目录带产品语义的文件，应把目录路径一并送给 Codex 作为有效证据；
- 修复后不应影响既有批量任务、控制器和 Codex CLI 契约测试。

## Reproduction

- 测试服数据证据：
  - `dcc_project_code` 启用候选总数：`248`
  - 精确重复 `(project_code, project_name)` 组数：`124`
  - `2.DHF` 目录真实样本前几条文件位于：
    - `质量管理/一次性使用导管鞘套装（FDA) IKFDA/包装运输/Appendix 3 Raw Data of All Performance Tests/...`
- 本地回归复现命令：
  - `mvn --% -f D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-dcc-batch-recognition-browser\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileProjectCodeRecognitionServiceTest,DccProjectCodeCodexCliClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Root Cause

1. `DccControlledFileProjectCodeRecognitionServiceImpl` 直接使用 `selectEnabledList()` 返回的全部候选，没有折叠精确重复记录。
2. Codex 调用只拿到了纯文件名，未携带 DCC 目录祖先路径；而 `2.DHF` 里的大量通用测试文件必须依赖目录产品上下文才能更稳地命中候选。
3. `DccProjectCodeCodexCliClientImpl.buildPrompt(...)` 使用工作目录中的安全文件名展示上下文，把上游可能提供的目录信息完全抹掉了。

## Regression Test

- `DccControlledFileProjectCodeRecognitionServiceTest#recognizeProjectCode_exactDuplicateCandidatesCollapseBeforeCodexAndForwardDirectoryContext`
- `DccProjectCodeCodexCliClientImplTest#buildPrompt_surfacesDirectoryContextFromCommandSourceFileName`

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-dcc-batch-recognition-browser\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileProjectCodeRecognitionServiceTest,DccProjectCodeCodexCliClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - `FAIL`
  - 预期失败原因 1：`DccControlledFileProjectCodeRecognitionServiceTest#recognizeProjectCode_exactDuplicateCandidatesCollapseBeforeCodexAndForwardDirectoryContext` 报 `DCC project-code recognition is ambiguous: projectCode=IKFDA`
  - 预期失败原因 2：`DccProjectCodeCodexCliClientImplTest#buildPrompt_surfacesDirectoryContextFromCommandSourceFileName` 断言提示词未包含目录上下文

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-dcc-batch-recognition-browser\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileProjectCodeRecognitionServiceTest,DccProjectCodeCodexCliClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - `PASS`
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-dcc-batch-recognition-browser\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileBatchRecognitionControllerTest,DccControlledFileBatchRecognitionServiceTest,DccControlledFileProjectCodeRecognitionServiceTest,DccProjectCodeCodexCliClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - `PASS`

## Verification

## Risk And Regression Scope

- 风险：同编码不同名称、同名称不同编码的真实歧义候选仍应继续报歧义，本次只折叠“编码+名称都相同”的精确重复记录。
- 影响面：单条识别、批量识别、Codex 提示词上下文。
- 未改动：批量任务状态机、接口权限、覆盖策略、前端轮询逻辑。

## Blockers

## Blockers And Follow-up

- 需要把后端修复重新发布到测试服；当前正在运行的 `taskId=10` 会因 backend 重启中断，发布后需重新发起 `2.DHF` 批量任务继续扩大样本。
