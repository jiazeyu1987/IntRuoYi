package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateFromWorkOrderReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDailyCompareDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * MES 排产工单 Service 接口
 */
public interface MesProScheduleOrderService {

    /**
     * 从生产工单生成排产工单。
     *
     * @param reqVO 生成参数
     * @return 排产工单编号
     */
    Long createFromWorkOrder(@Valid MesProScheduleOrderCreateFromWorkOrderReqVO reqVO);

    /**
     * 更新排产工单优先级。
     *
     * @param id 排产工单编号
     * @param priorityNo 优先级排序
     */
    void updatePriority(Long id, Integer priorityNo);

    /**
     * 获得排产工单。
     */
    MesProScheduleOrderDO getScheduleOrder(Long id);

    /**
     * 获得排产工单分页。
     */
    PageResult<MesProScheduleOrderDO> getScheduleOrderPage(MesProScheduleOrderPageReqVO pageReqVO);

    /**
     * 获得排产工单工序快照列表。
     */
    List<MesProScheduleOrderProcessDO> getScheduleOrderProcessList(Long scheduleOrderId);

    /**
     * 批量获得排产工单工序快照列表。
     */
    List<MesProScheduleOrderProcessDO> getScheduleOrderProcessListByScheduleOrderIds(Collection<Long> scheduleOrderIds);

    /**
     * 按真实已完成报工同步排产工单和工序进度。
     */
    void syncFeedbackProgress(Long scheduleOrderId);

    /**
     * 获得排产工单按天计划实际对比。
     */
    List<MesProScheduleOrderDailyCompareDO> getDailyCompare(Long scheduleOrderId, LocalDate startDate, LocalDate endDate);

    /**
     * 根据串行工序进度计算排产工单真实进度摘要。
     */
    ProgressSummary calculateSerialProgressSummary(BigDecimal scheduleOrderQuantity,
                                                   List<MesProScheduleOrderProcessDO> processes);

    record ProgressSummary(BigDecimal totalQuantity, BigDecimal completedQuantity, BigDecimal uncompletedQuantity,
                           BigDecimal progressPercent) {
    }

}
