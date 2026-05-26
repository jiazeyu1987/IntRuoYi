package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionTrackingPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.Collection;
import java.util.List;

@Mapper
public interface MesProBatchRecordExecutionMapper extends BaseMapperX<MesProBatchRecordExecutionDO> {

    @Update("UPDATE mes_pro_batch_record_execution SET active_context_key = NULL WHERE id = #{id}")
    void clearActiveContextKey(@Param("id") Long id);

    default PageResult<MesProBatchRecordExecutionDO> selectPage(MesProBatchRecordExecutionPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MesProBatchRecordExecutionDO>()
                .eqIfPresent(MesProBatchRecordExecutionDO::getTemplateId, reqVO.getTemplateId())
                .eqIfPresent(MesProBatchRecordExecutionDO::getWorkOrderId, reqVO.getWorkOrderId())
                .eqIfPresent(MesProBatchRecordExecutionDO::getRouteProcessId, reqVO.getRouteProcessId())
                .eqIfPresent(MesProBatchRecordExecutionDO::getTaskId, reqVO.getTaskId())
                .eqIfPresent(MesProBatchRecordExecutionDO::getWorkstationId, reqVO.getWorkstationId())
                .eqIfPresent(MesProBatchRecordExecutionDO::getBatchRecordReportId, reqVO.getBatchRecordReportId())
                .likeIfPresent(MesProBatchRecordExecutionDO::getBatchCode, reqVO.getBatchCode())
                .eqIfPresent(MesProBatchRecordExecutionDO::getStatus, reqVO.getStatus())
                .orderByDesc(MesProBatchRecordExecutionDO::getId));
    }

    default PageResult<MesProBatchRecordExecutionDO> selectTrackingPage(MesProBatchRecordExecutionTrackingPageReqVO reqVO) {
        return selectTrackingPage(reqVO, null, null);
    }

    default List<Long> selectIdsByExecutionCode(String executionCode) {
        return selectList(new LambdaQueryWrapperX<MesProBatchRecordExecutionDO>()
                        .likeIfPresent(MesProBatchRecordExecutionDO::getExecutionCode, executionCode))
                .stream()
                .map(MesProBatchRecordExecutionDO::getId)
                .toList();
    }

    default PageResult<MesProBatchRecordExecutionDO> selectTrackingPage(MesProBatchRecordExecutionTrackingPageReqVO reqVO,
                                                                        Collection<Long> routeProcessIds,
                                                                        Collection<Long> actorMatchedExecutionIds) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MesProBatchRecordExecutionDO>()
                .likeIfPresent(MesProBatchRecordExecutionDO::getExecutionCode, reqVO.getExecutionCode())
                .likeIfPresent(MesProBatchRecordExecutionDO::getWorkOrderCode, reqVO.getWorkOrderCode())
                .likeIfPresent(MesProBatchRecordExecutionDO::getBatchCode, reqVO.getBatchCode())
                .eqIfPresent(MesProBatchRecordExecutionDO::getProcessInstanceId, reqVO.getProcessInstanceId())
                .inIfPresent(MesProBatchRecordExecutionDO::getRouteProcessId, routeProcessIds)
                .inIfPresent(MesProBatchRecordExecutionDO::getId, actorMatchedExecutionIds)
                .eqIfPresent(MesProBatchRecordExecutionDO::getWorkstationId, reqVO.getWorkstationId())
                .eqIfPresent(MesProBatchRecordExecutionDO::getStatus, reqVO.getStatus())
                .eqIfPresent(MesProBatchRecordExecutionDO::getSubmittedBy, reqVO.getSubmittedBy())
                .eqIfPresent(MesProBatchRecordExecutionDO::getApprovedBy, reqVO.getApprovedBy())
                .betweenIfPresent(MesProBatchRecordExecutionDO::getUpdateTime,
                        reqVO.getOccurredAtStart() == null ? reqVO.getBeginTime() : reqVO.getOccurredAtStart(),
                        reqVO.getOccurredAtEnd() == null ? reqVO.getEndTime() : reqVO.getOccurredAtEnd())
                .orderByDesc(MesProBatchRecordExecutionDO::getUpdateTime)
                .orderByDesc(MesProBatchRecordExecutionDO::getId));
    }

    default MesProBatchRecordExecutionDO selectActiveByContext(Long workOrderId, Long taskId, Long routeProcessId,
                                                               Long workstationId, String batchCode,
                                                               Collection<Integer> activeStatuses) {
        return selectOne(new LambdaQueryWrapperX<MesProBatchRecordExecutionDO>()
                .eq(MesProBatchRecordExecutionDO::getWorkOrderId, workOrderId)
                .eq(MesProBatchRecordExecutionDO::getRouteProcessId, routeProcessId)
                .eq(MesProBatchRecordExecutionDO::getBatchCode, batchCode)
                .in(MesProBatchRecordExecutionDO::getStatus, activeStatuses)
                .eq(taskId != null, MesProBatchRecordExecutionDO::getTaskId, taskId)
                .isNull(taskId == null, MesProBatchRecordExecutionDO::getTaskId)
                .eq(workstationId != null, MesProBatchRecordExecutionDO::getWorkstationId, workstationId)
                .isNull(workstationId == null, MesProBatchRecordExecutionDO::getWorkstationId)
                .orderByDesc(MesProBatchRecordExecutionDO::getId));
    }
}
