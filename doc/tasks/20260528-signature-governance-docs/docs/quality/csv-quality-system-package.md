# CSV/质量体系材料包：电子签名治理增强

## 目的与边界

本文定义 DCC/eDHR 电子签名治理增强进入实现、验证、质量批准和发布门禁所需的 CSV 与质量体系材料包。本文是可执行质量包设计，不是法规认证证书，也不宣称 21 CFR Part 11、EU GMP Annex 11 或任何外部法规认证已完成。

当前结论：

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 工程测试 | 可由后续 RED/GREEN/REGRESSION 证明 | 只能证明代码、脚本、页面和真实测试路径按需求运行。 |
| 质量体系批准 | BLOCKED | 质量 owner、批准人、正式模板、培训记录、变更单、验证环境与签字证据尚未齐备。 |
| 法规符合性声明 | 不适用 | 本文仅给出工程控制和质量证据要求，不作认证或合规结论。 |

## 已检查线索

| 证据 | 观察 | 对本文的影响 |
| --- | --- | --- |
| `doc/tasks/20260527-edhr-production-grade-gap-audit/verification-report.md` | 当前主线结论为 `NO-GO for production-grade EDHR`；P1-3 明确缺少 URS/FRS、风险评估、IQ/OQ/PQ、追溯矩阵、SOP、培训、变更控制和发布批准包。 | 质量包必须作为发布前置，不能把工程通过等同质量批准。 |
| `docs/releases/20260524-int-ruoyi-ops-go-no-go.md` | G6-G11 中真实登录、样例文件前端路径、回滚触发、恢复触发、告警路由、责任人矩阵仍有 `BLOCKED` 项。 | 发布批准必须引用 gate 证据，缺 owner 或恢复证据时 fail-closed。 |
| `doc/tasks/20260526-dcc-electronic-signature-hardening-docs/docs/*` | 已定义 fail-closed 授权、签名证据摘要、历史 `HISTORICAL_UNBOUND`、失败锁定、普通 BPM 绕过防护、真实测试租户前置。 | CSV 材料应继承这些控制点，并要求追溯到测试和 SOP。 |
| `doc/tasks/20260527-edhr-business-flow-repair/*` | 测试租户字段审计、审批、追踪、签名页面通过；正式环境仍存在发布/权限 SQL 与接口差距。 | 工程证据可入包，但正式质量批准仍需正式/候选环境验证。 |
| `doc/tasks/20260527-edhr-int-main-integration/verification-report.md` | 代码融合 PASS，但真实 UI E2E 仍需外部 `EDHR_E2E_*` 数据和凭据。 | PQ 不得由静态测试替代，缺真实数据时必须 BLOCKED。 |

## 质量包目录结构

后续实现不得在本文档之外散落批准证据。质量包根目录建议为：

```text
doc/tasks/20260528-signature-governance-docs/docs/quality/csv-package/
  00-index.md
  01-urs.md
  02-frs.md
  03-risk-assessment.md
  04-design-summary.md
  05-iq-protocol.md
  06-oq-protocol.md
  07-pq-protocol.md
  08-traceability-matrix.md
  09-electronic-signature-sop.md
  10-audit-trail-review-sop.md
  11-backup-restore-sop.md
  12-training-records.md
  13-change-control.md
  14-release-approval.md
  15-evidence-archive-index.md
```

本 worker 不创建上述文件；它们是后续子任务写入范围。创建任何额外文件前必须由主 reviewer 分配。

## 文档状态与审批接口

每份质量文档必须包含以下字段：

| 字段 | 必填 | 规则 |
| --- | --- | --- |
| `documentId` | 是 | 例如 `CSV-URS-ESIG-001`，不可复用。 |
| `title` | 是 | 与目录索引一致。 |
| `version` | 是 | 初版 `0.1-draft`；批准后才可为 `1.0-approved`。 |
| `status` | 是 | `draft`、`in_review`、`approved`、`rejected`、`superseded`。 |
| `owner` | 是 | 质量 owner 或系统 owner；缺失即 blocker。 |
| `author` | 是 | 起草人。 |
| `reviewers` | 是 | 至少包含工程 reviewer、QA reviewer、业务 owner。 |
| `approvers` | 是 | 质量批准人、发布负责人；缺任一不得发布。 |
| `effectiveDate` | 批准后必填 | SOP 与培训完成后才能生效。 |
| `sourceEvidence` | 是 | 指向测试报告、提交、脚本、截图、导出包或环境记录。 |
| `changeControlId` | 是 | 无变更单不得进入批准。 |
| `signatureMeaning` | 批准时必填 | 起草、复核、批准、发布批准、培训确认等标准含义。 |

