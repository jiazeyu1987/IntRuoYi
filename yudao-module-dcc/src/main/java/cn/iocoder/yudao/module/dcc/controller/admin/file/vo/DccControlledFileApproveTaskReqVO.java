package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - DCC 受控文件审批通过 Request VO")
@Data
public class DccControlledFileApproveTaskReqVO {

    @Schema(description = "BPM 任务编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "task-1")
    @NotBlank(message = "任务编号不能为空")
    private String taskId;

    @Schema(description = "当前登录密码", requiredMode = Schema.RequiredMode.REQUIRED, example = "123456")
    @NotBlank(message = "密码不能为空")
    private String password;

    @Schema(description = "审批意见", example = "同意发布")
    private String reason;

    @Schema(description = "第四节点上传的受控章 PDF 文件编号", example = "1001")
    private Long stampedPdfFileId;

    @Schema(description = "申请人培训记录文件编号", example = "1002")
    private Long trainingRecordFileId;

    @Schema(description = "第四节点选择的电子发放接收人用户编号")
    private List<Long> electronicDistributionRecipientUserIds;

}
