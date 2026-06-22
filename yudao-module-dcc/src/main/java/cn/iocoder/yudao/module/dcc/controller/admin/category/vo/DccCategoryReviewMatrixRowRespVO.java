package cn.iocoder.yudao.module.dcc.controller.admin.category.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DccCategoryReviewMatrixRowRespVO {

    private Long categoryId;
    private String code;
    private String name;
    private Boolean active;
    private Boolean configured;
    private Integer routeVersionNo;
    private LocalDateTime effectiveTime;
    private String remark;
    private List<Long> signoffPositionIds;
    private List<String> signoffPositionNames;
    private List<Long> approvalPositionIds;
    private List<String> approvalPositionNames;
}