批准字段必须记录签名人、账号、岗位、签名时间、签名含义、签名原因、证据 hash、签名前文档版本 hash。不得只写姓名或口头批准。

## URS 范围

URS 必须描述用户和质量体系可观察需求：

| URS ID | 需求 | 验收证据 |
| --- | --- | --- |
| URS-001 | 电子签名必须绑定签名人、账号、岗位、签名含义、时间、业务对象、文件版本和证据摘要。 | DCC/eDHR 签名记录、导出证据、hash 校验。 |
| URS-002 | 无显式授权、授权停用、锁定、密码错误或证据摘要缺失时签名失败。 | 负向 OQ、失败审计、锁定记录。 |
| URS-003 | 审计追踪必须记录字段变更、签名失败、授权变更、归档封存、下载和恢复相关事件。 | 审计链页面、导出、数据库 hash 链验证。 |
| URS-004 | 历史未绑定签名只能显示为 `HISTORICAL_UNBOUND`，不得当作新签名验证成功。 | 迁移报告、查询页面、导出清单。 |
| URS-005 | 备份恢复必须证明签名记录、审计链、归档文件和 hash 可在验证环境恢复。 | 恢复演练报告、样例文件下载、hash 复核。 |
| URS-006 | 发布前必须完成培训、SOP 生效、变更控制批准和 release Go/No-Go。 | 培训记录、SOP 批准页、变更单、发布批准页。 |

## FRS 范围

FRS 必须把 URS 转为系统行为：

| FRS ID | 功能要求 | 失败行为 |
| --- | --- | --- |
| FRS-001 | 签名服务读取当前用户、授权状态、锁定状态、业务对象版本、源文件 hash 和证据密钥后生成签名。 | 任一前置缺失即拒绝签名并记录失败原因；不得改走普通 BPM。 |
| FRS-002 | 授权管理启用、停用、解锁必须填写原因并生成授权审计。 | 缺原因、缺 operator、缺目标用户时拒绝保存。 |
| FRS-003 | 审计追踪导出必须包含筛选条件、导出人、导出时间、记录数、hash 校验状态。 | hash 校验失败时导出状态为失败，不得生成默认成功文件。 |
| FRS-004 | 归档包必须包含签名证据清单、审计追踪摘要、文件 hash、恢复点引用。 | 缺任何证据引用时归档包状态为 `incomplete`。 |
| FRS-005 | 发布 gate 必须读取质量包状态、变更单、培训记录、IQ/OQ/PQ 结果和 owner 批准。 | 任一必填项缺失即 `BLOCKED`。 |

## 风险评估

风险评分建议使用严重度 S、发生度 O、可探测性 D，RPN = S * O * D。高风险必须有 OQ/PQ 覆盖和 SOP 控制。

| Risk ID | 风险 | 影响 | 控制 | 验证 |
| --- | --- | --- | --- | --- |
| R-001 | 未授权用户完成签名 | 签名不可证明 | fail-closed 授权、锁定、失败审计 | OQ 负向签名 |
| R-002 | 签名记录未绑定文件版本/hash | 证据不可追溯 | 版本和 hash 必填，缺失失败 | 单元测试、OQ、导出校验 |
| R-003 | 审计链被删除或篡改 | 记录完整性失效 | append-only/hash 链、权限隔离、导出校验 | OQ hash 校验、权限测试 |
| R-004 | 历史数据被补造成合格证据 | 误导审计 | `HISTORICAL_UNBOUND` 状态、禁止默认成功 | 迁移检查、PQ 抽样 |
| R-005 | 恢复后签名证据或归档不可用 | 生产数据不可恢复 | 备份恢复 SOP、same backupId、样例下载、hash 复核 | PQ 恢复演练 |
| R-006 | 质量批准缺失但工程发布 | 发布违规 | release gate 读取质量包和 owner 批准 | 发布门禁测试 |
| R-007 | SOP 未培训即上线 | 用户误操作 | 培训记录、角色名单、培训签名 | 培训记录复核 |

## IQ/OQ/PQ 方案

IQ 证明安装与配置正确：

