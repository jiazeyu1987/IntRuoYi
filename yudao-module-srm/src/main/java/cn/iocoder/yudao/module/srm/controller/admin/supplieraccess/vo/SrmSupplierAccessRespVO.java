package cn.iocoder.yudao.module.srm.controller.admin.supplieraccess.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - SRM 供应商准入 Response VO")
@Data
public class SrmSupplierAccessRespVO {

    @Schema(description = "准入档案编号", example = "1")
    private Long id;

    @Schema(description = "ERP 供应商编号", example = "2")
    private Long supplierId;

    @Schema(description = "供应商名称", example = "山东瑛泰医疗器械有限公司")
    private String supplierName;

    @Schema(description = "准入状态", example = "APPROVED")
    private String accessStatus;

    @Schema(description = "准入状态文案", example = "已通过")
    private String accessStatusLabel;

    @Schema(description = "是否启用", example = "true")
    private Boolean enabled;

    @Schema(description = "准入备注")
    private String accessRemark;

    @Schema(description = "未处理高风险数量", example = "1")
    private Long openHighRiskCount;

    @Schema(description = "资格概览", example = "高风险阻断")
    private String eligibilitySummary;

    @Schema(description = "提交人", example = "aoteman")
    private String submittedName;

    @Schema(description = "提交时间")
    private LocalDateTime submittedTime;

    @Schema(description = "审核人", example = "aoteman")
    private String auditName;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "审核备注")
    private String auditRemark;

    @Schema(description = "停用人")
    private String disabledName;

    @Schema(description = "停用时间")
    private LocalDateTime disabledTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
