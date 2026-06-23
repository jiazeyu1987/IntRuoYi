package cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.calendar;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Schema(description = "管理后台 - MES 排程日历产能生成 Response VO")
@Data
@Builder
public class MesProScheduleCalendarCapacityGenerateRespVO {

    @Schema(description = "开始日期")
    private String startDate;

    @Schema(description = "结束日期")
    private String endDate;

    @Schema(description = "纳入生成的产线数量")
    private Integer lineCount;

    @Schema(description = "新增日期班次产能数量")
    private Integer generatedCount;

    @Schema(description = "因已存在日期班次产能而跳过的数量")
    private Integer skippedExistingCount;

    @Schema(description = "因休息日而跳过的产线日期数量")
    private Integer skippedRestCount;

    @Schema(description = "因无可用班次而跳过的产线日期数量")
    private Integer skippedNoShiftCount;

}
