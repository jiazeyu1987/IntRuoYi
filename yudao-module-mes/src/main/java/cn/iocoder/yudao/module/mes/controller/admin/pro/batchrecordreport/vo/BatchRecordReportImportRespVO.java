package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 电子批记录导入生成报表 Response VO")
@Data
public class BatchRecordReportImportRespVO {

    @Schema(description = "导入生成报表总数", example = "10")
    private Integer importedCount;

    @Schema(description = "新建报表数", example = "10")
    private Integer createdCount;

    @Schema(description = "覆盖更新报表数", example = "0")
    private Integer updatedCount;

    @Schema(description = "本次处理的报表")
    private List<BatchRecordReportRespVO> reports;
}
