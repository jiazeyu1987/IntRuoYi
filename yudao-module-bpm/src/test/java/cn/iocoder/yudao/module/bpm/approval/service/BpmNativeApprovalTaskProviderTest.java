package cn.iocoder.yudao.module.bpm.approval.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalModuleCode;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskViewType;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmProcessInstanceCopyPageReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmProcessInstancePageReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskPageReqVO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.task.BpmProcessInstanceCopyDO;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceCopyService;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceService;
import cn.iocoder.yudao.module.bpm.service.task.BpmTaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BpmNativeApprovalTaskProviderTest {

    @Mock
    private BpmProcessInstanceService processInstanceService;
    @Mock
    private BpmProcessInstanceCopyService copyService;
    @Mock
    private BpmTaskService taskService;
    @InjectMocks
    private BpmNativeApprovalTaskProvider provider;

    @Test
    void pageTodoMapsNativeBpmTodoTasksToUnifiedSummary() {
        Task task = mock(Task.class);
        when(task.getId()).thenReturn("task-100");
        when(task.getName()).thenReturn("通用审批");
        when(task.getTaskDefinitionKey()).thenReturn("userTask");
        when(task.getProcessInstanceId()).thenReturn("pi-100");
        when(task.getCreateTime()).thenReturn(new Date(1782180000000L));
        when(taskService.getTaskTodoPage(eq(100L), any(BpmTaskPageReqVO.class)))
                .thenReturn(new PageResult<>(List.of(task), 1L));

        PageResult<ApprovalTaskSummary> page = provider.page(ApprovalTaskQueryContext.of(100L,
                ApprovalTaskViewType.TODO, ApprovalModuleCode.BPM, "通用", 1, 10));

        assertEquals(1L, page.getTotal());
        ApprovalTaskSummary summary = page.getList().get(0);
        assertEquals("BPM:BPM_TASK_TODO:task-100", summary.getId());
        assertEquals(ApprovalModuleCode.BPM, summary.getModuleCode());
        assertEquals("BPM_TASK_TODO", summary.getSourceTaskType());
        assertEquals("通用审批", summary.getBusinessTitle());
        assertEquals("TODO", summary.getBusinessStatus());
        assertEquals("/bpm/process-instance/detail", summary.getDetailRoute());
        assertEquals("pi-100", summary.getDetailQuery().get("id"));
        assertEquals("task-100", summary.getDetailQuery().get("taskId"));

        ArgumentCaptor<BpmTaskPageReqVO> captor = ArgumentCaptor.forClass(BpmTaskPageReqVO.class);
        verify(taskService).getTaskTodoPage(eq(100L), captor.capture());
        assertEquals("通用", captor.getValue().getName());
    }

    @Test
    void pageDoneMapsNativeBpmDoneTasksToUnifiedSummary() {
        HistoricTaskInstance task = mock(HistoricTaskInstance.class);
        when(task.getId()).thenReturn("task-done-100");
        when(task.getName()).thenReturn("已办审批");
        when(task.getTaskDefinitionKey()).thenReturn("archiveTask");
        when(task.getProcessInstanceId()).thenReturn("pi-done-100");
        when(task.getCreateTime()).thenReturn(new Date(1782180000000L));
        when(task.getEndTime()).thenReturn(new Date(1782180300000L));
        when(taskService.getTaskDonePage(eq(100L), any(BpmTaskPageReqVO.class)))
                .thenReturn(new PageResult<>(List.of(task), 1L));

        PageResult<ApprovalTaskSummary> page = provider.page(ApprovalTaskQueryContext.of(100L,
                ApprovalTaskViewType.DONE, ApprovalModuleCode.BPM, "已办", 1, 10));

        assertEquals(1L, page.getTotal());
        ApprovalTaskSummary summary = page.getList().get(0);
        assertEquals("BPM:BPM_TASK_DONE:task-done-100", summary.getId());
        assertEquals("BPM_TASK_DONE", summary.getSourceTaskType());
        assertEquals("已办审批", summary.getBusinessTitle());
        assertEquals("DONE", summary.getBusinessStatus());
        assertEquals("pi-done-100", summary.getDetailQuery().get("id"));
        assertEquals("task-done-100", summary.getDetailQuery().get("taskId"));

        ArgumentCaptor<BpmTaskPageReqVO> captor = ArgumentCaptor.forClass(BpmTaskPageReqVO.class);
        verify(taskService).getTaskDonePage(eq(100L), captor.capture());
        assertEquals("已办", captor.getValue().getName());
    }

    @Test
    void pageTodoUsesNullUserFilterWhenGlobalViewEnabled() {
        Task task = mock(Task.class);
        when(task.getId()).thenReturn("task-global-100");
        when(task.getName()).thenReturn("全量待办审批");
        when(task.getTaskDefinitionKey()).thenReturn("userTask");
        when(task.getProcessInstanceId()).thenReturn("pi-global-100");
        when(task.getCreateTime()).thenReturn(new Date(1782180000000L));
        when(taskService.getTaskTodoPage(eq(null), any(BpmTaskPageReqVO.class)))
                .thenReturn(new PageResult<>(List.of(task), 1L));

        PageResult<ApprovalTaskSummary> page = provider.page(ApprovalTaskQueryContext.of(100L,
                ApprovalTaskViewType.TODO, ApprovalModuleCode.BPM, "全量", 1, 10, true));

        assertEquals(1L, page.getTotal());
        verify(taskService).getTaskTodoPage(eq(null), any(BpmTaskPageReqVO.class));
    }

    @Test
    void pageMyInitiatedMapsProcessInstancesToUnifiedSummary() {
        HistoricProcessInstance instance = mock(HistoricProcessInstance.class);
        when(instance.getId()).thenReturn("pi-100");
        when(instance.getName()).thenReturn("流程申请");
        when(instance.getBusinessKey()).thenReturn("biz-100");
        when(instance.getStartUserId()).thenReturn("100");
        when(instance.getStartTime()).thenReturn(new Date(1782180000000L));
        when(processInstanceService.getProcessInstancePage(eq(100L), any(BpmProcessInstancePageReqVO.class)))
                .thenReturn(new PageResult<>(List.of(instance), 1L));

        PageResult<ApprovalTaskSummary> page = provider.page(ApprovalTaskQueryContext.of(100L,
                ApprovalTaskViewType.MY_INITIATED, ApprovalModuleCode.BPM, "流程", 1, 10));

        assertEquals(1L, page.getTotal());
        ApprovalTaskSummary summary = page.getList().get(0);
        assertEquals("BPM:BPM_PROCESS_INSTANCE:pi-100", summary.getId());
        assertEquals(ApprovalModuleCode.BPM, summary.getModuleCode());
        assertEquals("BPM_PROCESS_INSTANCE", summary.getSourceTaskType());
        assertEquals("流程申请", summary.getBusinessTitle());
        assertEquals("/bpm/process-instance/detail", summary.getDetailRoute());
        assertEquals("pi-100", summary.getDetailQuery().get("id"));

        ArgumentCaptor<BpmProcessInstancePageReqVO> captor =
                ArgumentCaptor.forClass(BpmProcessInstancePageReqVO.class);
        verify(processInstanceService).getProcessInstancePage(eq(100L), captor.capture());
        assertEquals("流程", captor.getValue().getName());
    }

    @Test
    void pageCcMapsCopiedProcessInstancesToUnifiedSummary() {
        BpmProcessInstanceCopyDO copy = new BpmProcessInstanceCopyDO();
        copy.setId(10L);
        copy.setStartUserId(501L);
        copy.setProcessInstanceId("pi-copy");
        copy.setProcessInstanceName("抄送流程");
        copy.setActivityId("activity-a");
        copy.setActivityName("知会");
        copy.setTaskId("task-copy");
        copy.setReason("请关注");
        copy.setCreateTime(LocalDateTime.parse("2026-06-23T12:30:00"));
        when(copyService.getProcessInstanceCopyPage(eq(100L), any(BpmProcessInstanceCopyPageReqVO.class)))
                .thenReturn(new PageResult<>(List.of(copy), 1L));

        PageResult<ApprovalTaskSummary> page = provider.page(ApprovalTaskQueryContext.of(100L,
                ApprovalTaskViewType.CC, ApprovalModuleCode.BPM, "抄送", 1, 10));

        assertEquals(1L, page.getTotal());
        ApprovalTaskSummary summary = page.getList().get(0);
        assertEquals("BPM:BPM_PROCESS_INSTANCE_COPY:10", summary.getId());
        assertEquals("BPM_PROCESS_INSTANCE_COPY", summary.getSourceTaskType());
        assertEquals("抄送流程", summary.getBusinessTitle());
        assertEquals("知会", summary.getCurrentNodeName());
        assertEquals("pi-copy", summary.getDetailQuery().get("id"));
        assertEquals("task-copy", summary.getDetailQuery().get("taskId"));
        assertEquals("activity-a", summary.getDetailQuery().get("activityId"));

        ArgumentCaptor<BpmProcessInstanceCopyPageReqVO> captor =
                ArgumentCaptor.forClass(BpmProcessInstanceCopyPageReqVO.class);
        verify(copyService).getProcessInstanceCopyPage(eq(100L), captor.capture());
        assertEquals("抄送", captor.getValue().getProcessInstanceName());
    }
}
