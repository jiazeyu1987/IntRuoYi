# D4 开发文档：R11 纸质发放回收记录与 R12 审批打印模板

## 1. 需求目标与截图核对结论

### R11 发放管理

截图要求：纸质发放/回收记录应包含文件编号、版本、名称、发放人、接收人、发放日期、回收人、回收日期，并支持导出和打印。

当前核对结论：部分具备，不完全符合。系统已有纸质发放、确认回收、前端 CSV 导出和浏览器打印能力，但当前记录口径为“部门、发放方式、状态、接收人、确认人、确认时间、回收人、回收时间”。其中“确认人/确认时间”实际可承载“发放人/发放日期”，但命名不符合截图；纸质发放记录以部门为主，未看到纸质接收人的稳定录入与持久化链路。

### R12 流程管理

截图要求：文件受控审批流程支持导出与打印，可增加打印模板自行配置功能，方式可采用上传 Word 模板。

当前核对结论：部分具备，不完全符合。DCC 详情页已有流程打印与 Word 导出入口，BPM 模块已有流程实例打印数据和 HTML 自定义打印模板能力；但 DCC 详情页目前将流程打印数据以 JSON 方式拼到 HTML/`.doc`，没有 DCC 审批 Word 模板上传、模板校验、占位符绑定、模板渲染、失败提示链路。

## 2. 当前系统可复用能力与证据路径

### R11 可复用能力

- 后端纸质发放数据对象：`yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject/file/DccControlledFileDistributionDO.java`
  - 已有 `controlledFileId`、`departmentId`、`distributionMedium`、`status`、`acknowledgedBy`、`acknowledgedAt`、`recoveredBy`、`recoveredAt`。
- 后端纸质发放接口：`yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/DccPaperDistributionController.java`
  - 已有 `POST /dcc/controlled-files/{id}/paper-distributions/{distributionId}/acknowledge`。
  - 已有 `POST /dcc/controlled-files/{id}/paper-distributions/{distributionId}/recover`。
- 后端纸质发放服务：`yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccPaperDistributionAckServiceImpl.java`
  - `acknowledgePaperDistribution` 已将纸质发放更新为 `ACKNOWLEDGED` 并写入 `acknowledgedBy/acknowledgedAt`。
  - `recoverPaperDistribution` 已将纸质发放更新为 `RECOVERED` 并写入 `recoveredBy/recoveredAt`。
- 后端详情聚合：`yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceImpl.java`
  - `buildDistributionStatuses` 已把发放记录聚合到受控文件详情。
- 后端 VO：`yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileDistributionStatusRespVO.java`
  - 已返回 `acknowledgedBy/acknowledgedAt/recoveredBy/recoveredAt/recipientUserIds/recipients`。
- 数据库脚本：`sql/mysql/20260513_dcc_base_schema.sql`、`sql/mysql/20260525_dcc_screenshot_t5.sql`
  - 已有 `dcc_controlled_file_distribution` 与 `dcc_controlled_file_distribution_recipient`，并已补齐 `recovered_by/recovered_at`。
- 前端详情页：`../yudao-ui-admin-vue3/src/views/dcc/controlled-file/detail/index.vue`
  - 已有“导出回执”“打印回执”“确认纸质发放”“确认回收”。
  - `buildDistributionReceiptRows` 已从 `fileDetail.distributionStatuses` 生成 CSV/打印数据。
- 前端展示工具：`../yudao-ui-admin-vue3/src/views/dcc/controlled-file/detail/presentation.ts`
  - 已有发放方式、状态、接收人、确认人展示辅助函数。

### R12 可复用能力

- BPM 流程打印数据接口：`yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/controller/admin/task/BpmProcessInstanceController.java`
  - 已有 `GET /bpm/process-instance/get-print-data?processInstanceId=...`。
- BPM 打印数据 VO：`yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/controller/admin/task/vo/instance/BpmProcessPrintDataRespVO.java`
  - 已有流程实例、审批任务、HTML 打印模板字段。
