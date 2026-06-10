package cn.iocoder.yudao.module.mes.service.pro.schedulerworkbench;

import cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo.MesProSchedulerWorkbenchSummaryRespVO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedulerworkbench.MesProSchedulerWorkbenchMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MesProSchedulerWorkbenchServiceImpl implements MesProSchedulerWorkbenchService {

    @Resource
    private MesProSchedulerWorkbenchMapper schedulerWorkbenchMapper;

    @Override
    public MesProSchedulerWorkbenchSummaryRespVO getSummary(LocalDate date) {
        LocalDateTime beginTime = date.atStartOfDay();
        LocalDateTime endTime = date.plusDays(1).atStartOfDay();

        MesProSchedulerWorkbenchSummaryRespVO summary = new MesProSchedulerWorkbenchSummaryRespVO();
        summary.setDate(date);
        summary.setPendingScheduleOrderCount(nvl(schedulerWorkbenchMapper.selectPendingScheduleOrderCount()));
        summary.setTodayScheduledTaskCount(nvl(schedulerWorkbenchMapper.selectTodayScheduledTaskCount(beginTime, endTime)));
        summary.setTodayPlannedCapacity(nvl(schedulerWorkbenchMapper.selectTodayPlannedCapacity(beginTime, endTime)));
        summary.setTodayFeedbackCount(nvl(schedulerWorkbenchMapper.selectTodayFeedbackCount(beginTime, endTime)));
        summary.setTodayFeedbackQuantity(nvl(schedulerWorkbenchMapper.selectTodayFeedbackQuantity(beginTime, endTime)));
        summary.setRepairingMachineryCount(nvl(schedulerWorkbenchMapper.selectRepairingMachineryCount()));
        summary.setResourceUnconfiguredCount(nvl(schedulerWorkbenchMapper.selectResourceUnconfiguredCount()));
        summary.setMaterialShortageCount(0L);
        summary.setBlockingIssueCount(summary.getResourceUnconfiguredCount() + summary.getRepairingMachineryCount());
        summary.setSteps(buildSteps(summary));
        summary.setBottlenecks(schedulerWorkbenchMapper.selectBottlenecks(beginTime, endTime));
        return summary;
    }

    private List<MesProSchedulerWorkbenchSummaryRespVO.Step> buildSteps(MesProSchedulerWorkbenchSummaryRespVO summary) {
        return List.of(
                step(1, "生产订单", "查看 ERP 同步来的生产订单", "/mes/pro/work-order", "待排工单", summary.getPendingScheduleOrderCount()),
                step(2, "排产工单池", "确认承诺交期和排产优先级", "/mes/pro/schedule-order", "待排工单", summary.getPendingScheduleOrderCount()),
                step(3, "工艺路线与资源", "核对路线、设备和人工产能", "/mes/pro/route", "资源未配置", summary.getResourceUnconfiguredCount()),
                step(4, "今日资源调整", "处理维修、设备和人员临时变化", "/mes/pro/route", "维修设备", summary.getRepairingMachineryCount()),
                step(5, "生成排程日历", "预览并发布当天排程", "/mes/pro/schedule-calendar", "今日任务", summary.getTodayScheduledTaskCount()),
                step(6, "生产任务", "查看任务甘特和锁定原因", "/mes/pro/task", "今日任务", summary.getTodayScheduledTaskCount()),
                step(7, "生产报工", "导入报工并完成待归属", "/mes/pro/feedback", "报工数量", summary.getTodayFeedbackQuantity()),
                step(8, "偏差复盘", "查看报工与计划偏差和瓶颈原因", "/mes/pro/scheduler-workbench", "阻塞项", summary.getBlockingIssueCount()),
                step(9, "eDHR 追踪", "确认已执行任务和重排保护边界", "/mes/pro/feedback/edhr-domain-trace", "阻塞项", summary.getBlockingIssueCount())
        );
    }

    private MesProSchedulerWorkbenchSummaryRespVO.Step step(Integer sort, String name, String description,
                                                           String path, String metricName, Object metricValue) {
        MesProSchedulerWorkbenchSummaryRespVO.Step step = new MesProSchedulerWorkbenchSummaryRespVO.Step();
        step.setSort(sort);
        step.setName(name);
        step.setDescription(description);
        step.setPrimaryPath(path);
        step.setPrimaryMetricName(metricName);
        step.setPrimaryMetricValue(String.valueOf(metricValue));
        return step;
    }

    private Long nvl(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

}
