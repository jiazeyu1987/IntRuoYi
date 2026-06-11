package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskStatsRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskAssignmentRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrBatchExecutionTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrWorkTaskAssignmentRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrWorkTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrWorkTaskStatus;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApi;
import cn.iocoder.yudao.module.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.UNAUTHORIZED;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskErrorCodeConstants.PRO_EDHR_WORK_TASK_ASSIGNMENT_RULE_MISSING;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskErrorCodeConstants.PRO_EDHR_WORK_TASK_ASSIGNEE_MISMATCH;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskErrorCodeConstants.PRO_EDHR_WORK_TASK_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskErrorCodeConstants.PRO_EDHR_WORK_TASK_REVIEW_USER_MISSING;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskErrorCodeConstants.PRO_EDHR_WORK_TASK_STATUS_INVALID;

@Service
public class MesProEdhrWorkTaskServiceImpl implements MesProEdhrWorkTaskService {

    @Resource
    private MesProEdhrWorkTaskMapper workTaskMapper;
    @Resource
    private MesProEdhrWorkTaskAssignmentRuleMapper assignmentRuleMapper;
    @Resource
    private MesProEdhrBatchExecutionTaskMapper batchTaskMapper;
    @Resource
    private NotifyMessageSendApi notifyMessageSendApi;

    @Override
    public PageResult<MesProEdhrWorkTaskRespVO> getMyPage(MesProEdhrWorkTaskPageReqVO reqVO) {
        PageResult<MesProEdhrWorkTaskDO> page = workTaskMapper.selectMyPage(reqVO, requireLoginUserId(),
                MesProEdhrWorkTaskStatus.TODO);
        return BeanUtils.toBean(page, MesProEdhrWorkTaskRespVO.class);
    }

    @Override
    public PageResult<MesProEdhrWorkTaskRespVO> getDonePage(MesProEdhrWorkTaskPageReqVO reqVO) {
        PageResult<MesProEdhrWorkTaskDO> page = workTaskMapper.selectDonePage(reqVO, requireLoginUserId());
        return BeanUtils.toBean(page, MesProEdhrWorkTaskRespVO.class);
    }

    @Override
    public MesProEdhrWorkTaskStatsRespVO getStats() {
        Long userId = requireLoginUserId();
        return new MesProEdhrWorkTaskStatsRespVO()
                .setTodoCount(workTaskMapper.countMy(userId, null, MesProEdhrWorkTaskStatus.TODO))
                .setFillCount(workTaskMapper.countMy(userId, TASK_TYPE_FILL, MesProEdhrWorkTaskStatus.TODO))
                .setReviewCount(workTaskMapper.countMy(userId, TASK_TYPE_REVIEW, MesProEdhrWorkTaskStatus.TODO))
                .setReworkCount(workTaskMapper.countMy(userId, TASK_TYPE_REWORK, MesProEdhrWorkTaskStatus.TODO))
                .setOverdueCount(workTaskMapper.countMy(userId, null, MesProEdhrWorkTaskStatus.OVERDUE))
                .setDoneCount(workTaskMapper.countMy(userId, null, MesProEdhrWorkTaskStatus.DONE));
    }

