package cn.iocoder.yudao.module.showroom.workflow.service;

import cn.iocoder.yudao.module.showroom.foundation.contract.ShowroomNotifyPrerequisiteChecker;
import cn.iocoder.yudao.module.showroom.foundation.meta.ShowroomFieldCatalog;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentCreate;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentSubmitResult;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequestItem;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomFieldAssignment;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomWorkflowStart;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

public class ShowroomAssignmentService {

    private static final String STATUS_OPEN = "OPEN";
    private static final String TARGET_PRODUCT = "PRODUCT";
    private static final String TARGET_COMPANY = "COMPANY";
    private static final Set<String> COMPANY_EDITABLE_FIELDS = Set.of(
            "development_history",
            "park_introduction",
            "incubation_platform",
            "subsidiary_overview",
            "stock_info",
            "core_manufacturing_capability",
            "honors_awards"
    );

    private final ShowroomWorkflowService workflowService;
    private final Predicate<Long> assigneeEditorPolicy;
    private final Map<Long, ShowroomFieldAssignment> assignments = new LinkedHashMap<>();

    private long assignmentIdSequence = 1L;
    private long savedRevisionIdSequence = 5000L;

    public ShowroomAssignmentService(ShowroomWorkflowService workflowService, Predicate<Long> assigneeEditorPolicy) {
        this.workflowService = Objects.requireNonNull(workflowService, "workflowService");
        this.assigneeEditorPolicy = Objects.requireNonNull(assigneeEditorPolicy, "assigneeEditorPolicy");
    }

    public ShowroomFieldAssignment createAssignment(ShowroomAssignmentCreate create) {
        requireNonNull(create, "SHOWROOM_REQUIRED_FIELD_MISSING: assignment create payload is required");
        validateEditableField(create.targetType(), create.fieldCode());
        ShowroomNotifyPrerequisiteChecker.validateBeforeSend(create.assigneeUserId(), "SHOWROOM_ASSIGNMENT",
                create.notifyMessageId());
        if (!assigneeEditorPolicy.test(create.assigneeUserId())) {
            throw new IllegalStateException("SHOWROOM_ROLE_BINDING_MISSING: assignment assignee must have editor role");
        }
        requireNonNull(create.targetId(), "SHOWROOM_TARGET_NOT_FOUND: assignment target id is required");
        requireNonNull(create.assignedBy(), "SHOWROOM_ROLE_BINDING_MISSING: assignment creator is required");
        ShowroomFieldAssignment assignment = new ShowroomFieldAssignment(assignmentIdSequence++, create.targetType(),
                create.targetId(), create.fieldCode(), create.assigneeUserId(), create.assignedBy(), STATUS_OPEN,
                create.notifyMessageId(), null, null);
        assignments.put(assignment.assignmentId(), assignment);
        return assignment;
    }

    public ShowroomAssignmentSubmitResult completeAndSubmit(Long assignmentId, String fieldValue, Long operatorUserId,
                                                           Long submitterDeptId, Long supervisorUserId,
                                                           Long gaoxinUserId) {
        ShowroomFieldAssignment assignment = requireAssignment(assignmentId);
        if (!STATUS_OPEN.equals(assignment.status())) {
            throw new IllegalStateException("SHOWROOM_ASSIGNED_FIELD_AUTO_SUBMIT_FAILED: assignment is not open");
        }
        if (!assignment.assigneeUserId().equals(operatorUserId)) {
            throw new IllegalStateException("SHOWROOM_ROLE_BINDING_MISSING: assignment can only be completed by assignee");
        }
        requireText(fieldValue, "SHOWROOM_REQUIRED_FIELD_MISSING: assigned field value is required");

        Long savedRevisionId = savedRevisionIdSequence++;
        ShowroomChangeRequest changeRequest = workflowService.submit(new ShowroomWorkflowStart(
                assignment.targetType(),
                assignment.targetId(),
                savedRevisionId,
                assignment.fieldCode(),
                "ASSIGNMENT_AUTO_SUBMIT",
                operatorUserId,
                submitterDeptId,
                supervisorUserId,
                gaoxinUserId,
                assignment.assignmentId(),
                List.of(new ShowroomChangeRequestItem(assignment.fieldCode(), null, fieldValue))
        ));
        ShowroomFieldAssignment updated = assignment.autoSubmitted(savedRevisionId, changeRequest.changeRequestId());
        assignments.put(assignment.assignmentId(), updated);
        return new ShowroomAssignmentSubmitResult(updated, changeRequest);
    }

    private ShowroomFieldAssignment requireAssignment(Long assignmentId) {
        requireNonNull(assignmentId, "SHOWROOM_TARGET_NOT_FOUND: assignment id is required");
        ShowroomFieldAssignment assignment = assignments.get(assignmentId);
        if (assignment == null) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: assignment not found");
        }
        return assignment;
    }

    private static void validateEditableField(String targetType, String fieldCode) {
        requireText(targetType, "SHOWROOM_TARGET_NOT_FOUND: assignment target type is required");
        requireText(fieldCode, "SHOWROOM_TARGET_NOT_FOUND: assignment field code is required");
        if (TARGET_PRODUCT.equals(targetType)) {
            ShowroomFieldCatalog.productField(fieldCode);
            return;
        }
        if (TARGET_COMPANY.equals(targetType) && COMPANY_EDITABLE_FIELDS.contains(fieldCode)) {
            return;
        }
        throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: assignment field is not editable");
    }

    private static void requireNonNull(Object value, String message) {
        if (value == null) {
            throw new IllegalStateException(message);
        }
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(message);
        }
        return value;
    }

}
