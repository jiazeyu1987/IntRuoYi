package cn.iocoder.yudao.module.showroom.workflow.model;

import java.util.List;

public record ShowroomChangeRequest(Long changeRequestId, String targetType, Long targetId, Long targetRevisionId,
                                    String moduleCode, String submissionSource, String status, Long submittedBy,
                                    Long submitterDeptId, Long supervisorUserId, Long gaoxinUserId,
                                    Long sourceAssignmentId, List<ShowroomChangeRequestItem> items) {

    public ShowroomChangeRequest {
        items = List.copyOf(items);
    }

    public ShowroomChangeRequest withStatus(String nextStatus) {
        return new ShowroomChangeRequest(changeRequestId, targetType, targetId, targetRevisionId, moduleCode,
                submissionSource, nextStatus, submittedBy, submitterDeptId, supervisorUserId, gaoxinUserId,
                sourceAssignmentId, items);
    }

}
