package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - MES 批记录模板导入提交 Request VO")
@Data
public class MesProBatchRecordTemplateImportCommitReqVO {

    @Schema(description = "导入会话 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "导入会话 ID 不能为空")
    private Long importId;

    @Schema(description = "选中的源表序号列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "至少需要选择一个源表序号")
    private List<Integer> selectedTableIndexes;
}
