package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskStatsRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionTaskDO;

public interface MesProEdhrWorkTaskService {

    String TASK_TYPE_FILL = "FILL";
    String TASK_TYPE_REVIEW = "REVIEW";
    String TASK_TYPE_REWORK = "REWORK";

    PageResult<MesProEdhrWorkTaskRespVO> getMyPage(MesProEdhrWorkTaskPageReqVO reqVO);

    PageResult<MesProEdhrWorkTaskRespVO> getDonePage(MesProEdhrWorkTaskPageReqVO reqVO);

    MesProEdhrWorkTaskStatsRespVO getStats();

    MesProEdhrWorkTaskDO validateWritableTask(Long workTaskId, Long executionId, String expectedTaskType);

    void createInitialFillTask(MesProEdhrBatchExecutionDO batch);

    void bindExecution(Long batchTaskId, Long executionId);

    void completeSubmitAndCreateReview(Long workTaskId, Long executionId);

    void completeReviewAndCreateNextFill(Long executionId);

    void completeReviewAndCreateRework(Long workTaskId, Long executionId, String reason);

    MesProEdhrWorkTaskDO getActiveByExecutionAndType(Long executionId, String taskType);
}
