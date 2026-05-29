package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlActionReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRollbackCandidateRespVO;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

class RuntimeRollbackCandidateServiceImplTest extends BaseMockitoUnitTest {

    @TempDir
    private Path tempDir;

    @Mock
    private RuntimeControlCommandExecutor commandExecutor;

    private RuntimeControlProperties properties;
    private RuntimeOpsCandidateService candidateService;
    private Path backupPointsRoot;

    @BeforeEach
    void setUp() throws Exception {
        properties = RuntimeControlProperties.createDefaultForTests(tempDir);
        properties.setRepoRoot(tempDir.toString());
        properties.getBackupOps().setExecutionMode("linux-local");
        properties.getBackupOps().setLinuxScriptPath("/opt/intruoyi/ops/backup-ops/linux-native/linux/backup-ops-linux.sh");
        backupPointsRoot = tempDir.resolve("nas-backup-points");
        java.nio.file.Files.createDirectories(backupPointsRoot);
        properties.getBackupOps().setNasBackupPointsRoot("nas-backup-points");
        candidateService = new RuntimeOpsCandidateServiceImpl(properties, new RuntimeControlNasBrowserServiceStub(tempDir));
    }

    @Test
    void listRollbackCandidatesShouldReadBackupPointsRootFromNasConfig() throws Exception {
        createBackupPoint("20260526-010203", "20260526_010203", true);
        java.nio.file.Files.createDirectories(tempDir.resolve("backup-points"));

        List<RuntimeControlRollbackCandidateRespVO> candidates = candidateService.listRollbackCandidates();

        assertEquals(1, candidates.size());
        assertEquals("nas-backup-points/20260526-010203/manifest/manifest.json",
                candidates.get(0).getManifestPath());
    }

    @Test
    void listRollbackCandidatesShouldFailWhenNasBackupPointsRootConfigIsMissing() {
        properties.getBackupOps().setNasBackupPointsRoot("");

        ServiceException exception = assertThrows(ServiceException.class,
                () -> candidateService.listRollbackCandidates());

        assertTrue(exception.getMessage().contains("nasBackupPointsRoot"));
    }

    @Test
    void listRollbackCandidatesShouldBlockCandidateWhenManifestIsMissing() throws Exception {
        createBackupPoint("20260526-010203", "20260526_010203", false);

        List<RuntimeControlRollbackCandidateRespVO> candidates = candidateService.listRollbackCandidates();

        assertEquals(1, candidates.size());
        assertEquals("BLOCKED", candidates.get(0).getStatus());
        assertTrue(candidates.get(0).getBlockedReasons().stream().anyMatch(reason -> reason.contains("manifest")));
    }

    @Test
    void listRollbackCandidatesShouldExposeServerGeneratedCandidateIdAndImageTag() throws Exception {
        createBackupPoint("20260526-010203", "20260526_010203", true);

        List<RuntimeControlRollbackCandidateRespVO> candidates = candidateService.listRollbackCandidates();

        assertFalse(candidates.isEmpty());
        RuntimeControlRollbackCandidateRespVO candidate = candidates.get(0);
        assertEquals("AVAILABLE", candidate.getStatus());
        assertEquals("20260526-010203", candidate.getBackupId());
        assertEquals("20260526_010203", candidate.getImageTag());
        assertFalse(candidate.getCandidateId().isBlank());
    }

    @Test
    void listRollbackCandidatesShouldUseManifestDeployImageTagWhenImageTagFileIsMissing() throws Exception {
        createBackupPointWithManifestDeployImageTag("20260526-010203", null, "20260526_010203");

        List<RuntimeControlRollbackCandidateRespVO> candidates = candidateService.listRollbackCandidates();

        assertEquals(1, candidates.size());
        assertEquals("AVAILABLE", candidates.get(0).getStatus());
        assertEquals("20260526_010203", candidates.get(0).getImageTag());
    }

    @Test
    void listRollbackCandidatesShouldBlockWhenManifestDeployImageTagDiffersFromFile() throws Exception {
        createBackupPointWithManifestDeployImageTag("20260526-010203", "20260526_010203", "20260526_020304");

        List<RuntimeControlRollbackCandidateRespVO> candidates = candidateService.listRollbackCandidates();

        assertEquals(1, candidates.size());
        assertEquals("BLOCKED", candidates.get(0).getStatus());
        assertTrue(candidates.get(0).getBlockedReasons().stream()
                .anyMatch(reason -> reason.contains("manifest.deploy.imageTag")));
    }

    @Test
    void listRollbackCandidatesShouldIgnoreNonBackupPointDirectories() throws Exception {
        createNonBackupPointDirectory("reference");
        createNonBackupPointDirectory("26-05-30_00-11-31");
        createBackupPoint("20260530-001131", "20260530_001131", true);

        List<RuntimeControlRollbackCandidateRespVO> candidates = candidateService.listRollbackCandidates();

        assertEquals(1, candidates.size());
        assertEquals("rollback:20260530-001131", candidates.get(0).getCandidateId());
        assertEquals("AVAILABLE", candidates.get(0).getStatus());
    }

