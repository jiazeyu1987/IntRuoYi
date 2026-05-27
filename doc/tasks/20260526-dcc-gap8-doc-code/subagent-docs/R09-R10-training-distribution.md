# D3 子 agent 文档：R09 培训记录节点 / R10 电子发放接收人选择

## 范围

本文只覆盖 DCC 截图 8 项差距中的 R09、R10。目标是在当前 IntRuoyi DCC 受控文件流程基础上补齐图片要求，不新做一套独立流程，不修改本文之外的任务文档，不提交代码。

- R09：在第四个节点文控上传受控版本文件前，按表单“是否需要培训”触发申请人上传培训记录节点。
- R10：文控在单个受控文件流程中选择电子发放接收人，接收人收到后仍可继续加签。

## 当前证据与目标差距

### R09 当前证据

- 后端第四节点审批入口 `DccControlledFileWorkflowServiceImpl.approveTask` 在审批前调用 `persistDocControlApprovalArtifactsIfRequired`，只在 `DOC_CONTROL_APPROVAL` 阶段处理盖章 PDF 与培训记录。
- `persistDocControlApprovalArtifactsIfRequired` 当前要求：如果 `context.file().getNeedTraining()` 为 true，则第四节点审批请求必须带 `trainingRecordFileId`，并把 `publishedFileId/stampedFileId/trainingRecordFileId` 一起写回 `dcc_controlled_file`。
- 前端详情页第四节点审批弹窗内同时出现“盖章 PDF”和“培训记录”上传控件，提交审批时把 `stampedPdfFileId` 和 `trainingRecordFileId` 一起传给 `approve-task`。
- 数据库已有 `dcc_controlled_file.training_record_file_id`，可复用为申请人上传培训记录附件的最终落点。
- 系统已有发布后的培训任务能力：`DccTrainingTaskController`、`DccTrainingAssignmentAckServiceImpl`、`dcc_controlled_file_training`、`dcc_controlled_file_training_assignment`。这套能力是发布后培训确认，不是图片要求的“第四节点前申请人上传培训记录”。

### R09 差距

图片要求培训记录上传是第四节点前的申请人待办；当前实现是第四节点文控审批弹窗里的附属上传字段。当前缺少：

- BPM 中第四节点前的申请人培训记录上传节点。
- 申请人处理该节点的前端入口、后端动作接口、签名/审计记录。
- 第四节点文控审批时不再上传培训记录，只上传受控版本/盖章 PDF。

### R10 当前证据

- 类别分发规则已有：`dcc_file_category_distribution_rule`，前端 `/dcc/controlled-file/distribution` 配置部门和发放方式。
- 后端 `DccControlledFileFinalizationServiceImpl.resolveDistributionPlans` 当前从类别规则解析部门；电子发放时通过部门解析用户，生成 `dcc_controlled_file_distribution` 与 `dcc_controlled_file_distribution_recipient`。
- 电子发放签收已实现：`POST /dcc/controlled-files/{id}/distributions/{distributionId}/recipients/{recipientId}/acknowledge`。
- 接收人加签已实现：`POST /dcc/controlled-files/{id}/distributions/{distributionId}/recipients/{recipientId}/sign`，服务层会校验当前接收人、去重、写入新增接收人。
- 前端详情页已有“确认签收”和“接收人加签”弹窗。

### R10 差距

图片要求“文控选择电子发放接收人后，接收人可加签”。当前接收人主要由类别规则按部门自动解析，缺少文控在单个文件流程中的接收人选择入口与持久化计划。当前加签能力可复用，但缺少加签前的“文控选人”来源。

## 设计原则

- 复用现有 BPM、任务签名、文件上传、分发记录、接收人签收、接收人加签、消息投递能力。
- R09 只把培训记录上传从第四节点前移到申请人待办，不改变发布后培训任务的含义。
- R10 只增加单文件分发接收人计划，不改变类别分发规则的全局配置语义。
- 不做隐式 fallback：缺 BPM 节点、缺分发计划、缺接收人、缺文件、缺用户、缺权限时失败并返回明确错误。
- 不提前生成正式发放接收记录；正式分发仍由现有 finalization/manual-release 生成。

