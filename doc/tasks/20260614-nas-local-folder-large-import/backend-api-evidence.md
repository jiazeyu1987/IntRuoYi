# Scope

为 DCC NAS 转移服务新增本地大文件夹导入三段式 API：创建上传会话、上传批次、完成会话。

Contract

- `POST /dcc/controlled-files/local-folder-import/sessions`：创建 `sourceType=LOCAL_FOLDER`、`status=UPLOADING` 任务，记录 expected/uploaded 进度。
- `POST /dcc/controlled-files/local-folder-import/sessions/{taskId}/batches`：校验任务归属、状态、根目录、路径重复和进度上限后保存批次文件并追加任务项。
- `POST /dcc/controlled-files/local-folder-import/sessions/{taskId}/complete`：上传进度与 expected 完全一致后切换为 `WAITING` 并触发既有后台导入。

Validation

- `UPLOADING` 算作活跃任务，阻止并发导入；调度器只处理 `WAITING`。
- 批次上传不访问 NAS，不采集 ACL，不调用受控文件提交服务。
- 任务不存在、非本人任务、非本地文件夹任务、非 `UPLOADING` 状态、路径非法或进度越界均 fail fast。

BDD: 完成上传触发后台任务 -> Given 已上传文件数等于 expectedFileCount 且字节数等于 expectedTotalBytes / When 调用完成接口 / Then 后端把任务状态切换为 `WAITING` 并触发后台 DCC 导入。

RED: mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileNasTransferServiceTest,DccControlledFileLocalFolderImportControllerTest,DccBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> FAIL, 缺少新 VO、接口、进度字段和迁移脚本。

GREEN: mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileNasTransferServiceTest,DccControlledFileLocalFolderImportControllerTest,DccBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> PASS。

Verification

- `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileNasTransferServiceTest,DccControlledFileLocalFolderImportControllerTest,DccBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`

Blockers

- 未发现后端 API 阻塞项。
