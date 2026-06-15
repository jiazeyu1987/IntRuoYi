package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrOperationAuditEventDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MesProEdhrOperationAuditEventMapper extends BaseMapperX<MesProEdhrOperationAuditEventDO> {

    default List<MesProEdhrOperationAuditEventDO> selectListByObject(String objectType, String objectId) {
        return selectList(new LambdaQueryWrapperX<MesProEdhrOperationAuditEventDO>()
                .eq(MesProEdhrOperationAuditEventDO::getObjectType, objectType)
                .eq(MesProEdhrOperationAuditEventDO::getObjectId, objectId)
                .orderByDesc(MesProEdhrOperationAuditEventDO::getOccurredAt)
                .orderByDesc(MesProEdhrOperationAuditEventDO::getId));
    }
}