## 复用方案

### R09 复用点

- 复用 `dcc_controlled_file.training_record_file_id` 存储申请人上传的培训记录附件。
- 复用 `FileDO` / 现有文件上传接口保存培训记录文件。
- 复用 `DccControlledFileSignatureService`，新增动作类型 `TRAINING_RECORD_UPLOAD`，记录申请人上传节点的密码签名。
- 复用 BPM 任务完成能力，新增一个固定任务定义键，不改类别审批矩阵的四层含义。
- 复用详情页审批待办定位逻辑，但为申请人培训记录节点做独立提交动作，不走第四节点审批弹窗。

### R10 复用点

- 复用类别分发规则作为默认候选部门和发放方式。
- 复用现有 `ResolvedDistributionPlan` 思路，新增“单文件分发计划”后由 finalization 读取计划并生成正式分发记录。
- 复用现有 `dcc_controlled_file_distribution`、`dcc_controlled_file_distribution_recipient` 作为正式发布后的发放记录。
- 复用现有消息模板 `dcc_distribution`，正式生成接收人时继续创建消息任务。
- 复用现有接收人加签接口和前端弹窗，不重写加签流程。

## 接口与字段设计

### BPM 节点

新增固定任务定义键：

- `TRAINING_RECORD_UPLOAD`：申请人培训记录上传节点，位于 `MATRIX_APPROVAL` 与 `DOC_CONTROL_APPROVAL` 之间。

流程分支：

- `needTraining == true`：`MATRIX_APPROVAL -> TRAINING_RECORD_UPLOAD -> DOC_CONTROL_APPROVAL`
- `needTraining == false`：`MATRIX_APPROVAL -> DOC_CONTROL_APPROVAL`

该节点不纳入类别审批矩阵四层配置，不改变“文控审核、审核会签、批准、文控批准”的固定矩阵。

### 状态机

新增状态：

- `PENDING_TRAINING_RECORD_UPLOAD`：待申请人上传培训记录。

状态流转：

```text
PENDING_MATRIX_APPROVAL
  -> PENDING_TRAINING_RECORD_UPLOAD  (needTraining=true)
  -> PENDING_DOC_CONTROL_APPROVAL    (申请人上传培训记录并签名)
  -> FINALIZING
  -> TRAINING_IN_PROGRESS            (类别 training_required=true，沿用发布后培训)
  -> PENDING_MANUAL_DISTRIBUTION
  -> ACTIVE
```

无需培训时：

```text
PENDING_MATRIX_APPROVAL
  -> PENDING_DOC_CONTROL_APPROVAL
  -> FINALIZING
  -> ACTIVE / TRAINING_IN_PROGRESS
```

说明：`needTraining` 控制 R09 的申请人培训记录节点；类别 `training_required` 继续控制现有发布后培训任务。两者不得混用。

### R09 后端接口

新增接口：

```http
POST /dcc/controlled-files/{id}/training-record-task/submit
```

请求 VO：

```java
class DccControlledFileTrainingRecordSubmitReqVO {
    @NotBlank String taskId;
    @NotNull Long trainingRecordFileId;
    @NotBlank String password;
    String reason;
}
```

处理规则：

- 校验文件存在。
- 校验当前文件状态为 `PENDING_TRAINING_RECORD_UPLOAD`。
- 校验当前 BPM 运行任务定义键为 `TRAINING_RECORD_UPLOAD`。
- 校验当前用户为 `requesterId`。
- 校验密码签名，动作类型 `TRAINING_RECORD_UPLOAD`。
- 写入 `dcc_controlled_file.training_record_file_id`。
- 完成 BPM 任务，并将文件状态推进到 `PENDING_DOC_CONTROL_APPROVAL`。

