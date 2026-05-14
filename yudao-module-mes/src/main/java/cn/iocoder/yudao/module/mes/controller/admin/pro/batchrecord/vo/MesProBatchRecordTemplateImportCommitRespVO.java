package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Schema(description = "管理后台 - MES 批记录模板导入提交 Response VO")
@Data
@Accessors(chain = true)
public class MesProBatchRecordTemplateImportCommitRespVO {

    @Schema(description = "新建模板 ID 列表")
    private List<Long> createdIds;

    @Schema(description = "新建数量")
    private Integer createdCount;
}
