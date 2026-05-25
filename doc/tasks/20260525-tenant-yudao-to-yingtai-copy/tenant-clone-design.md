# 租户全量可复制数据复制设计

## 1. 目标与边界

### 1.1 目标

- 将源租户 `芋道源码` 的所有可复制租户数据复制到目标租户 `瑛泰医疗`。
- 源租户保持不变：不得更新、删除、迁移源租户任何业务数据。
- 目标租户按用户确认模式处理：默认先备份目标租户可清空数据，再清空目标租户，再写入重映射后的复制数据。
- 复制过程必须可审计、可中止、可回滚、可重复预检；不得用 mock、默认成功、静默跳过或隐式 fallback 掩盖失败。

### 1.2 默认复制 profile

默认 profile 名称：`all-copyable-tenant-data`。

包含范围：

- 所有业务库中包含 `tenant_id` 字段、且记录归属源租户的可复制业务数据。
- 与租户业务数据直接相关、但不含 `tenant_id` 的共享字典/配置表，仅在复制契约显式声明为 `shared_reference` 时按引用保留，不复制。
- 文件对象、NAS/MinIO 对象、流程定义引用、用户组织角色权限等，按本设计的专项策略处理。

排除范围：

- 登录 token、验证码、临时缓存、操作日志、登录日志、审计追踪日志、系统异常日志。
- 已结束或正在运行的 BPM 运行态实例、审批任务、运行中工单流转状态。
- 定时任务运行记录、第三方同步临时记录、消息发送记录、短期导入导出临时表。
- 明确跨租户共享、不可复制或由平台级配置统一维护的数据。

排除原则：

- 排除项必须写入复制契约，并说明原因。
- 排除不等于静默跳过；执行前必须在预检报告中列出排除表、排除字段和影响。

## 2. Schema 唯一索引租户化策略

### 2.1 当前阻塞

只读预检已发现 26 个源侧非空表存在不含 `tenant_id` 的唯一索引。即使清空目标租户，若复制时保留业务唯一字段原值，也会与源租户自身数据发生唯一键冲突。

示例：

- `dcc_file_category.code`
- `dcc_approval_position.code`
- `erp_kingdee_*_sync_record` 源单号
- `jimu_report.code`
- `mes_pro_batch_record_template.template_code`

### 2.2 正式策略

所有租户隔离表的业务唯一索引必须租户化：

- 若表含 `tenant_id` 且唯一索引用于业务编码、名称、单号、模板编码、外部编码等租户内唯一约束，则唯一索引必须包含 `tenant_id`。
- 主键唯一索引不加入 `tenant_id`，由复制时重新生成主键解决。
- 平台级全局唯一字段必须在复制契约中标记 `global_unique`，不得复制原值到目标租户；若业务要求复制，必须先由产品/业务 owner 确认改为租户内唯一。

命名规则：

- 新租户化唯一索引命名为 `uk_<table>_<tenant>_<columns>`，长度超过数据库限制时使用稳定缩写。
- 删除旧唯一索引前必须确认无其他外键或 SQL 依赖该索引名。

### 2.3 迁移步骤

1. `schema worker` 输出唯一索引清单：表名、旧索引名、旧列、新索引名、新列、是否可在线变更、影响 SQL。
2. `DB reviewer` 审查每个索引的业务语义，确认是租户内唯一还是全局唯一。
3. 对确认租户内唯一的索引执行迁移：
   - 预检目标：查询是否存在同一 `tenant_id` 内重复值。
   - RED：存在重复值时迁移失败，记录冲突行，不继续复制。
   - GREEN：无重复值时新增包含 `tenant_id` 的唯一索引，再删除旧唯一索引。
4. 对确认全局唯一的字段：
   - 复制契约必须声明 `special_handling`。
   - 复制实现不得自动追加后缀，除非用户明确批准“非精确复制”。

### 2.4 回滚

索引迁移回滚必须独立于数据复制回滚：

- 回滚前检查不同租户间是否存在相同业务唯一值。
- 若存在跨租户重复值，不得恢复旧全局唯一索引，必须阻塞并报告。
- 若不存在重复值，可先重建旧唯一索引，再删除租户化唯一索引。

