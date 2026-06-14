package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateFromWorkOrderReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMachineMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationWorkerMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderRouteStatusEnum;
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
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProScheduleOrderAdmissionTest {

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
    @Mock
    private MesProRouteVersionMapper routeVersionMapper;
    @Mock
    private MesMdWorkstationMapper workstationMapper;
    @Mock
    private MesMdWorkstationMachineMapper workstationMachineMapper;
    @Mock
    private MesMdWorkstationWorkerMapper workstationWorkerMapper;
    @Mock
    private MesDvMachineryMapper machineryMapper;
    @Mock
    private MesDvMachineryProcessMapper machineryProcessMapper;
    @Mock
    private MesProProcessMapper processMapper;

    @Test
    void createFromWorkOrder_shouldAdmitMissingRouteOrderAsNotAutoSchedulableWithPromiseDateOnly() {
        MesProWorkOrderDO workOrder = MesProWorkOrderDO.builder()
                .id(100L)
                .code("ERP-MO-001")
                .productId(20L)
                .quantity(new BigDecimal("120.000000"))
                .status(MesProWorkOrderStatusEnum.CONFIRMED.getStatus())
                .temporaryFrozen(Boolean.FALSE)
                .build();
        MesProScheduleOrderCreateFromWorkOrderReqVO reqVO = new MesProScheduleOrderCreateFromWorkOrderReqVO();
        reqVO.setWorkOrderId(100L);
        reqVO.setPromiseDate(LocalDate.of(2026, 6, 30));

        when(workOrderMapper.selectById(100L)).thenReturn(workOrder);
        when(scheduleOrderMapper.selectEffectiveByWorkOrderId(100L)).thenReturn(null);
        when(scheduleOrderMapper.selectMaxCodeByPrefix(anyString())).thenReturn(null);
        when(routeProductMapper.selectByItemId(20L)).thenReturn(null);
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
        assertEquals(LocalDate.of(2026, 6, 30), inserted.getPromiseDate());
        assertEquals(100, inserted.getPriorityNo());
        assertEquals(MesProScheduleOrderStatusEnum.PREPARE.getStatus(), inserted.getStatus());
        assertEquals(MesProScheduleOrderRouteStatusEnum.MISSING.getStatus(), inserted.getRouteStatus());
        assertFalse(inserted.getAutoSchedulable());
        verify(scheduleOrderProcessMapper, never()).insert(any(MesProScheduleOrderProcessDO.class));
    }

    @Test
    void createFromWorkOrder_shouldMarkRouteWithoutProcessesAsMissingButKeepPoolAdmission() {
        MesProWorkOrderDO workOrder = MesProWorkOrderDO.builder()
                .id(101L)
                .code("ERP-MO-002")
                .productId(21L)
                .quantity(BigDecimal.TEN)
                .status(MesProWorkOrderStatusEnum.CONFIRMED.getStatus())
                .temporaryFrozen(Boolean.FALSE)
                .build();
        MesProRouteProductDO routeProduct = MesProRouteProductDO.builder().id(201L).routeId(31L).itemId(21L).build();
        MesProRouteDO route = MesProRouteDO.builder().id(31L).code("ROUTE-B").status(CommonStatusEnum.ENABLE.getStatus()).build();
        MesProScheduleOrderCreateFromWorkOrderReqVO reqVO = new MesProScheduleOrderCreateFromWorkOrderReqVO();
        reqVO.setWorkOrderId(101L);
        reqVO.setPromiseDate(LocalDate.of(2026, 7, 1));

        when(workOrderMapper.selectById(101L)).thenReturn(workOrder);
        when(scheduleOrderMapper.selectEffectiveByWorkOrderId(101L)).thenReturn(null);
        when(scheduleOrderMapper.selectMaxCodeByPrefix(anyString())).thenReturn(null);
        when(routeProductMapper.selectByItemId(21L)).thenReturn(routeProduct);
        when(routeMapper.selectById(31L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(31L)).thenReturn(Collections.emptyList());
        doAnswer(invocation -> {
            MesProScheduleOrderDO scheduleOrder = invocation.getArgument(0);
            scheduleOrder.setId(901L);
            return 1;
        }).when(scheduleOrderMapper).insert(any(MesProScheduleOrderDO.class));

        scheduleOrderService.createFromWorkOrder(reqVO);

        ArgumentCaptor<MesProScheduleOrderDO> orderCaptor = ArgumentCaptor.forClass(MesProScheduleOrderDO.class);
        verify(scheduleOrderMapper).insert(orderCaptor.capture());
        assertEquals(MesProScheduleOrderRouteStatusEnum.MISSING.getStatus(), orderCaptor.getValue().getRouteStatus());
        assertFalse(orderCaptor.getValue().getAutoSchedulable());
        verify(scheduleOrderProcessMapper, never()).insert(any(MesProScheduleOrderProcessDO.class));
    }

    @Test
    void createFromWorkOrder_shouldMarkReadyRouteAsAutoSchedulable() {
        MesProWorkOrderDO workOrder = MesProWorkOrderDO.builder()
                .id(102L)
                .code("ERP-MO-003")
                .productId(22L)
                .quantity(BigDecimal.ONE)
                .status(MesProWorkOrderStatusEnum.CONFIRMED.getStatus())
                .temporaryFrozen(Boolean.FALSE)
                .build();
        MesProRouteProductDO routeProduct = MesProRouteProductDO.builder().id(202L).routeId(32L).itemId(22L).build();
        MesProRouteDO route = MesProRouteDO.builder().id(32L).code("ROUTE-C").status(CommonStatusEnum.ENABLE.getStatus()).build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder().id(302L).routeId(32L).processId(42L).sort(1).build();
        MesProScheduleOrderCreateFromWorkOrderReqVO reqVO = new MesProScheduleOrderCreateFromWorkOrderReqVO();
        reqVO.setWorkOrderId(102L);
        reqVO.setPromiseDate(LocalDate.of(2026, 7, 2));

        when(workOrderMapper.selectById(102L)).thenReturn(workOrder);
        when(scheduleOrderMapper.selectEffectiveByWorkOrderId(102L)).thenReturn(null);
        when(scheduleOrderMapper.selectMaxCodeByPrefix(anyString())).thenReturn(null);
        when(scheduleOrderMapper.selectMaxRouteVersionByPrefix(anyString())).thenReturn(null);
        when(routeProductMapper.selectByItemId(22L)).thenReturn(routeProduct);
        when(routeMapper.selectById(32L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(32L)).thenReturn(List.of(routeProcess));
        when(processMapper.selectBatchIds(List.of(42L))).thenReturn(Collections.emptyList());
        when(workstationMapper.selectListByProcessIds(List.of(42L))).thenReturn(Collections.emptyList());
        doAnswer(invocation -> {
            MesProScheduleOrderDO scheduleOrder = invocation.getArgument(0);
            scheduleOrder.setId(902L);
            return 1;
        }).when(scheduleOrderMapper).insert(any(MesProScheduleOrderDO.class));

        scheduleOrderService.createFromWorkOrder(reqVO);

        ArgumentCaptor<MesProScheduleOrderDO> orderCaptor = ArgumentCaptor.forClass(MesProScheduleOrderDO.class);
        verify(scheduleOrderMapper).insert(orderCaptor.capture());
        assertEquals(MesProScheduleOrderRouteStatusEnum.READY.getStatus(), orderCaptor.getValue().getRouteStatus());
        assertEquals(Boolean.TRUE, orderCaptor.getValue().getAutoSchedulable());
    }

}
