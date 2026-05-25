# DCC 截图需求后端开发设计

- 任务编号：`20260525-dcc-requirements-analysis`
- 文档角色：Worker-A 后端 / 数据 / 接口设计文档
- 写入范围：仅本文档，不修改生产代码，不提交。
- 设计原则：所有改造必须复用现有 `yudao-module-dcc`、`yudao-module-bpm`、`yudao-module-system` 能力；不得另起独立 DCC 审批、下载、培训、发放或签名体系。未确认事项只进入 Blockers，不进入可实现范围。

## 证据摘要

- 产品文档：`docs/product/dcc-screenshot-requirements-prd.md`、`docs/product/dcc-screenshot-requirements-user-flows.md`、`docs/product/dcc-screenshot-requirements-acceptance-criteria.md`。
- 需求转写：`doc/tasks/20260525-dcc-requirements-analysis/requirements-analysis.md`。
- 后端现状：`yudao-module-dcc` 已存在受控文件、类别、目录权限、审批路线、四阶段 BPM 流程、路线快照、电子签名、下载审计、培训任务、电子/纸质发放记录、受控章 PDF 生成与手动发放能力。
- BPM 现状：`yudao-module-bpm` 已存在任务退回、转派、委派、前/后加签、撤回、待办、流程变量指定下一节点审批人能力。

## 范围与非范围

本设计覆盖截图中可见的 DCC 后端改造点：文件受控审批上传与字段扩展、流程动作封装、培训记录门禁、第四节点签核 PDF 上传、下载提醒配合与留痕、体系记录下载权限、电子发放接收人加签、纸质发放回收记录与导出打印、文件修改中标识。

账户密码强度与定期强制更新属于 `yudao-module-system` 账户策略，本文只给接口边界与 blocker，不把未确认周期写入实现。外来文件评审流程缺少字段、节点、参与人、输出物，本文只列 blocker。

## 现有能力复用矩阵

| 截图需求 | 现有能力 | 复用方式 | 后端差距 |
| --- | --- | --- | --- |
| 可编辑源文件 + 图纸 PDF 伴随上传 | `/dcc/controlled-files/upload-preview`、`DccControlledFileUploadService`、`DccControlledFileDO.originalFileId/sourceFileId` | 继续走现有文件上传和受控文件提交，不新增文件存储体系 | 上传接口需允许并区分 `sourceFileId` 与 `drawingPdfFileId`；提交校验需按扩展名 fail fast |
| 文件类别、现行有效版本、14 位产品编号 | `dcc_file_category`、`DccControlledFileMasterDO.currentActiveControlledFileId`、`listUploadNameOptions` | 文件类别复用类别树；现行有效版本从 master 当前有效版本读取 | 需新增产品编号字段；是否只允许三类类别待确认 |
| 回退、转交、加签、撤回重提 | BPM `returnTask/transferTask/createSignTask`；DCC `approveTask/rejectTask/withdraw` | DCC 封装专用接口，内部调用 BPM，保持 DCC 权限与状态同步 | 需补 DCC 任务动作接口、状态同步、申请人待办提示语 |
| 申请人选择会签节点人员 | DCC route snapshot、BPM `nextAssignees`、`APPROVE_USER_SELECT_ASSIGNEES` | 提交/重提时接收申请人选择的会签人，写入流程变量与快照 | 需确认“会签节点”映射，默认建议 `MATRIX_REVIEW` |
| 第四节点前上传培训记录 | 现有培训任务是发布后阅读确认闭环 | 复用培训表基础对象，但新增“申请人上传记录”作为审批前置材料 | 需新表或扩展表记录培训附件；第四节点前校验 |
| 第四节点文控上传受控章 PDF | `DccPdfStampService` 自动盖章、`stampedFileId/publishedFileId` | 保留自动盖章能力；如业务确认人工上传，则作为第四节点动作附件写入 `stampedFileId` 或新增人工签核文件字段 | 必须确认人工上传是否替代自动盖章，不能同时产生冲突 |
| 下载提醒与留痕 | `DccControlledFileQueryService.readDownloadFile`、`dcc_controlled_file_access_log` | 后端返回下载前提示元数据；下载成功/失败继续写 access log | 需补提示确认 token/flag，防止前端绕过提醒 |
| 体系记录所有人下载 | `DccFileCategoryPermissionActionEnum.DOWNLOAD`、目录/类别权限 | 在下载权限判断中增加“确认后的体系记录规则”分支 | `INT/RE` 完整编码规则未确认，不能直接放开 |
| 电子发放接收人加签 | 现有 distribution recipient 与 BPM 加签能力 | 发放接收人的加签应复用 BPM sign task 或 DCC 签名记录，不单独造流程引擎 | 需确认电子发放是否已有 BPM 任务；若没有，只能设计为签名确认记录 |
| 纸质发放回收记录、导出、打印 | `dcc_controlled_file_distribution` paper medium、acknowledge | 复用纸质发放记录，补发放/接收/回收字段与导出打印接口 | 当前只有部门、状态、确认人/时间，字段不足 |
| 修改中标识 | `DccControlledFileStatusEnum`、版本链 | 根据待审批中的同 master 文件推导 `modifying` | 可先响应字段推导；如需查询性能再加冗余字段 |

