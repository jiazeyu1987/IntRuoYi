package cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.math.BigDecimal;

@TableName("mes_pro_schedule_order_process")
@KeySequence("mes_pro_schedule_order_process_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesProScheduleOrderProcessDO extends BaseDO {

    @TableId
    private Long id;
    private Long scheduleOrderId;
    private Long sourceWorkOrderId;
    private Long routeId;
    private Long routeProcessId;
    private Long processId;
    private String processCode;
    private String processName;
    private Long workstationId;
    private String workstationCode;
    private String workstationName;
    private Integer sort;
    private String previousNextRelation;
    private Boolean schedulingEnabled;
    private BigDecimal plannedQuantity;
    private BigDecimal reportedQuantity;
    private Integer status;
    private String capacitySource;
    private BigDecimal standardHourlyCapacity;
    private BigDecimal standardShiftCapacity;
    private BigDecimal shiftHours;
    private BigDecimal resourceQuantity;
    private String capacitySnapshot;

}
