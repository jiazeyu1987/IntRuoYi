# 执行日志

## 2026-05-26 初始化

BDD: Gate1 NAS ACL 读取能力验证 -> Given 当前 NAS 浏览服务只支持目录枚举和文件读取 / When 开始实现权限快照能力 / Then 必须先用失败测试证明 ACL 读取接口缺失，再最小实现 ACL 能力检测与读取；如果 SMBJ 或 NAS 账号无法读取 ACL，必须 fail fast 并记录 BLOCKER。

RED: Gate1 尚未开始 -> FAIL, 尚未写入 NAS ACL 读取能力 RED 测试，不能进入 Gate2。

## 2026-05-26 Gate1 RED

- task id: T1
- changed paths:
  - `yudao-module-infra/src/test/java/cn/iocoder/yudao/module/infra/service/file/NasBrowserServiceImplTest.java`
- implemented behavior: 新增 NAS ACL 读取期望测试，覆盖路径规范化、SecurityDescriptor 到 DTO 的字段保留、ACE 顺序、ALLOW/DENY、inherited 标记、accessMask 和 ACL 读取失败错误码。
- validation commands:
  - `mvn -pl yudao-module-infra -Dtest=NasBrowserServiceImplTest test`
- validation results:
  - `RED: mvn -pl yudao-module-infra -Dtest=NasBrowserServiceImplTest test -> FAIL, testCompile 找不到 FILE_NAS_ACL_READ_FAILED、NasAclReadResult、NasAclAce、NasBrowserService#readDirectoryAcl(String)、NasBrowserServiceImpl#toAclReadResult(String, SecurityDescriptor)，符合 Gate1 RED 预期。`
- covered acceptance ids:
  - AC-01
  - AC-02
  - AC-07
- known risks or blockers: 真实 NAS ACL 读取尚未验证，Gate1 不能放行到 Gate2。

## 2026-05-26 Gate1 GREEN

- task id: T2
- changed paths:
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/enums/ErrorCodeConstants.java`
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/NasBrowserService.java`
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/NasBrowserServiceImpl.java`
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/NasAclAce.java`
  - `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/file/NasAclReadResult.java`
- implemented behavior: 最小实现 NAS 目录 ACL 读取接口、ACL DTO、权限读取错误码、SecurityDescriptor 到 DTO 的字段保留，以及 SMBJ `DiskShare#getSecurityInfo` OWNER/GROUP/DACL 读取；ACL 读取失败明确映射到 `FILE_NAS_ACL_READ_FAILED`，未进入 Gate2、快照表、任务、身份映射、恢复预览、前端或 SQL。
- validation commands:
  - `mvn -pl yudao-module-infra -Dtest=NasBrowserServiceImplTest test`
- validation results:
  - `RED: mvn -pl yudao-module-infra -Dtest=NasBrowserServiceImplTest test -> FAIL, testCompile 找不到 FILE_NAS_ACL_READ_FAILED、NasAclReadResult、NasAclAce、NasBrowserService#readDirectoryAcl(String)、NasBrowserServiceImpl#toAclReadResult(String, SecurityDescriptor)，符合 T1 RED 预期。`
  - `GREEN: mvn -pl yudao-module-infra -Dtest=NasBrowserServiceImplTest test -> PASS, Tests run: 10, Failures: 0, Errors: 0, Skipped: 0。`
  - `REGRESSION: mvn -pl yudao-module-infra -Dtest=NasBrowserServiceImplTest test -> PASS, 现有 NAS 列表、连接测试、目录树和文件读取测试保持通过。`
GREEN: mvn -pl yudao-module-infra -Dtest=NasBrowserServiceImplTest test -> PASS, Tests run: 10, Failures: 0, Errors: 0, Skipped: 0。
- covered acceptance ids:
  - AC-01
  - AC-02
- known risks or blockers: T2 未做真实 NAS 环境验证，留待 T3；无阻塞影响当前 Gate1 GREEN 单测通过。

