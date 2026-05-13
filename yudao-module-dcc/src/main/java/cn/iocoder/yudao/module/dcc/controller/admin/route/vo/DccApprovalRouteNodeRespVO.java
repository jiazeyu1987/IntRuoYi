package cn.iocoder.yudao.module.dcc.controller.admin.route.vo;

import lombok.Data;

@Data
public class DccApprovalRouteNodeRespVO {
    private Long id;
    private Long routeId;
    private Integer stageNo;
    private String stageName;
    private String candidateSourceType;
    private Long candidateSourceId;
    private String approveMethod;
    private Integer approveRatio;
    private Boolean required;
    private Integer sort;
}
