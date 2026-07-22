package cn.iocoder.yudao.module.bpm.controller.admin.businessapproval.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Schema(description = "管理后台 - 平台业务审批策略切换模式 Request VO")
@Data
public class BusinessApprovalPolicySwitchModeReqVO {

    @Schema(description = "目标策略模式")
    @NotBlank
    private String policyMode;

    @Schema(description = "BPM 流程定义 key；开启审批时必填")
    private String processDefinitionKey;

    @Schema(description = "电子签名密码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "电子签名密码不能为空")
    private String signaturePassword;

}
