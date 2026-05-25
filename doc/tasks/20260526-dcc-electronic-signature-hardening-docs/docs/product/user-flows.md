# User Flows: DCC 电子签名强化

## Purpose and Scope

本文定义 DCC 电子签名强化后的主要用户路径、替代路径和错误路径。范围限于 DCC 文控中心、受控文件详情页、电子签名管理页、授权管理页和导出/归档证据查看。

## Evidence Reviewed

- `yudao-ui-admin-vue3/src/views/dcc/controlled-file/detail/index.vue`
- `yudao-ui-admin-vue3/src/views/dcc/controlled-file/detail/approval-actions.ts`
- `yudao-ui-admin-vue3/src/views/dcc/controlled-file/signatures/index.vue`
- `yudao-ui-admin-vue3/src/api/dcc/controlledFile/signatures.ts`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/signature`
- `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`

## Primary User Flows

Flow 1: 管理员启用签名授权

1. 管理员进入 DCC 电子签名管理。
2. 打开“签名授权”页签。
3. 搜索目标用户。
4. 点击启用授权。
5. 输入授权原因。
6. 系统保存授权状态并生成授权审计。
7. 页面刷新显示“已启用”和最近变更信息。

Flow 2: 审批人完成审核或批准签名

1. 审批人从 DCC 待办或文件详情进入受控文件详情。
2. 页面显示当前审批阶段和可处理任务。
3. 审批人点击“审核通过”或“批准通过”。
4. 系统弹出签名确认框，显示文件编号、版本、签名含义和密码输入框。
5. 审批人输入当前登录密码和意见。
6. 系统校验授权、锁定状态、密码、文件版本、文件摘要和证据摘要。
7. 签名成功后审批动作提交，签名留痕显示新增记录。

Flow 3: QA 查看签名证据

1. QA 进入 DCC 电子签名管理。
2. 在“签名记录”页签按文件编号、版本或签名人查询。
3. 打开签名记录详情。
4. 查看签名人、动作、含义、版本、摘要、证据校验状态和审批意见。
5. 如需进一步核验，点击校验证据。

Flow 4: 导出或归档签名证据

1. 用户进入受控文件详情或归档页面。
2. 选择导出受控副本或归档证据。
3. 系统生成包含签名清单和摘要信息的材料。
4. 用户下载后可看到签名人、签名时间、签名含义、文件摘要和证据摘要。

## Alternate Flows

- 授权管理员停用用户授权：路径与启用相同，但目标状态为停用，系统要求停用原因。
- 审批人驳回文件：签名弹窗要求填写驳回原因，签名含义为 `REJECT`。
- 历史签名记录查看：缺少摘要字段的记录展示为历史记录，并明确不可完成新证据校验。
- 锁定用户解锁：管理员在授权页查看锁定原因并按策略解除锁定。

## Error Flows

- 用户未授权：签名提交失败，提示当前用户未开通 DCC 电子签名授权。
- 授权停用或锁定：签名提交失败，提示授权停用或签名已锁定。
- 密码错误：签名提交失败，密码输入框显示错误，系统记录失败审计。
- 文件摘要缺失：签名提交失败，提示签名证据前置条件缺失。
- 证据摘要生成失败：签名提交失败，签名记录不得落库。
- 授权变更原因为空：授权变更提交失败，要求填写原因。
- 普通 BPM 审批入口审批 DCC 任务：系统提示返回 DCC 文控中心完成电子签名。

## Out-of-Scope Flows

- 第三方 CA 证书签名。
- 批量授权导入。
- 移动端签名。
- 非 DCC BPM 流程签名。
- 使用备份数据或 mock 数据执行 E2E。

## Open Questions

- 是否需要在一期提供“批量授权初始化”页面。
- 是否需要 QA 用户只读访问签名授权审计。
- 导出材料中摘要展示完整值还是短码加详情页链接。
