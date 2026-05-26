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