- BPM 打印数据转换：`yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/convert/task/BpmProcessInstanceConvert.java`
  - 已组装流程基本信息、表单变量、审批历史、签名图片、打印模板 HTML。
- BPM 前端打印弹窗：`../yudao-ui-admin-vue3/src/views/bpm/processInstance/detail/PrintDialog.vue`
  - 已能替换 HTML 模板中的 mention 和流程记录。
- BPM 模型扩展配置：`../yudao-ui-admin-vue3/src/views/bpm/model/form/ExtraSettings.vue`
  - 已有“自定义打印模板”配置入口，但当前是 HTML 编辑模板，不是 DCC Word 模板上传。
- DCC 详情页流程导出打印：`../yudao-ui-admin-vue3/src/views/dcc/controlled-file/detail/index.vue`
  - 已有 `handlePrintProcess` 与 `handleExportProcessWord`，当前输出为 HTML/`.doc`，内容包含流程打印数据 JSON。
- 文件存储能力：`yudao-module-infra` 与前端 `../yudao-ui-admin-vue3/src/api/infra/file/index.ts`
  - 可复用现有 `/infra/file/upload` 保存 Word 模板文件，不新增独立文件存储。
- 文档渲染依赖参考：`yudao-module-mes/pom.xml`
  - 项目内已有 `org.apache.poi:poi-ooxml` 使用先例；DCC 当前 `yudao-module-dcc/pom.xml` 未引入 Word 模板渲染依赖。

## 3. 差距与不做范围

### R11 差距

- 字段语义不一致：当前前端展示“确认人/确认时间”，截图要求“发放人/发放日期”。
- 纸质接收人不完整：当前纸质发放主要按部门生成记录，`recipientUserIds/recipients` 对纸质记录不稳定；截图要求每条记录可明确看到接收人。
- 导出/打印表头不完全一致：当前导出和打印包含部门、发放方式、状态等辅助列，但缺少截图要求的精确字段口径。
- 后端缺少专门的纸质发放回收记录读取契约；现在依赖文件详情中的 `distributionStatuses`，接口对“记录导出/打印”的边界不够清晰。

### R12 差距

- DCC 流程打印使用 BPM 打印数据，但 DCC 详情页输出 JSON，不是可交付的审批记录样式。
- BPM 已有 HTML 自定义打印模板，不等同于“上传 Word 模板配置”。
- DCC 缺少模板配置实体、模板作用范围、占位符校验、渲染服务、失败错误码和前端配置入口。
- 当前没有对 DCC 审批 Word 模板缺少占位符、文件不可读、模板与流程数据不匹配的 fail-fast 校验。

### 不做范围

- 不新建一套独立 DCC 流程引擎、独立审批历史、独立用户体系或独立文件存储。
- 不改写 BPM 通用打印模型的既有行为；DCC 只读取 BPM 过程数据并在 DCC 侧做模板渲染。
- R11 首期只支持系统用户作为纸质接收人；非系统外部接收人的自由文本维护作为后续需求，不在本轮默认加入。
- R12 首期只支持 `.docx` 模板的文本、表格、基础段落占位符；遇到图片浮动层、宏、复杂域、受保护文档或无法解析结构时直接失败并提示，不做静默降级。

## 4. 推荐实现方案

### R11 推荐方案：在现有发放记录上补齐纸质记录契约

1. 保留 `dcc_controlled_file_distribution` 作为纸质发放主记录，不新建独立纸质发放表。
2. 将纸质发放的 `acknowledgedBy/acknowledgedAt` 在业务展示层定义为“发放人/发放日期”；数据库列暂不改名，避免迁移和历史数据重写风险。
3. 复用 `dcc_controlled_file_distribution_recipient` 保存纸质接收人：
   - 对 `distributionMedium=PAPER` 的记录，recipient 行仅用于记录纸质接收人，不产生电子签收任务。
   - 现有电子签收服务已经校验 `distributionMedium=PUBLIC_FOLDER`，纸质 recipient 不进入电子签收/加签路径。
