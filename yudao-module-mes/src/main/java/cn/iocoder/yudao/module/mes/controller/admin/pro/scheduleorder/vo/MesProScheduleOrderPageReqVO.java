package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - MES 排产工单分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class MesProScheduleOrderPageReqVO extends PageParam {

    private String code;
    private String sourceWorkOrderCode;
    private String productCode;
    private Integer status;
    private Integer riskStatus;
    private LocalDateTime[] promisedDeliveryDate;

}
