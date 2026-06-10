package cn.iocoder.yudao.module.mes.service.pro.schedulerworkbench;

import cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo.MesProSchedulerWorkbenchSummaryRespVO;

import java.time.LocalDate;

public interface MesProSchedulerWorkbenchService {

    MesProSchedulerWorkbenchSummaryRespVO getSummary(LocalDate date);

}
