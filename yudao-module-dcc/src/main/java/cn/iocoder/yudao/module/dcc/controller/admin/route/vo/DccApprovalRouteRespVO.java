package cn.iocoder.yudao.module.dcc.controller.admin.route.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DccApprovalRouteRespVO {
    private Long id;
    private Long categoryId;
    private Integer versionNo;
    private Boolean active;
    private LocalDateTime effectiveTime;
    private String remark;
    private List<DccApprovalRouteNodeRespVO> nodes;
}
