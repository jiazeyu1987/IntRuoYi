package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderAdmissionDiffPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderAdmissionDiffPageRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderAdmissionDiffRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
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
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseProcessConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesKingdeeProductionOrderSyncRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteUseTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkOrderStatusEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProScheduleOrderAdmissionDiffServiceTest {

    @InjectMocks
    private MesProScheduleOrderServiceImpl scheduleOrderService;

    @Mock
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Mock
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Mock
    private MesProWorkOrderMapper workOrderMapper;
    @Mock
    private MesKingdeeProductionOrderSyncRecordMapper syncRecordMapper;
    @Mock
    private MesProRouteProductMapper routeProductMapper;
    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProRouteVersionMapper routeVersionMapper;
    @Mock
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Mock
    private MesProRouteUseProcessConfigMapper routeUseProcessConfigMapper;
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
    void getAdmissionDiff_shouldClassifyReadyAlreadyAdmittedMissingRouteAndFrozenRows() {
        MesProWorkOrderDO ready = buildWorkOrder(100L, "MO-READY", 10L, Boolean.FALSE,
                MesProWorkOrderStatusEnum.CONFIRMED.getStatus());
        MesProWorkOrderDO admitted = buildWorkOrder(101L, "MO-ADMITTED", 11L, Boolean.FALSE,
                MesProWorkOrderStatusEnum.CONFIRMED.getStatus());
        MesProWorkOrderDO missingRoute = buildWorkOrder(102L, "MO-MISSING-ROUTE", 12L, Boolean.FALSE,
                MesProWorkOrderStatusEnum.CONFIRMED.getStatus());
        MesProWorkOrderDO frozen = buildWorkOrder(103L, "MO-FROZEN", 13L, Boolean.TRUE,
                MesProWorkOrderStatusEnum.CONFIRMED.getStatus());

        when(workOrderMapper.selectPage(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageResult<>(List.of(ready, admitted, missingRoute, frozen), 4L));
        when(scheduleOrderMapper.selectEffectiveListByWorkOrderIds(List.of(100L, 101L, 102L, 103L)))
                .thenReturn(List.of(MesProScheduleOrderDO.builder()
                        .id(901L)
                        .workOrderId(101L)
                        .status(MesProScheduleOrderStatusEnum.PREPARE.getStatus())
                        .build()));
        when(routeProductMapper.selectByItemId(10L)).thenReturn(MesProRouteProductDO.builder()
                .routeId(201L)
                .itemId(10L)
                .build());
        when(routeMapper.selectById(201L)).thenReturn(MesProRouteDO.builder()
                .id(201L)
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build());
        when(routeVersionMapper.selectActiveByRouteId(201L)).thenReturn(MesProRouteVersionDO.builder()
                .id(301L)
                .routeId(201L)
                .active(Boolean.TRUE)
                .versionNo("V1")
                .build());
        when(routeProcessMapper.selectListByRouteId(201L)).thenReturn(List.of(MesProRouteProcessDO.builder()
                .id(401L)
                .routeId(201L)
                .processId(501L)
                .build()));
        when(routeUseProcessConfigMapper.selectListByRouteIdAndUseType(201L, MesProRouteUseTypeEnum.SCHEDULE.getType()))
                .thenReturn(List.of(MesProRouteUseProcessConfigDO.builder()
                        .routeId(201L)
                        .routeProcessId(401L)
                        .useType(MesProRouteUseTypeEnum.SCHEDULE.getType())
                        .enabled(Boolean.TRUE)
                        .build()));
        when(routeScheduleConfigMapper.selectListByRouteVersionId(301L)).thenReturn(List.of(
                MesProRouteScheduleConfigDO.builder()
                        .id(601L)
                        .routeVersionId(301L)
                        .routeProcessId(401L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("10.000000"))
                        .build()));
        when(workstationMapper.selectListByProcessIds(List.of(501L))).thenReturn(List.of());

        MesProScheduleOrderAdmissionDiffPageReqVO reqVO = new MesProScheduleOrderAdmissionDiffPageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);

        MesProScheduleOrderAdmissionDiffPageRespVO result = scheduleOrderService.getAdmissionDiff(reqVO);

        assertEquals(4L, result.getTotal());
        assertEquals(1, result.getSummary().getReadyCount());
        assertEquals(1, result.getSummary().getAlreadyAdmittedCount());
        assertEquals(2, result.getSummary().getBlockedCount());
        assertEquals("READY_TO_ADMIT", findByCode(result.getList(), "MO-READY").getAdmissionStatus());
        assertTrue(findByCode(result.getList(), "MO-READY").getSelectable());
        assertEquals("ALREADY_ADMITTED", findByCode(result.getList(), "MO-ADMITTED").getReasonCode());
        assertFalse(findByCode(result.getList(), "MO-ADMITTED").getSelectable());
        assertEquals("BLOCKED_MISSING_ROUTE", findByCode(result.getList(), "MO-MISSING-ROUTE").getReasonCode());
        assertEquals("BLOCKED_WORK_ORDER_FROZEN", findByCode(result.getList(), "MO-FROZEN").getReasonCode());
    }

    @Test
    void getAdmissionDiff_shouldFilterRowsByReasonCode() {
        MesProWorkOrderDO missingRoute = buildWorkOrder(102L, "MO-MISSING-ROUTE", 12L, Boolean.FALSE,
                MesProWorkOrderStatusEnum.CONFIRMED.getStatus());
        MesProWorkOrderDO frozen = buildWorkOrder(103L, "MO-FROZEN", 13L, Boolean.TRUE,
                MesProWorkOrderStatusEnum.CONFIRMED.getStatus());

        when(workOrderMapper.selectPage(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageResult<>(List.of(missingRoute, frozen), 2L));
        when(scheduleOrderMapper.selectEffectiveListByWorkOrderIds(List.of(102L, 103L)))
                .thenReturn(List.of());

        MesProScheduleOrderAdmissionDiffPageReqVO reqVO = new MesProScheduleOrderAdmissionDiffPageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        reqVO.setReasonCode("BLOCKED_MISSING_ROUTE");

        MesProScheduleOrderAdmissionDiffPageRespVO result = scheduleOrderService.getAdmissionDiff(reqVO);

        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getSummary().getBlockedCount());
        assertEquals("MO-MISSING-ROUTE", result.getList().get(0).getWorkOrderCode());
        assertEquals("BLOCKED_MISSING_ROUTE", result.getList().get(0).getReasonCode());
    }

    private MesProWorkOrderDO buildWorkOrder(Long id, String code, Long productId, Boolean frozen, Integer status) {
        return MesProWorkOrderDO.builder()
                .id(id)
                .code(code)
                .productId(productId)
                .quantity(new BigDecimal("100.000000"))
                .temporaryFrozen(frozen)
                .status(status)
                .build();
    }

    private MesProScheduleOrderAdmissionDiffRespVO findByCode(List<MesProScheduleOrderAdmissionDiffRespVO> rows,
                                                              String code) {
        return rows.stream()
                .filter(row -> code.equals(row.getWorkOrderCode()))
                .findFirst()
                .orElseThrow();
    }

}
