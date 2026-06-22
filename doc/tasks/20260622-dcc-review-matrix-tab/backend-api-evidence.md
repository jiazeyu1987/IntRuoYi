# DCC 审阅矩阵页签后端与运行时权限改造证据

## 集成基线

- worktree：`D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-int-main-one-shot-integration`
- branch：`codex/20260622-int-main-one-shot-integration`
- base：backend 真正的 `int_main` 提交 `a66fea0db6`

## 本次收口范围

- 文件类别控制器新增审阅矩阵页签列表与删除接口
- 审阅矩阵服务新增 review-matrix rows 和 delete matrix 能力
- REVIEW/APPROVE 手工权限规则禁止双真源
- 审阅/批准与待审预览权限改为 route snapshot 真值
- 对应 DCC 定向测试与建表脚本补齐

## 验证命令

```powershell
mvn --% -f D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-int-main-one-shot-integration\pom.xml -pl yudao-module-dcc -Dtest=DccCategoryApprovalMatrixAdminServiceImplTest,DccCategoryPermissionAdminServiceImplTest,DccControlledFileWorkflowServiceImplTest,DccControlledFileQueryServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

## 验证结果

- 结果：`BUILD SUCCESS`
- 通过：127
- 失败：0
- 错误：0
- 跳过：0

## 结论

当前后端 DCC 审阅矩阵改动已经在 clean `int_main` 集成基线上独立成立，可进入真正的 `int_main` 收口阶段。
