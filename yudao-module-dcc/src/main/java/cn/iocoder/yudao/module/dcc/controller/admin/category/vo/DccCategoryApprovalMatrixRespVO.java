package cn.iocoder.yudao.module.dcc.controller.admin.category.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DccCategoryApprovalMatrixRespVO {

    private Long categoryId;
    private Integer routeVersionNo;
    private LocalDateTime effectiveTime;
    private String remark;
    private List<Long> signoffPositionIds;
    private List<Long> approvalPositionIds;
}