第四节点审批接口 `POST /dcc/controlled-files/{id}/approve-task` 调整：

- `DOC_CONTROL_APPROVAL` 只要求 `stampedPdfFileId`。
- 若 `needTraining=true` 但 `training_record_file_id` 为空，后端失败：`Training record must be submitted before doc control approval`。
- 第四节点请求中不再接受 `trainingRecordFileId` 作为新上传来源；如传入，应失败并提示必须在申请人培训记录节点提交。

### R10 数据字段

新增单文件分发计划表，作为正式分发记录生成前的草稿，不替代现有发放表：

```sql
CREATE TABLE dcc_controlled_file_distribution_plan (
  id BIGINT NOT NULL AUTO_INCREMENT,
  controlled_file_id BIGINT NOT NULL,
  department_id BIGINT NOT NULL,
  distribution_medium VARCHAR(32) NOT NULL,
  recipient_user_ids VARCHAR(1000) NULL,
  selected_by BIGINT NOT NULL,
  selected_time DATETIME NOT NULL,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  create_time DATETIME NULL,
  update_time DATETIME NULL,
  creator VARCHAR(64) NULL,
  updater VARCHAR(64) NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_dcc_distribution_plan_file_dept_medium
    (controlled_file_id, department_id, distribution_medium, deleted)
);
```

约束：

- `PUBLIC_FOLDER` 必须有至少一个 `recipient_user_ids`。
- `PAPER` 不需要接收人。
- 接收人 ID 必须存在且去重；发现重复或不存在用户必须失败，不做静默去重。
- 计划只对当前 `controlled_file_id` 生效，不写回类别规则。

### R10 后端接口

新增预览接口：

```http
GET /dcc/controlled-files/{id}/distribution-plan/preview?taskId={taskId}
```

返回 VO：

```java
class DccControlledFileDistributionPlanRespVO {
    Long departmentId;
    String distributionMedium;
    List<Long> defaultRecipientUserIds;
    List<Long> selectedRecipientUserIds;
    Boolean recipientSelectionRequired;
}
```

第四节点审批请求扩展：

```java
class DccControlledFileApproveTaskReqVO {
    String taskId;
    String password;
    String reason;
    Long stampedPdfFileId;
    List<DccControlledFileDistributionPlanSaveReqVO> distributionPlans;
}

class DccControlledFileDistributionPlanSaveReqVO {
    Long departmentId;
    String distributionMedium;
    List<Long> recipientUserIds;
}
```

处理规则：

- 仅 `DOC_CONTROL_APPROVAL` 阶段处理 `distributionPlans`。
- 后端以类别分发规则校验部门和发放方式是否合法。
- 对电子发放行要求文控显式选择接收人。
- 保存计划与第四节点审批在同一事务中完成；保存失败不得完成 BPM 任务。
- finalization 优先读取该文件的分发计划生成 `ResolvedDistributionPlan`。
- 如果类别要求电子发放但计划缺失，finalization 失败并记录明确错误，不回退为类别部门自动解析。

### 前端入口

R09：

- 详情页识别 `approvalTodoTask.taskDefinitionKey === 'TRAINING_RECORD_UPLOAD'` 时展示“上传培训记录”操作区。
- 操作区包含培训记录上传、登录密码、说明，提交到 `training-record-task/submit`。
- 第四节点审批弹窗删除“培训记录”上传控件，只保留盖章 PDF。

R10：

- 第四节点文控审批弹窗在盖章 PDF 下方增加“电子发放接收人”区域。
- 打开弹窗时调用 `distribution-plan/preview`，按部门展示发放方式。
- `PUBLIC_FOLDER` 行展示 `UserSelectV2` 多选接收人；默认值来自后端预览，但用户必须确认后提交。
- `PAPER` 行只展示“纸质发放”，不展示接收人选择。
- 提交审批时携带 `distributionPlans`。
- 发布后详情页现有“确认签收 / 接收人加签”入口继续使用，不另做页面。