### 2.5 风险

- 索引变更可能影响查询计划，需要在回归验证中覆盖核心列表、编码查询和导入校验。
- 将全局唯一改为租户内唯一是业务语义变更，必须有 owner 放行。
- 大表在线 DDL 可能锁表，需在执行计划中明确维护窗口。

## 3. 复制契约格式

复制契约文件建议为 `tenant-clone-contract.yml`，由实现阶段生成并纳入任务证据。

```yaml
version: 1
profile: all-copyable-tenant-data
sourceTenantId: 1
targetTenantId: 162
mode: clear_target_then_clone
idStrategy: snowflake
tables:
  - table: system_users
    category: tenant_data
    primaryKey: id
    tenantField: tenant_id
    copyOrder: 100
    deleteOrder: 900
    includeFields: "*"
    excludeFields:
      - create_time
      - update_time
      - deleted
    referenceFields:
      - field: dept_id
        refTable: system_dept
        refPk: id
        rewrite: required
      - field: post_ids
        refTable: system_post
        refPk: id
        rewrite: json_array
    uniqueKeys:
      - name: uk_system_users_tenant_username
        fields: [tenant_id, username]
    specialHandling:
      - type: password_policy
        rule: keep_hash
    onMissingReference: fail
  - table: system_operate_log
    category: excluded
    reason: audit_log_not_business_seed
  - table: bpm_process_instance
    category: excluded
    reason: runtime_state_not_cloneable
```

字段要求：

- `table`：数据库表名。
- `category`：`tenant_data`、`shared_reference`、`excluded`、`runtime_excluded`、`file_object`。
- `primaryKey`：单列主键；复合主键表必须显式声明 `compositePrimaryKey` 和重写规则。
- `tenantField`：租户隔离字段；缺失时必须说明共享或排除原因。
- `referenceFields`：跨表引用字段，必须声明引用表、引用主键、字段格式、是否必改。
- `excludeFields`：不复制字段，例如逻辑删除标记可按契约固定写入目标默认值。
- `specialHandling`：密码哈希、JSON 内 ID、逗号分隔 ID、BPM 定义 key、文件路径等特殊规则。
- `deleteOrder`：目标清空顺序，先删子表后删父表。
- `copyOrder`：目标复制顺序，先复制父表后复制子表。

契约生成规则：

- 默认扫描所有含 `tenant_id` 表生成候选表。
- 对每张表必须由 owner 或 schema worker 分类，不允许未分类表进入执行。
- `tenant_data` 表必须有主键、复制顺序、删除顺序和引用字段声明。
- 存在未声明引用字段时，预检必须失败。

## 4. ID 映射与引用重写

### 4.1 作业表

```sql
CREATE TABLE infra_tenant_clone_job (
  id BIGINT NOT NULL PRIMARY KEY,
  job_code VARCHAR(64) NOT NULL,
  source_tenant_id BIGINT NOT NULL,
  target_tenant_id BIGINT NOT NULL,
  profile VARCHAR(64) NOT NULL,
  mode VARCHAR(64) NOT NULL,
  status VARCHAR(32) NOT NULL,
  current_phase VARCHAR(64) NULL,
  requested_by BIGINT NULL,
  request_payload JSON NOT NULL,
  precheck_report JSON NULL,
  error_code VARCHAR(64) NULL,
  error_message VARCHAR(512) NULL,
  started_at DATETIME NULL,
  finished_at DATETIME NULL,
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  UNIQUE KEY uk_tenant_clone_job_code (job_code),
  KEY idx_tenant_clone_job_target (target_tenant_id, status)
);
```

状态机：

- `CREATED`
- `PRECHECKING`
- `PRECHECK_FAILED`
- `READY`
- `LOCKED`
- `BACKING_UP`
- `CLEARING_TARGET`
- `CLONING`
- `VERIFYING`
- `SUCCEEDED`
- `FAILED`
- `ROLLING_BACK`
- `ROLLED_BACK`

### 4.2 ID 映射表

