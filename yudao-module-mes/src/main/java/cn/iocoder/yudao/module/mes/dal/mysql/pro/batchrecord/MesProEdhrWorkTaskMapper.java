package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MesProEdhrWorkTaskMapper extends BaseMapperX<MesProEdhrWorkTaskDO> {

    default PageResult<MesProEdhrWorkTaskDO> selectMyPage(MesProEdhrWorkTaskPageReqVO reqVO,
                                                          Long assigneeUserId,
                                                          String status) {
        return selectPage(reqVO, baseMyWrapper(reqVO, assigneeUserId)
                .eq(MesProEdhrWorkTaskDO::getStatus, status)
                .orderByDesc(MesProEdhrWorkTaskDO::getId));
    }

    default PageResult<MesProEdhrWorkTaskDO> selectDonePage(MesProEdhrWorkTaskPageReqVO reqVO,
                                                            Long assigneeUserId) {
        return selectPage(reqVO, baseMyWrapper(reqVO, assigneeUserId)
                .eq(MesProEdhrWorkTaskDO::getStatus, MesProEdhrWorkTaskStatus.DONE)
                .orderByDesc(MesProEdhrWorkTaskDO::getCompletedAt)
                .orderByDesc(MesProEdhrWorkTaskDO::getId));
    }

    default Long countMy(Long assigneeUserId, String taskType, String status) {
        return selectCount(new LambdaQueryWrapperX<MesProEdhrWorkTaskDO>()
                .eq(MesProEdhrWorkTaskDO::getAssigneeUserId, assigneeUserId)
                .eqIfPresent(MesProEdhrWorkTaskDO::getTaskType, taskType)
                .eqIfPresent(MesProEdhrWorkTaskDO::getStatus, status));
    }

    default MesProEdhrWorkTaskDO selectActiveByBatchTaskAndType(Long batchTaskId, String taskType) {
        return selectOne(new LambdaQueryWrapperX<MesProEdhrWorkTaskDO>()
                .eq(MesProEdhrWorkTaskDO::getBatchTaskId, batchTaskId)
                .eq(MesProEdhrWorkTaskDO::getTaskType, taskType)
                .in(MesProEdhrWorkTaskDO::getStatus, MesProEdhrWorkTaskStatus.TODO, MesProEdhrWorkTaskStatus.DOING)
                .orderByDesc(MesProEdhrWorkTaskDO::getId));
    }

    default List<MesProEdhrWorkTaskDO> selectActiveListByExecutionAndType(Long executionId, String taskType) {
        return selectList(new LambdaQueryWrapperX<MesProEdhrWorkTaskDO>()
                .eq(MesProEdhrWorkTaskDO::getExecutionId, executionId)
                .eq(MesProEdhrWorkTaskDO::getTaskType, taskType)
                .in(MesProEdhrWorkTaskDO::getStatus, MesProEdhrWorkTaskStatus.TODO, MesProEdhrWorkTaskStatus.DOING)
                .orderByAsc(MesProEdhrWorkTaskDO::getId));
    }

    default List<MesProEdhrWorkTaskDO> selectActiveListByExecutionAndBpmTaskId(Long executionId, String bpmTaskId) {
        return selectList(new LambdaQueryWrapperX<MesProEdhrWorkTaskDO>()
                .eq(MesProEdhrWorkTaskDO::getExecutionId, executionId)
                .eq(MesProEdhrWorkTaskDO::getTaskType, "REVIEW")
                .eq(MesProEdhrWorkTaskDO::getBpmTaskId, bpmTaskId)
                .in(MesProEdhrWorkTaskDO::getStatus, MesProEdhrWorkTaskStatus.TODO, MesProEdhrWorkTaskStatus.DOING)
                .orderByAsc(MesProEdhrWorkTaskDO::getId));
    }

    default MesProEdhrWorkTaskDO selectActiveReviewByExecutionAndBpmTaskId(Long executionId, String bpmTaskId) {
        return selectOne(new LambdaQueryWrapperX<MesProEdhrWorkTaskDO>()
                .eq(MesProEdhrWorkTaskDO::getExecutionId, executionId)
                .eq(MesProEdhrWorkTaskDO::getTaskType, "REVIEW")
                .eq(MesProEdhrWorkTaskDO::getBpmTaskId, bpmTaskId)
                .in(MesProEdhrWorkTaskDO::getStatus, MesProEdhrWorkTaskStatus.TODO, MesProEdhrWorkTaskStatus.DOING)
                .orderByAsc(MesProEdhrWorkTaskDO::getId));
    }

    private LambdaQueryWrapperX<MesProEdhrWorkTaskDO> baseMyWrapper(MesProEdhrWorkTaskPageReqVO reqVO,
                                                                    Long assigneeUserId) {
        return new LambdaQueryWrapperX<MesProEdhrWorkTaskDO>()
                .eq(MesProEdhrWorkTaskDO::getAssigneeUserId, assigneeUserId)
                .eqIfPresent(MesProEdhrWorkTaskDO::getTaskType, reqVO.getTaskType())
                .likeIfPresent(MesProEdhrWorkTaskDO::getWorkOrderCode, reqVO.getWorkOrderCode())
                .likeIfPresent(MesProEdhrWorkTaskDO::getBatchCode, reqVO.getBatchCode())
                .likeIfPresent(MesProEdhrWorkTaskDO::getProcessName, reqVO.getProcessName());
    }
}
