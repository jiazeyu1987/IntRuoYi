package cn.iocoder.yudao.module.dcc.controller.admin.route.vo;

import lombok.Data;

import java.util.List;

@Data
public class DccApprovalRoutePreviewRespVO {
    private Integer stageNo;
    private String stageName;
    private Integer approvalMode;
    private Integer approverType;
    private Long approverRefId;
    private List<Long> resolvedUserIds;
}