```sql
CREATE TABLE infra_tenant_clone_id_map (
  id BIGINT NOT NULL PRIMARY KEY,
  job_id BIGINT NOT NULL,
  table_name VARCHAR(128) NOT NULL,
  source_pk VARCHAR(128) NOT NULL,
  target_pk VARCHAR(128) NOT NULL,
  pk_type VARCHAR(32) NOT NULL,
  create_time DATETIME NOT NULL,
  UNIQUE KEY uk_clone_id_map (job_id, table_name, source_pk),
  UNIQUE KEY uk_clone_target_id_map (job_id, table_name, target_pk)
);
```

### 4.3 主键生成

- 默认使用项目统一雪花 ID 生成器生成目标主键。
- 不允许保留源主键复制到目标，避免主键冲突和跨租户引用混乱。
- 字符串主键表必须在契约中声明生成规则，例如 UUID、业务编码重写或保持共享引用。

### 4.4 引用重写

执行分两阶段：

1. 预分配阶段：按表扫描源租户主键，为每条源记录生成目标主键并写入 `infra_tenant_clone_id_map`。
2. 写入阶段：复制每行数据时按契约重写：
   - 普通外键字段：查 `id_map` 替换。
   - JSON 字段：按 JSONPath 声明替换。
   - 逗号分隔字段：拆分后逐个替换，再按原格式写回。
   - 树结构字段：`parent_id`、`ancestors` 等必须声明父子顺序和重写方式。

缺失映射处理：

- `onMissingReference: fail` 时立即中止作业。
- `shared_reference` 时保留原值，并在预检中确认目标环境可访问该共享记录。
- 不允许默认置空或跳过引用。

## 5. 目标清空、备份、回滚、锁定与幂等

### 5.1 目标清空

模式：`clear_target_then_clone`。

流程：

1. 预检目标租户当前表级数据量。
2. 按 `deleteOrder` 删除目标租户数据，先子表后父表。
3. 删除前必须完成备份并记录备份位置。
4. 清空操作只允许带 `tenant_id = targetTenantId` 条件。
5. 无 `tenant_id` 的共享表不得清空，除非契约明确声明为目标租户专属数据且有可验证过滤条件。

### 5.2 备份

备份内容：

- 目标租户所有待清空表的原始数据。
- 复制作业、ID 映射、预检报告、执行报告。
- 文件对象处理清单。

备份格式：

- 每表导出为 UTF-8 JSONL 或 SQL dump。
- 备份索引文件记录表名、行数、校验和、导出时间、数据库连接指纹。

### 5.3 回滚

回滚触发：

- 用户主动调用回滚命令。
- 作业在清空目标后复制失败。
- 验证阶段发现目标关键表计数或引用完整性失败。

回滚流程：

1. 锁定目标租户写入。
2. 删除本次作业已写入的目标租户数据。
3. 从备份恢复目标租户原始数据。
4. 删除或标记本次文件对象副本。
5. 将作业状态置为 `ROLLED_BACK`。

失败策略：

- 回滚失败必须保留作业状态、失败阶段和备份位置。
- 不允许继续重试其他表来掩盖失败。

### 5.4 锁定

锁定目标：

- 源租户：只读保护，不加业务写锁；复制前后校验源数据计数和摘要，若复制期间源发生变化则验证失败。
- 目标租户：执行期间必须阻止业务写入、导入、删除、审批提交和定时同步。

实现方式：

- 作业表状态锁：同一目标租户同一时间只允许一个非终态复制作业。
- 应用层维护模式：目标租户进入 `TENANT_CLONE_LOCKED`，业务写接口必须失败并返回明确错误。
- 数据库层辅助：复制事务使用明确 `WHERE tenant_id = ?` 条件，不依赖隐式租户上下文。

### 5.5 幂等

- `precheck` 可重复执行，不写业务数据。
- `create-job` 使用 `job_code` 幂等，重复请求必须返回同一作业。
- `execute` 仅允许从 `READY` 或 `FAILED_BEFORE_CLEAR` 等未写业务数据状态进入；已清空或已写入后不得重新执行，必须先 rollback 或新建作业。
- `rollback` 可重复调用；已 `ROLLED_BACK` 时返回当前状态，不再改写数据。

