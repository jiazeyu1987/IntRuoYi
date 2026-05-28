package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlActionReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOwnerMatrixRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOwnerMatrixSaveReqVO;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class RuntimeOpsResponsibilityServiceImplTest extends BaseMockitoUnitTest {

    @TempDir
    private Path tempDir;

    @Mock
    private RuntimeControlCommandExecutor commandExecutor;

    private RuntimeOpsResponsibilityServiceImpl responsibilityService;

    @BeforeEach
    void setUp() {
        RuntimeControlProperties properties = RuntimeControlProperties.createDefaultForTests(tempDir);
        responsibilityService = new RuntimeOpsResponsibilityServiceImpl(new RuntimeOpsOwnerMatrixStore(properties));
    }

    @Test
    void ownerMatrixShouldBeConfigurableByEnvironmentActionAndRole() {
        RuntimeControlOwnerMatrixRespVO owner = responsibilityService.createOwner(owner("prod", "promote-prod",
                "release-owner", 1001L));

        RuntimeControlOwnerMatrixSaveReqVO updateReqVO = owner("prod", "promote-prod", "release-owner", 1002L);
        updateReqVO.setOwnerName("release owner 2");
        RuntimeControlOwnerMatrixRespVO updated = responsibilityService.updateOwner(owner.getId(), updateReqVO);

        assertEquals(owner.getId(), updated.getId());
        assertEquals("prod", updated.getEnvironment());
        assertEquals("promote-prod", updated.getAction());
        assertEquals("release-owner", updated.getRole());
        assertEquals(true, updated.getRequired());
        assertEquals(1002L, updated.getOwnerUserId());
        List<RuntimeControlOwnerMatrixRespVO> owners = responsibilityService.getOwnerMatrix("prod", "promote-prod");
        assertEquals(1, owners.size());
        assertEquals("release owner 2", owners.get(0).getOwnerName());
    }

    @Test
    void missingRequiredOwnerShouldBlockProductionHighRiskActionBeforeDispatch() {
        RuntimeControlProperties properties = RuntimeControlProperties.createDefaultForTests(tempDir);
        RuntimeControlOperationStore operationStore = new RuntimeControlOperationStore(properties);
        RuntimeControlServiceImpl runtimeControlService = new RuntimeControlServiceImpl(properties, commandExecutor,
                operationStore, responsibilityService,
                new RuntimeOpsCandidateServiceImpl(properties, new RuntimeControlNasBrowserServiceStub(tempDir)));

        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("promote-prod");
        reqVO.setReason("提升正式服");
        reqVO.setProdConfirmText("PROD");
        reqVO.setPublishScope("code-only");

        ServiceException exception = assertThrows(ServiceException.class,
                () -> runtimeControlService.executeAction(reqVO, "1001"));

        assertTrue(exception.getMessage().contains("责任人"));
        verify(commandExecutor, never()).executeDetachedOperation(any(), any(), any(), any());
        verify(commandExecutor, never()).executeOperation(any(), any());
    }

    @Test
    void configuredRequiredOwnerShouldAllowProductionGateToReachDispatch() {
        responsibilityService.createOwner(owner("prod", "promote-prod", "release-owner", 1001L));
        RuntimeControlProperties properties = RuntimeControlProperties.createDefaultForTests(tempDir);
        RuntimeControlOperationStore operationStore = new RuntimeControlOperationStore(properties);
        RuntimeControlServiceImpl runtimeControlService = new RuntimeControlServiceImpl(properties, commandExecutor,
                operationStore, responsibilityService,
                new RuntimeOpsCandidateServiceImpl(properties, new RuntimeControlNasBrowserServiceStub(tempDir)));

        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction("promote-prod");
        reqVO.setReason("提升正式服");
        reqVO.setProdConfirmText("PROD");
        reqVO.setPublishScope("code-only");

        runtimeControlService.executeAction(reqVO, "1001");

        verify(commandExecutor, org.mockito.Mockito.timeout(1000)).executeOperation(any(), any());
    }

    private RuntimeControlOwnerMatrixSaveReqVO owner(String environment, String action, String role, Long ownerUserId) {
        RuntimeControlOwnerMatrixSaveReqVO reqVO = new RuntimeControlOwnerMatrixSaveReqVO();
        reqVO.setEnvironment(environment);
        reqVO.setAction(action);
        reqVO.setRole(role);
        reqVO.setRequired(true);
        reqVO.setOwnerUserId(ownerUserId);
        reqVO.setOwnerName("release owner");
        return reqVO;
    }
}