4. 在 `DccPaperDistributionAckService` 中把“确认纸质发放”升级为“发放登记”：
   - 请求必须传入非空 `recipientUserIds`。
   - 服务校验文件存在、状态允许、当前用户具备 `DISTRIBUTE` 权限、distribution 属于当前文件且为 `PAPER`。
   - 成功后写入 `acknowledgedBy/acknowledgedAt`，并替换该纸质 distribution 下的 recipient 行为请求中的接收人集合。
5. 增加专用读取契约 `DccPaperDistributionRecordRespVO`，从当前文件详情、distribution、recipient 和用户信息中组装截图字段：
   - 文件编号：`DccControlledFileDO.fileNumber`
   - 名称：优先 `fileName`，为空用 `title`
   - 版本：`versionNo`
   - 发放人：`acknowledgedBy` 对应用户昵称
   - 接收人：recipient user 昵称集合
   - 发放日期：`acknowledgedAt`
   - 回收人：`recoveredBy` 对应用户昵称
   - 回收日期：`recoveredAt`
6. 前端仍复用 DCC 详情页的“发放回执”区域，但导出和打印改为读取专用纸质记录行，表头按截图字段输出。

### R12 推荐方案：复用 BPM 打印数据，DCC 侧增加 Word 模板配置和渲染

1. 数据来源复用 BPM：
   - DCC 文件详情继续通过 `processInstanceId` 读取 BPM `get-print-data`。
   - DCC 后端渲染时也复用 BPM 服务或 BPM API 对等能力获取流程实例、表单变量、审批历史。
2. 模板文件复用 infra 文件存储：
   - 前端用现有上传能力上传 `.docx`，得到 `templateFileId`。
   - DCC 只保存模板配置元数据，不保存二进制副本。
3. DCC 新增轻量模板配置，不独立流程：
   - 表名建议：`dcc_controlled_file_print_template`。
   - 作用范围：`DEFAULT`、`CATEGORY`、`PROCESS_TYPE` 三类，优先级为 `CATEGORY > PROCESS_TYPE > DEFAULT`。
   - 同一租户、同一作用范围只允许一条启用模板。
4. DCC 新增 `DccControlledFilePrintTemplateService`：
   - 读取模板配置。
   - 从 infra 读取模板文件。
   - 校验 `.docx` 可解析且包含必需占位符。
   - 将 DCC 文件信息、BPM 流程打印数据、DCC 签核摘要、路线快照、纸质发放记录写入占位符。
5. 渲染方式：
   - DOCX 导出：用 Apache POI 读取 `.docx`，替换占位符后返回 `application/vnd.openxmlformats-officedocument.wordprocessingml.document`。
   - 浏览器打印：由同一占位符数据生成受控 HTML 打印页；如果上传 Word 模板包含当前 HTML 渲染器不支持的结构，模板校验阶段失败，不使用默认模板顶替。
6. DCC 详情页现有“流程打印”“导出 Word”按钮保留位置和交互，改为调用 DCC 后端模板渲染接口；模板缺失、无权限、占位符缺失、渲染失败时明确提示。

## 5. 接口、字段、数据模型、权限、前端入口

### R11 接口边界

后端接口建议保持在现有 `DccPaperDistributionController` 下：

- `GET /admin-api/dcc/controlled-files/{id}/paper-distributions/records`
  - 权限：`dcc:controlled-file:query`
  - 返回：`CommonResult<List<DccPaperDistributionRecordRespVO>>`
  - 用途：前端表格、导出、打印统一数据源。
