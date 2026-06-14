package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderUpdatePriorityReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import cn.iocoder.yudao.module.mes.service.pro.scheduleorder.MesProScheduleOrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProScheduleOrderControllerTest {

    @Mock
    private MesProScheduleOrderService scheduleOrderService;
    @Mock
    private MesMdItemService itemService;
    @Mock
    private MesProRouteService routeService;
    @Mock
    private MesProProcessService processService;

    @InjectMocks
    private MesProScheduleOrderController controller;

    @Test
    void updatePriority_delegatesToServiceAndReturnsTrue() {
        MesProScheduleOrderUpdatePriorityReqVO reqVO = new MesProScheduleOrderUpdatePriorityReqVO();
        reqVO.setId(10L);
        reqVO.setPriorityNo(3);

        CommonResult<Boolean> response = controller.updatePriority(reqVO);

        assertEquals(Boolean.TRUE, response.getData());
        verify(scheduleOrderService).updatePriority(10L, 3);
    }

    @Test
    void getScheduleOrderPage_returnsProgressAggregatedFromProcessSnapshots() {
        MesProScheduleOrderDO scheduleOrder = MesProScheduleOrderDO.builder()
                .id(10L)
                .code("SCH-WO-001-20260612-0001")
                .workOrderId(20L)
                .erpWorkOrderCode("WO-001")
                .productId(30L)
                .quantity(new BigDecimal("100.000000"))
                .promiseDate(LocalDate.of(2026, 6, 30))
                .routeId(40L)
                .build();
        MesProScheduleOrderProcessDO firstProcess = MesProScheduleOrderProcessDO.builder()
                .id(101L)
                .scheduleOrderId(10L)
                .plannedQuantity(new BigDecimal("100.000000"))
                .reportedQuantity(new BigDecimal("25.000000"))
                .remainingQuantity(new BigDecimal("75.000000"))
                .build();
        MesProScheduleOrderProcessDO secondProcess = MesProScheduleOrderProcessDO.builder()
                .id(102L)
                .scheduleOrderId(10L)
                .plannedQuantity(new BigDecimal("100.000000"))
                .reportedQuantity(new BigDecimal("75.000000"))
                .remainingQuantity(new BigDecimal("25.000000"))
                .build();

        when(scheduleOrderService.getScheduleOrderPage(any()))
                .thenReturn(new PageResult<>(List.of(scheduleOrder), 1L));
        when(itemService.getItemMap(Set.of(30L)))
                .thenReturn(Map.of(30L, MesMdItemDO.builder()
                        .id(30L)
                        .code("ITEM-001")
                        .name("产品")
                        .specification("S1")
                        .build()));
        when(routeService.getRouteMap(Set.of(40L)))
                .thenReturn(Map.of(40L, MesProRouteDO.builder()
                        .id(40L)
                        .code("ROUTE-001")
                        .name("工艺路线")
                        .build()));
        when(scheduleOrderService.getScheduleOrderProcessListByScheduleOrderIds(Set.of(10L)))
                .thenReturn(List.of(firstProcess, secondProcess));
        when(scheduleOrderService.calculateSerialProgressSummary(any(), any()))
                .thenReturn(new MesProScheduleOrderService.ProgressSummary(
                        new BigDecimal("100.000000"),
                        new BigDecimal("50.000000"),
                        new BigDecimal("50.000000"),
                        new BigDecimal("50.000000")));

        CommonResult<PageResult<MesProScheduleOrderRespVO>> response =
                controller.getScheduleOrderPage(new MesProScheduleOrderPageReqVO());

        MesProScheduleOrderRespVO vo = response.getData().getList().get(0);
        assertEquals(new BigDecimal("50.000000"), vo.getProgressPercent());
        assertEquals("ITEM-001", vo.getProductCode());
        assertEquals("工艺路线", vo.getRouteName());
        verify(scheduleOrderService).getScheduleOrderProcessListByScheduleOrderIds(Set.of(10L));
    }
}
