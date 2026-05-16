package cn.iocoder.yudao.module.dcc.controller.admin.signature.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - DCC电子签名授权 Response VO")
@Data
public class DccElectronicSignatureAuthorizationRespVO {

    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "99")
    private Long userId;

    @Schema(description = "用户账号", requiredMode = Schema.RequiredMode.REQUIRED, example = "auditor")
    private String username;

    @Schema(description = "用户昵称", requiredMode = Schema.RequiredMode.REQUIRED, example = "审核员")
    private String nickname;

    @Schema(description = "手机号", example = "18888888888")
    private String mobile;

    @Schema(description = "用户状态", example = "0")
    private Integer status;

    @Schema(description = "最近登录时间")
    private LocalDateTime loginDate;

    @Schema(description = "是否开通电子签名授权", requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
    private Boolean electronicSignatureEnabled;
}
