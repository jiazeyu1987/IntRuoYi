package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskArchiveRuleReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskAssignmentRuleRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskAssignmentRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrBatchExecutionTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrWorkTaskAssignmentRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrWorkTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrWorkTaskStatus;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApi;
import cn.iocoder.yudao.module.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskErrorCodeConstants.PRO_EDHR_WORK_TASK_ASSIGNEE_INVALID;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskErrorCodeConstants.PRO_EDHR_WORK_TASK_ASSIGNEE_MISMATCH;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskErrorCodeConstants.PRO_EDHR_WORK_TASK_REVIEW_CONTEXT_INVALID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Import(MesProEdhrWorkTaskServiceImpl.class)
class MesProEdhrWorkTaskServiceImplTest extends BaseDbUnitTest {

    @Resource
    private MesProEdhrWorkTaskService workTaskService;
    @Resource
    private MesProEdhrWorkTaskMapper workTaskMapper;
    @Resource
    private MesProEdhrBatchExecutionTaskMapper batchTaskMapper;
    @Resource
    private MesProEdhrWorkTaskAssignmentRuleMapper assignmentRuleMapper;
    @Resource
    private MesProRouteMapper routeMapper;

    @MockitoBean
    private NotifyMessageSendApi notifyMessageSendApi;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @BeforeEach
    void setTenant() {
        TenantContextHolder.setTenantId(122L);
    }

    @Test
    void createInitialFillTask_skipsSpecialNoTemplateNodeAndAssignsFirstRouteForm() {
        MesProEdhrBatchExecutionDO batch = batchForInitialFill(3001L, 4105L);
        MesProEdhrBatchExecutionTaskDO specialTask = batchTask(3001L, 9101L, null, null,
                "INCOMING_INSPECTION_REPORT", "来料检报告", 0);
        MesProEdhrBatchExecutionTaskDO routeTask = batchTask(3001L, 9102L, 5101L,
                "REPORT-001", "ROUTE_FORM", "称量", 10);
        batchTaskMapper.insert(specialTask);
        batchTaskMapper.insert(routeTask);
        insertAssignmentRule(5101L, MesProEdhrWorkTaskService.TASK_TYPE_FILL, 120);

        workTaskService.createInitialFillTask(batch);

        List<MesProEdhrWorkTaskDO> tasks = workTaskMapper.selectList();
        assertEquals(1, tasks.size());
        MesProEdhrWorkTaskDO fillTask = tasks.get(0);
        assertEquals(MesProEdhrWorkTaskService.TASK_TYPE_FILL, fillTask.getTaskType());
        assertEquals(routeTask.getId(), fillTask.getBatchTaskId());
        assertEquals(5101L, fillTask.getRouteProcessId());
        assertEquals("称量", fillTask.getProcessName());
    }

