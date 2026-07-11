# Verification Report

## Status
Completed

## Evidence
- RED：`mvn -pl yudao-module-mes "-Dtest=MesDvMachineryProcessServiceImplTest#getMachineryProcessListByMachineryIdsAndProcessIds_prefersExplicitTargetCapacityOverLegacyAlias" test` 失败，复现旧别名与显式当前目标产能行重复映射后返回 2 行。
- GREEN：同一定向测试通过，仅返回显式当前目标产能行。
- REGRESSION：`mvn -pl yudao-module-mes "-Dtest=MesDvMachineryProcessServiceImplTest,MesMdWorkstationCapacityServiceTest,MesProRouteProcessServiceImplTest" test` 通过，19 tests。
- RUNTIME：本机 `int_main` 后端重启后健康检查 `UP`，运行态 class hash 与本地编译产物一致。
- E2E/API：测试租户真实登录后使用同报错载荷调用预览重排接口，返回业务校验错误且不再出现 `系统异常` 或 `设备工序产能存在冲突`；因原载荷工单 ID 不属于测试租户，未做跨租户写入验证。
- CLOSEOUT：`task-closeout-cleanup` preview/apply 均通过；当前仓库为主工作区 `int_main`，无需 worktree 融合或删除。
