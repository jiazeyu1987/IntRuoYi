package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionFieldAuditItemDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.projection.MesProBatchRecordExecutionFieldResponsibilityAuditProjection;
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

    default List<MesProBatchRecordExecutionFieldResponsibilityAuditProjection> selectResponsibilityProjectionList(
            Long executionId) {
        return selectList(new LambdaQueryWrapperX<MesProBatchRecordExecutionFieldAuditItemDO>()
                .eq(MesProBatchRecordExecutionFieldAuditItemDO::getExecutionId, executionId)
                .orderByAsc(MesProBatchRecordExecutionFieldAuditItemDO::getFieldAuditRevision)
                .orderByAsc(MesProBatchRecordExecutionFieldAuditItemDO::getId))
                .stream()
                .map(MesProBatchRecordExecutionFieldResponsibilityAuditProjection::from)
                .toList();
    }

    default List<MesProBatchRecordExecutionFieldResponsibilityAuditProjection>
    selectResponsibilityHistoryProjectionPage(Long executionId,
                                              String fieldPath,
                                              String fieldKey,
                                              Integer rowIndex,
                                              Integer columnIndex,
                                              Long cursorFieldAuditRevision,
                                              Long cursorAuditItemId,
                                              int limit) {
        LambdaQueryWrapperX<MesProBatchRecordExecutionFieldAuditItemDO> query =
                new LambdaQueryWrapperX<MesProBatchRecordExecutionFieldAuditItemDO>()
                        .eq(MesProBatchRecordExecutionFieldAuditItemDO::getExecutionId, executionId)
                        .eq(MesProBatchRecordExecutionFieldAuditItemDO::getFieldPath, fieldPath)
                        .eq(MesProBatchRecordExecutionFieldAuditItemDO::getFieldKey, fieldKey)
                        .eq(MesProBatchRecordExecutionFieldAuditItemDO::getRowIndex, rowIndex)
                        .eq(MesProBatchRecordExecutionFieldAuditItemDO::getColumnIndex, columnIndex);
        if (cursorFieldAuditRevision != null && cursorAuditItemId != null) {
            query.and(cursor -> cursor
                    .lt(MesProBatchRecordExecutionFieldAuditItemDO::getFieldAuditRevision,
                            cursorFieldAuditRevision)
                    .or(sameRevision -> sameRevision
                            .eq(MesProBatchRecordExecutionFieldAuditItemDO::getFieldAuditRevision,
                                    cursorFieldAuditRevision)
                            .lt(MesProBatchRecordExecutionFieldAuditItemDO::getId, cursorAuditItemId)));
        }
        return selectList(query
                .orderByDesc(MesProBatchRecordExecutionFieldAuditItemDO::getFieldAuditRevision)
                .orderByDesc(MesProBatchRecordExecutionFieldAuditItemDO::getId)
                .last("LIMIT " + limit))
                .stream()
                .map(MesProBatchRecordExecutionFieldResponsibilityAuditProjection::from)
                .toList();
    }
}
