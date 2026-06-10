package cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

@TableName("mes_pro_schedule_order_diff")
@KeySequence("mes_pro_schedule_order_diff_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesProScheduleOrderDiffDO extends BaseDO {

    @TableId
    private Long id;
    private Long scheduleOrderId;
    private Long sourceWorkOrderId;
    private String fieldName;
    private String oldValue;
    private String newValue;
    private Integer status;
    private String remark;

}