    @Test
    void executeRollbackShouldResolveImageTagFromCandidateBeforeDispatch() throws Exception {
        createBackupPoint("20260526-010203", "20260526_010203", true);
        RuntimeControlServiceImpl service = new RuntimeControlServiceImpl(properties, commandExecutor,
                new RuntimeControlOperationStore(properties), responsibilityService(), candidateService);
        RuntimeControlActionReqVO reqVO = highRiskAction("rollback-app");
        reqVO.setSelectedImageCandidateId(candidateService.listRollbackCandidates().get(0).getCandidateId());

        service.executeAction(reqVO, "1001");

        verify(commandExecutor, timeout(1000)).executeDetachedOperation(argThat(command ->
                command.getArguments().contains("--selected-image-tag")
                        && command.getArguments().contains("20260526_010203")), any(), any(), any());
    }

    @Test
    void executeRollbackShouldRejectUnknownCandidateBeforeDispatch() {
        RuntimeControlServiceImpl service = new RuntimeControlServiceImpl(properties, commandExecutor,
                new RuntimeControlOperationStore(properties), responsibilityService(), candidateService);
        RuntimeControlActionReqVO reqVO = highRiskAction("rollback-app");
        reqVO.setSelectedImageCandidateId("rollback:unknown");

        ServiceException exception = assertThrows(ServiceException.class, () -> service.executeAction(reqVO, "1001"));

        assertTrue(exception.getMessage().contains("候选"));
        verify(commandExecutor, never()).executeDetachedOperation(any(), any(), any(), any());
        verify(commandExecutor, never()).executeOperation(any(), any());
    }

    @Test
    void executeRollbackShouldRejectBlockedCandidateBeforeDispatch() throws Exception {
        createBackupPoint("20260526-010203", "20260526_010203", false);
        RuntimeControlServiceImpl service = new RuntimeControlServiceImpl(properties, commandExecutor,
                new RuntimeControlOperationStore(properties), responsibilityService(), candidateService);
        RuntimeControlActionReqVO reqVO = highRiskAction("rollback-app");
        reqVO.setSelectedImageCandidateId(candidateService.listRollbackCandidates().get(0).getCandidateId());

        ServiceException exception = assertThrows(ServiceException.class, () -> service.executeAction(reqVO, "1001"));
        assertTrue(exception.getMessage().contains("selectedImageCandidateId"));
        assertTrue(exception.getMessage().contains("manifest"));
        verify(commandExecutor, never()).executeDetachedOperation(any(), any(), any(), any());
        verify(commandExecutor, never()).executeOperation(any(), any());
    }

    private void createBackupPoint(String backupId, String imageTag, boolean manifest) throws Exception {
        Path root = backupPointsRoot.resolve(backupId);
        java.nio.file.Files.createDirectories(root.resolve("deploy"));
        java.nio.file.Files.createDirectories(root.resolve("manifest"));
        java.nio.file.Files.writeString(root.resolve("deploy").resolve("image-tag.txt"), imageTag);
        if (manifest) {
            java.nio.file.Files.writeString(root.resolve("manifest").resolve("manifest.json"),
                    "{\"backupId\":\"" + backupId + "\",\"imageTag\":\"" + imageTag + "\"}");
        }
    }

    private void createBackupPointWithManifestDeployImageTag(String backupId, String fileImageTag,
                                                             String manifestImageTag) throws Exception {
        Path root = backupPointsRoot.resolve(backupId);
        java.nio.file.Files.createDirectories(root.resolve("deploy"));
        java.nio.file.Files.createDirectories(root.resolve("manifest"));
        if (fileImageTag != null) {
            java.nio.file.Files.writeString(root.resolve("deploy").resolve("image-tag.txt"), fileImageTag);
        }
        java.nio.file.Files.writeString(root.resolve("manifest").resolve("manifest.json"),
                "{\"backupId\":\"" + backupId + "\",\"deploy\":{\"imageTag\":\"" + manifestImageTag + "\"}}");
    }

    private void createNonBackupPointDirectory(String name) throws Exception {
        java.nio.file.Files.createDirectories(backupPointsRoot.resolve(name));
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

    private RuntimeControlActionReqVO highRiskAction(String action) {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction(action);
        reqVO.setReason("contract test");
        reqVO.setProdConfirmText("PROD");
        return reqVO;
    }

    private RuntimeOpsResponsibilityService responsibilityService() {
        RuntimeOpsResponsibilityServiceImpl service =
                new RuntimeOpsResponsibilityServiceImpl(new RuntimeOpsOwnerMatrixStore(properties));
        service.createOwner(owner("rollback-app", "release-owner", 1001L));
        return service;
    }

    private cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOwnerMatrixSaveReqVO owner(
            String action, String role, Long ownerUserId) {
        cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOwnerMatrixSaveReqVO reqVO =
                new cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOwnerMatrixSaveReqVO();
        reqVO.setEnvironment("prod");
        reqVO.setAction(action);
        reqVO.setRole(role);
        reqVO.setRequired(true);
        reqVO.setOwnerUserId(ownerUserId);
        reqVO.setOwnerName("owner-" + ownerUserId);
        return reqVO;
    }
}
