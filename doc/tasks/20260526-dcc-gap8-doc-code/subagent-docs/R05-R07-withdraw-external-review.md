# D2 子 agent 文档：R05 主动撤回后处理 / R07 外来文件评审流程

## 1. 范围与结论

本文件只覆盖截图 8 项差距中的 R05、R07，目标是在现有 DCC 受控文件与 BPM 能力基础上补齐行为，不另起一套独立系统。

- R05：申请人主动撤回后，必须能在前端看到并执行“删除流程 / 重新提交”二选一；后端必须有清晰状态流转、权限校验和审计边界。
- R07：外来文件评审不能只停留在上传页标题和 `processType=EXTERNAL_REVIEW`，必须形成外来文件评审字段、节点、参与人、评审结论、输出物与闭环。

## 2. 当前证据与目标差距

### R05 当前证据

- 后端已有主动撤回接口：`DccControlledFileController#withdrawControlledFile` 暴露 `POST /admin-api/dcc/controlled-files/{id}/withdraw`。
- 后端撤回实现位于 `DccControlledFileWorkflowServiceImpl#withdrawControlledFile`：校验申请人、允许状态和流程实例后调用 BPM 取消流程，并把 DCC 文件状态更新为 `WITHDRAWN`。
- 前端详情页 `src/views/dcc/controlled-file/detail/index.vue` 只有“撤回申请”按钮，执行后提示“撤回成功”并刷新。
- 前端我的申请页 `src/views/dcc/controlled-file/mine/index.vue` 只有行内“撤回”按钮。
- 现有“重新提交/处理回退”证据只覆盖审批人回退后的申请人处理，不覆盖主动撤回后的删除或重新提交。

### R05 目标差距

截图要求是“申请人主动撤回后，可选择删除流程或重新提交”。当前系统撤回后停在 `WITHDRAWN`，缺少：

- `WITHDRAWN` 后的可操作状态；
- 删除已撤回流程的接口和前端入口；
- 基于已撤回记录重新提交的接口和前端入口；
- 权限、流程实例、版本链、文件主数据的副作用边界。

### R07 当前证据

- 后端 `DccControlledFileProcessTypeEnum` 已有 `EXTERNAL_REVIEW`。
- 后端提交时会持久化 `processType`，但仍使用 `dcc-controlled-file-approval` 受控文件审批流程。
- 前端路由 `controlled-file/external-review`、`controlled-file/external`、`external-file-review` 都复用 `controlled-file/upload/index.vue`。
- 上传页通过路径包含 `/external` 设置 `processType=EXTERNAL_REVIEW`，显示“外来文件评审”和“提交评审”。
- 现有 E2E `run_e2e_16_external_file_review_probe` 只探测入口和按钮文本，不验证完整评审流程。

### R07 目标差距

截图要求“新增外来文件评审流程”。当前实现只是复用上传入口与流程类型标记，缺少：

- 外来文件来源、接收日期、评审目的、评审要求等业务字段；
- 外来文件评审人或部门参与人；
- 外来文件评审节点和文控确认节点；
- 评审结论、输出物文件、关闭或退回规则；
- 完整提交、审批、输出、查看、查询、E2E 闭环。

## 3. 复用现有能力的实现方案

### 总体原则

- 继续复用 `dcc_controlled_file` 主记录、文件上传、目录、类别、版本链、签名、BPM 任务操作、路由快照、详情页、我的申请页能力。
- 不复制一套独立外来文件模块；R07 只增加外来评审扩展数据和外来评审流程分支。
- 不改变 `CONTROLLED_FILE` 默认行为；新增逻辑全部受 `processType=EXTERNAL_REVIEW` 或 `status=WITHDRAWN` 明确约束。
- 缺少 BPM 定义、评审人、输出物等前置条件时失败，不回落到普通受控文件流程。

### R05 方案

1. 保持现有撤回接口语义：撤回仍取消 BPM 实例并将文件置为 `WITHDRAWN`。
2. 为 `WITHDRAWN` 文件增加两个后续动作：
   - 删除流程：只允许申请人删除自己已撤回且未重新提交的记录；执行逻辑删除或等价的业务隐藏，不物理删除文件存储和 BPM 历史。
   - 重新提交：以已撤回记录为来源预填表单，重新走现有 `submitControlledFile` 提交流程，生成新的 DCC 文件记录和新的 BPM 实例；旧记录保留 `WITHDRAWN` 审计状态并关联新记录。