## 接口契约与后端改造点

### 1. 上传预览扩展

- 现有接口：`POST /admin-api/dcc/controlled-files/upload-preview`
- 权限点：`dcc:controlled-file:submit`
- 请求：仍使用 multipart；单文件上传不变。
- 响应新增建议：
  - `fileId: Long`
  - `fileName: String`
  - `extension: String`
  - `controlledUploadRole: SOURCE | DRAWING_PDF | TRAINING_RECORD | STAMPED_PDF`
  - `previewKind: String`
- 失败语义：
  - 文件为空或无文件名：继续使用现有单文件错误。
  - 受控审批源文件扩展名不在确认清单内：新增 `CONTROLLED_FILE_SOURCE_TYPE_UNSUPPORTED`。
  - 图纸伴随文件不是 PDF：新增 `CONTROLLED_FILE_DRAWING_PDF_REQUIRED`。

说明：上传服务只负责保存和识别文件，不决定流程是否可提交；提交服务统一做组合校验，避免多入口绕过。

### 2. 受控文件提交扩展

- 现有接口：`POST /admin-api/dcc/controlled-files/submit`
- 权限点：`dcc:controlled-file:submit`
- 现有请求字段：`categoryId`、`originalFileId`、`fileName`、`fileNumber`、`directoryId`、`versionNo`、`effectiveDate`、`remark`。
- 请求新增建议：
  - `sourceFileId: Long`，可编辑源文件，替代或兼容当前 `originalFileId` 的业务语义。
  - `drawingPdfFileId: Long?`，图纸类源文件必填。
  - `productCode: String`，14 位产品编号。
  - `needTraining: Boolean`，是否需要培训。
  - `selectedSignoffUserIds: List<Long>`，申请人选择会签人，需只作用于确认后的会签节点。
  - `currentEffectiveVersion: String?`，只读回显字段不应由前端决定；提交时可传作并发校验。
- 响应：`Long controlledFileId` 保持不变。
- 后端行为：
  - 使用 `sourceFileId` 写入 `dcc_controlled_file.source_file_id`。
  - 普通 Office/可编辑文件允许 `doc/docx/xls/xlsx/dwg/sldprt/sldasm/slddrw` 等确认清单。
  - 源文件为 `dwg/sldprt/sldasm/slddrw` 时，`drawingPdfFileId` 必填且后缀为 PDF。
  - `productCode` 必须 14 位；是否调用外部系统校验列为 blocker，未确认前仅做格式校验。
  - `selectedSignoffUserIds` 只写入 BPM `nextAssignees` 和 DCC route snapshot，不修改类别路线主配置。
- 失败语义：
  - 缺少源文件、文件类别、版本、产品编号：`CONTROLLED_FILE_SUBMIT_REQUIRED_METADATA_MISSING` 或新增更细错误。
  - 图纸缺少 PDF：新增 `CONTROLLED_FILE_DRAWING_PDF_REQUIRED`。
  - 产品编号不是 14 位：新增 `CONTROLLED_FILE_PRODUCT_CODE_INVALID`。
  - 申请人选择的会签人无权限或为空：新增 `CONTROLLED_FILE_SIGNOFF_ASSIGNEE_INVALID`。
  - 当前有效版本已变化：新增 `CONTROLLED_FILE_CURRENT_VERSION_CHANGED`，禁止静默覆盖。

### 3. 当前有效版本读取

