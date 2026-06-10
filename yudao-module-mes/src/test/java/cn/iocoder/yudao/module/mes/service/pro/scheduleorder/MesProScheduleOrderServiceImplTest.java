package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateFromWorkOrderReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderRiskStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkOrderStatusEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_PROMISE_DATE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_WORK_ORDER_DUPLICATE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProScheduleOrderServiceImplTest {

    @InjectMocks
    private MesProScheduleOrderServiceImpl scheduleOrderService;

    @Mock
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Mock
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Mock
    private MesProWorkOrderMapper workOrderMapper;
    @Mock
    private MesProRouteProductMapper routeProductMapper;
    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;

    @Test
    void createFromWorkOrder_shouldCreateUniqueScheduleOrderAndProcessSnapshots() {
        MesProWorkOrderDO workOrder = MesProWorkOrderDO.builder()
                .id(100L)
                .code("ERP-MO-001")
                .name("ERP order 001")
                .productId(20L)
                .quantity(new BigDecimal("120.000000"))
                .requestDate(LocalDateTime.of(2026, 6, 20, 0, 0))
                .status(MesProWorkOrderStatusEnum.CONFIRMED.getStatus())
                .temporaryFrozen(Boolean.FALSE)
                .build();
        MesProRouteProductDO routeProduct = MesProRouteProductDO.builder().id(200L).routeId(30L).itemId(20L).build();
        MesProRouteDO route = MesProRouteDO.builder().id(30L).code("ROUTE-A").status(CommonStatusEnum.ENABLE.getStatus()).build();
        MesProRouteProcessDO firstProcess = MesProRouteProcessDO.builder().id(300L).routeId(30L).processId(40L).sort(1).build();
        MesProRouteProcessDO secondProcess = MesProRouteProcessDO.builder().id(301L).routeId(30L).processId(41L).sort(2).build();
        MesProScheduleOrderCreateFromWorkOrderReqVO reqVO = new MesProScheduleOrderCreateFromWorkOrderReqVO();
        reqVO.setWorkOrderId(100L);
        reqVO.setPromiseDate(LocalDate.of(2026, 6, 30));
        reqVO.setPriorityNo(10);
        reqVO.setRemark("first schedule order");

        when(workOrderMapper.selectById(100L)).thenReturn(workOrder);
        when(scheduleOrderMapper.selectEffectiveByWorkOrderId(100L)).thenReturn(null);
        when(scheduleOrderMapper.selectMaxCodeByPrefix(anyString())).thenReturn(null);
        when(routeProductMapper.selectByItemId(20L)).thenReturn(routeProduct);
        when(routeMapper.selectById(30L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(30L)).thenReturn(List.of(firstProcess, secondProcess));
        doAnswer(invocation -> {
            MesProScheduleOrderDO scheduleOrder = invocation.getArgument(0);
            scheduleOrder.setId(900L);
            return 1;
        }).when(scheduleOrderMapper).insert(any(MesProScheduleOrderDO.class));

        Long id = scheduleOrderService.createFromWorkOrder(reqVO);

        assertEquals(900L, id);
        ArgumentCaptor<MesProScheduleOrderDO> orderCaptor = ArgumentCaptor.forClass(MesProScheduleOrderDO.class);
        verify(scheduleOrderMapper).insert(orderCaptor.capture());
        MesProScheduleOrderDO inserted = orderCaptor.getValue();
        assertTrue(inserted.getCode().startsWith("SCH-ERP-MO-001-"));
        assertEquals(100L, inserted.getWorkOrderId());
        assertEquals("ERP-MO-001", inserted.getErpWorkOrderCode());
        assertEquals(new BigDecimal("120.000000"), inserted.getQuantity());
        assertEquals(LocalDate.of(2026, 6, 30), inserted.getPromiseDate());
        assertEquals(10, inserted.getPriorityNo());
        assertEquals(MesProScheduleOrderStatusEnum.PREPARE.getStatus(), inserted.getStatus());
        assertEquals(MesProScheduleOrderRiskStatusEnum.NONE.getStatus(), inserted.getRiskStatus());
        assertEquals(30L, inserted.getRouteId());
        assertNotNull(inserted.getSourceSnapshotJson());

        ArgumentCaptor<MesProScheduleOrderProcessDO> processCaptor =
                ArgumentCaptor.forClass(MesProScheduleOrderProcessDO.class);
        verify(scheduleOrderProcessMapper, times(2)).insert(processCaptor.capture());
        List<MesProScheduleOrderProcessDO> processSnapshots = processCaptor.getAllValues();
        assertEquals(2, processSnapshots.size());
        assertEquals(900L, processSnapshots.get(0).getScheduleOrderId());
        assertEquals(300L, processSnapshots.get(0).getRouteProcessId());
        assertEquals(new BigDecimal("120.000000"), processSnapshots.get(0).getPlannedQuantity());
        assertEquals(BigDecimal.ZERO, processSnapshots.get(0).getReportedQuantity());
    }

    @Test
    void createFromWorkOrder_shouldRejectDuplicateEffectiveScheduleOrder() {
        MesProScheduleOrderCreateFromWorkOrderReqVO reqVO = new MesProScheduleOrderCreateFromWorkOrderReqVO();
        reqVO.setWorkOrderId(100L);
        reqVO.setPromiseDate(LocalDate.of(2026, 6, 30));
        MesProWorkOrderDO workOrder = MesProWorkOrderDO.builder()
                .id(100L)
                .quantity(BigDecimal.TEN)
                .status(MesProWorkOrderStatusEnum.CONFIRMED.getStatus())
                .temporaryFrozen(Boolean.FALSE)
                .build();
        MesProScheduleOrderDO existing = MesProScheduleOrderDO.builder().id(900L).workOrderId(100L).build();
        when(workOrderMapper.selectById(100L)).thenReturn(workOrder);
        when(scheduleOrderMapper.selectEffectiveByWorkOrderId(100L)).thenReturn(existing);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> scheduleOrderService.createFromWorkOrder(reqVO));

        assertEquals(PRO_SCHEDULE_ORDER_WORK_ORDER_DUPLICATE.getCode(), exception.getCode());
        verify(scheduleOrderMapper, never()).insert(any(MesProScheduleOrderDO.class));
    }

    @Test
    void createFromWorkOrder_shouldRejectMissingPromiseDateBeforeReadingWorkOrder() {
        MesProScheduleOrderCreateFromWorkOrderReqVO reqVO = new MesProScheduleOrderCreateFromWorkOrderReqVO();
        reqVO.setWorkOrderId(100L);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> scheduleOrderService.createFromWorkOrder(reqVO));

        assertEquals(PRO_SCHEDULE_ORDER_PROMISE_DATE_REQUIRED.getCode(), exception.getCode());
        verify(workOrderMapper, never()).selectById(100L);
    }

}