    @Test
    void createReviewTasks_createsOneTodoPerSignatureCellAndCompletesSubmitTask() {
        MesProEdhrWorkTaskDO fillTask = insertFillTask(501L, 2001L, "001");
        insertAssignmentRule(fillTask.getRouteProcessId(), MesProEdhrWorkTaskService.TASK_TYPE_REVIEW, 120);

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            MesProEdhrReviewTaskCreateCommand roleCandidateCommand =
                    reviewCommand("R1C1", 1, 1, 88L, "task-review-a")
                            .setCandidateSourceType("ROLE_GROUP")
                            .setCandidateSourceId(7001L)
                            .setCandidateUserSnapshot("88,89");
            List<MesProEdhrWorkTaskDO> reviewTasks = workTaskService.createReviewTasks(fillTask.getId(), 501L, List.of(
                    roleCandidateCommand,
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
        MesProEdhrWorkTaskDO roleCandidateTask = activeReviewTasks.stream()
                .filter(task -> "R1C1".equals(task.getSignatureCellKey()))
                .findFirst()
                .orElseThrow();
        assertEquals("ROLE_GROUP", roleCandidateTask.getCandidateSourceType());
        assertEquals(7001L, roleCandidateTask.getCandidateSourceId());
        assertEquals("88,89", roleCandidateTask.getCandidateUserSnapshot());
        assertTrue(activeReviewTasks.stream().allMatch(task -> task.getActionUrl().contains("workTaskId=" + task.getId())));
        verify(notifyMessageSendApi, org.mockito.Mockito.times(2)).sendSingleMessageToAdmin(any(NotifySendSingleToUserReqDTO.class));
    }

    @Test
    void createReviewTasks_rejectsDuplicateSignatureCellKeysWithoutCompletingSubmitTask() {
        MesProEdhrWorkTaskDO fillTask = insertFillTask(502L, 2002L, "002");
        insertAssignmentRule(fillTask.getRouteProcessId(), MesProEdhrWorkTaskService.TASK_TYPE_REVIEW, 120);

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
        insertAssignmentRule(fillTask.getRouteProcessId(), MesProEdhrWorkTaskService.TASK_TYPE_REVIEW, 120);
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

    @Test
    void completeCandidateSignatureTask_cancelsPeerCandidateTodosInSameSignatureCell() {
        MesProEdhrWorkTaskDO candidateTask = insertCandidateReviewTask(504L, 2004L, "R3C1",
                88L, "88,89", "A");
        MesProEdhrWorkTaskDO peerTask = insertCandidateReviewTask(504L, 2004L, "R3C1",
                89L, "88,89", "B");
        MesProEdhrWorkTaskDO otherCellTask = insertCandidateReviewTask(504L, 2004L, "R3C2",
                89L, "88,89", "C");

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(88L);
            workTaskService.completeCandidateSignatureTask(candidateTask.getId(), 504L);
        }

        assertEquals(MesProEdhrWorkTaskStatus.DONE,
                workTaskMapper.selectById(candidateTask.getId()).getStatus());
        MesProEdhrWorkTaskDO canceledPeer = workTaskMapper.selectById(peerTask.getId());
        assertEquals(MesProEdhrWorkTaskStatus.CANCELED, canceledPeer.getStatus());
        assertEquals("同一签名位已有候选人完成", canceledPeer.getReason());
        assertEquals(MesProEdhrWorkTaskStatus.TODO,
                workTaskMapper.selectById(otherCellTask.getId()).getStatus());
    }

    @Test
    void processOverdueTasks_marksOnlyDueTodoAndDoingTasksAndSendsNotify() {
        LocalDateTime now = LocalDateTime.of(2026, 6, 12, 10, 0);
        MesProEdhrWorkTaskDO dueTodo = insertFillTask(601L, 2601L, "601")
                .setDueTime(now.minusMinutes(1));
        workTaskMapper.updateById(dueTodo);
        MesProEdhrWorkTaskDO dueDoing = insertFillTask(602L, 2602L, "602")
                .setStatus(MesProEdhrWorkTaskStatus.DOING)
                .setDueTime(now.minusMinutes(5));
        workTaskMapper.updateById(dueDoing);
        MesProEdhrWorkTaskDO futureTodo = insertFillTask(603L, 2603L, "603")
                .setDueTime(now.plusMinutes(5));
        workTaskMapper.updateById(futureTodo);
        MesProEdhrWorkTaskDO doneTask = insertFillTask(604L, 2604L, "604")
                .setStatus(MesProEdhrWorkTaskStatus.DONE)
                .setDueTime(now.minusMinutes(10));
        workTaskMapper.updateById(doneTask);

        int processed = workTaskService.processOverdueTasks(now, 20);

        assertEquals(2, processed);
        MesProEdhrWorkTaskDO overdueTodo = workTaskMapper.selectById(dueTodo.getId());
        assertEquals(MesProEdhrWorkTaskStatus.OVERDUE, overdueTodo.getStatus());
        assertEquals(now, overdueTodo.getOverdueAt());
        assertNull(overdueTodo.getCompletedAt());
        assertTrue(overdueTodo.getOverdueReason().contains("逾期自动处理"));
        assertTrue(overdueTodo.getReason().contains("逾期自动处理"));
        MesProEdhrWorkTaskDO overdueDoing = workTaskMapper.selectById(dueDoing.getId());
        assertEquals(MesProEdhrWorkTaskStatus.OVERDUE, overdueDoing.getStatus());
        assertEquals(now, overdueDoing.getOverdueAt());
        assertNull(overdueDoing.getCompletedAt());
        assertEquals(MesProEdhrWorkTaskStatus.TODO, workTaskMapper.selectById(futureTodo.getId()).getStatus());
        assertEquals(MesProEdhrWorkTaskStatus.DONE, workTaskMapper.selectById(doneTask.getId()).getStatus());
        verify(notifyMessageSendApi, org.mockito.Mockito.times(2)).sendSingleMessageToAdmin(any(NotifySendSingleToUserReqDTO.class));
    }

    @Test
    void createReviewTasks_setsDueTimeFromReviewRule() {
        MesProEdhrWorkTaskDO fillTask = insertFillTask(605L, 2605L, "605");
        insertAssignmentRule(fillTask.getRouteProcessId(), MesProEdhrWorkTaskService.TASK_TYPE_REVIEW, 120);

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            List<MesProEdhrWorkTaskDO> reviewTasks = workTaskService.createReviewTasks(fillTask.getId(), 605L, List.of(
                    reviewCommand("R2C1", 2, 1, 88L, "task-review-due")));

            assertEquals(1, reviewTasks.size());
            assertNotNull(workTaskMapper.selectById(reviewTasks.get(0).getId()).getDueTime());
        }
    }

    @Test
    void createArchiveTaskAfterBatchClose_createsBatchArchiveTodoFromRouteRule() {
        MesProEdhrBatchExecutionDO batch = batchForArchive(1001L, 4101L);
        insertArchiveAssignmentRule(batch.getRouteId(), 188L, 240);

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            workTaskService.createArchiveTaskAfterBatchClose(batch);
        }

        List<MesProEdhrWorkTaskDO> tasks = workTaskMapper.selectList();
        assertEquals(1, tasks.size());
        MesProEdhrWorkTaskDO archiveTask = tasks.get(0);
        assertEquals(MesProEdhrWorkTaskService.TASK_TYPE_ARCHIVE, archiveTask.getTaskType());
        assertEquals(MesProEdhrWorkTaskStatus.TODO, archiveTask.getStatus());
        assertEquals(1001L, archiveTask.getBatchExecutionId());
        assertEquals(null, archiveTask.getBatchTaskId());
        assertEquals("BATCH_ARCHIVE", archiveTask.getBusinessScopeType());
        assertEquals(1001L, archiveTask.getBusinessScopeId());
        assertEquals(188L, archiveTask.getAssigneeUserId());
        assertEquals(99L, archiveTask.getSourceUserId());
        assertEquals(null, archiveTask.getRouteProcessId());
        assertEquals("最终归档", archiveTask.getProcessName());
        assertNotNull(archiveTask.getDueTime());
        assertTrue(archiveTask.getActionUrl().contains("/mes/pro/feedback/edhr-batch-execution/detail?id=1001"));
        assertTrue(archiveTask.getActionUrl().contains("workTaskId=" + archiveTask.getId()));

        ArgumentCaptor<NotifySendSingleToUserReqDTO> notifyCaptor =
                ArgumentCaptor.forClass(NotifySendSingleToUserReqDTO.class);
        verify(notifyMessageSendApi).sendSingleMessageToAdmin(notifyCaptor.capture());
        assertEquals(188L, notifyCaptor.getValue().getUserId());
        assertEquals("MES_EDHR_ARCHIVE_TASK_ASSIGNED", notifyCaptor.getValue().getTemplateCode());
    }