| IQ ID | 检查项 | 证据 |
| --- | --- | --- |
| IQ-001 | 后端、前端、数据库迁移、对象存储、任务脚本版本与发布包一致。 | 镜像 tag、commit、SQL checksum、部署报告。 |
| IQ-002 | 签名证据密钥、hash 算法、锁定策略、授权初始化策略配置存在。 | 配置清单，不记录密钥明文。 |
| IQ-003 | 角色权限、菜单、DCC/eDHR 入口存在。 | 菜单权限 SQL 验证、Playwright 登录截图。 |
| IQ-004 | 备份恢复脚本、manifest、checksum 和报告目录可读。 | 脚本版本、manifest 路径、报告路径。 |

OQ 证明功能按设计运行：

| OQ ID | 场景 | 通过标准 |
| --- | --- | --- |
| OQ-001 | 未授权用户签名 | 拒绝签名，任务状态不变，失败审计写入。 |
| OQ-002 | 授权用户正确密码签名 | 签名记录含版本、hash、含义、证据摘要。 |
| OQ-003 | 连续密码错误 | 失败审计累计并触发锁定。 |
| OQ-004 | 普通 BPM 绕过 DCC 签名 | 被拒绝，提示走 DCC 专用签名路径。 |
| OQ-005 | 字段审计链校验 | old/new、原因、签名、hash 链可查询和导出。 |
| OQ-006 | 历史未绑定记录展示 | 显示 `HISTORICAL_UNBOUND`，不参与新证据成功校验。 |
| OQ-007 | release gate 缺质量批准 | 门禁返回 `BLOCKED`。 |

PQ 证明真实业务流程可运行：

| PQ ID | 真实路径 | 通过标准 |
| --- | --- | --- |
| PQ-001 | 测试租户 DCC 文件从上传、审批签名、发布、导出证据到归档。 | Playwright 操作前端，API 仅用于最终状态核验。 |
| PQ-002 | 测试租户 eDHR 字段变更、提交、审批、关闭、归档、下载、hash 校验。 | 真实数据闭环通过，截图和导出包入证据库。 |
| PQ-003 | 验证环境恢复演练后读取签名、审计和归档样例。 | same backupId 恢复，样例文件可下载，hash 一致。 |
| PQ-004 | 质量人员按 SOP 周期审阅授权、失败、锁定和异常签名。 | 审阅记录、签字确认、异常处理闭环存在。 |

## 需求-设计-测试追溯矩阵字段

追溯矩阵必须使用固定字段：

| 字段 | 说明 |
| --- | --- |
| `traceId` | 唯一行 ID。 |
| `ursId` | URS 编号。 |
| `frsId` | FRS 编号。 |
| `riskId` | 风险编号。 |
| `designRef` | 后端/API/前端/数据模型/配置文档引用。 |
| `testRef` | 单元、合同、Playwright、IQ/OQ/PQ 用例引用。 |
| `evidenceRef` | 报告、截图、导出、日志、commit、hash。 |
| `owner` | 负责关闭该行的人。 |
| `status` | `planned`、`red`、`green`、`regression-pass`、`blocked`、`approved`。 |
| `blocker` | 缺失前置条件或失败原因。 |
| `qualityApprovalRef` | QA 批准签名引用；工程通过时可为空，发布批准时必填。 |

## SOP 要求

### 电子签名 SOP

必须覆盖授权申请、岗位资格确认、授权启用、授权停用、失败锁定、管理员解锁、签名含义、密码保密、异常签名上报和历史签名处理。缺授权 owner、培训记录或职责证明时不得启用授权。

### 审计追踪 SOP

必须覆盖审计范围、审阅周期、审阅角色、抽样规则、异常分类、导出保管、hash 校验、异常关闭和升级路径。审阅失败不能用重新导出、接口重试或人工备注替代根因处理。

### 备份恢复 SOP

必须覆盖当前版本备份、manifest、checksum、same backupId 恢复、pre-restore snapshot、恢复审批、恢复后签名/审计/归档样例验证和恢复报告批准。缺数据 owner、备份恢复执行人、恢复触发条件或验证环境时恢复门禁为 `BLOCKED`。

## 培训记录

培训记录必须至少包含：

| 字段 | 说明 |
| --- | --- |
| `trainingId` | 唯一培训记录编号。 |
| `sopVersion` | 被培训 SOP 版本。 |
| `traineeUserId` / `traineeName` | 受训人账号与姓名。 |
| `role` | QA、DCC 管理员、eDHR 操作员、审批人、系统管理员等。 |
| `trainingMethod` | 课堂、线上、演示、实操。 |
| `assessmentResult` | 通过、未通过、需补训。 |
| `trainer` | 培训人。 |
| `signedAt` | 培训签名时间。 |
| `evidenceRef` | 签到、试题、录屏、截图或系统记录。 |