## 受影响路径

后端：

- `DccControlledFileWorkflowServiceImpl`
- `DccControlledFileFinalizationServiceImpl`
- `DccControlledFileController`
- `DccControlledFileApproveTaskReqVO`
- 新增 `DccControlledFileTrainingRecordSubmitReqVO`
- 新增 `DccControlledFileDistributionPlan*VO/DO/Mapper/Service`
- `DccControlledFileStatusEnum`
- BPM 模型 / 流程定义部署脚本
- SQL migration 与 `src/test/resources/sql/create_tables.sql`

前端：

- `src/api/dcc/controlledFile/workflow.ts`
- `src/views/dcc/controlled-file/detail/index.vue`
- `src/views/dcc/controlled-file/detail/approval-actions.ts`
- `src/views/dcc/controlled-file/shared/lifecycle.ts`
- 如有必要，抽出 `TrainingRecordTaskPanel.vue` 与 `DistributionPlanSelector.vue`，但不得复制一套详情页。

测试：

- 后端 JUnit：工作流、分发计划、finalization、接收人加签回归。
- 前端类型检查与静态/组件契约测试。
- Playwright 真实路径 E2E。

## 无副作用边界与非目标

- 不改变类别审批矩阵四层配置页面。
- 不改变类别分发规则的全局保存逻辑。
- 不改变现有电子签收、接收人加签接口语义。
- 不改变纸质发放确认/回收流程。
- 不把 R09 培训记录节点等同于发布后培训任务。
- 不为旧流程实例做静默兼容；上线前必须确认旧流程实例迁移策略。若存在旧流程已到第四节点且未提交培训记录，应作为发布阻塞或明确走一次性迁移，不允许代码自动降级。
- 不使用 mock 数据作为验收通过证据。

## BDD 场景

### BDD: R09 需要培训时申请人先上传培训记录

BDD: R09 需要培训时申请人先上传培训记录 -> Given 申请人提交受控文件且表单“是否需要培训”为是，且审核会签与批准节点已通过 / When BPM 推进到第四节点前 / Then 系统生成申请人的“上传培训记录”待办，文件状态为 `PENDING_TRAINING_RECORD_UPLOAD`，且文控暂时看不到第四节点盖章 PDF 审批待办

Given 申请人提交受控文件且表单“是否需要培训”为是  
And 审核会签与批准节点已通过  
When BPM 推进到第四节点前  
Then 系统生成申请人的“上传培训记录”待办  
And 文件状态为 `PENDING_TRAINING_RECORD_UPLOAD`  
And 文控暂时看不到第四节点盖章 PDF 审批待办

### BDD: R09 申请人上传培训记录后进入第四节点

BDD: R09 申请人上传培训记录后进入第四节点 -> Given 文件处于 `PENDING_TRAINING_RECORD_UPLOAD` 且当前用户是申请人 / When 申请人上传培训记录并输入登录密码提交 / Then 系统保存 `training_record_file_id`，记录 `TRAINING_RECORD_UPLOAD` 电子签名，BPM 进入 `DOC_CONTROL_APPROVAL`，文件状态变为 `PENDING_DOC_CONTROL_APPROVAL`

Given 文件处于 `PENDING_TRAINING_RECORD_UPLOAD`  
And 当前用户是申请人  
When 申请人上传培训记录并输入登录密码提交  
Then 系统保存 `training_record_file_id`  
And 记录 `TRAINING_RECORD_UPLOAD` 电子签名  
And BPM 进入 `DOC_CONTROL_APPROVAL`  
And 文件状态变为 `PENDING_DOC_CONTROL_APPROVAL`

### BDD: R09 不需要培训时跳过申请人培训记录节点

BDD: R09 不需要培训时跳过申请人培训记录节点 -> Given 申请人提交受控文件且“是否需要培训”为否 / When 第三节点批准通过 / Then 系统直接进入 `DOC_CONTROL_APPROVAL`，且不要求 `training_record_file_id`

