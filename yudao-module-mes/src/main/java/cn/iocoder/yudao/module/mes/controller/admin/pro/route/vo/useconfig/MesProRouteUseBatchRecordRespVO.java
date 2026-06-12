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

    @Schema(description = "批记录执行顺序", example = "1")
    private Integer reportSort;

    @Schema(description = "备注")
    private String remark;

}