### 5.6 失败中止

任一阶段失败必须：

- 停止后续表处理。
- 记录 `error_code`、错误表、错误主键、错误 SQL 或契约路径。
- 保留已有证据和备份。
- 根据阶段决定是否要求回滚。

## 6. 文件、NAS 与 MinIO 对象策略

文件字段必须在复制契约中声明，例如 URL、对象 key、附件表、富文本 JSON 内对象引用。

策略选项：

- `copy_object`：复制对象到目标租户命名空间，推荐默认策略。
- `share_object`：共享源对象，不复制二进制；仅当对象不可变且业务允许跨租户读同一对象时使用。
- `exclude_object`：排除临时文件或日志附件。

默认规则：

- 业务附件、DCC 文件、模板附件使用 `copy_object`。
- 操作日志附件、临时导入文件使用 `exclude_object`。
- 对象 key 需重写为目标租户路径，例如 `tenant/162/...`。
- 对象复制失败必须中止作业，不允许目标数据引用不存在的文件。

校验：

- 复制前检查源对象存在、大小和哈希。
- 复制后检查目标对象存在、大小一致；可选检查哈希一致。

## 7. BPM 与审批运行态边界

可复制：

- 流程定义配置、表单配置、审批规则、审批岗位、候选人配置等静态配置，前提是契约声明引用重写。

不可复制：

- 正在运行或已结束的流程实例。
- 运行中审批任务、历史任务、评论、流转日志、待办、抄送。
- 与运行态实例绑定的业务状态字段，除非复制 profile 明确要求作为普通业务历史数据保留且不恢复运行态。

边界规则：

- 目标租户复制完成后，不自动恢复源租户的待办状态。
- 若业务单据含 `process_instance_id` 等运行态引用，默认置为契约禁止项并阻塞；只有 owner 明确声明为历史字段且无需恢复流程时，才可按 `runtime_reference_clear` 特殊处理。

## 8. 日志、Token、验证码与临时数据

默认排除：

- `system_access_token`
- `system_refresh_token`
- 验证码、短信验证码、邮箱验证码。
- 操作日志、登录日志、API 访问日志、异常日志。
- 导入导出临时表、临时文件索引、同步批次临时表。

可选复制：

- 业务审计表若被合规要求视为业务档案，可单独 profile 复制，但不得作为默认 profile。
- 第三方同步记录若会影响后续增量同步，必须由 owner 选择：
  - 复制为历史记录；
  - 排除并重新建立同步基线；
  - 阻塞，等待第三方系统确认。

## 9. API 与命令合同

### 9.1 命令优先

本任务建议先实现本机离线命令，后续再升级为后台 API。

命令：

```powershell
python -X utf8 tools/tenant_clone.py precheck --source-tenant-id 1 --target-tenant-id 162 --profile all-copyable-tenant-data --contract tenant-clone-contract.yml
python -X utf8 tools/tenant_clone.py create-job --source-tenant-id 1 --target-tenant-id 162 --mode clear_target_then_clone --contract tenant-clone-contract.yml --job-code 20260525-yudao-to-yingtai
python -X utf8 tools/tenant_clone.py execute --job-code 20260525-yudao-to-yingtai --confirm-clear-target
python -X utf8 tools/tenant_clone.py status --job-code 20260525-yudao-to-yingtai
python -X utf8 tools/tenant_clone.py rollback --job-code 20260525-yudao-to-yingtai --confirm-restore-target
```

参数：

- `source-tenant-id`：源租户 ID，必须存在且唯一。
- `target-tenant-id`：目标租户 ID，必须存在且不能等于源租户。
- `profile`：复制 profile。
- `contract`：复制契约文件路径。
- `mode`：`dry_run`、`clear_target_then_clone`、`append_clone`；当前任务只允许 `clear_target_then_clone`。
- `job-code`：幂等作业编码。
- `confirm-clear-target`：目标清空确认开关，缺失则执行失败。
- `confirm-restore-target`：回滚恢复确认开关，缺失则执行失败。