- 建议接口：复用 `GET /admin-api/dcc/controlled-files/upload-name-options?categoryId=...`
- 响应现有 `currentVersionNo` 可作为现行有效版本来源。
- 若需要单文件链查询，新增：
  - `GET /admin-api/dcc/controlled-files/current-version?categoryId=&fileName=`
  - 权限点：`dcc:controlled-file:submit`
  - 响应：`fileName`、`fileNumber`、`currentControlledFileId`、`currentVersionNo`、`currentEffectiveDate`、`currentStatus`
- 失败语义：类别不存在/禁用、同名链编号冲突、当前有效文件缺失必须 fail fast。

### 4. DCC 专用流程任务动作

不得让前端直接绕过 DCC 权限调用通用 BPM 完成关键动作。建议在 `DccControlledFileController` 增加 DCC 封装接口，内部复用 `BpmTaskService`。

#### 4.1 回退

- 接口：`POST /admin-api/dcc/controlled-files/{id}/return-task`
- 权限点：`dcc:controlled-file:review` 或 `dcc:controlled-file:approve`
- 请求：
  - `taskId: String`
  - `targetType: PREVIOUS_HANDLER | APPLICANT`
  - `targetTaskDefinitionKey: String?`
  - `reason: String`
  - `password: String`，是否需要电子签名由现有签名策略确认；若启用则必填。
- 响应：`Boolean true`
- 行为：
  - 先复用 DCC `validateTaskAction` 校验任务属于该受控文件、当前用户是当前节点处理人、具有类别 REVIEW/APPROVE 权限。
  - `PREVIOUS_HANDLER` 映射到 BPM 可退回节点中的前一节点。
  - `APPLICANT` 必须映射到确认后的申请人处理节点；当前固定四阶段 BPM 未确认存在该节点，未确认前不得实现为任意退回。
  - 退回至申请人后写入 DCC 退回标识，待办展示 `有流程回退，需处理`。
- 失败语义：
  - 目标节点不存在或不可达：`CONTROLLED_FILE_RETURN_TARGET_INVALID`。
  - 申请人处理节点未配置：`CONTROLLED_FILE_APPLICANT_RETURN_NODE_MISSING`。
  - 当前状态与任务阶段不一致：沿用 `CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED`。

#### 4.2 转交

- 接口：`POST /admin-api/dcc/controlled-files/{id}/transfer-task`
- 权限点：`dcc:controlled-file:review` 或 `dcc:controlled-file:approve`
- 请求：`taskId`、`assigneeUserId`、`reason`
- 响应：`Boolean true`
- 行为：DCC 校验后调用 BPM `transferTask`；同步 DCC route snapshot 当前阶段 `resolvedUserIds` 或新增任务动作日志，确保后续 `approveTask` 校验不会因转交后人员不在快照而失败。
- 失败语义：目标用户不存在、无该类别动作权限、任务不属于该文件、当前用户不是节点负责人均失败。

#### 4.3 加签

- 接口：`POST /admin-api/dcc/controlled-files/{id}/sign-task`
- 权限点：`dcc:controlled-file:review` 或 `dcc:controlled-file:approve`
- 请求：`taskId`、`userIds: Set<Long>`、`type: before|after`、`reason`
- 响应：`Boolean true`
- 行为：DCC 校验后调用 BPM `createSignTask`；加签人员需去重，不能包含禁用用户。
- 失败语义：空用户、重复循环、无权限用户、任务阶段不支持均失败。

#### 4.4 申请人退回重提

- 接口：`POST /admin-api/dcc/controlled-files/{id}/resubmit-returned`
- 权限点：`dcc:controlled-file:submit`
- 请求：允许补充源文件、图纸 PDF、产品编号、培训记录、会签人、意见。
- 响应：`Boolean true`
- 行为：必须沿用原 `processInstanceId`，不得创建新流程实例；调用 BPM 当前申请人任务 approve/submit 类动作。
- 失败语义：不是申请人、不是退回申请人状态、原流程实例缺失均失败。

#### 4.5 主动撤回后的删除或重新提交

- 现有接口：`POST /admin-api/dcc/controlled-files/{id}/withdraw`
- 建议扩展：
  - `POST /admin-api/dcc/controlled-files/{id}/delete-withdrawn`
  - `POST /admin-api/dcc/controlled-files/{id}/resubmit-withdrawn`
