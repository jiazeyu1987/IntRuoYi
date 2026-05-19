package cn.iocoder.yudao.module.showroom.workflow.model;

import java.util.Map;

public record ShowroomApprovalTargetPreview(String targetType, Long targetId, Long liveRevisionId,
                                            Long targetRevisionId, Map<String, String> liveFields,
                                            Map<String, String> targetFields) {

    public ShowroomApprovalTargetPreview {
        liveFields = Map.copyOf(liveFields);
        targetFields = Map.copyOf(targetFields);
    }

}
