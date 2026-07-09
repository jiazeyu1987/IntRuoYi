package cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

@Schema(description = "管理后台 - MES 工艺流程批记录保存 Request VO")
@Data
@Accessors(chain = true)
public class MesProRouteFlowBatchRecordSaveReqVO {

    @Schema(description = "批记录报表ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "report-001")
    @NotBlank(message = "批记录报表不能为空")
    private String batchRecordReportId;

    @Schema(description = "表单槽位类型：MAIN/LOSS_REPORT/PROCESS_INSPECTION/PARAMETER_RECORD", example = "MAIN")
    private String formSlotType;

    @Schema(description = "记录类型：BATCH_RECORD/INTERNAL_RECORD", requiredMode = Schema.RequiredMode.REQUIRED, example = "INTERNAL_RECORD")
    @NotBlank(message = "记录类型不能为空")
    private String recordCategory;

    @Schema(description = "校验策略：CONTROLLED_BATCH/INTERNAL_TRACE", requiredMode = Schema.RequiredMode.REQUIRED, example = "INTERNAL_TRACE")
    @NotBlank(message = "校验策略不能为空")
    private String validationProfile;

    @Schema(description = "对象级权限范围ID", example = "5001")
    private Long permissionScopeId;

    @Schema(description = "必填策略：REQUIRED/CONDITIONAL_REQUIRED/OPTIONAL/SKIPPABLE_CONTROLLED", example = "REQUIRED")
    private String requiredPolicy;

    @Schema(description = "条件必填表达式 JSON", example = "{\"trigger\":\"lossQuantityPositive\"}")
    private String requiredConditionJson;

    @Schema(description = "责任角色 Key：PRODUCTION/QUALITY/EQUIPMENT/QA/ARCHIVE", example = "QUALITY")
    private String ownerRoleKey;

    @Schema(description = "归档可见性：FINAL_DHR/INTERNAL_REVIEW/AUDIT_ONLY/ATTACHMENT_REFERENCE", example = "FINAL_DHR")
    private String archiveVisibility;

    @Schema(description = "槽位配置快照 Hash，由后端保存时生成", example = "sha256")
    private String slotConfigSnapshotHash;

    @Schema(description = "批记录执行顺序", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "批记录执行顺序不能为空")
    private Integer reportSort;

    @Schema(description = "备注")
    private String remark;

}
