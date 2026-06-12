package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateFromWorkOrderReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import jakarta.validation.Valid;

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

}