上线前必须证明所有会签、批准、授权管理员、审计审阅人和备份恢复执行人已完成对应 SOP 培训。

## 变更控制

变更单必须在实现前建立，至少包含变更原因、范围、影响模块、数据迁移、历史数据策略、回滚策略、验证计划、质量审批、发布窗口、变更冻结时间和最终发布批准。

变更冻结规则：

| 条件 | 结果 |
| --- | --- |
| 进入 OQ 后新增需求 | 变更单补充影响评估，必要时重跑 OQ。 |
| 进入 PQ 后修改签名、审计或恢复逻辑 | PQ 作废并重跑受影响路径。 |
| 质量批准后修改 SOP 或权限策略 | 原批准状态撤回为 `superseded`，重新培训和批准。 |
| 发布门禁 BLOCKED | 不得以工程测试通过替代发布批准。 |

## 发布批准

发布批准必须独立于工程测试完成。批准页至少包含：

| 项 | 必填证据 |
| --- | --- |
| 工程验证 | RED/GREEN/REGRESSION 命令和报告。 |
| IQ/OQ/PQ | 协议、执行记录、偏差处理、最终结果。 |
| 风险关闭 | 高风险控制已验证或有批准的残余风险。 |
| SOP 生效 | 电子签名、审计追踪、备份恢复 SOP 批准。 |
| 培训完成 | 受影响角色培训记录齐备。 |
| 变更控制 | 变更单批准，冻结范围明确。 |
| 发布门禁 | G6-G11 owner、回滚、恢复、告警、责任矩阵已 GO。 |
| QA 批准 | 质量批准人签名和批准含义。 |

## 后续证据归档

证据引用必须是可复核路径，不允许写“已验证”但没有路径、hash 或报告。引用格式：

```text
evidenceRef:
  type: test-report | screenshot | export | log | commit | approval | training | backup-report
  path: <repo-relative-or-approved-absolute-path>
  hash: <sha256-or-report-hash>
  generatedAt: <ISO-8601>
  generatedBy: <user-or-agent>
  environment: local | test | validation | production
  relatedTraceIds: [TRACE-001]
```

归档包必须包含证据索引、不可变性说明、恢复方式和保留期限。缺对象锁/WORM 或等效防篡改运行证据时，只能标记为“应用层归档证据”，不能标记为长期防篡改批准。

## BDD 场景

BDD: CSV 包缺质量批准时发布失败 -> Given 工程测试已通过但质量 owner、批准人、培训记录或变更单缺失, When release gate reviewer 检查电子签名治理增强发布包, Then 发布结论必须是 `BLOCKED`，不能声明质量体系批准完成。

BDD: 签名证据前置缺失时失败关闭 -> Given 用户尝试签名但授权、文件 hash、证据密钥、业务版本或密码校验任一缺失, When 系统处理签名请求, Then 签名失败、业务状态不推进、失败审计写入，且不得降级为普通审批。

BDD: 审计追踪审阅形成闭环 -> Given QA 按 SOP 打开审计追踪审阅报表, When 发现 hash 异常、锁定异常或历史未绑定记录, Then 系统必须要求记录处置结论、owner、时限和复核签名。

BDD: 备份恢复证明质量证据可恢复 -> Given 验证环境使用同一 backupId 执行恢复, When QA 抽样签名记录、审计链和归档文件, Then 样例可读取且 hash 一致，否则 PQ 和发布批准保持 `BLOCKED`。

## RED/GREEN/REGRESSION 路径

文档级 RED 证据：

```text
RED: 初始缺少 docs/quality/csv-quality-system-package.md -> FAIL，预期原因：CSV 质量包文件不存在，URS/FRS/IQ/OQ/PQ、追溯矩阵、SOP、培训和变更控制无法被 reviewer 检索。
```

后续实现 RED：

```text
RED: python -X utf8 -m pytest script\tests\test_signature_quality_gate.py -q -> FAIL, expected reason: 质量包状态、SOP培训、变更单和QA批准尚未接入发布门禁。
RED: node doc\tasks\20260528-signature-governance-docs\scripts\verify-signature-quality-package.cjs -> FAIL, expected reason: URS/FRS/风险/IQ/OQ/PQ/追溯矩阵或证据引用缺失。
```

后续实现 GREEN 目标：