3. 复用已有提交校验、类别目录绑定、版本链校验、路由快照、BPM 启动、签名和详情展示。
4. 不允许在 `ACTIVE`、`FINALIZING`、`REJECTED`、`OBSOLETE` 等非撤回状态执行删除流程或撤回重提。

### R07 方案

1. 继续使用 `DccControlledFileSubmitReqVO.processType=EXTERNAL_REVIEW` 区分外来文件评审。
2. 在 DCC 文件上增加外来评审扩展信息，推荐用一对一扩展表 `dcc_external_review` 关联 `controlled_file_id`，避免污染普通受控文件字段。
3. 提交外来文件评审时仍通过 `submitControlledFile` 入口，但根据 `processType` 选择外来评审流程定义和外来评审必填校验。
4. 外来评审流程使用 BPM 能力，不自建流程引擎；任务处理继续复用 `approveTask`、`rejectTask`、`returnTask`、`transferTask`、`signTask` 的签名、密码、意见能力。
5. 外来评审详情页复用受控文件详情页布局，根据 `processType=EXTERNAL_REVIEW` 显示评审字段、评审结论和输出物。

## 4. 接口、字段、前端入口、受影响路径

### R05 后端接口

- `POST /admin-api/dcc/controlled-files/{id}/withdraw`
  - 保持现有行为。
- `POST /admin-api/dcc/controlled-files/{id}/withdrawn-delete`
  - 请求体：`{ "reason": "string" }`。
  - 校验：当前用户是 `requesterId`；状态是 `WITHDRAWN`；不存在已关联的新提交；不存在运行中的 BPM 实例。
  - 结果：逻辑删除该撤回记录或设置等价删除标记；返回 `true`。
- `POST /admin-api/dcc/controlled-files/{id}/withdrawn-resubmit`
  - 请求体：复用 `DccControlledFileSubmitReqVO`，额外允许后端从原记录读取默认值。
  - 校验：当前用户是 `requesterId`；状态是 `WITHDRAWN`；原记录未删除；新请求满足现有提交校验。
  - 结果：调用现有提交管线创建新文件与 BPM 实例；旧记录写入 `resubmitted_to_file_id`；返回新文件 ID。

### R05 推荐字段

- `dcc_controlled_file.resubmitted_from_file_id`：新记录指向来源撤回记录。
- `dcc_controlled_file.resubmitted_to_file_id`：旧撤回记录指向新提交记录。
- `dcc_controlled_file.withdrawn_action`：`NONE / DELETED / RESUBMITTED`。
- `dcc_controlled_file.withdrawn_action_time`、`withdrawn_action_by`、`withdrawn_action_reason`。

如果当前基类逻辑删除字段已满足“删除流程”展示隐藏需求，不新增 `WITHDRAWN_DELETED` 状态；删除动作通过删除标记和审计字段表达。

### R05 前端入口

- `src/api/dcc/controlledFile/workflow.ts`
  - 新增 `deleteWithdrawnControlledFile(id, data)`。
  - 新增 `resubmitWithdrawnControlledFile(id, data)` 或 `submitControlledFileFromWithdrawn(id, data)`。
- `src/views/dcc/controlled-file/detail/index.vue`
  - 当 `status=WITHDRAWN` 且当前用户是申请人时显示“删除流程”“重新提交”。
  - 删除流程：确认框 + 原因输入 + 调用删除接口 + 返回我的申请。
  - 重新提交：进入上传页并预填原记录；提交后跳转新详情页或我的申请。
- `src/views/dcc/controlled-file/mine/index.vue`
  - 对 `WITHDRAWN` 行展示“删除流程”“重新提交”，不再只有不可操作状态。
- `src/views/dcc/controlled-file/upload/index.vue`
  - 支持 `?resubmitFrom=<id>` 加载撤回记录预填。

### R07 后端接口与字段

- `DccControlledFileSubmitReqVO`
  - 新增 `ExternalReviewSubmitVO externalReview`。
  - 字段建议：`sourceOrganization`、`receivedDate`、`reviewPurpose`、`reviewRequirement`、`reviewerUserIds`、`expectedOutputType`。
- `DccControlledFileRespVO`
  - 新增 `ExternalReviewRespVO externalReview`，用于详情页展示来源、参与人、结论、输出物。
- `DccControlledFileApproveTaskReqVO`
  - 对外来评审节点支持 `reviewConclusion`、`reviewComment`、`reviewOutputFileId`。
