package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 电子批记录 Word 导入预检 Response VO")
@Data
public class BatchRecordReportImportPreflightRespVO {

    @Schema(description = "识别路线", example = "B")
    private String routeKey;

    @Schema(description = "批记录名称", example = "球囊扩张压力泵")
    private String batchRecordName;

    @Schema(description = "批记录定义 ID", example = "1001")
    private Long batchRecordDefinitionId;

    @Schema(description = "当前批记录版本 ID", example = "2001")
    private Long currentBatchRecordVersionId;

    @Schema(description = "当前批记录版本号", example = "V2.0")
    private String currentBatchRecordVersionNo;

    @Schema(description = "当前批记录版本状态", example = "APPROVED")
    private String currentBatchRecordVersionStatus;

    @Schema(description = "当前批记录版本是否仍有主批记录表单", example = "true")
    private Boolean currentBatchRecordHasMainReports;

    @Schema(description = "当前工艺路线 ID", example = "3001")
    private Long currentRouteId;

    @Schema(description = "当前工艺路线编码", example = "ROUTE202607120001")
    private String currentRouteCode;

    @Schema(description = "当前工艺路线名称", example = "球囊扩张压力泵方案")
    private String currentRouteName;

    @Schema(description = "当前工艺路线版本 ID", example = "4001")
    private Long currentRouteVersionId;

    @Schema(description = "当前工艺路线版本号", example = "V1")
    private String currentRouteVersionNo;

    @Schema(description = "当前工艺路线版本是否活跃", example = "true")
    private Boolean currentRouteVersionActive;

    @Schema(description = "可选择重建的产线项")
    private List<BatchRecordReportImportRouteProductRespVO> routeProductOptions;
}
