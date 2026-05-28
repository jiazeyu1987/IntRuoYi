package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlActionReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlLogRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOperationRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOwnerMatrixSaveReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOverviewRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestartReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlStatusRespVO;
import cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;

import java.nio.file.Path;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class RuntimeControlServiceImplTest extends BaseMockitoUnitTest {

    @TempDir
    private Path tempDir;

    @Mock
    private RuntimeControlCommandExecutor commandExecutor;

    private RuntimeControlServiceImpl runtimeControlService;

    @BeforeEach
    void setUp() {
        RuntimeControlProperties properties = RuntimeControlProperties.createDefaultForTests(tempDir);
        properties.getBackupOps().setNasBackupPointsRoot("nas-backup-points");
        RuntimeControlOperationStore operationStore = new RuntimeControlOperationStore(properties);
        runtimeControlService = new RuntimeControlServiceImpl(properties, commandExecutor, operationStore,
                createSeededResponsibilityService(properties),
                new RuntimeOpsCandidateServiceImpl(properties, new RuntimeControlNasBrowserServiceStub(tempDir)));
    }

    @Test
    void getOverviewShouldExposeFixedEnvironmentsAndComponents() {
        doReturn(RuntimeControlStatusResult.error("unavailable")).when(commandExecutor).queryStatus(any());
        doReturn(RuntimeControlStatusResult.running("HTTP 200", "running"))
                .when(commandExecutor).queryStatus(argThat(command -> "local".equals(command.getEnvironment())
                && "intruoyi-backend".equals(command.getComponent())));

        RuntimeControlOverviewRespVO result = runtimeControlService.getOverview();

        assertEquals(List.of("local", "test", "prod"), result.getEnvironments());
        assertEquals(List.of("intruoyi-frontend", "intruoyi-backend", "intruoyi-full", "website-frontend"),
                result.getComponents());
        assertEquals("running", result.getStatuses().get("local").get("intruoyi-backend").getStatus());
        assertEquals("http://127.0.0.1:48081/actuator/health",
                result.getStatuses().get("local").get("intruoyi-backend").getUrl());
    }

    @Test
    void getOverviewShouldUseLocalWorktreePortsFromStatusScriptPayload() {
        doReturn(RuntimeControlStatusResult.error("unavailable")).when(commandExecutor).queryStatus(any());
        RuntimeControlStatusResult backendStatus = RuntimeControlStatusResult.running("HTTP 200", "listening");
        backendStatus.setWorktree("runtime-control-worktree");
        backendStatus.setFrontendPort(8087);
        backendStatus.setBackendPort(48087);
        doReturn(backendStatus).when(commandExecutor).queryStatus(argThat(command -> "local".equals(command.getEnvironment())
                && "intruoyi-backend".equals(command.getComponent())));

        RuntimeControlOverviewRespVO result = runtimeControlService.getOverview();

        RuntimeControlStatusRespVO backend = result.getStatuses().get("local").get("intruoyi-backend");
        assertEquals(48087, backend.getPort());
        assertEquals("http://127.0.0.1:48087/actuator/health", backend.getUrl());
    }

    @Test
    void restartProductionShouldRequireReasonAndExactConfirmText() {
        RuntimeControlRestartReqVO reqVO = new RuntimeControlRestartReqVO();
        reqVO.setEnvironment("prod");
        reqVO.setComponent("website-frontend");
        reqVO.setReason("");
        reqVO.setProdConfirmText("prod");

        assertServiceException(() -> runtimeControlService.restart(reqVO, "1001"),
                ErrorCodeConstants.RUNTIME_CONTROL_PROD_GUARD_REQUIRED);

        reqVO.setReason("发布后重启");
        assertServiceException(() -> runtimeControlService.restart(reqVO, "1001"),
                ErrorCodeConstants.RUNTIME_CONTROL_PROD_GUARD_REQUIRED);
    }

    @Test
    void restartShouldDispatchOnlyWhitelistedTargetAndPersistOperation() {
        RuntimeControlRestartReqVO reqVO = new RuntimeControlRestartReqVO();
        reqVO.setEnvironment("test");
        reqVO.setComponent("website-frontend");
        reqVO.setReason("测试服展厅前端重启");

        RuntimeControlOperationRespVO result = runtimeControlService.restart(reqVO, "1001");

        assertNotNull(result.getOperationId());
        assertEquals("test", result.getEnvironment());
        assertEquals("website-frontend", result.getComponent());
        assertEquals("running", result.getStatus());
        verify(commandExecutor).restart(argThat(command -> "test".equals(command.getEnvironment())
                && "website-frontend".equals(command.getComponent())
                && command.getArguments().contains("-Component")
                && command.getArguments().contains("website")));
        assertEquals(1, runtimeControlService.getOperations().size());
    }

    @Test
    void restartShouldFailFastWhenRequestedByIsBlank() {
        RuntimeControlRestartReqVO reqVO = new RuntimeControlRestartReqVO();
        reqVO.setEnvironment("test");
        reqVO.setComponent("website-frontend");
        reqVO.setReason("测试服展厅前端重启");

        assertServiceException(() -> runtimeControlService.restart(reqVO, " "),
                ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "requestedBy");

        verify(commandExecutor, never()).restart(any());
    }

    @Test
    void executePublishTestShouldDispatchWhitelistedScriptAndPersistAudit() throws Exception {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("publish-test");
        reqVO.setReason("发布测试服验证");
        reqVO.setPublishScope("code-only");

        RuntimeControlOperationRespVO result = runtimeControlService.executeAction(reqVO, "1001");

        assertNotNull(result.getOperationId());
        assertEquals("publish-test", result.getAction());
        assertEquals("test", result.getEnvironment());
        assertEquals("ops", result.getComponent());
        assertEquals("running", result.getStatus());
        assertNotNull(result.getResultLogPath());
        assertEquals("code-only", result.getParameters().get("publishScope"));
        verify(commandExecutor, timeout(1000)).executeOperation(argThat(command -> "test".equals(command.getEnvironment())
                && "ops".equals(command.getComponent())
                && "script/deploy/publish-int-ruoyi.ps1".equals(command.getScriptPath())
                && command.getArguments().contains("-Environment")
                && command.getArguments().contains("test")
                && command.getArguments().contains("-SkipDatabaseSync")
                && command.getArguments().contains("-SkipMinioSync")), any());
        waitOperationStatus(result.getOperationId(), "succeeded");
    }

    @Test
    void executeActionShouldFailFastWhenRequestedByIsBlank() {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("publish-test");
        reqVO.setReason("发布测试服验证");
        reqVO.setPublishScope("code-only");

        assertServiceException(() -> runtimeControlService.executeAction(reqVO, " "),
                ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "requestedBy");

        verify(commandExecutor, never()).executeOperation(any(), any());
        verify(commandExecutor, never()).executeDetachedOperation(any(), any(), any(), any());
    }

    @Test
    void executePublishTestShouldRequirePublishScope() {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("publish-test");
        reqVO.setReason("发布测试服验证");

        assertServiceException(() -> runtimeControlService.executeAction(reqVO, "1001"),
                ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "publishScope");
    }

    @Test
    void executePublishTestWithDataShouldNotSkipDataSync() throws Exception {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("publish-test");
        reqVO.setReason("发布测试服带数据验证");
        reqVO.setPublishScope("with-data");

        RuntimeControlOperationRespVO result = runtimeControlService.executeAction(reqVO, "1001");

        assertEquals("with-data", result.getParameters().get("publishScope"));
        verify(commandExecutor, timeout(1000)).executeOperation(argThat(command ->
                "script/deploy/publish-int-ruoyi.ps1".equals(command.getScriptPath())
                        && command.getArguments().contains("-Environment")
                        && command.getArguments().contains("test")
                        && !command.getArguments().contains("-SkipDatabaseSync")
                        && !command.getArguments().contains("-SkipMinioSync")), any());
        waitOperationStatus(result.getOperationId(), "succeeded");
    }

    @Test
    void executeProductionActionsShouldRequireReasonAndProdConfirm() {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("promote-prod");
        reqVO.setReason("");
        reqVO.setProdConfirmText("PROD");
        reqVO.setPublishScope("code-only");

        assertServiceException(() -> runtimeControlService.executeAction(reqVO, "1001"),
                ErrorCodeConstants.RUNTIME_CONTROL_PROD_GUARD_REQUIRED);

        reqVO.setReason("提升正式服");
        reqVO.setProdConfirmText("prod");
        assertServiceException(() -> runtimeControlService.executeAction(reqVO, "1001"),
                ErrorCodeConstants.RUNTIME_CONTROL_PROD_GUARD_REQUIRED);
    }

    @Test
    void executePromoteProdCodeOnlyShouldSkipDataSyncAndKeepProdGuard() throws Exception {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("promote-prod");
        reqVO.setReason("提升正式服只发代码");
        reqVO.setProdConfirmText("PROD");
        reqVO.setPublishScope("code-only");

        RuntimeControlOperationRespVO result = runtimeControlService.executeAction(reqVO, "1001");

        assertEquals("promote-prod", result.getAction());
        assertEquals("prod", result.getEnvironment());
        assertEquals("code-only", result.getParameters().get("publishScope"));
        verify(commandExecutor, timeout(1000)).executeOperation(argThat(command ->
                "script/deploy/publish-int-ruoyi.ps1".equals(command.getScriptPath())
                        && command.getArguments().contains("-Environment")
                        && command.getArguments().contains("prod")
                        && command.getArguments().contains("-ConfirmText")
                        && command.getArguments().contains("PROD")
                        && command.getArguments().contains("-SkipDatabaseSync")
                        && command.getArguments().contains("-SkipMinioSync")), any());
        waitOperationStatus(result.getOperationId(), "succeeded");
    }

    @Test
    void executePromoteProdWithDataShouldNotSkipDataSync() throws Exception {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("promote-prod");
        reqVO.setReason("提升正式服带数据");
        reqVO.setProdConfirmText("PROD");
        reqVO.setPublishScope("with-data");

        RuntimeControlOperationRespVO result = runtimeControlService.executeAction(reqVO, "1001");

        assertEquals("with-data", result.getParameters().get("publishScope"));
        verify(commandExecutor, timeout(1000)).executeOperation(argThat(command ->
                "script/deploy/publish-int-ruoyi.ps1".equals(command.getScriptPath())
                        && command.getArguments().contains("-Environment")
                        && command.getArguments().contains("prod")
                        && command.getArguments().contains("-ConfirmText")
                        && command.getArguments().contains("PROD")
                        && !command.getArguments().contains("-SkipDatabaseSync")
                        && !command.getArguments().contains("-SkipMinioSync")), any());
        waitOperationStatus(result.getOperationId(), "succeeded");
    }

    @Test
    void executeNonPublishActionShouldRejectPublishScope() {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("backup-now");
        reqVO.setReason("立即备份");
        reqVO.setProdConfirmText("PROD");
        reqVO.setPublishScope("code-only");

        assertServiceException(() -> runtimeControlService.executeAction(reqVO, "1001"),
                ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "publishScope");
    }

    @Test
    void executeBackupNowShouldUseLinuxLocalBackupOpsWhenConfigured() throws Exception {
        RuntimeControlProperties properties = RuntimeControlProperties.createDefaultForTests(tempDir);
        properties.setRepoRoot(tempDir.toString());
        properties.getBackupOps().setExecutionMode("linux-local");
        properties.getBackupOps().setLinuxScriptPath("/opt/intruoyi/ops/backup-ops/linux-native/linux/backup-ops-linux.sh");
        properties.getBackupOps().setLinuxConfigPath("/opt/intruoyi/ops/backup-ops/linux-native/backup-ops.linux-local.runtime.json");
        RuntimeControlOperationStore operationStore = new RuntimeControlOperationStore(properties);
        runtimeControlService = new RuntimeControlServiceImpl(properties, commandExecutor, operationStore,
                createSeededResponsibilityService(properties),
                new RuntimeOpsCandidateServiceImpl(properties, new RuntimeControlNasBrowserServiceStub(tempDir)));

        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("backup-now");
        reqVO.setReason("测试服立即备份");
        reqVO.setProdConfirmText("PROD");

        RuntimeControlOperationRespVO result = runtimeControlService.executeAction(reqVO, "1001");

        assertEquals("backup-now", result.getAction());
        verify(commandExecutor, timeout(1000)).executeOperation(argThat(command ->
                "/opt/intruoyi/ops/backup-ops/linux-native/linux/backup-ops-linux.sh".equals(command.getScriptPath())
                        && command.getArguments().contains("--mode")
                        && command.getArguments().contains("backup-now")
                        && command.getArguments().contains("--config")
                        && command.getArguments().contains("/opt/intruoyi/ops/backup-ops/linux-native/backup-ops.linux-local.runtime.json")
                        && command.getArguments().contains("--non-interactive")
                        && !command.getArguments().contains("-Mode")), any());
        waitOperationStatus(result.getOperationId(), "succeeded");
    }

    @Test
    void executeRestoreDataShouldUseDetachedLinuxLocalRunnerWhenConfigured() {
        RuntimeControlProperties properties = createLinuxLocalRuntimeControlProperties();
        createRestoreCandidateFixture(properties, "20260525_215449", "20260525_200033");
        RuntimeOpsCandidateService candidateService =
                new RuntimeOpsCandidateServiceImpl(properties, new RuntimeControlNasBrowserServiceStub(tempDir));
        RuntimeControlOperationStore operationStore = new RuntimeControlOperationStore(properties);
        runtimeControlService = new RuntimeControlServiceImpl(properties, commandExecutor, operationStore,
                createSeededResponsibilityService(properties), candidateService);

        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("restore-data");
        reqVO.setReason("测试服恢复数据");
        reqVO.setProdConfirmText("PROD");
        reqVO.setSelectedBackupCandidateId(candidateService
                .listRestoreCandidates().get(0).getCandidateId());

        RuntimeControlOperationRespVO result = runtimeControlService.executeAction(reqVO, "1001");

        assertEquals("restore-data", result.getAction());
        assertEquals("running", result.getStatus());
        verify(commandExecutor, timeout(1000)).executeDetachedOperation(argThat(command ->
                "/opt/intruoyi/ops/backup-ops/linux-native/linux/backup-ops-linux.sh".equals(command.getScriptPath())
                        && command.getArguments().contains("--mode")
                        && command.getArguments().contains("restore-data")
                        && command.getArguments().contains("--selected-backup-id")
                        && command.getArguments().contains("20260525_215449")), any(), eq(result.getOperationId()),
                eq("恢复数据 completed"));
        verify(commandExecutor, never()).executeOperation(any(), any());
    }

    @Test
    void executeRollbackAppShouldUseDetachedLinuxLocalRunnerWhenConfigured() {
        RuntimeControlProperties properties = createLinuxLocalRuntimeControlProperties();
        createRollbackCandidateFixture(properties, "20260525_215449", "20260525_200033");
        RuntimeOpsCandidateService candidateService =
                new RuntimeOpsCandidateServiceImpl(properties, new RuntimeControlNasBrowserServiceStub(tempDir));
        RuntimeControlOperationStore operationStore = new RuntimeControlOperationStore(properties);
        runtimeControlService = new RuntimeControlServiceImpl(properties, commandExecutor, operationStore,
                createSeededResponsibilityService(properties), candidateService);

        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("rollback-app");
        reqVO.setReason("测试服回滚版本");
        reqVO.setProdConfirmText("PROD");
        reqVO.setSelectedImageCandidateId(candidateService
                .listRollbackCandidates().get(0).getCandidateId());

        RuntimeControlOperationRespVO result = runtimeControlService.executeAction(reqVO, "1001");

        assertEquals("rollback-app", result.getAction());
        assertEquals("running", result.getStatus());
        verify(commandExecutor, timeout(1000)).executeDetachedOperation(argThat(command ->
                "/opt/intruoyi/ops/backup-ops/linux-native/linux/backup-ops-linux.sh".equals(command.getScriptPath())
                        && command.getArguments().contains("--mode")
                        && command.getArguments().contains("rollback-app")
                        && command.getArguments().contains("--selected-image-tag")
                        && command.getArguments().contains("20260525_200033")), any(), eq(result.getOperationId()),
                eq("回滚版本 completed"));
        verify(commandExecutor, never()).executeOperation(any(), any());
    }

    @Test
    void executeRollbackShouldRequireSelectedImageCandidateId() {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("rollback-app");
        reqVO.setReason("回滚正式应用版本");
        reqVO.setProdConfirmText("PROD");
        reqVO.setSelectedImageTag("20260525_200033");

        assertServiceException(() -> runtimeControlService.executeAction(reqVO, "1001"),
                ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "selectedImageCandidateId");
    }

    @Test
    void getOperationLogShouldReadOnlyRegisteredOperationLog() throws Exception {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("publish-test");
        reqVO.setReason("发布测试服验证");
        reqVO.setPublishScope("code-only");

        RuntimeControlOperationRespVO operation = runtimeControlService.executeAction(reqVO, "1001");
        waitOperationStatus(operation.getOperationId(), "succeeded");
        java.nio.file.Files.writeString(Path.of(operation.getResultLogPath()), "line-1\nline-2\n");

        RuntimeControlLogRespVO log = runtimeControlService.getOperationLog(operation.getOperationId(), 1024);

        assertEquals(operation.getOperationId(), log.getOperationId());
        assertEquals("line-1\nline-2\n", log.getContent());
        assertNotNull(log.getStatus());
    }

    private void waitOperationStatus(String operationId, String status) throws InterruptedException {
        for (int i = 0; i < 20; i++) {
            boolean matched = runtimeControlService.getOperations().stream()
                    .anyMatch(operation -> operationId.equals(operation.getOperationId())
                            && status.equals(operation.getStatus()));
            if (matched) {
                return;
            }
            Thread.sleep(50);
        }
        assertTrue(false, "operation did not reach status " + status);
    }

    private RuntimeControlProperties createLinuxLocalRuntimeControlProperties() {
        RuntimeControlProperties properties = RuntimeControlProperties.createDefaultForTests(tempDir);
        properties.setRepoRoot(tempDir.toString());
        properties.getBackupOps().setExecutionMode("linux-local");
        properties.getBackupOps().setLinuxScriptPath("/opt/intruoyi/ops/backup-ops/linux-native/linux/backup-ops-linux.sh");
        properties.getBackupOps().setLinuxConfigPath(writeBackupOpsConfig(tempDir.resolve("nas-backup-points")).toString());
        properties.getBackupOps().setNasBackupPointsRoot("nas-backup-points");
        return properties;
    }

    private void createRollbackCandidateFixture(RuntimeControlProperties properties, String backupId, String imageTag) {
        try {
            Path root = tempDir.resolve("nas-backup-points").resolve(backupId);
            java.nio.file.Files.createDirectories(root.resolve("deploy"));
            java.nio.file.Files.createDirectories(root.resolve("manifest"));
            java.nio.file.Files.writeString(root.resolve("deploy").resolve("image-tag.txt"), imageTag);
            java.nio.file.Files.writeString(root.resolve("manifest").resolve("manifest.json"),
                    "{\"backupId\":\"" + backupId + "\",\"imageTag\":\"" + imageTag + "\"}");
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void createRestoreCandidateFixture(RuntimeControlProperties properties, String backupId, String imageTag) {
        createRollbackCandidateFixture(properties, backupId, imageTag);
        try {
            Path manifest = tempDir.resolve("nas-backup-points").resolve(backupId).resolve("manifest");
            java.nio.file.Files.writeString(manifest.resolve("checksums.txt"), "sha256  manifest.json");
            java.nio.file.Files.writeString(manifest.resolve("rehearsal-report.json"), "{\"status\":\"PASSED\"}");
            java.nio.file.Files.writeString(manifest.resolve("现场快照.md"), "snapshot");
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private Path writeBackupOpsConfig(Path backupPointsRoot) {
        try {
            java.nio.file.Files.createDirectories(tempDir.resolve("backup-ops-config"));
            Path configPath = tempDir.resolve("backup-ops-config").resolve("backup-ops.config.json");
            java.nio.file.Files.writeString(configPath, """
                    {
                      "servers": {
                        "test": {
                          "backupPointsRoot": "%s"
                        }
                      }
                    }
                    """.formatted(backupPointsRoot.toString().replace("\\", "\\\\")));
            return configPath;
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private RuntimeOpsResponsibilityService createSeededResponsibilityService(RuntimeControlProperties properties) {
        RuntimeOpsResponsibilityServiceImpl responsibilityService =
                new RuntimeOpsResponsibilityServiceImpl(new RuntimeOpsOwnerMatrixStore(properties));
        responsibilityService.createOwner(owner("prod", "promote-prod", "release-owner", 1001L));
        responsibilityService.createOwner(owner("prod", "rollback-app", "release-owner", 1001L));
        responsibilityService.createOwner(owner("prod", "restore-data", "data-owner", 1002L));
        return responsibilityService;
    }

    private RuntimeControlOwnerMatrixSaveReqVO owner(String environment, String action, String role, Long ownerUserId) {
        RuntimeControlOwnerMatrixSaveReqVO reqVO = new RuntimeControlOwnerMatrixSaveReqVO();
        reqVO.setEnvironment(environment);
        reqVO.setAction(action);
        reqVO.setRole(role);
        reqVO.setRequired(true);
        reqVO.setOwnerUserId(ownerUserId);
        reqVO.setOwnerName("owner-" + ownerUserId);
        return reqVO;
    }
}