- 行为：删除只允许申请人删除本人 `WITHDRAWN` 且未发布的记录；重新提交可创建新流程实例但必须复用同一文件链和版本校验。
- blocker：截图未确认“删除流程”是否物理删除、逻辑删除或只关闭草稿。

### 5. 培训记录上传门禁

现有培训闭环是发布后接收人阅读确认；截图要求是“第四节点受控上传签核版本文件前，申请人上传培训记录节点，非必要，由表单是否需要培训触发”。两者不能混为一套默认成功逻辑。

- 建议新增接口：
  - `POST /admin-api/dcc/controlled-files/{id}/training-records`
  - 权限点：`dcc:controlled-file:submit`
  - 请求：`fileId: Long`、`recordName: String`、`remark: String?`
  - 响应：`trainingRecordId: Long`
- 查询接口：
  - `GET /admin-api/dcc/controlled-files/{id}/training-records`
- 行为：
  - 仅申请人可在退回处理或第四节点前上传。
  - 当 `needTraining=true` 时，第四节点完成前必须存在至少一条有效培训记录。
  - 培训记录缺失时，文控第四节点动作失败。
- 数据建议：新增 `dcc_controlled_file_training_record`，不要复用 `dcc_controlled_file_training_progress` 存附件。
- 失败语义：不需要培训但上传可允许或需确认；需要培训但无记录必须失败，不能自动跳过。

### 6. 第四节点签核 PDF 上传

- 建议接口：
  - `POST /admin-api/dcc/controlled-files/{id}/stamped-pdf`
  - 权限点：`dcc:controlled-file:approve`
  - 请求：`taskId: String`、`stampedPdfFileId: Long`、`password: String`、`reason: String?`
  - 响应：`Boolean true`
- 行为：
  - 仅当前阶段为 `DOC_CONTROL_APPROVAL` 且当前用户具备文控批准权限时允许。
  - 文件必须为 PDF。
  - `needTraining=true` 时先校验培训记录已上传。
  - 若业务确认人工 PDF 替代自动盖章，则写入 `publishedFileId/stampedFileId` 并禁止 `DccPdfStampService` 再二次盖章。
  - 若业务确认人工 PDF 只是附件，则新增字段保存，不改变现有自动盖章发布逻辑。
- blocker：人工上传加盖受控章 PDF 与现有自动 `DccPdfStampService` 的优先级必须确认。

### 7. 下载提醒与留痕

- 现有接口：`GET /admin-api/dcc/controlled-files/{id}/download`
- 权限点：`dcc:controlled-file:download`
- 建议新增下载元数据接口：
  - `GET /admin-api/dcc/controlled-files/{id}/download-metadata`
  - 响应：`fileName`、`contentType`、`uncontrolledWarning: "下载后文件为非受控文件"`、`requiresConfirm: true`、`canDownload`
- 下载接口请求新增：
  - `confirmUncontrolled: Boolean` 或 `warningConfirmToken: String`
- 行为：
  - 后端必须校验前端已确认提醒；未确认直接失败。
  - 真实读取文件成功后写 `dcc_controlled_file_access_log`，包含 `DOWNLOAD`、`ALLOWED`、`userId`、创建时间。
  - 文件读取失败写 `DENIED/READ_FAILED` 后失败，不返回空文件。
- 失败语义：
  - 未确认提醒：新增 `CONTROLLED_FILE_DOWNLOAD_WARNING_NOT_CONFIRMED`。
  - 留痕写入失败：下载失败，不允许静默成功。

### 8. 体系记录所有人下载

- 复用点：`DccControlledFileQueryService.canReadBinary` 中下载权限判断。
- 建议行为：
  - 在确认完整编码规则后新增 `isPublicSystemRecord(fileNumber)`。
  - 命中体系记录规则且文件为 `ACTIVE`、`publishedFileId` 存在时，允许下载并仍记录下载日志。
  - 不修改类别权限表，不给所有用户批量写权限。
- 失败语义：
  - 编码规则未确认前不得仅凭 `INT/RE` 模糊放开。
  - 文件未发布或文件内容缺失仍失败。

### 9. 纸质发放回收记录、导出、打印

