package cn.iocoder.yudao.module.mes.approval;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalModuleCode;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskViewType;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskQueryContext;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskSummary;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskRespVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProEdhrApprovalTaskAdapterTest {

    @Mock
    private MesProEdhrWorkTaskService workTaskService;
    @InjectMocks
    private MesProEdhrApprovalTaskAdapter adapter;

    @Test
    void pageSignaturePendingMapsCandidateSignatureTasksToUnifiedSummary() {
        MesProEdhrWorkTaskRespVO task = new MesProEdhrWorkTaskRespVO()
                .setId(66L)
                .setTaskCode("EDHR-WT-66")
                .setTaskType("REVIEW")
                .setBatchCode("BATCH-001")
                .setWorkOrderCode("WO-001")
                .setProcessName("终检")
                .setExecutionId(880L)
                .setBpmTaskId("bpm-task-66")
                .setStatus("TODO")
                .setSignatureCellKey("QA_APPROVE")
                .setCreateTime(LocalDateTime.parse("2026-06-23T10:20:00"));
        when(workTaskService.getCandidateSignatureTodoPage(org.mockito.ArgumentMatchers.any(MesProEdhrWorkTaskPageReqVO.class)))
                .thenReturn(new PageResult<>(List.of(task), 1L));

        PageResult<ApprovalTaskSummary> page = adapter.page(ApprovalTaskQueryContext.of(100L,
                ApprovalTaskViewType.SIGNATURE_PENDING, ApprovalModuleCode.EDHR, "BATCH-001", 1, 10));

        assertEquals(1L, page.getTotal());
        ApprovalTaskSummary summary = page.getList().get(0);
        assertEquals("EDHR:EDHR_WORK_TASK:66", summary.getId());
        assertEquals(ApprovalModuleCode.EDHR, summary.getModuleCode());
        assertEquals("EDHR_WORK_TASK", summary.getSourceTaskType());
        assertEquals("66", summary.getSourceTaskId());
        assertEquals("BATCH-001 / 终检", summary.getBusinessTitle());
        assertEquals("QA_APPROVE", summary.getCurrentNodeCode());
        assertEquals(Boolean.TRUE, summary.getRequiresSignature());
        assertEquals("/mes/pro/edhr-work-task", summary.getDetailRoute());
        assertEquals("66", summary.getDetailQuery().get("workTaskId"));

        ArgumentCaptor<MesProEdhrWorkTaskPageReqVO> captor =
                ArgumentCaptor.forClass(MesProEdhrWorkTaskPageReqVO.class);
        verify(workTaskService).getCandidateSignatureTodoPage(captor.capture());
        assertEquals("BATCH-001", captor.getValue().getBatchCode());
    }
}