    @Override
    public MesProEdhrWorkTaskDO validateWritableTask(Long workTaskId, Long executionId, String expectedTaskType) {
        MesProEdhrWorkTaskDO workTask = workTaskMapper.selectById(workTaskId);
        if (workTask == null) {
            throw exception(PRO_EDHR_WORK_TASK_NOT_EXISTS);
        }
        if (!Objects.equals(workTask.getExecutionId(), executionId)) {
            throw exception(PRO_EDHR_WORK_TASK_NOT_EXISTS);
        }
        if (!Objects.equals(workTask.getAssigneeUserId(), requireLoginUserId())) {
            throw exception(PRO_EDHR_WORK_TASK_ASSIGNEE_MISMATCH);
        }
        if (!Objects.equals(workTask.getTaskType(), expectedTaskType)
                || !Objects.equals(workTask.getStatus(), MesProEdhrWorkTaskStatus.TODO)) {
            throw exception(PRO_EDHR_WORK_TASK_STATUS_INVALID);
        }
        return workTask;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createInitialFillTask(MesProEdhrBatchExecutionDO batch) {
        MesProEdhrBatchExecutionTaskDO firstTask = batchTaskMapper.selectListByBatchExecutionId(batch.getId()).stream()
                .filter(task -> !Boolean.FALSE.equals(task.getRequiredFlag()))
                .filter(task -> Objects.equals(task.getStatus(), MesProEdhrBatchExecutionServiceImpl.TASK_STATUS_WAITING))
                .min(Comparator.comparing(MesProEdhrBatchExecutionTaskDO::getRouteProcessSort)
                        .thenComparing(MesProEdhrBatchExecutionTaskDO::getId))
                .orElse(null);
        if (firstTask == null) {
            return;
        }
        createFillTask(batch, firstTask, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindExecution(Long batchTaskId, Long executionId) {
        MesProEdhrWorkTaskDO fillTask = workTaskMapper.selectActiveByBatchTaskAndType(batchTaskId, TASK_TYPE_FILL);
        if (fillTask == null) {
            fillTask = workTaskMapper.selectActiveByBatchTaskAndType(batchTaskId, TASK_TYPE_REWORK);
        }
        if (fillTask == null) {
            return;
        }
        workTaskMapper.updateById(new MesProEdhrWorkTaskDO()
                .setId(fillTask.getId())
                .setExecutionId(executionId)
                .setActionUrl(buildExecutionActionUrl(executionId, fillTask.getId())));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeSubmitAndCreateReview(Long workTaskId, Long executionId) {
        MesProEdhrWorkTaskDO workTask = validateSubmitTask(workTaskId, executionId);
        MesProEdhrWorkTaskAssignmentRuleDO fillRule = requireRule(workTask.getRouteProcessId(), TASK_TYPE_FILL);
        if (fillRule.getReviewUserId() == null) {
            throw exception(PRO_EDHR_WORK_TASK_REVIEW_USER_MISSING);
        }
        completeTask(workTask);
        createTask(TASK_TYPE_REVIEW, workTask, fillRule.getReviewUserId(), requireLoginUserId(), null);
    }

    private MesProEdhrWorkTaskDO validateSubmitTask(Long workTaskId, Long executionId) {
        MesProEdhrWorkTaskDO workTask = workTaskMapper.selectById(workTaskId);
        if (workTask == null || !Objects.equals(workTask.getExecutionId(), executionId)) {
            throw exception(PRO_EDHR_WORK_TASK_NOT_EXISTS);
        }
        if (!Objects.equals(workTask.getAssigneeUserId(), requireLoginUserId())) {
            throw exception(PRO_EDHR_WORK_TASK_ASSIGNEE_MISMATCH);
        }
        boolean submitTaskType = TASK_TYPE_FILL.equals(workTask.getTaskType())
                || TASK_TYPE_REWORK.equals(workTask.getTaskType());
        if (!submitTaskType || !Objects.equals(workTask.getStatus(), MesProEdhrWorkTaskStatus.TODO)) {
            throw exception(PRO_EDHR_WORK_TASK_STATUS_INVALID);
        }
        return workTask;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeReviewAndCreateNextFill(Long executionId) {
        MesProEdhrWorkTaskDO reviewTask = getActiveByExecutionAndType(executionId, TASK_TYPE_REVIEW);
        if (reviewTask == null) {
            throw exception(PRO_EDHR_WORK_TASK_NOT_EXISTS);
        }
        validateWritableTask(reviewTask.getId(), executionId, TASK_TYPE_REVIEW);
        completeTask(reviewTask);
        MesProEdhrBatchExecutionTaskDO currentBatchTask = batchTaskMapper.selectById(reviewTask.getBatchTaskId());
        if (currentBatchTask == null) {
            throw exception(PRO_EDHR_WORK_TASK_NOT_EXISTS);
        }
        MesProEdhrBatchExecutionTaskDO nextTask = batchTaskMapper.selectListByBatchExecutionId(reviewTask.getBatchExecutionId()).stream()
                .filter(task -> !Boolean.FALSE.equals(task.getRequiredFlag()))
                .filter(task -> Objects.equals(task.getStatus(), MesProEdhrBatchExecutionServiceImpl.TASK_STATUS_WAITING))
                .filter(task -> task.getRouteProcessSort() == null || currentBatchTask.getRouteProcessSort() == null
                        || task.getRouteProcessSort() > currentBatchTask.getRouteProcessSort()
                        || task.getId() > currentBatchTask.getId())
                .min(Comparator.comparing(MesProEdhrBatchExecutionTaskDO::getRouteProcessSort)
                        .thenComparing(MesProEdhrBatchExecutionTaskDO::getId))
                .orElse(null);
        if (nextTask != null) {
            MesProEdhrBatchExecutionDO batch = new MesProEdhrBatchExecutionDO()
                    .setId(reviewTask.getBatchExecutionId())
                    .setWorkOrderId(reviewTask.getWorkOrderId())
                    .setWorkOrderCode(reviewTask.getWorkOrderCode())
                    .setBatchCode(reviewTask.getBatchCode())
                    .setRouteId(reviewTask.getRouteId());
            createFillTask(batch, nextTask, requireLoginUserId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeReviewAndCreateRework(Long workTaskId, Long executionId, String reason) {
        MesProEdhrWorkTaskDO reviewTask = validateWritableTask(workTaskId, executionId, TASK_TYPE_REVIEW);
        completeTask(reviewTask);
        MesProEdhrWorkTaskAssignmentRuleDO fillRule = requireRule(reviewTask.getRouteProcessId(), TASK_TYPE_FILL);
        createTask(TASK_TYPE_REWORK, reviewTask, fillRule.getAssigneeUserId(), requireLoginUserId(), reason);
    }

    @Override
    public MesProEdhrWorkTaskDO getActiveByExecutionAndType(Long executionId, String taskType) {
        return workTaskMapper.selectOne(new cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX<MesProEdhrWorkTaskDO>()
                .eq(MesProEdhrWorkTaskDO::getExecutionId, executionId)
                .eq(MesProEdhrWorkTaskDO::getTaskType, taskType)
                .in(MesProEdhrWorkTaskDO::getStatus, MesProEdhrWorkTaskStatus.TODO, MesProEdhrWorkTaskStatus.DOING)
                .orderByDesc(MesProEdhrWorkTaskDO::getId));
    }

    private void createFillTask(MesProEdhrBatchExecutionDO batch, MesProEdhrBatchExecutionTaskDO batchTask, Long sourceUserId) {
        MesProEdhrWorkTaskAssignmentRuleDO rule = requireRule(batchTask.getRouteProcessId(), TASK_TYPE_FILL);
        MesProEdhrWorkTaskDO task = new MesProEdhrWorkTaskDO()
                .setTaskType(TASK_TYPE_FILL)
                .setBatchExecutionId(batch.getId())
                .setBatchTaskId(batchTask.getId())
                .setWorkOrderId(batch.getWorkOrderId())
                .setWorkOrderCode(batch.getWorkOrderCode())
                .setBatchCode(batch.getBatchCode())
                .setRouteId(batch.getRouteId())
                .setRouteProcessId(batchTask.getRouteProcessId())
                .setProcessId(batchTask.getProcessId())
                .setProcessName(batchTask.getProcessName())
                .setAssigneeUserId(rule.getAssigneeUserId())
                .setSourceUserId(sourceUserId)
                .setRemark("eDHR填写任务");
        createTask(task);
    }

    private void createTask(String taskType, MesProEdhrWorkTaskDO sourceTask, Long assigneeUserId,
                            Long sourceUserId, String remark) {
        MesProEdhrWorkTaskDO task = new MesProEdhrWorkTaskDO()
                .setTaskType(taskType)
                .setBatchExecutionId(sourceTask.getBatchExecutionId())
                .setBatchTaskId(sourceTask.getBatchTaskId())
                .setExecutionId(sourceTask.getExecutionId())
                .setWorkOrderId(sourceTask.getWorkOrderId())
                .setWorkOrderCode(sourceTask.getWorkOrderCode())
                .setBatchCode(sourceTask.getBatchCode())
                .setRouteId(sourceTask.getRouteId())
                .setRouteProcessId(sourceTask.getRouteProcessId())
                .setProcessId(sourceTask.getProcessId())
                .setProcessName(sourceTask.getProcessName())
                .setAssigneeUserId(assigneeUserId)
                .setSourceUserId(sourceUserId)
                .setRemark(remark);
        createTask(task);
    }

    private void createTask(MesProEdhrWorkTaskDO task) {
        task.setStatus(MesProEdhrWorkTaskStatus.TODO)
                .setTaskCode("EDHRT-" + System.currentTimeMillis())
                .setActionUrl("");
        workTaskMapper.insert(task);
        task.setActionUrl(buildActionUrl(task));
        workTaskMapper.updateById(new MesProEdhrWorkTaskDO()
                .setId(task.getId())
                .setActionUrl(task.getActionUrl()));
        sendNotify(task);
    }

    private void completeTask(MesProEdhrWorkTaskDO workTask) {
        workTaskMapper.updateById(new MesProEdhrWorkTaskDO()
                .setId(workTask.getId())
                .setStatus(MesProEdhrWorkTaskStatus.DONE)
                .setCompletedAt(LocalDateTime.now()));
    }

    private MesProEdhrWorkTaskAssignmentRuleDO requireRule(Long routeProcessId, String taskType) {
        MesProEdhrWorkTaskAssignmentRuleDO rule =
                assignmentRuleMapper.selectEnabledByRouteProcessAndType(routeProcessId, taskType);
        if (rule == null || rule.getAssigneeUserId() == null) {
            throw exception(PRO_EDHR_WORK_TASK_ASSIGNMENT_RULE_MISSING);
        }
        return rule;
    }

    private void sendNotify(MesProEdhrWorkTaskDO task) {
        NotifySendSingleToUserReqDTO reqDTO = new NotifySendSingleToUserReqDTO();
        reqDTO.setUserId(task.getAssigneeUserId());
        reqDTO.setTemplateCode(resolveNotifyTemplateCode(task.getTaskType()));
        reqDTO.setTemplateParams(Map.of(
                "workOrderCode", Objects.toString(task.getWorkOrderCode(), ""),
                "batchCode", Objects.toString(task.getBatchCode(), ""),
                "processName", Objects.toString(task.getProcessName(), ""),
                "actionUrl", task.getActionUrl(),
                "workTaskId", task.getId()));
        notifyMessageSendApi.sendSingleMessageToAdmin(reqDTO);
    }

    private String resolveNotifyTemplateCode(String taskType) {
        if (TASK_TYPE_REVIEW.equals(taskType)) {
            return "MES_EDHR_REVIEW_TASK_ASSIGNED";
        }
        if (TASK_TYPE_REWORK.equals(taskType)) {
            return "MES_EDHR_REWORK_TASK_ASSIGNED";
        }
        return "MES_EDHR_FILL_TASK_ASSIGNED";
    }

    private String buildActionUrl(MesProEdhrWorkTaskDO task) {
        if (TASK_TYPE_REVIEW.equals(task.getTaskType())) {
            return "/mes/pro/feedback/edhr-approval/detail?id=" + task.getExecutionId()
                    + "&workTaskId=" + task.getId();
        }
        if (task.getExecutionId() == null) {
            return "/mes/pro/feedback/edhr-batch-execution/detail?id=" + task.getBatchExecutionId()
                    + "&batchTaskId=" + task.getBatchTaskId()
                    + "&workTaskId=" + task.getId();
        }
        return buildExecutionActionUrl(task.getExecutionId(), task.getId());
    }

    private String buildExecutionActionUrl(Long executionId, Long workTaskId) {
        return "/mes/pro/feedback/edhr-execution/detail?id=" + executionId + "&workTaskId=" + workTaskId;
    }

    private Long requireLoginUserId() {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            throw exception(UNAUTHORIZED);
        }
        return userId;
    }
}
