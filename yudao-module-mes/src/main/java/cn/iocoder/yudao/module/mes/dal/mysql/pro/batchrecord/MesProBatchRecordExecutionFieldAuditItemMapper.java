package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionFieldAuditItemDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MesProBatchRecordExecutionFieldAuditItemMapper
        extends BaseMapperX<MesProBatchRecordExecutionFieldAuditItemDO> {

    default List<MesProBatchRecordExecutionFieldAuditItemDO> selectListByBatchId(Long auditBatchId) {
        return selectList(new LambdaQueryWrapperX<MesProBatchRecordExecutionFieldAuditItemDO>()
                .eq(MesProBatchRecordExecutionFieldAuditItemDO::getAuditBatchId, auditBatchId)
                .orderByAsc(MesProBatchRecordExecutionFieldAuditItemDO::getBatchItemIndex)
                .orderByAsc(MesProBatchRecordExecutionFieldAuditItemDO::getId));
    }

    default List<MesProBatchRecordExecutionFieldAuditItemDO> selectListByExecutionId(Long executionId) {
        return selectList(new LambdaQueryWrapperX<MesProBatchRecordExecutionFieldAuditItemDO>()
                .eq(MesProBatchRecordExecutionFieldAuditItemDO::getExecutionId, executionId)
                .orderByAsc(MesProBatchRecordExecutionFieldAuditItemDO::getFieldAuditRevision)
                .orderByAsc(MesProBatchRecordExecutionFieldAuditItemDO::getId));
    }
}