## 2026-05-26 Gate1 真实 NAS 验证与 reviewer 放行

- task id: T3
- changed paths:
  - `doc/tasks/20260526-nas-permission-snapshot-restore-implementation/test-report.md`
- implemented behavior: 独立测试 agent 复核 Gate1 GREEN，主 reviewer 在测试服务器 backend 容器内使用当前 `app.jar` 的 SMBJ 依赖编译临时探针，读取真实测试 NAS 配置并对业务目录执行 `DiskShare#getSecurityInfo`。
- validation commands:
  - `mvn -pl yudao-module-infra -Dtest=NasBrowserServiceImplTest test`
  - `mvn -pl yudao-module-infra test`
  - `ssh root@172.30.30.58`，在 `intruoyi-backend` 容器 `/tmp/nas-acl-probe` 临时编译运行 SMBJ ACL 探针，随后删除临时目录。
- validation results:
  - `GREEN: mvn -pl yudao-module-infra -Dtest=NasBrowserServiceImplTest test -> PASS, Tests run: 10, Failures: 0, Errors: 0, Skipped: 0。`
  - `REGRESSION: mvn -pl yudao-module-infra test -> PASS, Tests run: 197, Failures: 0, Errors: 0, Skipped: 10。`
  - `GREEN: TC-G1-REAL-NAS -> PASS, 测试服 NAS 配置为 server=172.30.30.4、share=质量体系文件、username=ceshi、path=1. QMS documents；SMBJ 成功认证并读取 SecurityDescriptor，ownerSidPresent=true，groupSidPresent=true，daclPresent=true，aceCount=124，inheritedAceCount=23，firstAce type=ACCESS_ALLOWED_ACE_TYPE，flags=[CONTAINER_INHERIT_ACE, OBJECT_INHERIT_ACE]，trusteeSidPresent=true。`
  - `CLEANUP: ssh root@172.30.30.58 "docker exec intruoyi-backend sh -lc 'rm -rf /tmp/nas-acl-probe'" -> PASS。`
- covered acceptance ids:
  - AC-01
  - AC-02
  - AC-07
- known risks or blockers: `#recycle` 目录 ACL 读取返回 `STATUS_ACCESS_DENIED`，说明后续正式快照采集必须对被选中目录及子目录 fail fast 记录 blocker，不能把不可读目录视为成功；Gate1 读取能力本身已通过。Gate2 尚未开始，不能进入正式恢复开发。

## 2026-05-26 Gate2 RED

BDD: DCC 运行时详情必须叠加目录查询权限 -> Given 普通用户拥有文件类别 VIEW 权限但目录 QUERY 授权目录集合不包含该文件目录 / When 用户打开受控文件详情 / Then 系统必须抛出 `CONTROLLED_FILE_ACCESS_DENIED`，不得仅凭类别 VIEW 放行详情。

BDD: DCC 运行时预览必须叠加目录预览权限 -> Given 普通用户拥有文件类别 VIEW 权限且文件为 ACTIVE 并有 publishedFileId，但目录 PREVIEW 授权目录集合不包含该文件目录 / When 用户读取预览文件 / Then 系统必须拒绝并记录 `ACCESS_DENIED` 审计。

BDD: DCC 运行时下载必须叠加目录下载权限 -> Given 普通用户拥有文件类别 DOWNLOAD 权限且文件为 ACTIVE 并有 publishedFileId，并已确认下载警告，但目录 DOWNLOAD 授权目录集合不包含该文件目录 / When 用户下载文件 / Then 系统必须拒绝并记录 `ACCESS_DENIED` 审计。

BDD: DCC 详情动作权限必须来自目录访问规则和类别权限交集 -> Given 普通用户类别 VIEW/DOWNLOAD 均允许且目录 QUERY 允许，但目录 PREVIEW/DOWNLOAD 不允许 / When 用户查看受控文件详情 / Then 返回详情中的 `canPreview` 与 `canDownload` 必须为 false。