Given 申请人提交受控文件且“是否需要培训”为否  
When 第三节点批准通过  
Then 系统直接进入 `DOC_CONTROL_APPROVAL`  
And 不要求 `training_record_file_id`

### BDD: R09 第四节点不再上传培训记录

BDD: R09 第四节点不再上传培训记录 -> Given 需要培训的文件已完成申请人培训记录上传，且文控打开第四节点审批弹窗 / When 文控准备审批 / Then 页面只要求上传盖章 PDF，且不展示培训记录上传控件

Given 需要培训的文件已完成申请人培训记录上传  
And 文控打开第四节点审批弹窗  
When 文控准备审批  
Then 页面只要求上传盖章 PDF  
And 不展示培训记录上传控件

### BDD: R10 文控选择电子发放接收人

BDD: R10 文控选择电子发放接收人 -> Given 文件类别要求电子发放，且类别分发规则已有电子发放部门 / When 文控打开第四节点审批弹窗并选择接收人 A 和 B 后通过审批 / Then 系统保存当前文件的分发计划，且正式发布后只为 A 和 B 生成电子发放接收记录

Given 文件类别要求电子发放  
And 类别分发规则已有电子发放部门  
When 文控打开第四节点审批弹窗  
Then 系统按部门展示电子发放接收人选择器  
When 文控选择接收人 A 和 B 并通过审批  
Then 系统保存当前文件的分发计划  
And 正式发布后只为 A 和 B 生成电子发放接收记录

### BDD: R10 接收人继续加签

BDD: R10 接收人继续加签 -> Given 文件已正式发布且电子发放接收人 A 已生成 / When A 在详情页选择“接收人加签”并添加 C / Then 系统记录 A 的 `DISTRIBUTION_SIGN` 签名，新增 C 为同一电子发放的接收人，且该发放状态保持或恢复为待签收状态

Given 文件已正式发布且电子发放接收人 A 已生成  
When A 在详情页选择“接收人加签”并添加 C  
Then 系统记录 A 的 `DISTRIBUTION_SIGN` 签名  
And 新增 C 为同一电子发放的接收人  
And 该发放状态保持或恢复为待签收状态

### BDD: R10 缺少电子接收人时失败

BDD: R10 缺少电子接收人时失败 -> Given 文件类别要求电子发放，且文控未选择任何电子接收人 / When 文控提交第四节点审批 / Then 后端拒绝审批，BPM 任务不完成，文件状态不改变，页面显示“请选择电子发放接收人”

Given 文件类别要求电子发放  
And 文控未选择任何电子接收人  
When 文控提交第四节点审批  
Then 后端拒绝审批  
And BPM 任务不完成  
And 文件状态不改变  
And 页面显示“请选择电子发放接收人”

## 严格 TDD 计划

### RED 阶段

先写后端失败测试：

RED: `mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileWorkflowServiceImplTest#approveTask_needTrainingTrueAdvancesToApplicantTrainingRecordUpload test` -> FAIL, 当前没有 `PENDING_TRAINING_RECORD_UPLOAD` 状态、没有 `TRAINING_RECORD_UPLOAD` 节点分支

```powershell
mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileWorkflowServiceImplTest#approveTask_needTrainingTrueAdvancesToApplicantTrainingRecordUpload test
```

预期失败：当前没有 `PENDING_TRAINING_RECORD_UPLOAD` 状态、没有 `TRAINING_RECORD_UPLOAD` 节点分支。

RED: `mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileWorkflowServiceImplTest#submitTrainingRecordTask_persistsRecordAndRoutesToDocControlApproval test` -> FAIL, 当前没有申请人培训记录提交接口/服务方法

```powershell
mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileWorkflowServiceImplTest#submitTrainingRecordTask_persistsRecordAndRoutesToDocControlApproval test
```

预期失败：当前没有申请人培训记录提交接口/服务方法。

