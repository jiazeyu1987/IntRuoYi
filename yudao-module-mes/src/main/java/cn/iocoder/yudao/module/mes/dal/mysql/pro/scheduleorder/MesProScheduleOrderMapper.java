package cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MesProScheduleOrderMapper extends BaseMapperX<MesProScheduleOrderDO> {

    default MesProScheduleOrderDO selectActiveBySourceWorkOrderId(Long sourceWorkOrderId) {
        return selectOne(new LambdaQueryWrapperX<MesProScheduleOrderDO>()
                .eq(MesProScheduleOrderDO::getSourceWorkOrderId, sourceWorkOrderId)
                .eq(MesProScheduleOrderDO::getActiveFlag, 1));
    }

    default PageResult<MesProScheduleOrderDO> selectPage(MesProScheduleOrderPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MesProScheduleOrderDO>()
                .likeIfPresent(MesProScheduleOrderDO::getCode, reqVO.getCode())
                .likeIfPresent(MesProScheduleOrderDO::getSourceWorkOrderCode, reqVO.getSourceWorkOrderCode())
                .likeIfPresent(MesProScheduleOrderDO::getProductCode, reqVO.getProductCode())
                .eqIfPresent(MesProScheduleOrderDO::getStatus, reqVO.getStatus())
                .eqIfPresent(MesProScheduleOrderDO::getRiskStatus, reqVO.getRiskStatus())
                .betweenIfPresent(MesProScheduleOrderDO::getPromisedDeliveryDate, reqVO.getPromisedDeliveryDate())
                .orderByAsc(MesProScheduleOrderDO::getPriority)
                .orderByDesc(MesProScheduleOrderDO::getId));
    }

}
