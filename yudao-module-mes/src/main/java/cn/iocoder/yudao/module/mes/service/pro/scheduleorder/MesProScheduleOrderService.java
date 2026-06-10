package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import jakarta.validation.Valid;

import java.util.List;

public interface MesProScheduleOrderService {

    Long createFromWorkOrder(@Valid MesProScheduleOrderCreateReqVO createReqVO);

    PageResult<MesProScheduleOrderDO> getScheduleOrderPage(MesProScheduleOrderPageReqVO pageReqVO);

    MesProScheduleOrderDO getScheduleOrder(Long id);

    List<MesProScheduleOrderProcessDO> getScheduleOrderProcessList(Long scheduleOrderId);

}