- task id: Gate2-RED
- changed paths:
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceTest.java`
  - `doc/tasks/20260526-nas-permission-snapshot-restore-implementation/execution-log.md`
- validation commands:
  - `mvn -pl yudao-module-dcc -Dtest=DccControlledFileQueryServiceTest test`
- validation results:
  - `RED: mvn -pl yudao-module-dcc -Dtest=DccControlledFileQueryServiceTest test -> FAIL, Tests run: 22, Failures: 4, Errors: 0, Skipped: 0。失败用例为 getControlledFile_deniedWhenDirectoryCanQueryFalseEvenWithCategoryView、readPreviewFile_activeFileDeniedWhenDirectoryCanPreviewFalseEvenWithCategoryView、readDownloadFile_activeFileDeniedWhenDirectoryCanDownloadFalseEvenWithCategoryDownload、getControlledFile_setsCanPreviewAndCanDownloadFromDirectoryAccessRules。失败原因分别为详情未抛 CONTROLLED_FILE_ACCESS_DENIED、预览未抛 CONTROLLED_FILE_ACCESS_DENIED、下载未抛 CONTROLLED_FILE_ACCESS_DENIED、详情 canPreview 仍为 true，均指向当前生产实现未在详情和二进制读取中叠加目录 QUERY/PREVIEW/DOWNLOAD enforcement。`
- covered acceptance ids:
  - Gate2-DCC-DETAIL-QUERY
  - Gate2-DCC-PREVIEW-DIRECTORY
  - Gate2-DCC-DOWNLOAD-DIRECTORY
  - Gate2-DCC-DETAIL-ACTION-FLAGS
- known risks or blockers: Gate2 当前处于 RED，不能进入正式恢复开发；需实现 agent 在生产代码中补齐目录 QUERY/PREVIEW/DOWNLOAD enforcement 后再运行 GREEN。

## 2026-05-26 Gate2 GREEN

- task id: Gate2-GREEN
- changed paths:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceImpl.java`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceTest.java`
  - `doc/tasks/20260526-nas-permission-snapshot-restore-implementation/execution-log.md`
- implemented behavior: 在受控文件详情、预览与下载运行时权限中叠加目录访问规则；普通用户详情需类别 VIEW 与目录 QUERY 同时满足；预览需既有类别/状态规则与目录 PREVIEW 同时满足；下载需既有类别/状态规则与目录 DOWNLOAD 同时满足，`INT/RE` 系统记录开放逻辑也不能绕过目录 DOWNLOAD。目录管理员/访问规则管理员继续通过 `hasDirectoryManagementPermission` 管理放行。未实现 NAS 权限快照表、身份映射、恢复预览、恢复应用、前端或 SQL。
- test adaptation: 仅为既有正向单测补齐目录授权默认 mock 与目录 ID fixture，使旧用例显式满足新增目录权限前置条件；未削弱 Gate2 RED 新增断言。
- validation commands:
  - `mvn -pl yudao-module-dcc -Dtest=DccControlledFileQueryServiceTest test`
  - `mvn -pl yudao-module-dcc test`
- validation results:
  - `RED: mvn -pl yudao-module-dcc -Dtest=DccControlledFileQueryServiceTest test -> FAIL, Tests run: 22, Failures: 4, Errors: 0, Skipped: 0；详情、预览、下载与详情动作权限未叠加目录 QUERY/PREVIEW/DOWNLOAD。`
  - `GREEN: mvn -pl yudao-module-dcc -Dtest=DccControlledFileQueryServiceTest test -> PASS, Tests run: 22, Failures: 0, Errors: 0, Skipped: 0。`
  - `REGRESSION: mvn -pl yudao-module-dcc test -> PASS, Tests run: 227, Failures: 0, Errors: 0, Skipped: 0。`
- covered acceptance ids:
  - Gate2-DCC-DETAIL-QUERY
  - Gate2-DCC-PREVIEW-DIRECTORY
  - Gate2-DCC-DOWNLOAD-DIRECTORY
  - Gate2-DCC-DETAIL-ACTION-FLAGS
- known risks or blockers: 无。

## 2026-05-27 Gate2 reviewer 放行

- task id: Gate2-REVIEW
- reviewer scope: 主 reviewer 复核 GREEN 子 agent 改动、任务日志、目标测试和 DCC 模块回归；确认本 gate 只覆盖受控文件运行时详情、预览、下载，不声明覆盖目录管理详情、上传目录树或正式快照恢复能力。
- validation commands:
  - `mvn -pl yudao-module-dcc -Dtest=DccControlledFileQueryServiceTest test`
  - `mvn -pl yudao-module-dcc test`
- validation results:
  - `GREEN: mvn -pl yudao-module-dcc -Dtest=DccControlledFileQueryServiceTest test -> PASS, Tests run: 22, Failures: 0, Errors: 0, Skipped: 0。`
  - `REGRESSION: mvn -pl yudao-module-dcc test -> PASS, Tests run: 227, Failures: 0, Errors: 0, Skipped: 0。`
- review decision:
  - logic_status: pass。详情、预览、下载均在既有类别/状态规则基础上叠加目录 `QUERY/PREVIEW/DOWNLOAD`；`INT/RE` 下载开放逻辑不能绕过目录 `DOWNLOAD`；缺失授权集合不会被默认放行。
  - usability_status: pass。详情响应中的 `canPreview`、`canDownload` 与实际二进制接口保持一致，前端按钮不会展示已知会被后端拒绝的操作。
  - ui_status: pass。本阶段无 UI 改动。
  - final_decision: pass。
- known risks or blockers: 无 Gate2 blocker；目录管理接口与上传目录树不是本 gate 的放行范围，正式开发若依赖这些入口必须另行写 RED/GREEN。

## 2026-05-27 正式开发第一波 T3 schema RED

BDD: BDD-NAS-ACL-02 Deduplicated Snapshot Storage -> Given 同一任务中多个目录拥有相同规范化 ACL 或任务续跑再次遇到已采集目录 / When 后端写入 NAS 权限快照 / Then runtime SQL 与 test SQL 必须提供 ACL 快照批次、目录快照、descriptor 去重、ACE 顺序、身份映射及幂等唯一键，重复写入不得产生冲突数据。

BDD: BDD-NAS-ACL-05 Restore Apply -> Given 用户确认应用权限恢复且恢复过程必须可审计 / When 后端生成并执行 DCC 权限恢复计划 / Then runtime SQL 与 test SQL 必须提供恢复计划、恢复计划项、恢复日志及唯一键，执行失败不得被默认成功覆盖。

RED: mvn -pl yudao-module-dcc -Dtest=DccNasPermissionSchemaTest test -> FAIL, Tests run: 1, Failures: 1, Errors: 0, Skipped: 0；`DccNasPermissionSchemaTest.mysqlRuntimeAndTestSchemaShouldContainNasAclSnapshotRestoreTables` 断言失败，runtime mysql schema 与 dcc test schema 均缺少 `dcc_nas_acl_snapshot`、`dcc_nas_acl_directory_snapshot`、`dcc_nas_acl_descriptor`、`dcc_nas_acl_ace`、`dcc_nas_acl_identity_mapping`、`dcc_nas_acl_restore_plan`、`dcc_nas_acl_restore_plan_item`、`dcc_nas_acl_restore_log`，因此尚无法验证这些表的 `tenant_id`、`deleted`、`create_time`、`update_time` 与关键唯一键/索引。

SUBAGENT: T3 DCC SQL/test-schema test agent -> 写入 `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/DccNasPermissionSchemaTest.java` 与本执行日志；只新增 RED schema 测试并使用真实仓库 SQL 文件作为断言输入，未写生产代码、未写 runtime SQL、未改 test SQL。

## 2026-05-27 正式开发第一波 T4 schema GREEN

BDD: BDD-NAS-ACL-02 Deduplicated Snapshot Storage -> Given 同一任务中多个目录拥有相同规范化 ACL 或任务续跑再次遇到已采集目录 / When 后端写入 NAS 权限快照 / Then runtime SQL 与 test SQL 提供 ACL 快照批次、目录快照、descriptor 去重、ACE 顺序、身份映射及幂等唯一键，重复写入不得产生冲突数据。

BDD: BDD-NAS-ACL-05 Restore Apply -> Given 用户确认应用权限恢复且恢复过程必须可审计 / When 后端生成并执行 DCC 权限恢复计划 / Then runtime SQL 与 test SQL 提供恢复计划、恢复计划项、恢复日志及唯一键，执行失败不得被默认成功覆盖。

RED: mvn -pl yudao-module-dcc -Dtest=DccNasPermissionSchemaTest test -> FAIL, Tests run: 1, Failures: 1, Errors: 0, Skipped: 0；runtime mysql schema 与 dcc test schema 均缺少 8 张 NAS ACL 快照/恢复持久化表。

GREEN: mvn -pl yudao-module-dcc -Dtest=DccNasPermissionSchemaTest test -> PASS, Tests run: 1, Failures: 0, Errors: 0, Skipped: 0。

GREEN: mvn -pl yudao-module-dcc -Dtest=DccBaseSchemaTest test -> PASS, Tests run: 4, Failures: 0, Errors: 0, Skipped: 0。

GREEN: mvn -pl yudao-module-dcc "-Dtest=DccNasPermissionSchemaTest,DccBaseSchemaTest" test -> PASS, Tests run: 5, Failures: 0, Errors: 0, Skipped: 0。

SUBAGENT: T4 DCC NAS 权限快照/恢复持久化 GREEN -> 新增 8 张 runtime MySQL 幂等表、base schema 覆盖、H2 test schema 覆盖、test clean 清理顺序、8 个 DO 与对应 Mapper；仅完成持久化/schema 基础，未实现 NAS ACL 快照采集 service、controller、恢复计划生成或恢复执行逻辑。

## 2026-05-27 正式开发第一波 T4 reviewer 放行

REVIEW: T4 schema reviewer -> PASS, 主 reviewer 复核 SQL、DO/Mapper、T3 RED 测试、任务日志与 database schema evidence；确认本波只交付持久化/schema 基础，不包含快照采集 service、controller、恢复计划生成或恢复执行逻辑。

GREEN: mvn -pl yudao-module-dcc -Dtest=DccNasPermissionSchemaTest test -> PASS, Tests run: 1, Failures: 0, Errors: 0, Skipped: 0。

GREEN: mvn -pl yudao-module-dcc -Dtest=DccBaseSchemaTest test -> PASS, Tests run: 4, Failures: 0, Errors: 0, Skipped: 0。

GREEN: python C:\Users\BJB110\.codex\skills\database-schema-delivery\scripts\validate_database_schema.py --evidence doc/tasks/20260526-nas-permission-snapshot-restore-implementation/database-schema-evidence.md -> PASS, Database schema evidence is valid。

REGRESSION: mvn -pl yudao-module-dcc test -> PASS, Tests run: 228, Failures: 0, Errors: 0, Skipped: 0。

GREEN: python -m pytest script/tests/test_dcc_nas_acl_snapshot_restore_sql.py -> PASS, 2 passed；覆盖新增 MySQL 迁移脚本的幂等建表、非破坏性 SQL、8 张 NAS ACL 快照/恢复表、关键唯一键，以及 base schema 同步。

REGRESSION: git diff --check -> PASS, 无 whitespace error；仅 PowerShell/Git 提示工作区文件下次 Git 触碰时 LF 会替换为 CRLF。
