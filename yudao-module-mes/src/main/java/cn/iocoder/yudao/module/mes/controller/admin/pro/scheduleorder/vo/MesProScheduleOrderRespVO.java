package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - MES 排产工单 Response VO")
@Data
public class MesProScheduleOrderRespVO {

    private Long id;
    private String code;
    private Long sourceWorkOrderId;
    private String sourceWorkOrderCode;
    private String sourceOrderCode;
    private Long productId;
    private String productCode;
    private String productName;
    private String productSpecification;
    private Long routeId;
    private String routeCode;
    private String routeName;
    private BigDecimal plannedQuantity;
    private LocalDateTime promisedDeliveryDate;
    private Integer priority;
    private Integer status;
    private Integer riskStatus;
    private Integer diffStatus;
    private BigDecimal scheduledQuantity;
    private BigDecimal reportedQuantity;
    private String remark;

}