- `POST /admin-api/dcc/controlled-files/{id}/paper-distributions/{distributionId}/acknowledge`
  - 权限：`dcc:controlled-file:query` + 服务内校验类别 `DISTRIBUTE` 权限。
  - 请求：`DccPaperDistributionIssueReqVO`
  - 字段：`recipientUserIds: List<Long>`，必填且去重后非空。
  - 语义：完成纸质发放登记，写入发放人、发放日期和接收人。
- `POST /admin-api/dcc/controlled-files/{id}/paper-distributions/{distributionId}/recover`
  - 权限沿用现有。
  - 语义保持：完成纸质回收登记。

`DccPaperDistributionRecordRespVO` 字段建议：

- `distributionId: Long`
- `controlledFileId: Long`
- `fileNumber: String`
- `fileName: String`
- `versionNo: String`
- `issuerUserId: Long`
- `issuerName: String`
- `recipientUserIds: List<Long>`
- `recipientNames: List<String>`
- `issuedAt: LocalDateTime`
- `recovererUserId: Long`
- `recovererName: String`
- `recoveredAt: LocalDateTime`
- `status: String`

### R11 数据模型

- 不新增主表。
- 复用 `dcc_controlled_file_distribution`：
  - `acknowledged_by` 作为纸质发放人。
  - `acknowledged_at` 作为纸质发放日期。
  - `recovered_by` 作为回收人。
  - `recovered_at` 作为回收日期。
- 复用 `dcc_controlled_file_distribution_recipient`：
  - `distribution_id` 关联纸质发放记录。
  - `user_id` 为纸质接收人。
  - `message_job_id/read_at/acknowledged_at/ack_comment` 对纸质接收人保持空，不参与电子签收状态判断。

### R11 前端入口

- 入口沿用：`../yudao-ui-admin-vue3/src/views/dcc/controlled-file/detail/index.vue`
- 表格区标题保持“发放回执”或调整为“发放回收记录”。
- 纸质发放操作弹窗增加接收人多选，确认后调用升级后的 acknowledge 接口。
- 导出 CSV 和打印 HTML 的表头固定为：
  - 文件编号、版本、名称、发放人、接收人、发放日期、回收人、回收日期。

### R12 接口边界

后端新增 DCC 模板配置接口，建议单独控制器 `DccControlledFilePrintTemplateController`：

- `GET /admin-api/dcc/controlled-file-print-templates/page`
  - 权限：`dcc:controlled-file:print-template:manage`
  - 用途：模板配置列表。
- `POST /admin-api/dcc/controlled-file-print-templates`
  - 权限：`dcc:controlled-file:print-template:manage`
  - 请求：`DccControlledFilePrintTemplateSaveReqVO`
  - 字段：`name`、`scopeType`、`scopeId`、`processType`、`templateFileId`、`active`。
- `PUT /admin-api/dcc/controlled-file-print-templates/{id}`
  - 权限同上。
- `POST /admin-api/dcc/controlled-file-print-templates/{id}/validate`
  - 权限同上。
  - 语义：读取模板文件并校验占位符；失败返回明确错误码。
- `GET /admin-api/dcc/controlled-file-print-templates/effective?categoryId=&processType=`
  - 权限：`dcc:controlled-file:query`
  - 用途：详情页显示当前有效模板。
- `GET /admin-api/dcc/controlled-files/{id}/workflow-print/html`
  - 权限：`dcc:controlled-file:query`
  - 返回：`text/html;charset=utf-8`
  - 用途：前端打开新窗口打印。
- `GET /admin-api/dcc/controlled-files/{id}/workflow-print/docx`
  - 权限：`dcc:controlled-file:query`
  - 返回：渲染后的 `.docx`
  - 用途：导出 Word。

### R12 数据模型

建议新增表 `dcc_controlled_file_print_template`：

