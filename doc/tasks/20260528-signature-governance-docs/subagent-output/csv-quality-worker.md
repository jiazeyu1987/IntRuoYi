# Worker T3 输出：CSV/质量体系材料

## 检查过的证据

| 证据 | 结论 |
| --- | --- |
| `doc/tasks/20260527-edhr-production-grade-gap-audit/verification-report.md` | EDHR 生产级仍 `NO-GO`，CSV/验证包、SOP、培训、变更控制是明确 P1 差距。 |
| `docs/releases/20260524-int-ruoyi-ops-go-no-go.md` | G6-G11 中真实登录、样例文件、回滚/恢复触发、告警、责任矩阵存在 `BLOCKED`，发布批准必须 fail-closed。 |
| `doc/tasks/20260526-dcc-electronic-signature-hardening-docs/docs/*` | 已有 fail-closed 签名授权、证据 hash、锁定、历史 `HISTORICAL_UNBOUND` 和真实测试租户要求，可作为 CSV 控制输入。 |
| `doc/tasks/20260527-edhr-business-flow-repair/*` | 测试租户 eDHR 页面和接口验证通过，但正式环境仍有发布/权限 SQL/接口差距，不能当作质量批准。 |
| `doc/tasks/20260527-edhr-int-main-integration/verification-report.md` | 代码融合 PASS，但真实 UI E2E 仍需外部真实数据和凭据，PQ 必须保留 blocker。 |

## 写入文件

| 文件 | 状态 |
| --- | --- |
| `doc/tasks/20260528-signature-governance-docs/docs/quality/csv-quality-system-package.md` | 已写入 CSV/质量体系材料包设计。 |
| `doc/tasks/20260528-signature-governance-docs/subagent-output/csv-quality-worker.md` | 已写入本 worker 输出记录。 |

## BDD/TDD 记录

BDD: CSV 包缺质量批准时发布失败 -> Given 工程测试已通过但质量 owner、批准人、培训记录或变更单缺失, When release gate reviewer 检查电子签名治理增强发布包, Then 发布结论必须是 `BLOCKED`，不能声明质量体系批准完成。

RED: `Test-Path doc\tasks\20260528-signature-governance-docs\docs\quality\csv-quality-system-package.md` -> FAIL as expected before write, 文件缺失。

GREEN: 文档写入后应通过 `rg -n "URS|FRS|IQ|OQ|PQ|追溯矩阵|电子签名 SOP|审计追踪 SOP|备份恢复 SOP|培训记录|变更控制|发布批准|BDD:|RED:|GREEN:|REGRESSION:" doc\tasks\20260528-signature-governance-docs\docs\quality\csv-quality-system-package.md`。

REGRESSION: 主 reviewer 应在四个 worker 文档合并后运行任务级 `rg -n "BDD:|RED:|GREEN:|REGRESSION:|Design Blockers|Test Blockers|Reviewer Decision" doc\tasks\20260528-signature-governance-docs`，并运行任务文档中列出的产品/系统/验收校验脚本。

## 未决 blocker

| Blocker | 影响 |
| --- | --- |
| 质量 owner 未指定 | 质量包不能批准。 |
| URS/FRS/IQ/OQ/PQ/SOP 正式模板未批准 | 材料只能保持 draft，不能进入 `approved`。 |
| 质量批准人、业务 owner、发布负责人、release gate reviewer 未齐备 | 发布批准不能完成。 |
| 受影响角色培训证据未提供 | SOP 不得生效，生产签名/审计职责不得启用。 |
| 变更单 `changeControlId` 未创建 | 后续实现和发布不得进入批准。 |
| 隔离验证环境、真实测试数据、恢复权限未确认 | PQ、恢复演练和质量批准保持 `BLOCKED`。 |
| 发布门禁 G6-G11 仍有 `BLOCKED` 项 | 不得把工程测试通过等同于生产发布批准。 |

## 是否可提交 reviewer

可以提交 reviewer 做文档审查。当前产物满足 T3 写作范围，明确区分工程测试通过与质量体系批准，未声明法规认证完成，并把缺质量 owner、模板、批准人、培训、变更单、验证环境和发布门禁列为 blocker。