- 现有接口：`POST /dcc/controlled-files/{id}/paper-distributions/{distributionId}/acknowledge`
- 建议新增记录分页：
  - `GET /admin-api/dcc/paper-distributions/page`
  - 权限点：`dcc:controlled-file:query` 或新增 `dcc:controlled-file:distribution:query`
  - 响应字段：`fileNumber`、`versionNo`、`fileName/title`、`issuerId`、`receiverId`、`issuedDate`、`recyclerId`、`recycledDate`、`status`
- 保存/更新：
  - `POST /admin-api/dcc/paper-distributions`
  - `PUT /admin-api/dcc/paper-distributions/{id}`
  - 权限点：`dcc:controlled-file:distribute`
- 回收确认：
  - `POST /admin-api/dcc/paper-distributions/{id}/recover`
- 导出/打印：
  - `GET /admin-api/dcc/paper-distributions/export`
  - `GET /admin-api/dcc/paper-distributions/print`
- 数据建议：
  - 可扩展 `dcc_controlled_file_distribution`：新增 `issuer_id`、`receiver_id`、`issued_date`、`recycler_id`、`recycled_date`。
  - 若同一 distribution 需要多接收人多行纸质记录，则新增 `dcc_controlled_file_paper_distribution_record`，避免把部门级 distribution 强行当明细行。
- 失败语义：文件不存在、非纸质介质、无发放权限、日期顺序非法、导出模板缺失均失败。

### 10. 电子发放接收人加签

- 现有对象：`dcc_controlled_file_distribution_recipient`、消息任务、电子签名表。
- 设计选项：
  - 若电子发放已有 BPM 任务：新增 DCC 封装 `POST /admin-api/dcc/distribution-recipients/{id}/sign-task`，内部复用 BPM `createSignTask`。
  - 若电子发放只是消息/确认记录：新增 `dcc_controlled_file_distribution_signature` 或复用 `dcc_controlled_file_signature` 记录接收人加签，不伪造 BPM 流程。
- blocker：当前代码证据未显示电子发放接收人有独立 BPM 待办，需确认产品希望“流程加签”还是“接收确认加签”。

### 11. 修改中标识

- 建议响应扩展：
  - `DccControlledFileRespVO.modifying: Boolean`
  - `modifyingControlledFileId: Long?`
- 计算规则：
  - 同一 `masterId` 下存在状态为 `PENDING_DOC_CONTROL_REVIEW/PENDING_MATRIX_REVIEW/PENDING_MATRIX_APPROVAL/PENDING_DOC_CONTROL_APPROVAL` 或退回申请人待处理的非当前版本时，当前有效文件展示 `modifying=true`。
- 数据策略：优先服务层推导，不新增字段；如列表性能不足，再加 master 级冗余字段并配套事务更新。

## 数据模型扩展与迁移影响

### 建议字段扩展

`dcc_controlled_file`

- `drawing_pdf_file_id BIGINT NULL`：图纸伴随 PDF。
- `product_code VARCHAR(14) NULL`：14 位产品编号。
- `need_training TINYINT NOT NULL DEFAULT 0`：本次审批是否需要申请人培训记录。
- `returned_to_applicant TINYINT NOT NULL DEFAULT 0`：是否退回申请人待处理。
- `return_notice VARCHAR(128) NULL`：建议固定写 `有流程回退，需处理`。
- `manual_stamped_file_id BIGINT NULL`：如人工签核 PDF 不替代自动盖章，用该字段保存。

`dcc_controlled_file_route_snapshot`

- 可选新增 `applicant_selected TINYINT NOT NULL DEFAULT 0`：标记会签人由申请人选择。
- 转交后是否改写 `resolved_user_ids` 需谨慎；若需审计，优先新增动作日志表。

`dcc_controlled_file_distribution`

- 如纸质记录是一行一部门：新增 `issuer_id`、`receiver_id`、`issued_date`、`recycler_id`、`recycled_date`。
- 如纸质记录是一文件多接收人：新增 `dcc_controlled_file_paper_distribution_record`，字段为 `controlled_file_id`、`distribution_id`、`file_number`、`version_no`、`file_name`、`issuer_id`、`receiver_id`、`issued_date`、`recycler_id`、`recycled_date`、`status`。

### 建议新增表

`dcc_controlled_file_training_record`

- `id`
- `controlled_file_id`
- `file_id`
- `record_name`
- `uploaded_by`
- `uploaded_at`
- `remark`
- 租户与审计字段沿用 BaseDO 约定。