```text
GREEN: python -X utf8 -m pytest script\tests\test_signature_quality_gate.py -q -> 预期 PASS, 缺质量批准时发布门禁 fail-closed，批准齐备时才允许进入 release review。
GREEN: node doc\tasks\20260528-signature-governance-docs\scripts\verify-signature-quality-package.cjs -> 预期 PASS, 质量包字段、状态、追溯和证据引用完整。
```

后续代码 REGRESSION 目标：

```text
REGRESSION: mvn -pl yudao-module-dcc,yudao-module-mes,yudao-module-system -am test -> 后续实现后必须 PASS
REGRESSION: pnpm ts:check && pnpm build:local -> 后续实现后必须 PASS
REGRESSION: Playwright 真实测试租户 DCC/eDHR 电子签名、审计追踪、归档下载、恢复样例验证 -> 后续实现后必须 PASS
REGRESSION: rg -n "BDD:|RED:|GREEN:|REGRESSION:|BLOCKED|HISTORICAL_UNBOUND|qualityApprovalRef" doc\tasks\20260528-signature-governance-docs -> 本轮文档 gate 必须 PASS
```

## Blockers

| Blocker | 影响 | 解除条件 |
| --- | --- | --- |
| 缺质量 owner | 质量包不能批准 | 指定 QA owner、职责范围和签字权限。 |
| 缺正式模板 | URS/FRS/IQ/OQ/PQ/SOP 不能进入受控状态 | QA 批准模板或允许本项目模板化。 |
| 缺批准人 | 发布批准不能完成 | 指定质量批准人、业务 owner、发布负责人、release gate reviewer。 |
| 缺培训证据 | SOP 不得生效 | 完成受影响角色培训与签名。 |
| 缺变更单 | 不得进入实现或发布 | 创建并批准 changeControlId。 |
| 缺验证环境 | PQ 和恢复演练不能执行 | 提供隔离验证环境、真实测试数据、账号和恢复权限。 |
| 发布门禁 G6-G11 未 GO | 不得生产发布 | 真实登录、样例文件、回滚/恢复、告警、责任矩阵全部 GO。 |

## Subagent-driven 后续拆分

| 子任务 | 写入范围 | 独立验证入口 | Reviewer 关注点 |
| --- | --- | --- | --- |
| QA-DOC-1 URS/FRS/风险 | `01-urs.md`、`02-frs.md`、`03-risk-assessment.md` | 追溯矩阵覆盖率检查 | 需求是否可测、风险是否有控制。 |
| QA-DOC-2 IQ/OQ/PQ | `05-iq-protocol.md`、`06-oq-protocol.md`、`07-pq-protocol.md` | IQ/OQ/PQ 执行记录检查 | PQ 是否真实用户路径，缺数据是否 BLOCKED。 |
| QA-DOC-3 SOP/培训 | `09-*`、`10-*`、`11-*`、`12-training-records.md` | SOP 生效和培训矩阵检查 | SOP 未批准不得宣称培训完成。 |
| QA-DOC-4 变更/发布/归档 | `13-*`、`14-*`、`15-*` | release gate 与证据索引检查 | 工程 PASS 与 QA 批准是否分离。 |
| CODE-1 质量门禁 | 发布门禁脚本与后端状态读取 | `test_signature_quality_gate.py` | 缺字段必须 fail-closed。 |
| TEST-1 真实 E2E | Playwright DCC/eDHR 真实路径 | 测试租户脚本和导出包 | 不允许 mock、备份数据或测试专用 UI。 |

## 副作用与影响边界

发布门禁：新增质量包 gate 后，工程测试通过不再足以发布；缺 SOP、培训、变更单、QA 批准或恢复证据均应 BLOCKED。

变更冻结：签名、审计、归档、恢复任一控制面在 OQ/PQ 后发生变化，必须重开变更影响评估并重跑受影响验证。

历史数据：历史签名缺版本/hash 时只能标记 `HISTORICAL_UNBOUND`；不得后台补默认 hash 后宣称历史证据已验证。

培训：新增或变更电子签名、审计追踪、备份恢复 SOP 后，受影响角色完成培训前不得获得生产签名或审计审阅职责。

SOP：SOP 批准与系统发布互相依赖。系统未通过验证时 SOP 不能宣称已覆盖生产运行；SOP 未批准时系统不能进入质量批准发布。

备份恢复：恢复演练可以在验证环境证明可恢复性，但不得自动授权生产 destructive restore；生产恢复仍需数据 owner、发布 owner、备份恢复执行人批准。
