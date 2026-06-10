package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProductService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProScheduleOrderServiceImplTest {

    @Mock
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Mock
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Mock
    private MesProWorkOrderMapper workOrderMapper;
    @Mock
    private MesProRouteProductService routeProductService;
    @Mock
    private MesProRouteService routeService;
    @Mock
    private MesProRouteProcessService routeProcessService;
    @Mock
    private MesProProcessService processService;
    @Mock
    private MesMdItemService itemService;
    @Mock
    private MesMdWorkstationService workstationService;

    @InjectMocks
    private MesProScheduleOrderServiceImpl scheduleOrderService;

    @Test
    void createFromWorkOrder_createsOrderAndProcesses() {
        MesProWorkOrderDO workOrder = MesProWorkOrderDO.builder()
                .id(100L).code("881MO090863").orderSourceCode("ERP-001").productId(10L)
                .quantity(new BigDecimal("1200")).build();
        when(workOrderMapper.selectById(100L)).thenReturn(workOrder);
        when(scheduleOrderMapper.selectActiveBySourceWorkOrderId(100L)).thenReturn(null);
        when(itemService.getItem(10L)).thenReturn(MesMdItemDO.builder()
                .id(10L).code("P-001").name("球囊扩张导管").specification("3.0x20").build());
        when(routeProductService.getRouteProductByItemId(10L)).thenReturn(MesProRouteProductDO.builder()
                .id(201L).routeId(300L).itemId(10L).build());
        when(routeService.getRoute(300L)).thenReturn(MesProRouteDO.builder()
                .id(300L).code("ROUTE-P-001").name("球囊扩张导管工艺路线").build());
        when(routeProcessService.getRouteProcessListByRouteId(300L)).thenReturn(List.of(
                MesProRouteProcessDO.builder().id(401L).routeId(300L).processId(501L).sort(1).linkType(1).build(),
                MesProRouteProcessDO.builder().id(402L).routeId(300L).processId(502L).sort(2).linkType(1).build()));
        when(processService.getProcessMap(List.of(501L, 502L))).thenReturn(Map.of(
                501L, MesProProcessDO.builder().id(501L).code("B010").name("吹球囊成型").build(),
                502L, MesProProcessDO.builder().id(502L).code("B020").name("球囊全检").build()));
        when(workstationService.getWorkstationListByProcessIds(List.of(501L, 502L))).thenReturn(List.of(
                MesMdWorkstationDO.builder().id(601L).code("WS-B010").name("吹球囊成型").processId(501L).build(),
                MesMdWorkstationDO.builder().id(602L).code("WS-B020").name("球囊全检").processId(502L).build()));

        Long id = scheduleOrderService.createFromWorkOrder(MesProScheduleOrderCreateReqVO.builder()
                .workOrderId(100L)
                .promisedDeliveryDate(LocalDateTime.of(2026, 6, 30, 0, 0))
                .priority(3)
                .remark("首批排产")
                .build());

        ArgumentCaptor<MesProScheduleOrderDO> orderCaptor = ArgumentCaptor.forClass(MesProScheduleOrderDO.class);
        verify(scheduleOrderMapper).insert(orderCaptor.capture());
        MesProScheduleOrderDO order = orderCaptor.getValue();
        assertEquals("881MO090863", order.getSourceWorkOrderCode());
        assertEquals(new BigDecimal("1200"), order.getPlannedQuantity());
        assertEquals(3, order.getPriority());
        assertEquals(0, order.getStatus());
        assertEquals(1, order.getActiveFlag());
        assertEquals(order.getId(), id);

        ArgumentCaptor<Collection<MesProScheduleOrderProcessDO>> processCaptor =
                ArgumentCaptor.forClass(Collection.class);
        verify(scheduleOrderProcessMapper).insertBatch(processCaptor.capture());
        List<MesProScheduleOrderProcessDO> processes = processCaptor.getValue().stream().toList();
        assertEquals(2, processes.size());
        assertEquals("B010", processes.get(0).getProcessCode());
        assertEquals("WS-B010", processes.get(0).getWorkstationCode());
        assertEquals(new BigDecimal("1200"), processes.get(0).getPlannedQuantity());
    }

    @Test
    void createFromWorkOrder_rejectsDuplicateActiveScheduleOrder() {
        when(workOrderMapper.selectById(100L)).thenReturn(MesProWorkOrderDO.builder()
                .id(100L).code("881MO090863").productId(10L).quantity(BigDecimal.TEN).build());
        when(scheduleOrderMapper.selectActiveBySourceWorkOrderId(100L)).thenReturn(MesProScheduleOrderDO.builder()
                .id(200L).sourceWorkOrderId(100L).build());

        assertThrows(RuntimeException.class, () -> scheduleOrderService.createFromWorkOrder(
                MesProScheduleOrderCreateReqVO.builder()
                        .workOrderId(100L)
                        .promisedDeliveryDate(LocalDateTime.of(2026, 6, 30, 0, 0))
                        .priority(5)
                        .build()));
        verify(scheduleOrderMapper, never()).insert(any(MesProScheduleOrderDO.class));
    }
}