- `dcc_external_review`
  - `id`、`controlled_file_id`、`source_organization`、`received_date`、`review_purpose`、`review_requirement`、`reviewer_user_ids`、`review_conclusion`、`review_comment`、`review_output_file_id`、`confirmed_by`、`confirmed_time`、`tenant_id`、审计字段。

### R07 前端入口

- 保留现有外来评审路由，但上传表单在 `isExternalReview` 时显示外来评审字段。
- 外来评审不再只改标题；必须要求选择评审人、填写来源和评审要求。
- 详情页在外来评审任务节点显示“评审结论”“评审意见”“评审输出物”。
- 我的申请、审批待办、详情页继续复用 DCC 文件详情入口，通过 `processType` 区分展示。

## 5. 状态机与流程节点设计

### R05 状态机

```text
PENDING_* -> 主动撤回 -> WITHDRAWN
WITHDRAWN -> 删除流程 -> deleted=true, withdrawn_action=DELETED
WITHDRAWN -> 重新提交 -> 新记录 PENDING_*, 旧记录 withdrawn_action=RESUBMITTED
```

约束：

- 删除流程不改变历史 BPM 实例，不删除 OSS/NAS 文件，不影响当前有效版本。
- 重新提交必须产生新的 BPM 实例，不复活已取消 BPM 实例。
- 原撤回记录只用于审计和来源追踪。

### R07 流程节点

推荐新增外来评审 BPM 定义键：`dcc-external-file-review`。该定义仍由现有 BPM 模块执行，并由 DCC 服务统一提交和处理。

```text
申请人提交外来文件评审
  -> 文控受理 DOC_CONTROL_ACCEPTANCE
  -> 外来文件评审 EXTERNAL_REVIEW
  -> 文控确认输出 DOC_CONTROL_CONFIRM
  -> COMPLETED
```

状态建议：

- `PENDING_EXTERNAL_ACCEPTANCE`
- `PENDING_EXTERNAL_REVIEW`
- `PENDING_EXTERNAL_CONFIRM`
- `EXTERNAL_REVIEW_COMPLETED`
- `EXTERNAL_REVIEW_REJECTED`

节点规则：

- 文控受理：确认外来文件资料完整，可回退申请人。
- 外来文件评审：由 `reviewerUserIds` 或路由配置解析出的评审人处理；必须填写结论和意见。
- 文控确认输出：确认评审结论、上传或确认输出物；结论为需转受控或需整改时必须有明确输出说明。
- 完成后不自动发布为受控文件；如业务需要转受控，作为后续任务从输出物发起受控文件提交。

## 6. 无副作用边界与非目标

- 不修改现有普通受控文件 `CONTROLLED_FILE` 的默认提交路径。
- 不修改当前已验证的 DCC 审核矩阵 live 配置。
- 不把外来文件评审伪装成普通受控文件审批通过。
- 不物理删除上传文件、盖章文件、源文件或 BPM 历史。
- 不为 E2E 增加测试专用前端控件。
- 不在缺少外来评审 BPM 定义时回退到 `dcc-controlled-file-approval`。
- 不在缺少评审人或输出物时用默认值、mock 成功或静默跳过。

## 7. BDD 场景

### R05-BDD-01 主动撤回后显示二选一入口

BDD: R05-BDD-01 主动撤回后显示二选一入口 -> Given 申请人已提交一条 DCC 受控文件且流程处于可撤回审批中 / When 申请人在详情页点击“撤回申请”并确认 / Then 文件状态变为“已撤回”，详情页和我的申请行展示“删除流程”和“重新提交”两个入口

### R05-BDD-02 删除已撤回流程

BDD: R05-BDD-02 删除已撤回流程 -> Given 申请人有一条状态为 `WITHDRAWN` 且未重新提交的记录 / When 申请人点击“删除流程”并填写删除原因 / Then 该记录从我的申请默认列表隐藏，历史 BPM 不被物理删除，当前有效版本不变化

### R05-BDD-03 已撤回记录重新提交

BDD: R05-BDD-03 已撤回记录重新提交 -> Given 申请人有一条状态为 `WITHDRAWN` 的记录 / When 申请人点击“重新提交”，修改或确认表单后提交 / Then 系统创建新的 DCC 文件记录和新的 BPM 实例，旧记录保持 `WITHDRAWN` 并关联新记录

### R05-BDD-04 非申请人不能处理撤回记录

