# 任务：主工作区未提交改动清理

## 任务目标

- 清理 `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro` 主工作区 `int_main` 上的未提交改动。
- 对可确认属于已完成任务的改动进行单独提交。
- 对无法安全自动提交的改动显式记录阻塞、原因与影响。

## 非目标

- 不回退、覆盖或删除无法确认归属的用户改动。
- 不把多个高风险代码任务强行合并成一个提交。
- 不对未完成任务做伪完成提交。

## 前序任务检查

- 已检查上一轮与主分支融合相关任务：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260523-showroom-version-center-impl\ruoyi-vue-pro\doc\tasks\20260524-showroom-version-center-int-main-merge\task.md`
- 状态：`阻塞`
- 影响：当前任务就是为解除其“主工作区脏状态”阻塞而执行。

## 里程碑

- [x] M1：建立任务记录并盘点当前未提交改动。
- [ ] M2：识别可安全单独提交的已完成任务改动。
- [ ] M3：逐批提交可确认改动。
- [x] M4：记录剩余无法自动处理的阻塞。

## 预期验证

- 每一批提交前后都记录 `git status --short` 变化。
- 每一批提交只包含同一类、可解释的任务改动。
- 若无法安全提交，必须写明具体路径、原因和影响。

## 当前状态

- 状态：阻塞
- 已完成：
  - 已建立任务记录
  - 已确认主工作区存在大量未跟踪任务目录与少量已跟踪改动，已先按任务完成度分组
  - 已提交一批已完成图片任务产物：`1aa1e6d060` `任务: 补提交已完成图片任务产物`
- 待完成：
  - 等待用户决定如何处理剩余未完成任务
- 阻塞与影响：
  - `doc/tasks/20260524-degradable-magnesium-alloy-bone-plate-list-card/` 仍为 `In Progress`，且工作区还有对应未跟踪 PNG `yudao-module-showroom/output/imagegen/degradable-magnesium-alloy-bone-plate-list-card.png`；当前无法在不推断任务完成度的前提下安全提交或删除
  - `doc/tasks/20260524-zebra-guide-wire-list-card/` 仍为 `Blocked`，未生成最终 PNG；当前无法替用户决定是保留阻塞记录还是直接删除
