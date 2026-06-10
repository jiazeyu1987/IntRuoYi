package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class MesProScheduleOrderProcessRespVO {

    private Long id;
    private Long scheduleOrderId;
    private Long routeProcessId;
    private Long processId;
    private String processCode;
    private String processName;
    private Long workstationId;
    private String workstationCode;
    private String workstationName;
    private Integer sort;
    private Boolean schedulingEnabled;
    private BigDecimal plannedQuantity;
    private BigDecimal reportedQuantity;
    private Integer status;
    private String capacitySource;
    private BigDecimal standardHourlyCapacity;
    private BigDecimal standardShiftCapacity;
    private BigDecimal shiftHours;
    private BigDecimal resourceQuantity;

}
