# MES 自动排产前置校验与零任务阻断证据

## 集成基线

- worktree：`D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-int-main-one-shot-integration`
- branch：`codex/20260622-int-main-one-shot-integration`
- base：backend 真正的 `int_main` 提交 `90159e05ca`

## 本次收口范围

- 自动排产 `apply` 在 preflight 出现阻断项时 fail fast，不再伪装为可继续应用。
- 批记录路线在缺少批次号、默认批记录无效等前置条件不满足时，preflight 明确返回阻断结果。
- 最晚开工约束导致零任务生成时，后端显式失败，不返回“应用成功但没有任务”的伪成功结果。
- 对应 `yudao-module-mes` 定向契约测试与服务测试同步更新。

## 验证命令

```powershell
mvn --% -f D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-int-main-one-shot-integration\pom.xml -pl yudao-module-mes -Dtest=MesProAutoScheduleAlgorithmContractTest,MesProAutoScheduleContractTest,MesProAutoScheduleServiceImplTest,MesProScheduleOrderPreflightServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

## 验证结果

- 结果：`BUILD SUCCESS`
- 通过：36
- 失败：0
- 错误：0
- 跳过：0

## 结论

当前 MES 自动排产与 preflight 阻断改动已经在 clean `int_main` 集成基线上独立成立，可进入真正的 backend `int_main` 收口阶段。
