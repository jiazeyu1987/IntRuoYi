package cn.iocoder.yudao.module.showroom.workflow;

import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentCreate;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentSubmitResult;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomFieldAssignment;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomAssignmentService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomAssignmentWorkflowTest {

    private final ShowroomWorkflowService workflowService = new ShowroomWorkflowService();
    private final ShowroomAssignmentService assignmentService = new ShowroomAssignmentService(workflowService,
            assigneeUserId -> true);

    @Test
    void assignmentShouldRequirePersistedNotifyMessageId() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> assignmentService.createAssignment(new ShowroomAssignmentCreate(
                        "PRODUCT", 10L, "core_selling_points", 700L, 100L, null)));

        assertTrue(error.getMessage().contains("SHOWROOM_NOTIFY_SEND_FAILED"));
    }

    @Test
    void assignmentShouldRequireAssigneeEditorRole() {
        ShowroomAssignmentService service = new ShowroomAssignmentService(workflowService, assigneeUserId -> false);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.createAssignment(new ShowroomAssignmentCreate(
                        "PRODUCT", 10L, "core_selling_points", 700L, 100L, 90001L)));

        assertTrue(error.getMessage().contains("SHOWROOM_ROLE_BINDING_MISSING"));
    }

    @Test
    void completedAssignmentShouldAutoSubmitToSupervisorReview() {
        ShowroomFieldAssignment assignment = assignmentService.createAssignment(new ShowroomAssignmentCreate(
                "PRODUCT", 10L, "core_selling_points", 700L, 100L, 90001L));

        ShowroomAssignmentSubmitResult result = assignmentService.completeAndSubmit(
                assignment.assignmentId(), "补充后的卖点", 700L, 8L, 200L, 300L);

        assertEquals("AUTO_SUBMITTED", result.assignment().status());
        assertNotNull(result.assignment().lastSavedRevisionId());
        assertEquals(result.changeRequest().changeRequestId(), result.assignment().lastChangeRequestId());
        assertEquals("PENDING_SUPERVISOR_REVIEW", result.changeRequest().status());
        assertEquals(assignment.assignmentId(), result.changeRequest().sourceAssignmentId());
    }

}