`dcc_controlled_file_task_action_log`

- 用于记录 DCC 封装的回退、转交、加签、重提、第四节点上传。
- 字段：`controlled_file_id`、`task_id`、`action_type`、`operator_id`、`target_user_ids`、`target_task_definition_key`、`reason`、`created_time`。
- 若 BPM 历史足够满足审计，可不新增；但 DCC 状态同步和 reviewer 排查会更清晰。

### 迁移影响

- 历史 `dcc_controlled_file.product_code` 为空不可直接设为非空；先 nullable，上线后由业务补齐再考虑约束。
- `need_training` 历史默认 `0`，不得反推旧流程需要培训。
- `drawing_pdf_file_id` 对历史图纸为空时，不影响历史文件下载/预览；只约束新提交和重提。
- 纸质发放若采用新明细表，需要从现有 `PAPER` distribution 按部门生成初始行，但不能猜测接收人、发放人、回收人。
- 所有新增 SQL 需同步 `sql/mysql` 迁移与 `yudao-module-dcc/src/test/resources/sql/create_tables.sql`。

## BDD 场景摘要

- BDD: 图纸源文件缺少 PDF 不能提交 -> Given 申请人上传 `dwg/sldprt/sldasm/slddrw` 源文件, When 未提供 `drawingPdfFileId` 提交, Then 后端拒绝并提示缺少 PDF。
- BDD: 产品编号必须为 14 位 -> Given 申请人提交受控文件, When `productCode` 不是 14 位, Then 后端拒绝提交。
- BDD: 申请人选择会签人只影响当前流程 -> Given 会签节点允许申请人选择, When 申请人提交 `selectedSignoffUserIds`, Then BPM 当前实例使用这些审批人且类别路线主配置不被修改。
- BDD: 回退申请人进入原流程重提 -> Given 节点负责人将任务回退申请人, When 申请人处理后重提, Then 原 `processInstanceId` 继续推进且不创建新流程。
- BDD: 转交后新处理人可审批 -> Given 当前节点负责人转交任务给合法用户, When 新用户审批, Then DCC 校验接受该用户且状态按现有四阶段推进。
- BDD: 需要培训时第四节点前必须有培训记录 -> Given `needTraining=true`, When 文控第四节点上传签核 PDF 或审批, Then 没有培训记录时失败。
- BDD: 第四节点只接受 PDF 签核文件 -> Given 文控处理 `DOC_CONTROL_APPROVAL`, When 上传非 PDF, Then 后端拒绝。
- BDD: 下载必须确认非受控提醒并留痕 -> Given 用户请求下载, When 未确认提醒, Then 下载失败；When 确认且下载成功, Then access log 记录下载人和时间。
- BDD: 体系记录下载不绕过发布状态 -> Given 文件编号满足确认后的体系记录规则, When 任意用户下载未发布文件, Then 后端拒绝。
- BDD: 纸质发放记录导出字段完整 -> Given 纸质发放记录存在, When 导出或打印, Then 输出包含文件编号、版本、名称、发放人、接收人、发放日期、回收人、回收日期。
- BDD: 修改中标识来自版本链 -> Given 当前有效文件存在同 master 待审批新版本, When 查询文件列表, Then 当前有效文件返回 `modifying=true`。

## 严格 TDD RED/GREEN 命令草案

所有实现必须先写失败测试，再最小实现，再回归。命令按 Windows PowerShell 5.1 写法，不使用 `&&`。

### RED 草案

- RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileSubmitAttachmentValidationTest#shouldRejectDrawingSourceWithoutPdf test` -> FAIL，当前提交请求不支持图纸 PDF 校验。
- RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileSubmitMetadataTest#shouldRejectInvalidProductCode test` -> FAIL，当前无 `productCode` 字段。
- RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileTaskActionServiceTest#shouldReturnToApplicantAndKeepProcessInstance test` -> FAIL，当前无 DCC 封装回退申请人接口。
- RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileTaskActionServiceTest#shouldTransferAndAllowNewAssigneeApproval test` -> FAIL，当前 DCC 快照校验不接受转交后用户。
- RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileTrainingRecordGateTest#shouldBlockDocControlApprovalWhenTrainingRecordMissing test` -> FAIL，当前培训记录门禁不存在。
- RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileStampedPdfUploadTest#shouldRejectNonPdfAtDocControlApproval test` -> FAIL，当前第四节点人工 PDF 上传接口不存在。
- RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileDownloadWarningTest#shouldRejectDownloadWithoutWarningConfirmation test` -> FAIL，当前下载不校验提醒确认。
- RED: `mvn -pl yudao-module-dcc -Dtest=DccPaperDistributionRecordServiceTest#shouldExportRequiredColumns test` -> FAIL，当前纸质发放字段不足。

