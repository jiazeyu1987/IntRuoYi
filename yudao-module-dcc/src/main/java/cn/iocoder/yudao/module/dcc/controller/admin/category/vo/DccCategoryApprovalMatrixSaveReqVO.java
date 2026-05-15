package cn.iocoder.yudao.module.dcc.controller.admin.category.vo;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DccCategoryApprovalMatrixSaveReqVO {

    @NotNull(message = "生效时间不能为空")
    private LocalDateTime effectiveTime;

    private String remark;

    @NotEmpty(message = "第二层审核会签岗位不能为空")
    private List<Long> signoffPositionIds;

    @NotEmpty(message = "第三层批准岗位不能为空")
    private List<Long> approvalPositionIds;
}
