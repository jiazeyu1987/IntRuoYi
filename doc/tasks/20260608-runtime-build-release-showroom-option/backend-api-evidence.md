# Backend API Evidence

## Scope

运行控制台构建发布包动作新增 `includeShowroomBuildPackage` 布尔决策，并在发布包候选中暴露 manifest 组件范围。

## Contract

- `RuntimeControlActionReqVO.includeShowroomBuildPackage`：`build-release` 必填，非构建动作传入即失败。
- `RuntimeControlReleasePackageRespVO.component`：发布包组件范围。
- `RuntimeControlReleasePackageRespVO.includeShowroomBuildPackage`：发布包是否包含 Website/展厅构筑包。

## Validation

缺少构建决策时 fail fast；发布包 manifest 缺少 `component` 或 `includeShowroomBuildPackage` 时不进入可选发布包列表。

BDD: 默认构建发布包不包含展厅构筑包 -> Given 运维打开“构建发布包”弹窗 / When 未勾选“发布展厅构筑包”并提交 / Then 请求携带 `includeShowroomBuildPackage=false`，后端构建命令使用 `-Component intruoyi`。

BDD: 选中展厅构筑包构建完整发布包 -> Given 运维已确认发布展厅构筑包 / When 提交构建发布包 / Then 请求携带 `includeShowroomBuildPackage=true`，后端构建命令使用 `-Component full`。

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest" test` -> FAIL，缺少新 VO 字段和响应字段。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest" test` -> PASS，53 tests。

## Verification

目标后端单测已覆盖必填校验、非构建动作拒绝、`-Component intruoyi/full` 命令参数、safeParameters 与 manifest 组件字段读取。

## Blockers

无后端阻塞；本任务未访问或修改测试服、备份服务器或正式服务器。
