package cn.iocoder.yudao.module.dcc.controller.admin.signature.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - DCC电子签名记录 Response VO")
@Data
public class DccElectronicSignatureRespVO {

    @Schema(description = "签名记录ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long id;

    @Schema(description = "受控文件ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "900")
    private Long controlledFileId;

    @Schema(description = "受控文件标题", example = "受控文件A")
    private String controlledFileTitle;

    @Schema(description = "文件编号", example = "DCC-001")
    private String controlledFileNumber;

    @Schema(description = "受控文件状态", example = "PENDING_MATRIX_REVIEW")
    private String controlledFileStatus;

    @Schema(description = "BPM任务ID", example = "task-1")
    private String taskId;

    @Schema(description = "签名人用户ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "99")
    private Long actorId;

    @Schema(description = "签名人账号", example = "auditor")
    private String actorUsername;

    @Schema(description = "签名人昵称", example = "审核员")
    private String actorNickname;

    @Schema(description = "签名动作", requiredMode = Schema.RequiredMode.REQUIRED, example = "APPROVE")
    private String actionType;

    @Schema(description = "签名方式", requiredMode = Schema.RequiredMode.REQUIRED, example = "PASSWORD")
    private String signatureMode;

    @Schema(description = "密码验签结果", example = "true")
    private Boolean passwordVerified;

    @Schema(description = "签名意见", example = "looks good")
    private String comment;

    @Schema(description = "签名时间", example = "2026-05-16 19:50:00")
    private LocalDateTime signedAt;
}
