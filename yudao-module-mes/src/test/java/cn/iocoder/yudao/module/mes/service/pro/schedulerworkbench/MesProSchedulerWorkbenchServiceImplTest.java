package cn.iocoder.yudao.module.mes.service.pro.schedulerworkbench;

import cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo.MesProSchedulerWorkbenchSummaryRespVO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedulerworkbench.MesProSchedulerWorkbenchMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProSchedulerWorkbenchServiceImplTest {

    @InjectMocks
    private MesProSchedulerWorkbenchServiceImpl service;

    @Mock
    private MesProSchedulerWorkbenchMapper schedulerWorkbenchMapper;

    @Test
    void getSummary_shouldAggregateTodayStatsAndFixedSchedulerSteps() {
        LocalDate date = LocalDate.of(2026, 6, 10);
        LocalDateTime beginTime = LocalDateTime.of(2026, 6, 10, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 6, 11, 0, 0);
        MesProSchedulerWorkbenchSummaryRespVO.Bottleneck bottleneck = new MesProSchedulerWorkbenchSummaryRespVO.Bottleneck();
        bottleneck.setScheduleOrderProcessId(125L);
        bottleneck.setProcessCode("B060");
        bottleneck.setProcessName("外管与球囊焊接");
        bottleneck.setGapQuantity(new BigDecimal("420"));
        bottleneck.setReason("剩余数量未完成");

        when(schedulerWorkbenchMapper.selectPendingScheduleOrderCount()).thenReturn(3L);
        when(schedulerWorkbenchMapper.selectTodayScheduledTaskCount(beginTime, endTime)).thenReturn(24L);
        when(schedulerWorkbenchMapper.selectTodayPlannedCapacity(beginTime, endTime)).thenReturn(new BigDecimal("432"));
        when(schedulerWorkbenchMapper.selectTodayFeedbackCount(beginTime, endTime)).thenReturn(2L);
        when(schedulerWorkbenchMapper.selectTodayFeedbackQuantity(beginTime, endTime)).thenReturn(new BigDecimal("12"));
        when(schedulerWorkbenchMapper.selectReportedDeviationQuantity(beginTime, endTime)).thenReturn(new BigDecimal("-420"));
        when(schedulerWorkbenchMapper.selectTodayAvailableCapacity(beginTime, endTime)).thenReturn(new BigDecimal("380"));
        when(schedulerWorkbenchMapper.selectRepairingMachineryCount()).thenReturn(1L);
        when(schedulerWorkbenchMapper.selectResourceUnconfiguredCount()).thenReturn(2L);
        when(schedulerWorkbenchMapper.selectMaterialShortageCount(beginTime, endTime)).thenReturn(4L);
        when(schedulerWorkbenchMapper.selectBottlenecks(beginTime, endTime)).thenReturn(List.of(bottleneck));

        MesProSchedulerWorkbenchSummaryRespVO summary = service.getSummary(date);

        assertEquals(date, summary.getDate());
        assertEquals(3L, summary.getPendingScheduleOrderCount());
        assertEquals(24L, summary.getTodayScheduledTaskCount());
        assertEquals(new BigDecimal("432"), summary.getTodayPlannedCapacity());
        assertEquals(2L, summary.getTodayFeedbackCount());
        assertEquals(new BigDecimal("12"), summary.getTodayFeedbackQuantity());
        assertEquals(new BigDecimal("-420"), summary.getReportedDeviationQuantity());
        assertEquals("少报 420", summary.getReportedDeviationText());
        assertEquals(new BigDecimal("380"), summary.getTodayAvailableCapacity());
        assertEquals(1L, summary.getRepairingMachineryCount());
        assertEquals(2L, summary.getResourceUnconfiguredCount());
        assertEquals(7L, summary.getBlockingIssueCount());
        assertEquals(4L, summary.getMaterialShortageCount());
        assertEquals("每晚 02:00 自动重排；已报工、已完成、eDHR 已执行、手工锁定任务保持不动。", summary.getNightlyReplanText());
        assertEquals("优先处理资源未配置 2 项、维修设备 1 台、物料短缺 4 项。", summary.getTodayActionSuggestion());
        assertEquals(9, summary.getSteps().size());
        assertEquals("生产订单", summary.getSteps().get(0).getName());
        assertEquals("/mes/pro/work-order", summary.getSteps().get(0).getPrimaryPath());
        assertEquals("生产报工", summary.getSteps().get(6).getName());
        assertEquals("/mes/pro/feedback", summary.getSteps().get(6).getPrimaryPath());
        assertFalse(summary.getBottlenecks().isEmpty());
        assertEquals("B060", summary.getBottlenecks().get(0).getProcessCode());

        verify(schedulerWorkbenchMapper).selectBottlenecks(beginTime, endTime);
    }

}
