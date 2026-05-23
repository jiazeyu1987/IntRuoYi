package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOperationRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOverviewRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestartReqVO;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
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
        RuntimeControlOperationStore operationStore = new RuntimeControlOperationStore(properties);
        runtimeControlService = new RuntimeControlServiceImpl(properties, commandExecutor, operationStore);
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
}
