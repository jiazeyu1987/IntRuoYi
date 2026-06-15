package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPreflightReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPreflightRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesKingdeeProductionOrderSyncRecordDO;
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
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesKingdeeProductionOrderSyncRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleCapacityModeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderRouteStatusEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProScheduleOrderPreflightServiceTest {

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
    void preflight_shouldBlockMissingRouteAndWarnMissingErpSyncEvidence() {
        MesProScheduleOrderDO missingRoute = MesProScheduleOrderDO.builder()
                .id(10L)
                .code("SCH-MISSING")
                .workOrderId(100L)
                .erpWorkOrderCode("MO-MISSING")
                .productId(200L)
                .routeStatus(MesProScheduleOrderRouteStatusEnum.MISSING.getStatus())
                .autoSchedulable(Boolean.FALSE)
                .build();
        MesProScheduleOrderDO readyButNoSyncRecord = MesProScheduleOrderDO.builder()
                .id(11L)
                .code("SCH-WARN")
                .workOrderId(101L)
                .erpWorkOrderCode("MO-WARN")
                .productId(201L)
                .routeId(301L)
                .routeStatus(MesProScheduleOrderRouteStatusEnum.READY.getStatus())
                .autoSchedulable(Boolean.TRUE)
                .build();

        when(scheduleOrderMapper.selectListByIds(List.of(10L, 11L))).thenReturn(List.of(missingRoute, readyButNoSyncRecord));
        when(scheduleOrderProcessMapper.selectListByScheduleOrderIds(List.of(10L, 11L))).thenReturn(List.of(
                MesProScheduleOrderProcessDO.builder()
                        .scheduleOrderId(11L)
                        .processId(401L)
                        .enabled(Boolean.TRUE)
                        .capacityMode(MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode())
                        .hourlyCapacityTotal(new BigDecimal("12.000000"))
                        .nightShiftEnabled(Boolean.FALSE)
                        .build()
        ));
        when(syncRecordMapper.selectByWorkOrderId(100L)).thenReturn(MesKingdeeProductionOrderSyncRecordDO.builder()
                .id(900L)
                .workOrderId(100L)
                .build());
        when(syncRecordMapper.selectByWorkOrderId(101L)).thenReturn(null);

        MesProScheduleOrderPreflightReqVO reqVO = new MesProScheduleOrderPreflightReqVO();
        reqVO.setScopeType("SELECTED");
        reqVO.setScheduleOrderIds(List.of(10L, 11L));

        MesProScheduleOrderPreflightRespVO result = scheduleOrderService.preflight(reqVO);

        assertEquals("BLOCKED", result.getResult());
        assertEquals(0, result.getSummary().getPassCount());
        assertEquals(1, result.getSummary().getWarnCount());
        assertEquals(1, result.getSummary().getBlockedCount());
        assertTrue(result.getIssues().stream()
                .anyMatch(issue -> "BLOCKED_MISSING_ROUTE".equals(issue.getReasonCode())
                        && "维护路线".equals(issue.getAction().getActionLabel())
                        && "MesProScheduleRoute".equals(issue.getAction().getTargetRouteName())));
        assertTrue(result.getIssues().stream()
                .anyMatch(issue -> "WARN_ERP_SYNC_RECORD_MISSING".equals(issue.getReasonCode())
                        && "WARN".equals(issue.getSeverity())));
    }

}
