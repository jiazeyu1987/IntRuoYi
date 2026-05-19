package cn.iocoder.yudao.module.showroom.workflow.model;

import java.time.Instant;

public record ShowroomChangeRequestItem(String fieldCode, String oldValueJson, String newValueJson,
                                        String approvalStatus, Long approvedBy, Instant approvedAt,
                                        String comment) {

    public ShowroomChangeRequestItem(String fieldCode, String oldValueJson, String newValueJson) {
        this(fieldCode, oldValueJson, newValueJson, "PENDING", null, null, null);
    }
}