### GREEN 草案

- GREEN: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileSubmitAttachmentValidationTest,DccControlledFileSubmitMetadataTest test` -> PASS。
- GREEN: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileTaskActionServiceTest test` -> PASS。
- GREEN: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileTrainingRecordGateTest,DccControlledFileStampedPdfUploadTest test` -> PASS。
- GREEN: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileDownloadWarningTest,DccPaperDistributionRecordServiceTest test` -> PASS。
- REGRESSION: `mvn -pl yudao-module-dcc test` -> PASS。
- 若接口影响 BPM 真实流程，再补 Playwright E2E：从 `http://localhost:8081` 使用测试租户真实路径提交、回退、重提、第四节点上传、下载。

## Subagent-Driven 后续实现拆分建议

1. Worker-BE-1：文件提交与数据模型扩展
   - 负责迁移、VO/DO/Mapper、源文件/图纸 PDF/产品编号/当前版本校验。
   - 输出 BDD/TDD 证据和迁移回滚说明。

2. Worker-BE-2：DCC 流程动作封装
   - 负责回退、转交、加签、申请人重提、撤回后动作。
   - 必须复用 `BpmTaskService`，不新建流程引擎。

3. Worker-BE-3：培训记录门禁与第四节点 PDF
   - 负责培训记录附件、第四节点前置校验、人工签核 PDF 与现有 `DccPdfStampService` 的确认后实现。

4. Worker-BE-4：下载与发放
   - 负责下载提醒确认、体系记录下载规则、纸质发放回收记录、导出打印。
   - 下载留痕失败必须导致下载失败。

5. Worker-QA：独立验证
   - 负责审查 RED/GREEN 证据、接口契约、数据库迁移、真实用户路径 E2E。
   - 未满足截图目标或出现独立体系倾向时不放行。

## Product / Design Blockers

1. 文件受控审批当前固定四阶段已存在，但“第四个节点”的业务动作是否就是 `DOC_CONTROL_APPROVAL/文控批准` 需要确认。
2. 人工上传加盖受控章 PDF 与现有自动 `DccPdfStampService` 的关系必须确认：替代、补充附件，还是只在特定文件类型使用。
3. “会签节点可由申请人自行选择”需确认映射到 `MATRIX_REVIEW`、可选人员范围、是否允许空、是否允许选自己。
4. 回退至申请人的 BPM 目标节点当前代码证据不足；若模型没有申请人处理节点，必须先改 BPM 模型，不能用取消后新建流程替代。
5. `INT/RE` 体系记录“编码前六位”规则表述不完整；完整正则、字段来源、大小写、历史编号处理未确认前不得放开所有人下载。
6. 14 位产品编号由哪个系统维护、是否需要调用外部接口校验、接口失败如何处理未确认；当前可实现范围最多为本地格式校验。
7. 密码定期强制更新周期、历史账号处理、密码历史规则、锁定策略未确认；该需求应由系统账户策略专项设计处理。
8. 纸质发放记录是一文件一行、按部门一行还是接收人多行未确认；数据表选型取决于该规则。
9. 电子发放接收人加签是 BPM 流程加签还是接收确认签名未确认；当前不能伪造 BPM 待办。
10. 外来文件评审只有名称，没有字段、节点、参与人、评审结论和输出物；不得进入本轮可实现范围。

## 核心结论

截图需求可以在当前 DCC 后端基础上实现，但必须走“增强现有受控文件 + BPM + 下载审计 + 发放 + 签名 + 培训”路线。可实现部分主要是补字段、补 DCC 专用接口封装、补前置校验和补审计；不可另起独立审批、独立下载、独立培训或独立发放体系。未确认的第四节点、体系记录规则、人工签章 PDF 语义、电子发放加签语义和外来文件评审，必须先作为 Product/Design Blockers 关闭后才能进入实现。
