package cn.iocoder.yudao.module.showroom.workflow;

import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequestItem;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomWorkflowStart;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomWorkflowApprovalTest {

    private final ShowroomWorkflowService workflowService = new ShowroomWorkflowService();

    @Test
    void workflowShouldRequireDepartmentSupervisorAndGaoxinApprover() {
        ShowroomWorkflowStart missingSupervisor = workflowStart(null, 300L);
        IllegalStateException supervisorError = assertThrows(IllegalStateException.class,
                () -> workflowService.submit(missingSupervisor));
        assertTrue(supervisorError.getMessage().contains("SHOWROOM_DEPT_SUPERVISOR_MISSING"));

        ShowroomWorkflowStart missingGaoxin = workflowStart(200L, null);
        IllegalStateException gaoxinError = assertThrows(IllegalStateException.class,
                () -> workflowService.submit(missingGaoxin));
        assertTrue(gaoxinError.getMessage().contains("SHOWROOM_ROLE_BINDING_MISSING"));
    }

    @Test
    void workflowShouldMoveThroughFixedSupervisorThenGaoxinRoute() {
        ShowroomChangeRequest submitted = workflowService.submit(workflowStart(200L, 300L));
        assertEquals("PENDING_SUPERVISOR_REVIEW", submitted.status());
        assertEquals(200L, submitted.supervisorUserId());

        ShowroomChangeRequest supervisorApproved = workflowService.supervisorApprove(submitted.changeRequestId(), 200L);
        assertEquals("PENDING_GAOXIN_APPROVAL", supervisorApproved.status());

        ShowroomChangeRequest gaoxinApproved = workflowService.gaoxinApprove(submitted.changeRequestId(), 300L);
        assertEquals("APPROVED", gaoxinApproved.status());

        ShowroomChangeRequest published = workflowService.markPublished(submitted.changeRequestId(), 300L);
        assertEquals("PUBLISHED", published.status());
        assertEquals(1, workflowService.versionAudits("PRODUCT", 10L).size());
        assertEquals("name_cn", workflowService.versionAudits("PRODUCT", 10L).get(0).fieldCode());
    }

    private static ShowroomWorkflowStart workflowStart(Long supervisorUserId, Long gaoxinUserId) {
        return new ShowroomWorkflowStart("PRODUCT", 10L, 100L, "basic", "MANUAL",
                100L, 8L, supervisorUserId, gaoxinUserId, null,
                List.of(new ShowroomChangeRequestItem("name_cn", "\"old\"", "\"new\"")));
    }

}