- `id`
- `name`
- `scope_type`：`DEFAULT`、`CATEGORY`、`PROCESS_TYPE`
- `scope_id`：当 `CATEGORY` 时为类别 ID；当 `DEFAULT` 可为空。
- `process_type`：当按流程类型配置时使用，例如 `CONTROLLED_FILE`、`EXTERNAL_REVIEW`。
- `template_file_id`
- `required_placeholders`：JSON 字符串，记录当前配置校验过的必需占位符。
- `active`
- 租户、创建人、更新时间、逻辑删除字段沿用项目 BaseDO 规范。

首期必需占位符建议：

- `{{fileNumber}}`
- `{{fileName}}`
- `{{versionNo}}`
- `{{productCode}}`
- `{{requesterName}}`
- `{{submittedTime}}`
- `{{approvedTime}}`
- `{{processInstanceId}}`
- `{{routeSnapshots}}`
- `{{signatureSummaries}}`
- `{{paperDistributionRecords}}`

### R12 权限

- 模板维护：新增 `dcc:controlled-file:print-template:manage`，菜单放在 DCC 治理/配置类页面下。
- 模板使用：沿用 `dcc:controlled-file:query`，并复用文件详情可见性校验；用户看不到文件详情时也不得导出或打印流程。
- 文件读取：模板渲染服务读取 infra 文件时必须校验模板配置归属当前租户，不允许跨租户读取。

### R12 前端入口

- DCC 详情页：沿用现有流程打印和导出 Word 按钮。
- DCC 配置页：新增“审批打印模板”页面或在现有 DCC 配置分组下增加 Tab。
- 上传控件：复用现有 infra 上传能力，只接受 `.docx`；前端 MIME 与后端扩展名双重校验。
- 模板保存后必须调用后端 validate；失败时不允许启用模板。

## 6. 副作用边界与风险控制

- 不修改 BPM 通用 `get-print-data` 响应结构，避免影响非 DCC 流程打印。
- R11 不重命名数据库列，只在 DCC 纸质记录 VO 与前端文案中使用“发放人/发放日期”，避免历史数据迁移副作用。
- 纸质接收人复用 recipient 表时，必须在电子签收/加签服务继续强校验 `distributionMedium=PUBLIC_FOLDER`；纸质 recipient 不得生成消息任务、不得进入电子签收完成判断。
- 模板缺失、模板文件不存在、模板无法读取、占位符缺失、渲染异常时必须失败并返回明确错误码；严禁回退到默认模板或空白模板。
- DCC 模板按租户隔离，模板文件 ID 必须属于当前租户可读文件。
- 导出/打印不得新增测试专用按钮；E2E 必须走真实菜单、真实详情页、真实导出打印按钮。
- R12 引入 Apache POI 时只加入 DCC 模块所需最小依赖；若模板渲染需要更强转换能力，必须先评估并记录，不允许临时堆一个不可维护的转换分支。

## 7. BDD 场景

BDD: R11 纸质发放登记包含截图字段 -> Given 文控打开一个已发布且存在纸质发放规则的受控文件详情 / When 文控在纸质发放记录上选择接收人并确认发放 / Then 系统应记录文件编号、版本、名称、发放人、接收人、发放日期 / And 发放人应为当前操作用户 / And 发放日期应为服务端登记时间 / And 记录不得生成电子签收任务

BDD: R11 纸质回收后导出和打印包含完整字段 -> Given 纸质发放记录已完成发放且存在接收人 / When 文控确认回收并点击导出或打印 / Then 导出文件和打印页应包含文件编号、版本、名称、发放人、接收人、发放日期、回收人、回收日期 / And 回收人应为当前操作用户 / And 无纸质发放权限的用户不能执行发放或回收

BDD: R12 配置有效 Word 模板后导出流程 Word -> Given 管理员上传包含必需占位符的 DCC 审批 Word 模板并启用 / And 受控文件存在完整审批历史 / When 有权限用户在 DCC 文件详情点击导出 Word / Then 系统应返回按模板渲染后的 Word 文件 / And Word 文件应包含文件基础信息、审批历史、签核摘要、路线快照和纸质发放记录