    @Test
    void saveArchiveRule_createsAndUpdatesRouteArchiveAssignmentRule() {
        insertRoute(4103L);
        when(adminUserApi.getUser(188L)).thenReturn(adminUser(188L, CommonStatusEnum.ENABLE.getStatus()));
        when(adminUserApi.getUser(189L)).thenReturn(adminUser(189L, CommonStatusEnum.ENABLE.getStatus()));

        MesProEdhrWorkTaskAssignmentRuleRespVO created = workTaskService.saveArchiveRule(
                archiveRuleReq(4103L, 188L, 240, true, "最终归档责任人"));

        assertNotNull(created.getId());
        assertEquals("ROUTE", created.getScopeType());
        assertEquals(4103L, created.getScopeId());
        assertEquals(MesProEdhrWorkTaskService.TASK_TYPE_ARCHIVE, created.getTaskType());
        assertEquals(188L, created.getAssigneeUserId());
        assertEquals(240, created.getDueMinutes());
        assertEquals(true, created.getEnabled());
        assertEquals("最终归档责任人", created.getRemark());

        MesProEdhrWorkTaskAssignmentRuleRespVO updated = workTaskService.saveArchiveRule(
                archiveRuleReq(4103L, 189L, 360, false, "暂停最终归档"));

        assertEquals(created.getId(), updated.getId());
        assertEquals(189L, updated.getAssigneeUserId());
        assertEquals(360, updated.getDueMinutes());
        assertEquals(false, updated.getEnabled());
        assertEquals("暂停最终归档", updated.getRemark());
        assertEquals(1, assignmentRuleMapper.selectListByScopeAndType(
                "ROUTE", 4103L, MesProEdhrWorkTaskService.TASK_TYPE_ARCHIVE).size());
    }

