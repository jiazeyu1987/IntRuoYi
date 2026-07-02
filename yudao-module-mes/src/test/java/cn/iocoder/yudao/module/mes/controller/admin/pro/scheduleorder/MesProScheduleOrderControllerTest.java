package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderAdmissionDiffPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderAdmissionDiffPageRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderAdmissionDiffRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderAdmissionDiffSummaryRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderActionReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateFromWorkOrdersReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPreflightReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPreflightRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPreflightSummaryRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderUpdatePriorityReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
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
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
        when(scheduleOrderService.calculateProcessAverageProgressSummary(any(), any()))
                .thenReturn(new MesProScheduleOrderService.ProgressSummary(
                        new BigDecimal("100.000000"),
                        new BigDecimal("50.000000"),
                        new BigDecimal("50.000000"),
                        new BigDecimal("50.000000")));
        when(scheduleOrderService.calculateProcessProgressMetrics(10L, List.of(firstProcess, secondProcess)))
                .thenReturn(Map.of(
                        101L, new MesProScheduleOrderService.ProcessProgressMetrics(
                                new BigDecimal("25.000000"),
                                new BigDecimal("10.000000"),
                                BigDecimal.ZERO.setScale(6),
                                BigDecimal.ZERO.setScale(6),
                                new BigDecimal("25.000000"),
                                new BigDecimal("75.000000"),
                                new BigDecimal("25.000000")),
                        102L, new MesProScheduleOrderService.ProcessProgressMetrics(
                                new BigDecimal("75.000000"),
                                BigDecimal.ZERO.setScale(6),
                                new BigDecimal("5.000000"),
                                new BigDecimal("2.000000"),
                                new BigDecimal("77.000000"),
                                new BigDecimal("23.000000"),
                                new BigDecimal("75.000000"))));

        CommonResult<PageResult<MesProScheduleOrderRespVO>> response =
                controller.getScheduleOrderPage(new MesProScheduleOrderPageReqVO());

        MesProScheduleOrderRespVO vo = response.getData().getList().get(0);
        assertEquals(new BigDecimal("50.000000"), vo.getProgressPercent());
        assertEquals(new BigDecimal("100.000000"), vo.getEffectiveCompletedQuantity());
        assertEquals(new BigDecimal("10.000000"), vo.getPendingApprovalQuantity());
        assertEquals(new BigDecimal("5.000000"), vo.getPendingInspectionQuantity());
        assertEquals(new BigDecimal("2.000000"), vo.getOverReportedQuantity());
        assertEquals("ITEM-001", vo.getProductCode());
        assertEquals("工艺路线", vo.getRouteName());
        verify(scheduleOrderService).getScheduleOrderProcessListByScheduleOrderIds(Set.of(10L));
    }

    @Test
    void getScheduleOrderPage_manualFinishedKeepsLockedSummaryAndRealProcessMetrics() {
        MesProScheduleOrderDO scheduleOrder = MesProScheduleOrderDO.builder()
                .id(10L)
                .code("SCH-WO-001-20260612-0001")
                .workOrderId(20L)
                .erpWorkOrderCode("WO-001")
                .productId(30L)
                .quantity(new BigDecimal("100.000000"))
                .totalQuantity(new BigDecimal("100.000000"))
                .completedQuantity(new BigDecimal("100.000000"))
                .uncompletedQuantity(BigDecimal.ZERO.setScale(6))
                .progressPercent(new BigDecimal("100.000000"))
                .status(3)
                .manualFinished(Boolean.TRUE)
                .manualFinishedReason("排产员人工完成")
                .promiseDate(LocalDate.of(2026, 6, 30))
                .routeId(40L)
                .build();
        MesProScheduleOrderProcessDO firstProcess = MesProScheduleOrderProcessDO.builder()
                .id(101L)
                .scheduleOrderId(10L)
                .routeProcessId(201L)
                .processId(301L)
                .sort(1)
                .enabled(Boolean.TRUE)
                .plannedQuantity(new BigDecimal("100.000000"))
                .reportedQuantity(new BigDecimal("25.000000"))
                .remainingQuantity(new BigDecimal("75.000000"))
                .build();
        MesProScheduleOrderProcessDO secondProcess = MesProScheduleOrderProcessDO.builder()
                .id(102L)
                .scheduleOrderId(10L)
                .routeProcessId(202L)
                .processId(302L)
                .sort(2)
                .enabled(Boolean.TRUE)
                .plannedQuantity(new BigDecimal("100.000000"))
                .reportedQuantity(BigDecimal.ZERO.setScale(6))
                .remainingQuantity(new BigDecimal("100.000000"))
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
        when(scheduleOrderService.calculateProcessProgressMetrics(10L, List.of(firstProcess, secondProcess)))
                .thenReturn(Map.of(
                        101L, new MesProScheduleOrderService.ProcessProgressMetrics(
                                new BigDecimal("25.000000"),
                                new BigDecimal("10.000000"),
                                BigDecimal.ZERO.setScale(6),
                                BigDecimal.ZERO.setScale(6),
                                new BigDecimal("25.000000"),
                                new BigDecimal("75.000000"),
                                new BigDecimal("25.000000")),
                        102L, new MesProScheduleOrderService.ProcessProgressMetrics(
                                BigDecimal.ZERO.setScale(6),
                                BigDecimal.ZERO.setScale(6),
                                new BigDecimal("5.000000"),
                                BigDecimal.ZERO.setScale(6),
                                BigDecimal.ZERO.setScale(6),
                                new BigDecimal("100.000000"),
                                BigDecimal.ZERO.setScale(6))));
        when(processService.getProcessMap(Set.of(301L, 302L)))
                .thenReturn(Map.of(
                        301L, MesProProcessDO.builder().id(301L).code("PROC-001").name("切割").build(),
                        302L, MesProProcessDO.builder().id(302L).code("PROC-002").name("打磨").build()));

        CommonResult<PageResult<MesProScheduleOrderRespVO>> response =
                controller.getScheduleOrderPage(new MesProScheduleOrderPageReqVO());

        MesProScheduleOrderRespVO vo = response.getData().getList().get(0);
        assertEquals(new BigDecimal("100.000000"), vo.getProgressPercent());
        assertEquals(new BigDecimal("100.000000"), vo.getCompletedQuantity());
        assertEquals(BigDecimal.ZERO.setScale(6), vo.getUncompletedQuantity());
        assertEquals(new BigDecimal("25.000000"), vo.getEffectiveCompletedQuantity());
        assertEquals(new BigDecimal("10.000000"), vo.getPendingApprovalQuantity());
        assertEquals(new BigDecimal("5.000000"), vo.getPendingInspectionQuantity());
        assertEquals(301L, vo.getCurrentProcessId());
        assertEquals(new BigDecimal("25.000000"), vo.getCurrentProcessProgressPercent());
    }

    @Test
    void getAdmissionDiff_delegatesToServiceAndUsesDedicatedPermission() throws NoSuchMethodException {
        MesProScheduleOrderAdmissionDiffPageRespVO serviceResult = new MesProScheduleOrderAdmissionDiffPageRespVO();
        serviceResult.setTotal(1L);
        serviceResult.setSummary(new MesProScheduleOrderAdmissionDiffSummaryRespVO());
        serviceResult.setList(List.of(new MesProScheduleOrderAdmissionDiffRespVO()));
        when(scheduleOrderService.getAdmissionDiff(any())).thenReturn(serviceResult);

        CommonResult<MesProScheduleOrderAdmissionDiffPageRespVO> response =
                controller.getAdmissionDiff(new MesProScheduleOrderAdmissionDiffPageReqVO());

        assertEquals(1L, response.getData().getTotal());
        verify(scheduleOrderService).getAdmissionDiff(any());
        PreAuthorize preAuthorize = MesProScheduleOrderController.class
                .getMethod("getAdmissionDiff", MesProScheduleOrderAdmissionDiffPageReqVO.class)
                .getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize);
        assertEquals("@ss.hasPermission('mes:pro-schedule-order:admission-diff')", preAuthorize.value());
    }

    @Test
    void createFromWorkOrders_delegatesBatchRequestAndUsesCreatePermission() throws NoSuchMethodException {
        MesProScheduleOrderCreateFromWorkOrdersReqVO reqVO = new MesProScheduleOrderCreateFromWorkOrdersReqVO();
        reqVO.setWorkOrderIds(List.of(100L, 101L));
        reqVO.setPromiseDate(LocalDate.of(2026, 7, 10));
        when(scheduleOrderService.createFromWorkOrders(reqVO)).thenReturn(List.of(900L, 901L));

        CommonResult<List<Long>> response = controller.createFromWorkOrders(reqVO);

        assertEquals(List.of(900L, 901L), response.getData());
        verify(scheduleOrderService).createFromWorkOrders(reqVO);
        PreAuthorize preAuthorize = MesProScheduleOrderController.class
                .getMethod("createFromWorkOrders", MesProScheduleOrderCreateFromWorkOrdersReqVO.class)
                .getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize);
        assertEquals("@ss.hasPermission('mes:pro-schedule-order:create')", preAuthorize.value());
    }

    @Test
    void preflight_delegatesToServiceAndUsesDedicatedPermission() throws NoSuchMethodException {
        MesProScheduleOrderPreflightRespVO serviceResult = new MesProScheduleOrderPreflightRespVO();
        serviceResult.setResult("PASS");
        serviceResult.setSummary(new MesProScheduleOrderPreflightSummaryRespVO());
        when(scheduleOrderService.preflight(any())).thenReturn(serviceResult);

        CommonResult<MesProScheduleOrderPreflightRespVO> response =
                controller.preflight(new MesProScheduleOrderPreflightReqVO());

        assertEquals("PASS", response.getData().getResult());
        verify(scheduleOrderService).preflight(any());
        PreAuthorize preAuthorize = MesProScheduleOrderController.class
                .getMethod("preflight", MesProScheduleOrderPreflightReqVO.class)
                .getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize);
        assertEquals("@ss.hasPermission('mes:pro-schedule-order:preflight')", preAuthorize.value());
    }

    @Test
    void manualFinish_delegatesToServiceAndUsesDedicatedPermission() throws NoSuchMethodException {
        MesProScheduleOrderActionReqVO reqVO = new MesProScheduleOrderActionReqVO();
        reqVO.setId(10L);
        reqVO.setReason("排产员确认完成");

        CommonResult<Boolean> response = controller.manualFinish(reqVO);

        assertEquals(Boolean.TRUE, response.getData());
        verify(scheduleOrderService).manualFinish(reqVO);
        PreAuthorize preAuthorize = MesProScheduleOrderController.class
                .getMethod("manualFinish", MesProScheduleOrderActionReqVO.class)
                .getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize);
        assertEquals("@ss.hasPermission('mes:pro-schedule-order:manual-finish')", preAuthorize.value());
    }

    @Test
    void revokeManualFinish_delegatesToServiceAndUsesDedicatedPermission() throws NoSuchMethodException {
        MesProScheduleOrderActionReqVO reqVO = new MesProScheduleOrderActionReqVO();
        reqVO.setId(10L);
        reqVO.setReason("管理员撤销误操作");

        CommonResult<Boolean> response = controller.revokeManualFinish(reqVO);

        assertEquals(Boolean.TRUE, response.getData());
        verify(scheduleOrderService).revokeManualFinish(reqVO);
        PreAuthorize preAuthorize = MesProScheduleOrderController.class
                .getMethod("revokeManualFinish", MesProScheduleOrderActionReqVO.class)
                .getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize);
        assertEquals("@ss.hasPermission('mes:pro-schedule-order:revoke-complete')", preAuthorize.value());
    }
}