BDD: R12 无效模板必须失败 -> Given 管理员上传的 Word 模板缺少 `{{processInstanceId}}` 或 `{{signatureSummaries}}` / When 管理员校验或启用模板 / Then 系统应拒绝启用并提示缺少的占位符 / And 后续用户导出或打印不得使用默认模板静默成功

BDD: R12 无权限用户不能打印或导出 -> Given 用户没有当前受控文件详情查看权限 / When 用户直接请求 DCC 流程打印 HTML 或导出 Word 接口 / Then 系统应返回权限错误 / And 不得泄露流程变量、审批历史、签核记录或模板内容

## 8. 严格 TDD 步骤

### R11 RED

RED: `mvn -pl yudao-module-dcc -Dtest=DccPaperDistributionRecordServiceTest test` -> FAIL, 缺少纸质发放记录查询服务、`DccPaperDistributionRecordRespVO` 和接收人持久化。
RED: `mvn -pl yudao-module-dcc -Dtest=DccPaperDistributionAckServiceImplTest test` -> FAIL, `acknowledgePaperDistribution` 还不要求 `recipientUserIds`，也不会替换纸质接收人。
RED: `pnpm --dir ..\yudao-ui-admin-vue3 ts:check` -> FAIL, 前端 API 类型缺少纸质记录读取接口与发放请求字段。

### R11 GREEN

最小实现：增加 `DccPaperDistributionRecordRespVO`、记录查询服务、纸质发放请求 VO、recipient 持久化逻辑。
最小实现：更新 DCC 详情页发放弹窗、记录表格、CSV 导出和打印 HTML 表头。
GREEN: `mvn -pl yudao-module-dcc -Dtest=DccPaperDistributionRecordServiceTest,DccPaperDistributionAckServiceImplTest test` -> PASS
GREEN: `pnpm --dir ..\yudao-ui-admin-vue3 ts:check` -> PASS

### R12 RED

RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowPrintTemplateServiceTest test` -> FAIL, 缺少模板配置、模板校验、占位符渲染服务。
RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowPrintTemplateApiTest test` -> FAIL, 缺少模板管理与流程打印导出接口。
RED: `pnpm --dir ..\yudao-ui-admin-vue3 ts:check` -> FAIL, 缺少 DCC 打印模板 API 类型、模板配置页面、详情页导出打印 API。

### R12 GREEN

最小实现：增加模板表 SQL、DO、Mapper、Service、Controller、错误码和单元测试。
最小实现：增加 `.docx` 模板校验与占位符渲染，失败路径覆盖文件不存在、占位符缺失、跨租户、无权限。
最小实现：更新 DCC 详情页流程打印/导出 Word 调用后端渲染接口。
GREEN: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowPrintTemplateServiceTest,DccControlledFileWorkflowPrintTemplateApiTest test` -> PASS
GREEN: `pnpm --dir ..\yudao-ui-admin-vue3 ts:check` -> PASS

### REGRESSION

REGRESSION: `mvn -pl yudao-module-dcc test` -> PASS
REGRESSION: `mvn -pl yudao-module-bpm -Dtest=BpmProcessInstanceConvertTest test` -> PASS
REGRESSION: `python -X utf8 -m pytest script/tests/test_dcc_screenshot_e2e_suite.py` -> PASS
REGRESSION: `pnpm --dir ..\yudao-ui-admin-vue3 build:test` -> PASS

回归说明：`mvn -pl yudao-module-bpm -Dtest=BpmProcessInstanceConvertTest test` 用于确认 DCC 模板未破坏 BPM 通用打印数据。

## 9. Playwright 真实用户路径 E2E 设计

E2E 必须从 `http://localhost:8081` 进入，使用测试租户真实账号，不使用 mock 数据，不额外增加测试按钮。

### R11 真实路径

