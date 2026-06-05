package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "Admin - DCC controlled file product name recognition response")
@Data
public class DccControlledFileProductNameRecognitionRespVO {

    @Schema(description = "Controlled file id", requiredMode = Schema.RequiredMode.REQUIRED, example = "900")
    private Long controlledFileId;

    @Schema(description = "Recognized product name", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "万级净化车间沉降菌测试报告")
    private String productName;

}
