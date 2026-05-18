package cn.iocoder.yudao.module.showroom.workflow.model;

import java.util.List;

public record ShowroomWorkflowStart(String targetType, Long targetId, Long targetRevisionId, String moduleCode,
                                    String submissionSource, Long submittedBy, Long submitterDeptId,
                                    Long supervisorUserId, Long gaoxinUserId, Long sourceAssignmentId,
                                    List<ShowroomChangeRequestItem> items) {
}
