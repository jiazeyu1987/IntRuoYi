package cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.calendar;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "管理后台 - MES 排程日历单日详情 Response VO")
@Data
public class MesProScheduleCalendarDayDetailRespVO {

    private String date;

    private String simulationCurrentDate;

    private Boolean holiday;

    private String dateShiftMode;

    private Integer dayShiftTaskCount;

    private Integer nightShiftTaskCount;

    private List<WorkshopDetailItem> workshops;

    private MaterialShortageSummary materialShortageSummary;

    @Data
    @Builder
    public static class WorkshopDetailItem {
        private Long workshopId;
        private String workshopCode;
        private String workshopName;
        private Integer taskCount;
        private Integer orderCount;
        private Integer busyLineCount;
        private List<LineDetailItem> lines;
    }

    @Data
    @Builder
    public static class LineDetailItem {
        private Long lineId;
        private String lineCode;
        private String lineName;
        private Integer taskCount;
        private Integer orderCount;
        private List<TaskDetailItem> tasks;
    }

    @Data
    @Builder
    public static class TaskDetailItem {
        private Long taskId;
        private String taskCode;
        private Long workOrderId;
        private String workOrderCode;
        private Long routeId;
        private String routeName;
        private String processName;
        private String itemCode;
        private String itemName;
        private String shiftCode;
        private BigDecimal quantity;
        private String startTime;
        private String endTime;
        private String scheduleSource;
        private Boolean locked;
        private String riskStatus;
    }

    @Data
    @Builder
    public static class MaterialShortageSummary {
        private Integer shortageCount;
        private BigDecimal totalShortageQty;
        private List<MaterialShortageItem> items;
    }

    @Data
    @Builder
    public static class MaterialShortageItem {
        private Long issueId;
        private String severity;
        private Long workOrderId;
        private String workOrderCode;
        private Long materialId;
        private String materialCode;
        private String materialName;
        private BigDecimal scheduledUsageQty;
        private BigDecimal remainingAvailableQty;
        private Integer affectedWorkOrderCount;
        private BigDecimal requiredQty;
        private BigDecimal availableQty;
        private BigDecimal shortageQty;
        private String message;
    }

}
