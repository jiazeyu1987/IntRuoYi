# Execution Log

BDD: 上传人派生岗位不能再保存固定用户 -> Given DCC 审批岗位 `编制人直接主管`、`部门负责人`、`部门授权代表` 属于上传人派生岗位 / When 管理员尝试把具体用户保存为这些岗位的固定分配 / Then 后端返回明确失败并拒绝落库

BDD: 上传时按提交人上下文解析直接主管和部门负责人 -> Given 上传人存在所属部门与可解析的部门负责人 / When 用户提交 DCC 文件并解析审批路线 / Then `编制人直接主管`、`部门负责人` 使用上传人的部门上下文解析实际审批人 / And 缺少可解析负责人时失败

BDD: 缺少部门授权代表真实来源时必须阻塞 -> Given 当前组织模型没有可确认的 `部门授权代表` 运行时来源 / When 审批路线需要该岗位 / Then 后端明确报告缺少前置来源 / And 不回退到旧固定人物分配

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc "-Dtest=DccApprovalPositionRuntimeResolverTest,DccApprovalPositionAdminServiceImplTest,DccControlledFileWorkflowServiceImplTest,DccApprovalRouteAdminServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL before implementation, DCC services still used static assignment resolution.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc "-Dtest=DccApprovalPositionRuntimeResolverTest,DccApprovalPositionAdminServiceImplTest,DccControlledFileWorkflowServiceImplTest,DccApprovalRouteAdminServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