    @Test
    void saveArchiveRule_rejectsMissingRoute() {
        ServiceException exception = assertThrows(ServiceException.class,
                () -> workTaskService.saveArchiveRule(archiveRuleReq(4999L, 188L, 240, true, "不存在路线")));

        assertEquals(PRO_ROUTE_NOT_EXISTS.getCode(), exception.getCode());
    }

    @Test
    void saveArchiveRule_rejectsMissingOrDisabledAssignee() {
        insertRoute(4104L);
        when(adminUserApi.getUser(188L)).thenReturn(null);

        ServiceException missingUser = assertThrows(ServiceException.class,
                () -> workTaskService.saveArchiveRule(archiveRuleReq(4104L, 188L, 240, true, "不存在责任人")));

        assertEquals(PRO_EDHR_WORK_TASK_ASSIGNEE_INVALID.getCode(), missingUser.getCode());

        when(adminUserApi.getUser(189L)).thenReturn(adminUser(189L, CommonStatusEnum.DISABLE.getStatus()));

        ServiceException disabledUser = assertThrows(ServiceException.class,
                () -> workTaskService.saveArchiveRule(archiveRuleReq(4104L, 189L, 240, true, "禁用责任人")));

        assertEquals(PRO_EDHR_WORK_TASK_ASSIGNEE_INVALID.getCode(), disabledUser.getCode());
    }

