package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import lombok.Data;

import java.util.List;

@Data
public class DccControlledFileRouteSnapshotRespVO {

    private Long id;
    private Integer routeVersionNo;
    private Integer stageNo;
    private String candidateSourceType;
    private Long candidateSourceId;
    private String approveMethod;
    private Integer approveRatio;
    private List<Long> resolvedUserIds;
}
