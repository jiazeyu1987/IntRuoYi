package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - MES 排产工单当前工序在制订单统计 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesProScheduleOrderProcessWipRespVO {

    @Schema(description = "工序编号", example = "300")
    private Long processId;

    @Schema(description = "工序编码", example = "B010")
    private String processCode;

    @Schema(description = "工序名称", example = "清洗")
    private String processName;

    @Schema(description = "当前在制订单数", example = "5")
    private Long wipOrderCount;

    @Schema(description = "当前班次产能", example = "500")
    private BigDecimal shiftCapacityTotal;

    @Schema(description = "班次状态", example = "白班")
    private String shiftStatus;

    @Schema(description = "未完成订单需求", example = "1500")
    private BigDecimal unfinishedDemandQuantity;

    @Schema(description = "按班次产能预计完成时间")
    private LocalDateTime estimatedCompletionTime;

    @Schema(description = "今日历史报工数量", example = "320")
    private BigDecimal todayFeedbackQuantity;

    @Schema(description = "当前工序为该工序的排产工单编号列表")
    private List<Long> scheduleOrderIds;

}
