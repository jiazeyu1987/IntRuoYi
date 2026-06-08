# Execution Log

BDD: 对象级增量备份复用未变化对象 -> Given B1 已生成对象 manifest 和 object-store / When DCC 文件未变化并执行 B2 / Then B2 生成新 manifest，未变化对象计入 reused，复制计划不包含未变化对象。

BDD: 新增对象进入新备份点 -> Given 测试租户通过真实 DCC 前端路径新增文件 B / When 执行 B3 / Then B3 manifest 包含文件 B，object-store 只新增 B 对应对象，文件 A 不重复复制。

BDD: 修改对象生成可恢复新版本 -> Given 文件 B 已存在 / When 通过真实 DCC 前端路径修改 B 并执行 B4 / Then B4 manifest 指向 B 的新 repositoryKey，恢复到 B4 时内容为修改后内容。

BDD: 删除对象在新恢复点消失但历史可恢复 -> Given B3/B4 历史恢复点仍在保留范围内 / When 通过真实 DCC 前端路径删除 B 并执行 B5 / Then B5 manifest 体现删除，恢复 B5 不出现 B，恢复 B3/B4 仍可得到对应历史版本。

BDD: 恢复前校验环境和完整性 -> Given 运维选择测试服备份点 / When 执行恢复 / Then 校验 imageTag、MySQL 链、对象 manifest 引用、checksums 和测试服健康检查，且目标证明为 `172.30.30.58`。

BDD: 保留策略只清理合法备份数据 -> Given BackupPackage 中存在过期恢复点和未被保留 manifest 引用的对象 / When 执行保留策略 / Then 只清理合法备份点和孤立对象，不触碰 ReleasePackage、NAS 根目录、挂载或业务目录。

## 现状检查

- 已检查旧任务 `20260606-runtime-backup-object-key-archive`：它解决的是对象 key 特殊字符导致 tar 归档失败的问题，仍属于全量对象 tar 思路，不满足本任务对象级增量 manifest 要求。
- 已检查旧任务 `20260606-runtime-console-build-test-backup-release`：它证明了旧 UI 备份和恢复链路可执行，但不是 B1-B5 连续增量验收。
- 已检查当前后端工作区：`script/backup-ops` 已存在未提交的增量 manifest、BackupPackage 根目录、恢复 stage 和保留策略相关半成品，需要用 RED/GREEN 收敛。

RED: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "incremental_object_copy_plan_excludes_reused_and_deleted_objects"` -> FAIL，预期原因：`New-BackupOpsObjectCopyPlan` 仍把 `changeType=reused` 的 `repo-d1` 放入复制计划，不满足“未变化对象不得重复复制”。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "incremental_object_copy_plan_excludes_reused_and_deleted_objects"` -> PASS。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q` -> PASS，60 passed。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_linux_runtime_ports.py -q` -> PASS，25 passed。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py script/tests/test_backup_ops_linux_runtime_ports.py -q` -> PASS，91 passed。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest,RuntimeOpsGuideServiceImplTest,RuntimeControlHighRiskActionContractTest,RuntimeControlServiceImplTest,RuntimeRestoreCandidateServiceImplTest" test` -> PASS，79 tests。

CLOSEOUT: `python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260608-backup-incremental-manifest-short-loop --mode preview` -> PASS，无删除项、无阻塞、无警告。

BLOCKED: 测试服 `172.30.30.58` 使用测试租户 DCC 真实路径完成 B1-B5 连续备份与 B3/B4/B5 恢复闭环证据仍缺失，本任务不能声明完整验收完成。

RED: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "manifest_declares_complete_recovery_set or manifest_blocks_success_without_test_target_proof or manifest_accepts_incremental_object_inventory_marker or sync_backup_to_test_server_targets_nas_backup_root"` -> FAIL，预期原因：manifest 未写入 `targetEnvironment` / `targetHost`，`production/172.30.30.57` 仍可生成 success manifest，且数据同步阶段会提前上传 `manifest.json`。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "manifest_declares_complete_recovery_set or manifest_blocks_success_without_test_target_proof or manifest_accepts_incremental_object_inventory_marker or sync_backup_to_test_server_targets_nas_backup_root"` -> PASS，4 passed。

RED: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "restore_candidate_scan_accepts_remote_nas_manifest_inventory or restore_candidate_scan_skips_manifest_without_test_target_proof or restore_candidate_scan_limits_remote_probe_to_selected_backup_id"` -> FAIL，预期原因：恢复候选扫描仍接受缺少 `targetEnvironment=test` / `targetHost=172.30.30.58` 证明的旧 manifest。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "restore_candidate_scan_accepts_remote_nas_manifest_inventory or restore_candidate_scan_skips_manifest_without_test_target_proof or restore_candidate_scan_limits_remote_probe_to_selected_backup_id"` -> PASS，3 passed。

