package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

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

    @Schema(description = "当前工序为该工序的排产工单编号列表")
    private List<Long> scheduleOrderIds;

}