BDD: R05-BDD-04 非申请人不能处理撤回记录 -> Given 用户不是该文件的申请人 / When 用户调用删除已撤回流程或重新提交接口 / Then 接口返回无权限或操作不允许，文件记录不变化

### R07-BDD-01 提交完整外来文件评审

BDD: R07-BDD-01 提交完整外来文件评审 -> Given 申请人进入“外来文件评审”入口并上传外来文件 / When 填写来源、接收日期、评审要求并选择评审人后提交 / Then 系统创建 `processType=EXTERNAL_REVIEW` 的 DCC 文件记录、外来评审扩展记录和外来评审 BPM 实例

### R07-BDD-02 评审人提交评审结论

BDD: R07-BDD-02 评审人提交评审结论 -> Given 外来文件评审流程到达评审人节点 / When 评审人填写评审结论、意见并确认 / Then 系统记录评审结论和签名，流程进入文控确认输出节点

### R07-BDD-03 文控确认输出并关闭流程

BDD: R07-BDD-03 文控确认输出并关闭流程 -> Given 外来文件评审已完成评审人节点 / When 文控上传或确认评审输出物并批准 / Then 流程完成，详情页展示评审结论、输出物、确认人和确认时间

### R07-BDD-04 必填项缺失失败

BDD: R07-BDD-04 必填项缺失失败 -> Given 申请人提交外来文件评审 / When 未选择评审人或未填写评审要求 / Then 前端阻止提交；绕过前端调用接口时后端返回明确校验错误

### R07-BDD-05 普通受控文件不受影响

BDD: R07-BDD-05 普通受控文件不受影响 -> Given 申请人进入普通“受控文件提交”入口 / When 按现有字段提交受控文件 / Then 不要求外来评审字段，仍走原受控文件审批流程

## 8. 严格 TDD 计划

### R05 后端 RED

RED: mvn -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest#deleteWithdrawnControlledFile_ownerMarksDeleted,DccControlledFileWorkflowServiceImplTest#resubmitWithdrawnControlledFile_createsNewProcess,DccControlledFileWorkflowServiceImplTest#withdrawnAction_notOwnerThrows test -> FAIL, `deleteWithdrawnControlledFile`、`resubmitWithdrawnControlledFile` 服务方法和控制器接口不存在；`resubmitted_from_file_id`、`resubmitted_to_file_id`、`withdrawn_action` 等字段不存在；权限和状态校验尚未实现。

### R05 后端 GREEN

GREEN: mvn -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest test -> PASS

- 主动撤回原有测试继续通过；
- 新增删除和重新提交测试通过；
- 非申请人、非 `WITHDRAWN` 状态、已重新提交记录重复处理均失败。

### R05 前端 RED

RED: node script/tests/dcc_gap8_frontend_contract.test.mjs -> FAIL, `workflow.ts` 没有删除撤回流程和撤回重提 API；详情页和我的申请页没有 `WITHDRAWN` 后的“删除流程 / 重新提交”入口；上传页不支持 `resubmitFrom` 预填。

### R05 前端 GREEN

GREEN: node script/tests/dcc_gap8_frontend_contract.test.mjs -> PASS

GREEN: pnpm lint:eslint -> PASS

- 静态契约测试确认入口、API 和路由参数存在；
- ESLint 不引入前端语法错误。

### R07 后端 RED

RED: mvn -pl yudao-module-dcc -Dtest=DccExternalReviewWorkflowServiceTest,DccControlledFileWorkflowServiceImplTest#submitExternalReview_requiresExternalMetadata,DccControlledFileWorkflowServiceImplTest#submitControlledFile_ignoresExternalReviewRequirement test -> FAIL, `dcc_external_review` 表、DO、Mapper、VO 不存在；外来评审必填校验不存在；外来评审流程定义键选择和 BPM 变量不存在；评审结论和输出物处理不存在。

### R07 后端 GREEN

GREEN: mvn -pl yudao-module-dcc -Dtest=DccExternalReviewWorkflowServiceTest,DccControlledFileWorkflowServiceImplTest,DccControlledFileQueryServiceTest test -> PASS

- `EXTERNAL_REVIEW` 提交持久化扩展字段；
- 缺评审人或评审要求时后端失败；
- 外来评审节点结论、输出物和完成状态可查询；
- 普通受控文件流程不要求外来评审字段。

### R07 前端 RED

