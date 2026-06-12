package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrWorkTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrWorkTaskStatus;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApi;
import cn.iocoder.yudao.module.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskErrorCodeConstants.PRO_EDHR_WORK_TASK_REVIEW_CONTEXT_INVALID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

@Import(MesProEdhrWorkTaskServiceImpl.class)
class MesProEdhrWorkTaskServiceImplTest extends BaseDbUnitTest {

    @Resource
    private MesProEdhrWorkTaskService workTaskService;
    @Resource
    private MesProEdhrWorkTaskMapper workTaskMapper;

    @MockitoBean
    private NotifyMessageSendApi notifyMessageSendApi;

    @BeforeEach
    void setTenant() {
        TenantContextHolder.setTenantId(122L);
    }

    @Test
    void createReviewTasks_createsOneTodoPerSignatureCellAndCompletesSubmitTask() {
        MesProEdhrWorkTaskDO fillTask = insertFillTask(501L, 2001L, "001");

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            List<MesProEdhrWorkTaskDO> reviewTasks = workTaskService.createReviewTasks(fillTask.getId(), 501L, List.of(
                    reviewCommand("R1C1", 1, 1, 88L, "task-review-a"),
                    reviewCommand("R1C2", 1, 2, 89L, "task-review-b")));

            assertEquals(2, reviewTasks.size());
        }

        MesProEdhrWorkTaskDO completedFillTask = workTaskMapper.selectById(fillTask.getId());
        assertEquals(MesProEdhrWorkTaskStatus.DONE, completedFillTask.getStatus());
        List<MesProEdhrWorkTaskDO> activeReviewTasks =
                workTaskMapper.selectActiveListByExecutionAndType(501L, MesProEdhrWorkTaskService.TASK_TYPE_REVIEW);
        assertEquals(2, activeReviewTasks.size());
        assertEquals(List.of("R1C1", "R1C2"), activeReviewTasks.stream()
                .map(MesProEdhrWorkTaskDO::getSignatureCellKey)
                .sorted()
                .toList());
        assertTrue(activeReviewTasks.stream().allMatch(task -> task.getActionUrl().contains("workTaskId=" + task.getId())));
        verify(notifyMessageSendApi, org.mockito.Mockito.times(2)).sendSingleMessageToAdmin(any(NotifySendSingleToUserReqDTO.class));
    }

    @Test
    void createReviewTasks_rejectsDuplicateSignatureCellKeysWithoutCompletingSubmitTask() {
        MesProEdhrWorkTaskDO fillTask = insertFillTask(502L, 2002L, "002");

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            ServiceException exception = assertThrows(ServiceException.class,
                    () -> workTaskService.createReviewTasks(fillTask.getId(), 502L, List.of(
                            reviewCommand("R1C1", 1, 1, 88L, "task-review-a"),
                            reviewCommand("R1C1", 1, 1, 89L, "task-review-b"))));
            assertEquals(PRO_EDHR_WORK_TASK_REVIEW_CONTEXT_INVALID.getCode(), exception.getCode());
            assertTrue(exception.getMessage().contains("签字格重复：R1C1"));
        }

        assertEquals(MesProEdhrWorkTaskStatus.TODO, workTaskMapper.selectById(fillTask.getId()).getStatus());
        assertTrue(workTaskMapper.selectActiveListByExecutionAndType(502L, MesProEdhrWorkTaskService.TASK_TYPE_REVIEW).isEmpty());
    }

    @Test
    void cancelPendingReviewTasks_cancelsOnlyOtherActiveReviewTasks() {
        MesProEdhrWorkTaskDO fillTask = insertFillTask(503L, 2003L, "003");
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            workTaskService.createReviewTasks(fillTask.getId(), 503L, List.of(
                    reviewCommand("R1C1", 1, 1, 88L, "task-review-a"),
                    reviewCommand("R1C2", 1, 2, 89L, "task-review-b")));
        }
        List<MesProEdhrWorkTaskDO> reviewTasks =
                workTaskMapper.selectActiveListByExecutionAndType(503L, MesProEdhrWorkTaskService.TASK_TYPE_REVIEW);
        Long rejectedTaskId = reviewTasks.get(0).getId();
        Long canceledTaskId = reviewTasks.get(1).getId();

        workTaskService.cancelPendingReviewTasks(503L, rejectedTaskId, "审核驳回");

        assertEquals(MesProEdhrWorkTaskStatus.TODO, workTaskMapper.selectById(rejectedTaskId).getStatus());
        MesProEdhrWorkTaskDO canceledTask = workTaskMapper.selectById(canceledTaskId);
        assertEquals(MesProEdhrWorkTaskStatus.CANCELED, canceledTask.getStatus());
        assertEquals("审核驳回", canceledTask.getReason());
        assertEquals("审核驳回", canceledTask.getRemark());
    }

    private MesProEdhrWorkTaskDO insertFillTask(Long executionId, Long batchTaskId, String suffix) {
        MesProEdhrWorkTaskDO task = new MesProEdhrWorkTaskDO()
                .setTaskCode("EDHRT-FILL-" + suffix)
                .setTaskType(MesProEdhrWorkTaskService.TASK_TYPE_FILL)
                .setBatchExecutionId(1001L)
                .setBatchTaskId(batchTaskId)
                .setExecutionId(executionId)
                .setWorkOrderId(3001L)
                .setWorkOrderCode("WO-001")
                .setBatchCode("BATCH-001")
                .setRouteId(4001L)
                .setRouteProcessId(5001L)
                .setProcessId(6001L)
                .setProcessName("称量")
                .setAssigneeUserId(99L)
                .setStatus(MesProEdhrWorkTaskStatus.TODO)
                .setActionUrl("/mes/pro/feedback/edhr-execution/detail?id=" + executionId + "&workTaskId=1")
                .setSignatureCellKey("");
        workTaskMapper.insert(task);
        return task;
    }

    private MesProEdhrReviewTaskCreateCommand reviewCommand(String cellKey, Integer rowIndex, Integer columnIndex,
                                                            Long assigneeUserId, String bpmTaskId) {
        return new MesProEdhrReviewTaskCreateCommand()
                .setSignatureCellKey(cellKey)
                .setSignatureRowIndex(rowIndex)
                .setSignatureColumnIndex(columnIndex)
                .setReviewSourceType("POST")
                .setReviewSourceId(7001L)
                .setReviewSourceName("QA 岗")
                .setAssigneeUserId(assigneeUserId)
                .setBpmTaskId(bpmTaskId);
    }
}