返回结构：

```json
{
  "success": false,
  "jobCode": "20260525-yudao-to-yingtai",
  "status": "PRECHECK_FAILED",
  "phase": "SCHEMA_CHECK",
  "errorCode": "TENANT_CLONE_SCHEMA_UNIQUE_INDEX_NOT_TENANT_SCOPED",
  "message": "26 unique indexes are not tenant-scoped",
  "reportPath": "doc/tasks/20260525-tenant-yudao-to-yingtai-copy/precheck-report.json",
  "counts": {
    "sourceTables": 105,
    "sourceRows": 104338,
    "targetExistingRows": 1436
  }
}
```

### 9.2 后台 API 预留

```http
POST /admin-api/infra/tenant-clone/precheck
POST /admin-api/infra/tenant-clone/jobs
POST /admin-api/infra/tenant-clone/jobs/{jobCode}/execute
GET  /admin-api/infra/tenant-clone/jobs/{jobCode}
POST /admin-api/infra/tenant-clone/jobs/{jobCode}/rollback
```

API 必须复用命令层服务，不允许两套复制逻辑。

### 9.3 错误码

- `TENANT_CLONE_TENANT_NOT_FOUND`：源或目标租户不存在。
- `TENANT_CLONE_SAME_TENANT`：源目标租户相同。
- `TENANT_CLONE_CONTRACT_MISSING_TABLE`：存在未分类表。
- `TENANT_CLONE_CONTRACT_INVALID_REFERENCE`：引用字段未声明或声明非法。
- `TENANT_CLONE_SCHEMA_UNIQUE_INDEX_NOT_TENANT_SCOPED`：唯一索引未租户化。
- `TENANT_CLONE_TARGET_NOT_EMPTY_CONFIRM_REQUIRED`：目标租户非空但缺少清空确认。
- `TENANT_CLONE_TARGET_LOCKED`：目标租户已有复制作业或维护锁。
- `TENANT_CLONE_BACKUP_FAILED`：目标备份失败。
- `TENANT_CLONE_OBJECT_COPY_FAILED`：文件对象复制失败。
- `TENANT_CLONE_MISSING_ID_MAPPING`：引用重写缺少 ID 映射。
- `TENANT_CLONE_RUNTIME_STATE_NOT_COPYABLE`：遇到不可复制运行态数据。
- `TENANT_CLONE_VERIFY_FAILED`：复制后验证失败。
- `TENANT_CLONE_ROLLBACK_FAILED`：回滚失败。

## 10. BDD 与 TDD 验证矩阵

| 场景 | BDD | RED | GREEN | REGRESSION |
| --- | --- | --- | --- | --- |
| 租户预检 | Given 源租户和目标租户存在；When 执行 precheck；Then 输出表清单、计数、风险且不写业务数据 | 源或目标不存在时失败 | 租户存在且清单完整时通过 | 重复 precheck 结果一致 |
| 唯一索引租户化 | Given 含 tenant_id 表存在业务唯一索引；When 检查 schema；Then 所有租户内唯一索引包含 tenant_id | 发现旧全局唯一索引时失败 | 迁移后所有业务唯一索引含 tenant_id | 核心列表和编码查询仍可用 |
| 复制契约完整性 | Given 数据库存在含 tenant_id 表；When 校验契约；Then 每张表有分类、顺序和引用规则 | 存在未分类表或未声明引用时失败 | 契约覆盖全部可复制表和排除项 | 新增表后契约校验会失败提醒 |
| ID 映射 | Given 源表有主键；When 预分配目标主键；Then 生成一对一映射 | 主键缺失或映射重复时失败 | 所有源主键都有唯一目标主键 | 多次 dry-run 不产生业务写入 |
| 引用重写 | Given 子表引用父表；When 复制子表；Then 引用改为目标父表 ID | 缺失父表映射时失败 | 目标子表引用全部存在 | 抽查核心业务详情无源租户 ID |
| 目标清空备份 | Given 目标租户有历史数据；When execute；Then 先备份再按顺序清空 | 缺少清空确认或备份失败时失败 | 备份完整且只删除目标 tenant_id 数据 | 回滚可恢复目标原始计数 |
| 文件对象 | Given 业务记录引用文件对象；When 复制；Then 目标对象存在且记录引用新 key | 源对象缺失或复制失败时失败 | 对象大小和哈希一致 | 目标页面附件可打开 |
| BPM 边界 | Given 源租户存在运行态流程；When precheck；Then 运行态默认排除或阻塞 | 业务单据强依赖运行态且无规则时失败 | 静态流程配置复制，运行态不复制 | 目标租户无源待办污染 |
| 日志临时数据 | Given 源租户有 token、验证码和日志；When 执行默认 profile；Then 默认排除 | 契约尝试复制 token 时失败 | 排除清单完整出现在报告 | 登录目标需重新获取 token |
| 失败回滚 | Given 复制中途失败；When 调用 rollback；Then 目标恢复到备份状态 | 备份缺失时失败 | 目标原始数据和文件状态恢复 | 重复 rollback 保持幂等 |

