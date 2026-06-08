# Frontend Feature Evidence

## Feature

运行控制台“构建发布包”弹窗新增“发布展厅构筑包”复选项，默认未选中；勾选时弹出覆盖服务器展厅数据确认，取消后恢复未选中。

## Acceptance

- 默认未勾选。
- 勾选时提示 `当前选中的展厅构筑包会覆盖服务器的展厅数据，是否继续？`。
- 取消提示后复选框回到未选中；确认后保持选中。
- 构建发布包请求体带 `includeShowroomBuildPackage`。

BDD: 勾选展厅构筑包需要覆盖确认 -> Given 运维打开“构建发布包”弹窗 / When 勾选“发布展厅构筑包” / Then 前端提示覆盖服务器展厅数据，取消时恢复未选中，确认时保持选中。

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest" test` 与脚本静态测试先锁定缺少字段和组件范围；前端随后补充静态回归，防止请求字段和弹窗文案丢失。

GREEN: `node tests\e2e\runtime-control-build-release-showroom-option-static.spec.js` -> PASS。

GREEN: `$env:NODE_OPTIONS='--max-old-space-size=8192'; pnpm ts:check` -> PASS。

GREEN: Playwright 本机 `http://localhost:8081` 登录 `芋道源码/admin`，打开运行控制台，点击“构建发布包” -> PASS，默认未选、取消回滚、确认保持选中；未点击提交，未触发实际构建发布。

## Verification

已用静态回归、类型检查和真实浏览器路径验证前端交互。首次 `pnpm ts:check` 使用默认 Node 堆内存时 OOM，设置 `NODE_OPTIONS=--max-old-space-size=8192` 后通过。

## Blockers

无前端功能阻塞；本地 Vite 首次出现过 `Outdated Optimize Dep`，已用 `--force` 重启 dev server 后完成验证。