RED: `python -X utf8 -m pytest script/tests/test_backup_ops_linux_runtime_ports.py -q -k "linux_backup_manifest_declares_complete_recovery_set or linux_backup_manifest_blocks_success_without_test_target_proof"` -> FAIL，预期原因：Linux manifest 未写入目标环境证明，且 prod/172.30.30.57 未被 `write_manifest` 阻断。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_linux_runtime_ports.py -q -k "linux_backup_manifest_declares_complete_recovery_set or linux_backup_manifest_blocks_success_without_test_target_proof"` -> PASS，2 passed。

BLOCKED-EVIDENCE: `backup-now -TargetEnvironment test` 旧进程 `backupId=20260608-112415` 使用修复前模块启动；本地 manifest 为 `syncedToTestServer=false` 且缺少 `targetEnvironment/targetHost`，不得作为 B1 验收点。该进程只连接测试服 `172.30.30.58`，等待其自然结束后重新执行 B1。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py script/tests/test_backup_ops_linux_runtime_ports.py -q` -> PASS，88 passed。

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeRestoreCandidateServiceImplTest" test` -> FAIL，预期原因：Java 恢复候选仍把缺少 `targetEnvironment=test` / `targetHost=172.30.30.58` 的 manifest 判为 AVAILABLE。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeRestoreCandidateServiceImplTest" test` -> PASS，13 tests。

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest" test` -> FAIL，预期原因：运行控制台备份点列表仍把缺少目标证明的 manifest 判为 RECOVERABLE。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest" test` -> PASS，6 tests。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest,RuntimeOpsGuideServiceImplTest,RuntimeControlHighRiskActionContractTest,RuntimeControlServiceImplTest,RuntimeRestoreCandidateServiceImplTest" test` -> PASS，79 tests。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsGuideServiceImplTest,RuntimeControlHighRiskActionContractTest,RuntimeControlServiceImplTest,RuntimeRestoreCandidateServiceImplTest" test` -> PASS，72 tests。

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest" test` -> FAIL，预期原因：`RuntimeControlBackupPointRespVO` 还没有暴露 `imageTag`、`backupMode`、保留策略和对象增量统计字段。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest" test` -> PASS，5 tests。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py script/tests/test_backup_ops_linux_runtime_ports.py -q` -> PASS，85 passed。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeBackupDrillServiceImplTest,RuntimeOpsGuideServiceImplTest,RuntimeControlHighRiskActionContractTest,RuntimeControlServiceImplTest,RuntimeRestoreCandidateServiceImplTest" test` -> PASS，77 tests。

RED: `mvn -pl yudao-module-infra -Dtest=RuntimeRestoreCandidateServiceImplTest test` -> FAIL，预期原因：运行控制台恢复候选仍把 `objects/manifest-object-inventory.json` 当目录校验，且旧 `objects/objects-yudao.tar` 仍被视为可恢复对象快照。

GREEN: `mvn -pl yudao-module-infra -Dtest=RuntimeRestoreCandidateServiceImplTest test` -> PASS，12 tests。

RED: `python -X utf8 -m pytest script/tests/test_backup_ops_linux_runtime_ports.py -q -k "linux_backup_manifest_declares_complete_recovery_set"` -> FAIL，预期原因：Linux 本地 manifest 仍把对象快照写为 `objects/yudao/`，没有使用 `objects/manifest-object-inventory.json`。

RED: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "backup_ops_manifest_carries_incremental_object_inventory_and_stats"` -> FAIL，预期原因：`ReportOps.psm1` 默认对象快照仍是旧 `objects/objects-yudao.tar`。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_linux_runtime_ports.py -q -k "linux_backup_manifest_declares_complete_recovery_set"` -> PASS。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "backup_ops_manifest_carries_incremental_object_inventory_and_stats"` -> PASS。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q` -> PASS，60 passed。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_linux_runtime_ports.py -q` -> PASS，25 passed。

RED: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "mysql_dump_command_spec_writes_directly_to_remote_backup_package or backup_mysql_export_records_remote_nas_dump_path_for_test_target or backup_ops_manifest_accepts_remote_mysql_dump_proof"` -> FAIL，预期原因：MySQL dump 仍要求本机 `OutputPath`，`Export-BackupOpsMySqlDump` 未使用测试服 BackupPackage 远端路径，manifest 无本地 dump 时把恢复集判为 `BLOCKED`。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py -q -k "mysql_dump_command_spec_writes_directly_to_remote_backup_package or backup_mysql_export_records_remote_nas_dump_path_for_test_target or backup_ops_manifest_accepts_remote_mysql_dump_proof"` -> PASS，3 passed。

GREEN: `python -X utf8 -m pytest script/tests/test_backup_ops_tooling.py script/tests/test_backup_ops_linux_runtime_ports.py -q` -> PASS，91 passed。

B1-EVIDENCE: `backupId=20260608-121507`，manifest `/mnt/nas/Backup/BackupPackage/20260608-121507/manifest/manifest.json`，目标证明 `targetEnvironment=test`、`targetHost=172.30.30.58`，`imageTag=20260607_232258`，`recoverySet.status=COMPLETE`，MySQL dump `mysql/ruoyi-vue-pro.sql.gz` 大小 `4085435867` bytes，object inventory `/mnt/nas/Backup/BackupPackage/20260608-121507/objects/manifest-object-inventory.json`，对象统计 `added=0 modified=0 deleted=0 reused=2`，checksums sha256 `f2ab862f5a68254b9b37bbc6b5e47658d3870a0d60b984f847cee10592977429`。

GREEN: `node tests\e2e\dcc-restore-verify.e2e.js` with `DCC_BACKUP_E2E_BASE_URL=http://172.30.30.58:8081` and present file A `2054545668044049602` -> PASS，测试租户 `aoteman` 真实前端登录后 A 可访问，`canPreview=true`，`previewFileName=empty.docx`。
