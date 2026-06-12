package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskStatsRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionTaskDO;

import java.util.List;

public interface MesProEdhrWorkTaskService {

    String TASK_TYPE_FILL = "FILL";
    String TASK_TYPE_REVIEW = "REVIEW";
    String TASK_TYPE_REWORK = "REWORK";

    PageResult<MesProEdhrWorkTaskRespVO> getMyPage(MesProEdhrWorkTaskPageReqVO reqVO);

    PageResult<MesProEdhrWorkTaskRespVO> getDonePage(MesProEdhrWorkTaskPageReqVO reqVO);

    MesProEdhrWorkTaskStatsRespVO getStats();

    MesProEdhrWorkTaskDO validateWritableTask(Long workTaskId, Long executionId, String expectedTaskType);

    MesProEdhrWorkTaskDO getAssignedTaskForDetail(Long workTaskId, Long executionId, String expectedTaskType);

    void createInitialFillTask(MesProEdhrBatchExecutionDO batch);

    void bindExecution(Long batchTaskId, Long executionId);

    List<MesProEdhrWorkTaskDO> createReviewTasks(Long workTaskId, Long executionId,
                                                 List<MesProEdhrReviewTaskCreateCommand> reviewTasks);

    MesProEdhrWorkTaskDO completeOneReviewTask(Long workTaskId, Long executionId);

    void cancelPendingReviewTasks(Long executionId, Long excludingWorkTaskId, String reason);

    boolean hasActiveReviewTasks(Long executionId);

    boolean hasActiveReviewTasksByBpmTaskId(Long executionId, String bpmTaskId);

    MesProEdhrWorkTaskDO getActiveReviewTaskByBpmTaskId(Long executionId, String bpmTaskId);

    void createNextFillAfterReview(MesProEdhrWorkTaskDO completedReviewTask);

    Long requireReworkAssigneeUserId(Long workTaskId, Long executionId);

    MesProEdhrWorkTaskDO completeReviewAndCreateRework(Long workTaskId, Long rejectedExecutionId,
                                                       Long revisionExecutionId, String reason);

    MesProEdhrWorkTaskDO getActiveByExecutionAndType(Long executionId, String taskType);
}