RED: `mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileWorkflowServiceImplTest#approveDocControlApproval_noLongerAcceptsTrainingRecordUpload test` -> FAIL, 当前第四节点仍收集并保存 `trainingRecordFileId`

```powershell
mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileWorkflowServiceImplTest#approveDocControlApproval_noLongerAcceptsTrainingRecordUpload test
```

预期失败：当前第四节点仍收集并保存 `trainingRecordFileId`。

RED: `mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileDistributionPlanServiceImplTest test` -> FAIL, 当前没有单文件分发计划服务、DO、Mapper、VO

```powershell
mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileDistributionPlanServiceImplTest test
```

预期失败：当前没有单文件分发计划服务、DO、Mapper、VO。

RED: `mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileFinalizationServiceImplTest#finalizeRevision_usesManualElectronicRecipientsForDistributionAndTraining test` -> FAIL, 当前 finalization 只按类别规则部门解析接收人，没有读取单文件接收人计划

```powershell
mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileFinalizationServiceImplTest#finalizeRevision_usesManualElectronicRecipientsForDistributionAndTraining test
```

预期失败：当前 finalization 只按类别规则部门解析接收人，没有读取单文件接收人计划。

先写前端契约测试：

RED: `node --test script/tests/dcc-gap8-r09-r10-frontend.test.mjs` -> FAIL, 当前详情页第四节点仍包含培训记录上传，且没有 `TRAINING_RECORD_UPLOAD` 面板和电子发放接收人选择区域

```powershell
node --test script/tests/dcc-gap8-r09-r10-frontend.test.mjs
```

预期失败：当前详情页第四节点仍包含培训记录上传，且没有 `TRAINING_RECORD_UPLOAD` 面板和电子发放接收人选择区域。

### GREEN 阶段

后端最小实现顺序：

1. 新增状态、任务定义键、错误码、VO、接口空壳，先让编译通过。
2. 增加 BPM 分支与状态同步：第三节点通过后按 `needTraining` 决定是否进入申请人上传节点。
3. 实现 `submitTrainingRecordTask`，复用文件校验、签名、BPM 完成、状态推进。
4. 调整第四节点审批校验，只处理盖章 PDF，并校验培训记录已提前存在。
5. 新增单文件分发计划表、Mapper、Service、预览接口。
6. 第四节点审批保存分发计划，并在 finalization/manual-release 中读取计划生成正式发放记录。
7. 保持 `DccDistributionReceiptServiceImpl` 接收人加签逻辑不变，只补回归测试。

后端 GREEN 命令：

GREEN: `mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileFinalizationServiceImplTest,DccDistributionReceiptServiceImplTest,DccControlledFileQueryServiceTest test` -> PASS

```powershell
mvn -pl yudao-module-dcc -am -Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileFinalizationServiceImplTest,DccDistributionReceiptServiceImplTest,DccControlledFileQueryServiceTest test
```

前端最小实现顺序：

1. `workflow.ts` 增加新状态、提交培训记录接口、分发计划预览/保存类型。
2. 详情页新增申请人培训记录节点面板。
3. 第四节点弹窗移除培训记录上传，新增电子发放接收人选择区域。
4. 提交审批时携带 `distributionPlans`。
5. 保持签收/加签区域不动。

前端 GREEN 命令：

GREEN: `pnpm ts:check` -> PASS

GREEN: `node --test script/tests/dcc-gap8-r09-r10-frontend.test.mjs` -> PASS

```powershell
pnpm ts:check
node --test script/tests/dcc-gap8-r09-r10-frontend.test.mjs
```

### 回归命令

REGRESSION: `mvn -pl yudao-module-dcc -am test` -> PASS

```powershell
mvn -pl yudao-module-dcc -am test
```

REGRESSION: `pnpm ts:check` -> PASS

```powershell
pnpm ts:check
```

REGRESSION: `python -X utf8 -m pytest script/tests/test_dcc_screenshot_workflow_actions_e2e.py script/tests/test_dcc_screenshot_admin_policy_e2e.py -q` -> PASS

