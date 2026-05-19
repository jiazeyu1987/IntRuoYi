package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.file.DccControlledFileController;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileApproveTaskReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileMessageJobReplayReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRejectTaskReqVO;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileTaskActionApiTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileWorkflowService workflowService;
    @Mock
    private DccControlledFileFinalizationService finalizationService;
    @Mock
    private DccControlledFileUploadService uploadService;
    @Mock
    private DccControlledFileMessageReplayService messageReplayService;

    @InjectMocks
    private DccControlledFileController controller;

    @Test
    void approveTask_delegatesToWorkflowService() {
        DccControlledFileApproveTaskReqVO reqVO = new DccControlledFileApproveTaskReqVO();
        reqVO.setTaskId("task-1");
        reqVO.setPassword("secret");
        reqVO.setReason("approved");

        try (MockedStatic<SecurityFrameworkUtils> securityFrameworkUtilsMock = mockStatic(SecurityFrameworkUtils.class)) {
            securityFrameworkUtilsMock.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);

            CommonResult<Boolean> result = controller.approveTask(900L, reqVO);

            assertTrue(Boolean.TRUE.equals(result.getData()));
            verify(workflowService).approveTask(99L, 900L, reqVO);
        }
    }

    @Test
    void rejectTask_delegatesToWorkflowService() {
        DccControlledFileRejectTaskReqVO reqVO = new DccControlledFileRejectTaskReqVO();
        reqVO.setTaskId("task-2");
        reqVO.setPassword("secret");
        reqVO.setReason("rejected");

        try (MockedStatic<SecurityFrameworkUtils> securityFrameworkUtilsMock = mockStatic(SecurityFrameworkUtils.class)) {
            securityFrameworkUtilsMock.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);

            CommonResult<Boolean> result = controller.rejectTask(900L, reqVO);

            assertTrue(Boolean.TRUE.equals(result.getData()));
            verify(workflowService).rejectTask(99L, 900L, reqVO);
        }
    }

    @Test
    void replayMessageJobs_delegatesToReplayService() {
        DccControlledFileMessageJobReplayReqVO reqVO = new DccControlledFileMessageJobReplayReqVO();
        reqVO.setJobIds(List.of(1001L, 1002L));
        when(messageReplayService.replayMessageJobs(reqVO)).thenReturn(2);

        CommonResult<Integer> result = controller.replayMessageJobs(reqVO);

        assertTrue(Integer.valueOf(2).equals(result.getData()));
        verify(messageReplayService).replayMessageJobs(reqVO);
    }
}
