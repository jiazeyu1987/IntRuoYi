package cn.iocoder.yudao.module.showroom.approval;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalModuleCode;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskCapability;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskViewType;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskQueryContext;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskSummary;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequestItem;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShowroomApprovalTaskAdapterTest {

    @Mock
    private ShowroomWorkflowFacade workflowFacade;
    @InjectMocks
    private ShowroomApprovalTaskAdapter adapter;

    @Test
    void pageTodoMapsPendingReviewerChangeRequestsToUnifiedSummary() {
        ShowroomChangeRequest request = new ShowroomChangeRequest(9001L, "PRODUCT", 7001L,
                8001L, "showroom", "MANUAL", "PENDING_SUPERVISOR_REVIEW",
                501L, 60L, 100L, 200L, null,
                List.of(new ShowroomChangeRequestItem("name_cn", "{\"value\":\"旧名称\"}",
                        "{\"value\":\"新名称\"}")));
        when(workflowFacade.listPendingApprovalsForReviewer(100L)).thenReturn(List.of(request));

        PageResult<ApprovalTaskSummary> page = adapter.page(ApprovalTaskQueryContext.of(100L,
                ApprovalTaskViewType.TODO, ApprovalModuleCode.SHOWROOM, null, 1, 10));

        assertEquals(1L, page.getTotal());
        ApprovalTaskSummary summary = page.getList().get(0);
        assertEquals("SHOWROOM:SHOWROOM_CHANGE_REQUEST:9001", summary.getId());
        assertEquals(ApprovalModuleCode.SHOWROOM, summary.getModuleCode());
        assertEquals("SHOWROOM_CHANGE_REQUEST", summary.getSourceTaskType());
        assertEquals("9001", summary.getSourceTaskId());
        assertEquals("展厅内容变更 #9001", summary.getBusinessTitle());
        assertEquals("PENDING_SUPERVISOR_REVIEW", summary.getBusinessStatus());
        assertEquals("主管审核", summary.getCurrentNodeName());
        assertEquals(Boolean.TRUE, summary.getRequiresSignature());
        assertEquals("/showroom/approval", summary.getDetailRoute());
        assertEquals("9001", summary.getDetailQuery().get("changeRequestId"));
        assertTrue(summary.getAvailableActions().contains("PROCESS_IN_MODULE"));
        assertTrue(summary.getCapabilities().contains(ApprovalTaskCapability.SIGNATURE_AUTHORIZATION));
        assertTrue(summary.getCapabilities().contains(ApprovalTaskCapability.EVIDENCE_LEDGER));

        verify(workflowFacade).listPendingApprovalsForReviewer(100L);
    }

    @Test
    void getCapabilitiesDoesNotAdvertiseTimelineUntilShowroomApprovalChainMigrates() {
        assertFalse(adapter.getCapabilities().contains(ApprovalTaskCapability.TIMELINE));
    }
}
