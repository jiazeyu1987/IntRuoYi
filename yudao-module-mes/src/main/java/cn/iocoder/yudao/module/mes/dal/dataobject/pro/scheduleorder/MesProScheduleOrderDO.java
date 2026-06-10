package cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("mes_pro_schedule_order")
@KeySequence("mes_pro_schedule_order_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesProScheduleOrderDO extends BaseDO {

    @TableId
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
    private Integer activeFlag;
    private BigDecimal scheduledQuantity;
    private BigDecimal reportedQuantity;
    private String remark;

}
