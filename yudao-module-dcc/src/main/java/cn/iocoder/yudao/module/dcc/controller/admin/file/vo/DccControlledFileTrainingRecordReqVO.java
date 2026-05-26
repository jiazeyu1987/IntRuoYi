package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - DCC 申请人培训记录上传 Request VO")
@Data
public class DccControlledFileTrainingRecordReqVO {

    @Schema(description = "培训记录文件编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1002")
    @NotNull(message = "培训记录文件不能为空")
    private Long trainingRecordFileId;

}
