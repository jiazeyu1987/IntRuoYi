# Data

`dcc_controlled_file_nas_transfer_task` 新增本地文件夹上传会话进度字段：

- `expected_file_count`
- `expected_total_bytes`
- `uploaded_file_count`
- `uploaded_total_bytes`
- `upload_completed_at`

Migration

- 新增 `sql/mysql/20260614_dcc_nas_local_folder_large_import.sql`，使用 `information_schema.COLUMNS` 和 prepared statement 逐列幂等添加。
- 同步更新 `sql/mysql/20260513_dcc_base_schema.sql`、`sql/mysql/20260523_dcc_nas_transfer_task.sql` 和测试库 `create_tables.sql`。

Safety

- 迁移只新增列，不删除、不清空、不改写业务数据。
- 计数字段默认 `0`，完成时间允许 `NULL`，兼容既有 NAS 转移任务。

Rollback

- 如需回滚功能，可停止调用新 API 并保留新增列；数据库列无破坏性写入。
- 若用户明确要求物理回滚，再单独评估删除新增列的影响。

BDD: 上传进度字段支持会话状态 -> Given 本地导入会话处于 `UPLOADING` / When 批次上传更新任务 / Then runtime schema 和测试 schema 都具备 expected/uploaded 进度列。

RED: mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileNasTransferServiceTest,DccControlledFileLocalFolderImportControllerTest,DccBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> FAIL, 缺少 `20260614_dcc_nas_local_folder_large_import.sql` 和进度列。

GREEN: mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileNasTransferServiceTest,DccControlledFileLocalFolderImportControllerTest,DccBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> PASS。

Verification

- `DccBaseSchemaTest.mysqlSchemaShouldSupportLocalFolderImportUploadProgressFields`
- 后端 Maven 指定测试命令已通过。

Blockers

- 未发现数据库 schema 阻塞项。
