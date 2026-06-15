package cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - MES 工艺路线用途批记录 Response VO")
@Data
public class MesProRouteUseBatchRecordRespVO {

    @Schema(description = "批记录报表ID", example = "report-001")
    private String batchRecordReportId;

    @Schema(description = "批记录报表编码", example = "BR-001")
    private String batchRecordReportCode;

    @Schema(description = "批记录报表名称", example = "电子批记录-表1")
    private String batchRecordReportName;

    @Schema(description = "记录类型：BATCH_RECORD/INTERNAL_RECORD", example = "INTERNAL_RECORD")
    private String recordCategory;

    @Schema(description = "校验策略：CONTROLLED_BATCH/INTERNAL_TRACE", example = "INTERNAL_TRACE")
    private String validationProfile;

    @Schema(description = "对象级权限范围ID", example = "5001")
    private Long permissionScopeId;

    @Schema(description = "批记录执行顺序", example = "1")
    private Integer reportSort;

    @Schema(description = "备注")
    private String remark;

}