1. 文控用户登录测试租户。
2. 进入 DCC 受控文件列表，打开一个已发布且配置纸质发放规则的文件详情。
3. 在发放回收记录区域点击纸质记录的“确认纸质发放”。
4. 在真实弹窗中选择一个系统用户作为接收人并确认。
5. 验证页面表格显示文件编号、版本、名称、发放人、接收人、发放日期。
6. 点击“确认回收”，验证回收人、回收日期显示。
7. 点击“导出”，读取下载的 CSV，断言表头和内容包含截图要求字段。
8. 点击“打印”，监听新窗口或打印触发，断言打印 HTML 中包含同样字段。

### R12 真实路径

1. 管理员登录测试租户。
2. 进入 DCC 审批打印模板配置入口。
3. 上传有效 `.docx` 模板，保存并启用。
4. 打开一个已完成审批的 DCC 受控文件详情。
5. 点击“导出 Word”，下载渲染后的 `.docx`，解包或用测试工具读取文本，断言占位符已被真实数据替换。
6. 点击“流程打印”，验证打印 HTML 包含文件信息、审批历史、签核摘要、路线快照和纸质发放记录。
7. 上传缺少必需占位符的 `.docx` 模板，点击校验或启用，断言页面显示明确错误且不能启用。

## 10. 子任务拆分、依赖、验收标准

### 子任务拆分

- Worker-D4-BE-R11：实现纸质发放记录查询、发放登记接收人、服务测试和 API 测试。
- Worker-D4-FE-R11：更新 DCC 详情页纸质发放弹窗、表格、导出和打印。
- Worker-D4-BE-R12：实现 DCC Word 模板配置表、服务、接口、占位符校验、DOCX/HTML 渲染。
- Worker-D4-FE-R12：实现模板配置入口、上传校验、详情页流程导出/打印调用。
- Worker-D4-E2E：使用 Playwright 跑真实租户真实路径，验证 R11/R12 成功和失败路径。
- Reviewer-D4：按文档、测试证据、副作用边界和截图字段逐项放行。

### 依赖

- 需要测试租户有 DCC 文控用户、模板管理员用户、可见文件、纸质发放规则、已完成审批文件。
- 需要确认测试环境可上传 `.docx` 到 infra 文件存储。
- 需要在 DCC 模块加入 Word 模板渲染依赖；优先复用项目内已有 Apache POI 版本。
- 需要前端本地入口 `http://localhost:8081` 可访问。

### 验收标准

- R11 页面、导出、打印均能看到：文件编号、版本、名称、发放人、接收人、发放日期、回收人、回收日期。
- R11 纸质接收人不生成电子发放任务，不影响电子签收和接收人加签。
- R12 有效模板可启用并用于 DCC 流程 Word 导出和打印 HTML。
- R12 无效模板、缺少占位符、模板文件不可读、无权限访问均 fail fast。
- 所有 BDD/TDD 证据必须写入主任务 `execution-log.md`，包含 `BDD:`、`RED:`、`GREEN:` 标记。

## 11. 给 reviewer 的待确认/放行点

1. R11 是否允许首期仅支持系统用户作为纸质接收人；若现场存在非系统接收人，需要另增自由文本接收人字段。
2. R11 是否接受数据库列 `acknowledged_by/acknowledged_at` 继续作为发放人/发放日期，仅在 VO 和前端改业务命名。
3. R11 是否保留部门、发放方式、状态作为页面辅助列；导出和打印按截图字段精简。
4. R12 是否接受 `.docx` 首期只支持基础文本和表格占位符；复杂 Word 对象校验失败，不静默渲染。
5. R12 模板作用范围优先级是否按 `CATEGORY > PROCESS_TYPE > DEFAULT` 放行。
6. R12 模板维护权限是否使用新增 `dcc:controlled-file:print-template:manage`，而不是复用类别管理权限。
7. Reviewer 放行前应确认文档没有要求新建独立 DCC 系统，所有设计均复用现有 DCC 发放记录、BPM 打印数据、infra 文件存储和现有前端入口。
