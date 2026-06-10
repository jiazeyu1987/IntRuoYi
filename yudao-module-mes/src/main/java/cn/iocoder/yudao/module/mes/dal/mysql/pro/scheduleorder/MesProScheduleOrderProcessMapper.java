package cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Collections;

@Mapper
public interface MesProScheduleOrderProcessMapper extends BaseMapperX<MesProScheduleOrderProcessDO> {

    default List<MesProScheduleOrderProcessDO> selectListByScheduleOrderId(Long scheduleOrderId) {
        if (scheduleOrderId == null) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<MesProScheduleOrderProcessDO>()
                .eq(MesProScheduleOrderProcessDO::getScheduleOrderId, scheduleOrderId)
                .orderByAsc(MesProScheduleOrderProcessDO::getSort));
    }

}