```powershell
python -X utf8 -m pytest script/tests/test_dcc_screenshot_workflow_actions_e2e.py script/tests/test_dcc_screenshot_admin_policy_e2e.py -q
```

## Playwright 真实路径 E2E 计划

新增 E2E：

```powershell
python -X utf8 -m pytest script/tests/test_dcc_gap8_r09_r10_training_distribution_e2e.py -q
```

真实路径步骤：

1. 使用测试租户登录，不修改芋道源码租户数据。
2. 申请人通过前端上传受控文件，选择“需要培训”。
3. 文控审核、会签、批准按真实页面流转到第三节点完成。
4. 验证申请人出现“上传培训记录”待办，文控未出现第四节点审批。
5. 申请人上传真实培训记录文件并提交密码签名。
6. 验证文件进入第四节点文控审批。
7. 文控上传真实盖章 PDF，在电子发放接收人区域选择两个真实测试用户并审批。
8. 若类别开启发布后培训，则让测试接收人完成现有培训确认，再由文控点“正式下发”。
9. 验证数据库 `dcc_controlled_file_distribution_plan` 存在所选接收人。
10. 验证正式 `dcc_controlled_file_distribution_recipient` 只包含所选接收人。
11. 接收人 A 登录详情页，执行“接收人加签”添加 C。
12. 验证 C 出现在接收人列表，且签名表有 `DISTRIBUTION_SIGN`。

API 只用于最终校验：

- 查询 `dcc_controlled_file.training_record_file_id`。
- 查询 `dcc_controlled_file_distribution_plan.recipient_user_ids`。
- 查询 `dcc_controlled_file_distribution_recipient`。
- 查询 `dcc_controlled_file_signature` 中 `TRAINING_RECORD_UPLOAD` 与 `DISTRIBUTION_SIGN`。

## 子任务拆分

- D3-BE-01：新增 R09 状态、BPM 节点、申请人提交接口、第四节点校验调整。
- D3-BE-02：新增 R10 单文件分发计划表、服务、预览接口、第四节点审批保存逻辑。
- D3-BE-03：改造 finalization/manual-release，读取单文件分发计划生成正式分发和培训对象。
- D3-FE-01：详情页申请人培训记录节点 UI。
- D3-FE-02：第四节点文控电子发放接收人选择 UI，并移除第四节点培训记录上传。
- D3-QA-01：后端 JUnit、前端契约测试、Playwright 真实路径 E2E。
- D3-REVIEW：主 agent 复核接口、状态机、无副作用边界、测试证据后放行。

## 依赖与阻塞

- 必须有可修改的 DCC BPM 流程定义，并能部署包含 `TRAINING_RECORD_UPLOAD` 的新版本。
- 必须确认测试租户有可用申请人、文控、电子发放接收人、加签接收人。
- 必须确认用户选择组件 `UserSelectV2` 能在详情页复用。
- 必须确认第四节点文控用户具备当前审批权限；R10 不新增独立权限。
- 若上线时存在旧 BPM 实例停在第三/第四节点，必须先给出迁移或清理方案；不得通过代码自动 fallback。

## 验收标准

- R09：需要培训的文件在第四节点前出现申请人培训记录待办；申请人上传后才进入第四节点。
- R09：第四节点文控只上传盖章 PDF，不再上传培训记录。
- R09：`training_record_file_id`、`TRAINING_RECORD_UPLOAD` 签名、状态流转均可查。
- R10：文控能在单个流程中选择电子发放接收人。
- R10：正式发布后的电子发放接收人来自文控选择，不再仅由类别部门自动解析。
- R10：现有接收人加签继续可用，且新增接收人能继续签收。
- 回归：纸质发放、类别分发规则配置、发布后培训任务、下载/预览、审批转办/加签不回退。
- 验证：后端目标 JUnit、前端类型检查、真实 Playwright E2E 全部通过；失败不得提交。