## 11. Subagent Driven 分工与放行门禁

### 11.1 Owner

输入：

- 源/目标租户 ID 和环境确认。
- 是否允许清空目标租户。
- 是否允许 schema 唯一索引租户化。
- 默认 profile 排除项确认。

输出：

- 业务边界确认单。
- 全局唯一字段业务语义判定。
- 是否进入执行阶段的明确授权。

放行门禁：

- 未确认源/目标环境、清空目标、schema 改造和回滚策略前，不允许写数据。

### 11.2 Schema Worker

输入：

- 数据库结构。
- 只读预检证据。

输出：

- 含 `tenant_id` 表清单。
- 唯一索引租户化迁移脚本和回滚脚本。
- 表级主键、引用字段、删除顺序、复制顺序候选清单。

放行门禁：

- 所有业务唯一索引已分类。
- 迁移和回滚脚本通过 RED/GREEN 验证设计。

### 11.3 Clone Worker

输入：

- 已放行的复制契约。
- 已放行的 schema 状态。
- 作业参数和目标清空授权。

输出：

- 复制命令/API 实现。
- 作业表、映射表、备份、回滚、文件对象复制实现。
- 执行报告。

放行门禁：

- 不存在未声明表、未声明引用、未处理文件对象。
- 失败中止和回滚路径有测试覆盖。

### 11.4 Test Worker

输入：

- BDD 场景。
- RED/GREEN/REGRESSION 矩阵。
- 真实测试租户和真实用户路径。

输出：

- 自动化测试、命令测试、必要 E2E 验证证据。
- 复制前后表级计数、引用完整性、文件对象校验报告。

放行门禁：

- RED 失败原因符合预期。
- GREEN 全部通过。
- REGRESSION 覆盖源租户不变、目标租户可用、回滚可用。

### 11.5 DB Reviewer

输入：

- schema 迁移脚本、回滚脚本。
- 表级复制契约。
- 数据量和锁表风险评估。

输出：

- schema 放行或阻塞意见。
- 数据库执行窗口建议。
- 回滚可行性判断。

放行门禁：

- 不允许带未知影响的在线 DDL 进入执行。
- 不允许无备份的数据清空。

### 11.6 Reviewer

输入：

- 设计文档、契约、实现代码、测试证据和执行日志。

输出：

- `logic_status`、`usability_status`、`ui_status`、`blocking_issues`、`required_changes`、`final_decision`。

放行门禁：

- 逻辑、易用性、UI 三层无阻塞问题才可 `pass`。
- reviewer 不负责修改，worker 不负责放行。

## 12. 当前任务结论

本设计补齐后，M3 仍只能标记为“文档修订完成，等待复审”。真正执行数据复制前仍需：

- owner 批准 schema 唯一索引租户化策略。
- schema worker 输出并验证迁移/回滚脚本。
- clone worker 实现命令或 API。
- test worker 完成 RED/GREEN/REGRESSION 验证。
- reviewer 复审通过。
