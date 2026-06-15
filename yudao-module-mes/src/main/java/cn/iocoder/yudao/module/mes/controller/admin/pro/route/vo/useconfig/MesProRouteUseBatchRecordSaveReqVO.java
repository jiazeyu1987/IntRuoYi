package cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

@Schema(description = "管理后台 - MES 工艺路线用途批记录保存 Request VO")
@Data
@Accessors(chain = true)
public class MesProRouteUseBatchRecordSaveReqVO {

    @Schema(description = "批记录报表ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "report-001")
    @NotBlank(message = "批记录报表不能为空")
    private String batchRecordReportId;

    @Schema(description = "记录类型：BATCH_RECORD/INTERNAL_RECORD", requiredMode = Schema.RequiredMode.REQUIRED, example = "INTERNAL_RECORD")
    @NotBlank(message = "记录类型不能为空")
    private String recordCategory;

    @Schema(description = "校验策略：CONTROLLED_BATCH/INTERNAL_TRACE", requiredMode = Schema.RequiredMode.REQUIRED, example = "INTERNAL_TRACE")
    @NotBlank(message = "校验策略不能为空")
    private String validationProfile;

    @Schema(description = "对象级权限范围ID", example = "5001")
    private Long permissionScopeId;

    @Schema(description = "批记录执行顺序", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "批记录执行顺序不能为空")
    private Integer reportSort;

    @Schema(description = "备注")
    private String remark;

}