    @Test
    void validateAndCompleteArchiveTask_requiresAssigneeAndClosesTodo() {
        MesProEdhrBatchExecutionDO batch = batchForArchive(1002L, 4102L);
        insertArchiveAssignmentRule(batch.getRouteId(), 188L, 240);
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            workTaskService.createArchiveTaskAfterBatchClose(batch);
        }
        MesProEdhrWorkTaskDO archiveTask = workTaskMapper.selectList().get(0);

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            ServiceException exception = assertThrows(ServiceException.class,
                    () -> workTaskService.validateArchiveTask(archiveTask.getId(), batch.getId()));
            assertEquals(PRO_EDHR_WORK_TASK_ASSIGNEE_MISMATCH.getCode(), exception.getCode());
        }

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(188L);
            MesProEdhrWorkTaskDO validated = workTaskService.validateArchiveTask(archiveTask.getId(), batch.getId());
            assertEquals(archiveTask.getId(), validated.getId());
            workTaskService.completeArchiveTask(archiveTask.getId(), batch.getId());
        }

        MesProEdhrWorkTaskDO completed = workTaskMapper.selectById(archiveTask.getId());
        assertEquals(MesProEdhrWorkTaskStatus.DONE, completed.getStatus());
        assertNotNull(completed.getCompletedAt());
    }

    @Test
    void cancelActiveTasksByBatch_cancelsTodoDoingAndOverdueButKeepsDone() {
        MesProEdhrWorkTaskDO todo = insertFillTask(701L, 2701L, "701")
                .setBatchExecutionId(1701L);
        workTaskMapper.updateById(todo);
        MesProEdhrWorkTaskDO doing = insertFillTask(702L, 2702L, "702")
                .setBatchExecutionId(1701L)
                .setStatus(MesProEdhrWorkTaskStatus.DOING);
        workTaskMapper.updateById(doing);
        MesProEdhrWorkTaskDO overdue = insertFillTask(703L, 2703L, "703")
                .setBatchExecutionId(1701L)
                .setStatus(MesProEdhrWorkTaskStatus.OVERDUE);
        workTaskMapper.updateById(overdue);
        MesProEdhrWorkTaskDO done = insertFillTask(704L, 2704L, "704")
                .setBatchExecutionId(1701L)
                .setStatus(MesProEdhrWorkTaskStatus.DONE);
        workTaskMapper.updateById(done);

        workTaskService.cancelActiveTasksByBatch(1701L, "质量终态拒收：批次终止");

        for (Long taskId : List.of(todo.getId(), doing.getId(), overdue.getId())) {
            MesProEdhrWorkTaskDO canceled = workTaskMapper.selectById(taskId);
            assertEquals(MesProEdhrWorkTaskStatus.CANCELED, canceled.getStatus());
            assertEquals("质量终态拒收：批次终止", canceled.getReason());
            assertNotNull(canceled.getCompletedAt());
        }
        assertEquals(MesProEdhrWorkTaskStatus.DONE, workTaskMapper.selectById(done.getId()).getStatus());
    }

    private MesProEdhrWorkTaskDO insertFillTask(Long executionId, Long batchTaskId, String suffix) {
        MesProEdhrWorkTaskDO task = new MesProEdhrWorkTaskDO()
                .setTaskCode("EDHRT-FILL-" + suffix)
                .setTaskType(MesProEdhrWorkTaskService.TASK_TYPE_FILL)
                .setBatchExecutionId(1001L)
                .setBatchTaskId(batchTaskId)
                .setBusinessScopeType("BATCH_TASK")
                .setBusinessScopeId(batchTaskId)
                .setExecutionId(executionId)
                .setWorkOrderId(3001L)
                .setWorkOrderCode("WO-001")
                .setBatchCode("BATCH-001")
                .setRouteId(4001L)
                .setRouteProcessId(5000L + executionId)
                .setProcessId(6001L)
                .setProcessName("称量")
                .setAssigneeUserId(99L)
                .setStatus(MesProEdhrWorkTaskStatus.TODO)
                .setActionUrl("/mes/pro/feedback/edhr-execution/detail?id=" + executionId + "&workTaskId=1")
                .setSignatureCellKey("");
        workTaskMapper.insert(task);
        return task;
    }

    private MesProEdhrWorkTaskDO insertCandidateReviewTask(Long executionId, Long batchTaskId, String signatureCellKey,
                                                           Long assigneeUserId, String candidateUserSnapshot,
                                                           String suffix) {
        MesProEdhrWorkTaskDO task = new MesProEdhrWorkTaskDO()
                .setTaskCode("EDHRT-REVIEW-" + suffix)
                .setTaskType(MesProEdhrWorkTaskService.TASK_TYPE_REVIEW)
                .setBatchExecutionId(1001L)
                .setBatchTaskId(batchTaskId)
                .setBusinessScopeType("BATCH_TASK")
                .setBusinessScopeId(batchTaskId)
                .setExecutionId(executionId)
                .setWorkOrderId(3001L)
                .setWorkOrderCode("WO-001")
                .setBatchCode("BATCH-001")
                .setRouteId(4001L)
                .setRouteProcessId(5504L)
                .setProcessId(6001L)
                .setProcessName("称量")
                .setAssigneeUserId(assigneeUserId)
                .setCandidateSourceType("USER_GROUP")
                .setCandidateSourceId(7001L)
                .setCandidateUserSnapshot(candidateUserSnapshot)
                .setSignatureCellKey(signatureCellKey)
                .setStatus(MesProEdhrWorkTaskStatus.TODO)
                .setActionUrl("/mes/pro/feedback/edhr-execution/detail?id=" + executionId);
        workTaskMapper.insert(task);
        return task;
    }

    private MesProEdhrBatchExecutionDO batchForInitialFill(Long batchExecutionId, Long routeId) {
        return new MesProEdhrBatchExecutionDO()
                .setId(batchExecutionId)
                .setWorkOrderId(3001L)
                .setWorkOrderCode("WO-INITIAL")
                .setBatchCode("BATCH-INITIAL")
                .setRouteId(routeId);
    }

    private MesProEdhrBatchExecutionTaskDO batchTask(Long batchExecutionId, Long id, Long routeProcessId,
                                                     String reportId, String nodeType, String processName,
                                                     Integer routeProcessSort) {
        return new MesProEdhrBatchExecutionTaskDO()
                .setId(id)
                .setBatchExecutionId(batchExecutionId)
                .setNodeType(nodeType)
                .setRouteProcessId(routeProcessId)
                .setRouteProcessSort(routeProcessSort)
                .setProcessId(routeProcessId)
                .setProcessCode(nodeType)
                .setProcessName(processName)
                .setBatchRecordReportId(reportId)
                .setBatchRecordSort(0)
                .setExecutionMode("SEQUENTIAL")
                .setRequiredFlag(true)
                .setStatus(MesProEdhrBatchExecutionServiceImpl.TASK_STATUS_WAITING);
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

    private void insertAssignmentRule(Long routeProcessId, String taskType, Integer dueMinutes) {
        cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskAssignmentRuleDO rule =
                new cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskAssignmentRuleDO()
                        .setRouteProcessId(routeProcessId)
                        .setScopeType("ROUTE_PROCESS")
                        .setScopeId(routeProcessId)
                        .setTaskType(taskType)
                        .setAssigneeUserId(88L)
                        .setReviewUserId(88L)
                        .setDueMinutes(dueMinutes)
                        .setEnabled(true);
        assignmentRuleMapper.insert(rule);
    }

    private void insertArchiveAssignmentRule(Long routeId, Long assigneeUserId, Integer dueMinutes) {
        MesProEdhrWorkTaskAssignmentRuleDO rule =
                new MesProEdhrWorkTaskAssignmentRuleDO()
                        .setRouteProcessId(null)
                        .setScopeType("ROUTE")
                        .setScopeId(routeId)
                        .setTaskType(MesProEdhrWorkTaskService.TASK_TYPE_ARCHIVE)
                        .setAssigneeUserId(assigneeUserId)
                        .setDueMinutes(dueMinutes)
                        .setEnabled(true);
        assignmentRuleMapper.insert(rule);
    }

    private MesProEdhrWorkTaskArchiveRuleReqVO archiveRuleReq(Long routeId, Long assigneeUserId, Integer dueMinutes,
                                                              Boolean enabled, String remark) {
        return new MesProEdhrWorkTaskArchiveRuleReqVO()
                .setRouteId(routeId)
                .setAssigneeUserId(assigneeUserId)
                .setDueMinutes(dueMinutes)
                .setEnabled(enabled)
                .setRemark(remark);
    }

    private void insertRoute(Long routeId) {
        routeMapper.insert(MesProRouteDO.builder()
                .id(routeId)
                .code("ROUTE-" + routeId)
                .name("eDHR 路线 " + routeId)
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build());
    }

    private AdminUserRespDTO adminUser(Long userId, Integer status) {
        AdminUserRespDTO user = new AdminUserRespDTO();
        user.setId(userId);
        user.setStatus(status);
        return user;
    }

    private MesProEdhrBatchExecutionDO batchForArchive(Long batchExecutionId, Long routeId) {
        return new MesProEdhrBatchExecutionDO()
                .setId(batchExecutionId)
                .setWorkOrderId(3001L)
                .setWorkOrderCode("WO-001")
                .setBatchCode("BATCH-001")
                .setRouteId(routeId)
                .setRouteCode("ROUTE-001")
                .setRouteName("eDHR 路线")
                .setStatus(MesProEdhrBatchExecutionServiceImpl.BATCH_STATUS_CLOSED);
    }
}
