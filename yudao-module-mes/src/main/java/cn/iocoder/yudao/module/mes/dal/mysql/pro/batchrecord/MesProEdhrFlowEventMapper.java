package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrFlowEventPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrFlowEventDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MesProEdhrFlowEventMapper extends BaseMapperX<MesProEdhrFlowEventDO> {

    default PageResult<MesProEdhrFlowEventDO> selectPage(MesProEdhrFlowEventPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MesProEdhrFlowEventDO>()
                .eq(MesProEdhrFlowEventDO::getBusinessObjectType, reqVO.getBusinessObjectType())
                .eq(MesProEdhrFlowEventDO::getBusinessObjectId, reqVO.getBusinessObjectId())
                .eqIfPresent(MesProEdhrFlowEventDO::getFlowInstanceId, reqVO.getFlowInstanceId())
                .eqIfPresent(MesProEdhrFlowEventDO::getEventType, reqVO.getEventType())
                .orderByDesc(MesProEdhrFlowEventDO::getOccurredAt)
                .orderByDesc(MesProEdhrFlowEventDO::getId));
    }
}
