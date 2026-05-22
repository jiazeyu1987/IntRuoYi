# Task: 电子批记录报表视觉保真优化

## Goal

让系统通过 `电子批记录 -> A 直接 doc` 重新生成的 Jimu 报表，在布局、分页节奏、列宽、行高、块结构、页头页脚、留白、跨行跨列关系上尽量接近源 Word 文档 `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc`，并且优先通过共享规则层修复，而不是针对单张报表硬编码。

## Scope

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-mes\src\main\java\cn\iocoder\yudao\module\mes\service\pro\batchrecordreport\**`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-mes\src\test\java\cn\iocoder\yudao\module\mes\service\pro\batchrecordreport\**`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-module-mes\src\test\java\cn\iocoder\yudao\module\mes\controller\admin\pro\batchrecordreport\**`
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\src\views\**` 中与 `电子批记录 -> A 直接 doc`、`清除电子批记录报表` 真实入口直接相关的页面
- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260522-electronic-batch-record-report-visual-fidelity-optimization\**`

## Non-Scope

- 不按某个报表标题、工序名、表编号硬编码布局补丁。
- 不通过替换对比口径、改截图或改前端展示逻辑来掩盖真实差异。
- 不引入 fallback、mock 成功、静默跳过或兼容分支。
- 不改动与电子批记录报表视觉求解无关的 showroom / DCC / 其他模块在途改动。

## Previous Task Check

- Previous same-repo task record: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260522-showroom-product-batch-cover-auto-resume\task.md`
- Status before this task: `Blocked due scope switch on 2026-05-22`
- Impact: 上一同仓任务已显式阻塞，不阻塞本次电子批记录报表视觉保真优化；本任务仍需避开当前仓库内无关 showroom 在途改动。

## Repository Status Check

- Repository: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`
- Current state: 仓库存在多组 showroom / SQL / AI 未提交改动。
- Impact: 本任务只允许修改电子批记录报表视觉规则、相关定向测试、必要的真实入口代码与本任务文档，不能覆盖无关改动。

## Milestones

1. 建立任务目录与工件，确认历史电子批记录布局任务、真实生成入口、源 Word 对比对象和当前阻塞条件。
2. 执行真实 `清除电子批记录报表 -> A 直接 doc` 生成，完成首轮差异盘点并按共享规则层拆分任务。
3. 先补失败测试，再按通用规则修改页型识别、行类型识别、版式求解、JSON 构建或视觉渲染规则。
4. 使用多个子 agent 并行处理彼此写入范围不冲突的优化方向，主 agent review 后只合入通用且风险可控的修改。
5. 跑定向测试、回归验证、重新真实生成并完成与源 Word 的再次对比。

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am "-Dtest=MesProBatchRecord*Test" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- 真实前端路径执行 `清除电子批记录报表 -> A 直接 doc` 后，重新打开生成结果并与 `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 对比页头、页脚、分页节奏、表头层级、明细块结构、列宽比例、行高块高、跨行跨列、空白格表现、汇总区与清场区位置比例。
- `python -X utf8 C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --workspace D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro --task-id 20260522-electronic-batch-record-report-visual-fidelity-optimization --mode preview`

## Current Status

Blocked due scope switch on 2026-05-22.

## Current Progress

- 已修复 live 生成前的两层跨租户唯一键阻塞：
  - `jimu_report.uniq_jmreport_code`
  - `mes_pro_batch_record_report.uk_mes_batch_record_report_sample_route_table`
- 已通过真实前端完成 `清空电子批记录报表 -> A 直接 .doc`，当前测试租户成功生成 15 张 Route A 报表。
- 已完成首轮真实视觉基线采集：
  - 源 Word PDF 页级截图位于 `artifacts/source-pdf-pages/`
  - 最新 Route A 生成清单与截图位于 `artifacts/route-a-baseline-manifest.json` 与 `artifacts/*.png`
- 已确认首轮不是单纯列宽微调问题，当前更上游的两个主差异为：
  1. Route A / Doc 解析后的表块顺序漂移，第 1 张报表错误落成 `装配及包装信息`，未保持源 Word 的前置产品信息/汇总结构。
  2. Jimu 预览中的大量填报控件叠压、遮挡、挤占表格空间，导致块高、留白、分页节奏明显偏离源 Word。
- 已完成第二轮 accepted 修改并重新 live 验证：
  - 第 1 张报表已恢复为 `产品信息`
  - `delete-all` 在当前测试租户已能真实删除 `15/15`
  - 紧凑填报网格页的控件尺寸与占位文案已有收敛，但仍未达到源 Word 保真目标
- 新发现：部分 live 报表右侧边界呈锯齿形，不同块的右侧结束线未保持统一，整体轮廓不是稳定矩形
- 已完成第三轮 accepted 修改并重新 live 验证：
  - `检测工序`、`光固Ⅱ`、`中包装` 等工序页的 live JSON 列越界已清零
  - 右侧结构性锯齿已从“超出声明列边界”收回到共享矩形预算内
  - 仍残留的主要问题转为 fillForm 密度过高导致的局部视觉不平整，而非结构越界

## Remaining Priority

1. 继续修正 JSON 构建 / ShapeRules / LayoutCalibrator 的共享控件布局规则，减少空白填报格数量感、恢复块高、留白与分页节奏。
2. 在已恢复矩形预算的前提下，继续压缩右侧与下方 fillForm 控件密度，减少局部边界的视觉起伏。
3. 建立更稳定的源 Word 页级对照采集方式，避免当前 PDF viewer 截图口径对分页细节判断的干扰。

## Scope Switch Blocker

- 2026-05-22 用户当前明确切换为“继续提交前后端代码”。
- 影响：本电子批记录报表视觉保真优化任务本轮暂停，不在当前提交任务中继续推进，也不纳入本次 Git 提交范围。