RED: node script/tests/dcc_gap8_frontend_contract.test.mjs -> FAIL, 外来评审上传页没有来源、接收日期、评审要求、评审人字段；详情页没有评审结论和输出物区域；API 类型没有 `externalReview` 对象。

### R07 前端 GREEN

GREEN: node script/tests/dcc_gap8_frontend_contract.test.mjs -> PASS

GREEN: pnpm lint:eslint -> PASS

- 外来评审入口使用真实字段，不只是标题切换；
- 普通受控文件入口不显示外来评审必填字段；
- 详情页能按 `processType` 展示外来评审结果。

### 回归命令

REGRESSION: mvn -pl yudao-module-dcc test -> PASS

REGRESSION: mvn -pl yudao-server -am -DskipTests package -> PASS

REGRESSION: pnpm build:test -> PASS

REGRESSION: python -X utf8 -m pytest script/tests/test_dcc_screenshot_workflow_actions_e2e.py script/tests/test_dcc_screenshot_admin_policy_e2e.py -q -> PASS

## 9. Playwright 真实路径 E2E 计划

### R05 E2E

测试文件建议：`ruoyi-vue-pro/script/tests/test_dcc_gap8_r05_withdraw_actions_e2e.py`。

真实路径：

1. 使用测试租户申请人登录 `http://localhost:8081`。
2. 从 DCC 上传页提交一条真实受控文件，进入审批中状态。
3. 打开详情页，点击“撤回申请”。
4. 验证详情页出现“删除流程”和“重新提交”。
5. 点击“重新提交”，进入预填上传页，提交后验证产生新文件 ID 和新 BPM 实例。
6. 再创建一条可撤回记录，撤回后点击“删除流程”，验证我的申请默认列表不再显示该记录。
7. 通过接口只做最终校验：旧记录 `WITHDRAWN`、新记录存在、删除记录未影响当前有效版本。

### R07 E2E

测试文件建议：`ruoyi-vue-pro/script/tests/test_dcc_gap8_r07_external_review_e2e.py`。

真实路径：

1. 使用测试租户申请人登录。
2. 进入 `/dcc/controlled-file/external-review`。
3. 上传真实外来文件，填写来源、接收日期、评审要求，选择真实评审人。
4. 提交后验证跳转我的申请，详情页展示 `外来文件评审` 和外来评审字段。
5. 使用评审人登录待办，填写评审结论和意见。
6. 使用文控登录待办，上传或确认评审输出物并批准。
7. 回到详情页验证流程完成、结论、输出物、确认人、确认时间可见。
8. 通过接口只做最终校验：`processType=EXTERNAL_REVIEW`，扩展表记录完整，BPM 实例完成。

阻塞条件：

- 本地前端 `http://localhost:8081` 或后端接口不可用；
- 测试租户缺申请人、评审人、文控账号；
- 外来评审 BPM 定义未部署；
- 文件上传服务不可用。

## 10. 子任务拆分、依赖、验收标准

### 子任务拆分

- R05-BE：新增撤回后删除、撤回后重提接口、字段、权限校验和单测。
- R05-FE：详情页、我的申请页、上传页预填和 API 类型。
- R05-E2E：真实路径覆盖主动撤回后的删除和重新提交。
- R07-BE：外来评审扩展表、VO、校验、流程键选择、任务结论和输出物处理。
- R07-FE：外来评审提交字段、详情页评审结果、任务审批表单。
- R07-E2E：真实路径覆盖提交、评审、文控确认、完成查看。
- Reviewer：按 TDD 证据、BDD 场景、无副作用边界、真实 E2E 结果放行。

### 依赖

- 外来评审 BPM 定义 `dcc-external-file-review` 或等价流程模型必须先部署到测试租户。
- 测试租户需要真实申请人、评审人、文控账号。
- 文件上传、预览和 BPM 待办能力必须可用。
- 数据库迁移需同步单元测试 schema 和运行库 schema。

### 验收标准

- R05：申请人主动撤回后，页面明确显示“删除流程 / 重新提交”；两个动作均可通过真实路径执行；旧记录、新记录、BPM 历史和有效版本关系正确。
- R07：外来文件评审具备独立字段、参与人、节点、结论、输出物和完成闭环；不是仅复用受控文件标题和 `processType`。
- 普通受控文件提交、审批、回退、转交、加签、下载、发放现有路径不回退。
- RED/GREEN/回归命令和 Playwright E2E 证据写入主任务 `execution-log.md` 后才允许放行。
