package cn.iocoder.yudao.module.mes;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteResourceCapacityPreviewRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdProductionLineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationMachineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationWorkerDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProScheduleCalendarRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProScheduleCalendarRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.service.dv.machinery.MesDvMachineryProcessService;
import cn.iocoder.yudao.module.mes.service.dv.machinery.MesDvMachineryService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdProductionLineService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationMachineService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationWorkerService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteCandidateConfigService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteVersionLifecycleServiceImpl;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteScheduleConfigServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_CAPACITY_MODE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_CALENDAR_RULE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_CONFIG_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_INFINITE_DURATION_FORMULA_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_MANUAL_CAPACITY_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_SHIFT_HOURS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_STALE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteScheduleConfigServiceTest {

    @InjectMocks
    private MesProRouteScheduleConfigServiceImpl service;

    @Mock
    private MesProRouteVersionMapper routeVersionMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProRouteProcessService routeProcessService;
    @Mock
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Mock
    private MesProScheduleCalendarRuleMapper scheduleCalendarRuleMapper;
    @Mock
    private MesMdWorkstationService workstationService;
    @Mock
    private MesMdWorkstationMachineService workstationMachineService;
    @Mock
    private MesMdWorkstationWorkerService workstationWorkerService;
    @Mock
    private MesDvMachineryService machineryService;
    @Mock
    private MesDvMachineryProcessService machineryProcessService;
    @Mock
    private MesMdProductionLineService productionLineService;
    @Mock
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Mock
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Mock
    private MesProRouteCandidateConfigService routeCandidateConfigService;

    @BeforeEach
    void stubCurrentRouteProcessIdentity() {
        lenient().when(routeProcessService.resolveCurrentRouteProcess(
                        anyLong(), nullable(Long.class), nullable(Long.class)))
                .thenAnswer(invocation -> MesProRouteProcessDO.builder()
                        .id(invocation.getArgument(0))
                        .routeId(invocation.getArgument(1))
                        .processId(invocation.getArgument(2))
                        .build());
        lenient().when(routeVersionMapper.selectActiveByRouteId(10L)).thenReturn(version());
    }

    @Test
    void getConfigListByRouteVersionId_shouldNormalizeHistoricalRouteProcessId() {
        MesProRouteScheduleConfigDO historicalConfig = MesProRouteScheduleConfigDO.builder()
                .id(700L)
                .routeVersionId(100L)
                .routeProcessId(199L)
                .build();
        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeScheduleConfigMapper.selectListByRouteVersionId(100L))
                .thenReturn(List.of(historicalConfig));
        when(routeProcessService.resolveCurrentRouteProcess(199L, 10L, null))
                .thenReturn(process());

        List<MesProRouteScheduleConfigDO> result = service.getConfigListByRouteVersionId(100L);

        assertEquals(1, result.size());
        assertEquals(200L, result.get(0).getRouteProcessId());
    }

    @Test
    void saveConfig_shouldUpdateHistoricalRouteProcessConfigInsteadOfRejectingIt() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(new BigDecimal("12"));
        MesProRouteScheduleConfigDO historicalConfig = MesProRouteScheduleConfigDO.builder()
                .id(700L)
                .routeVersionId(100L)
                .routeProcessId(199L)
                .capacityMode("FINITE_HOURLY")
                .hourlyCapacity(new BigDecimal("10"))
                .build();
        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L))
                .thenReturn(null);
        when(routeScheduleConfigMapper.selectListByRouteVersionId(100L))
                .thenReturn(List.of(historicalConfig));
        when(routeProcessService.resolveCurrentRouteProcess(199L, 10L, null))
                .thenReturn(process());

        Long result = service.saveConfig(reqVO);

        assertEquals(700L, result);
        ArgumentCaptor<MesProRouteScheduleConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper).updateById(captor.capture());
        assertEquals(700L, captor.getValue().getId());
        assertEquals(200L, captor.getValue().getRouteProcessId());
    }

    @Test
    void saveConfig_shouldWriteDraftCandidateScheduleSnapshotWithoutUpdatingActiveConfig() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setRouteVersionId(1002L);
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(new BigDecimal("12"));
        MesProRouteVersionDO candidate = MesProRouteVersionDO.builder()
                .id(1002L)
                .routeId(10L)
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .build();
        when(routeVersionMapper.selectById(1002L)).thenReturn(candidate);
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());

        Long result = service.saveConfig(reqVO);

        assertEquals(1002L, result);
        verify(routeCandidateConfigService).saveConfigSnapshot(eq(1002L), eq("scheduleConfigs"),
                argThat(snapshot -> snapshot.toString().contains("200")));
        verify(routeScheduleConfigMapper, never()).updateById(any(MesProRouteScheduleConfigDO.class));
        verify(scheduleOrderProcessMapper, never()).updateById(any(MesProScheduleOrderProcessDO.class));
    }

    @Test
    void saveConfig_shouldRejectDraftLegacyFiniteHourlyModeAfterCapacityModeUnification() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setRouteVersionId(1002L);
        reqVO.setCapacityMode("FINITE_HOURLY");
        reqVO.setHourlyCapacity(new BigDecimal("12"));
        MesProRouteVersionDO candidate = MesProRouteVersionDO.builder()
                .id(1002L)
                .routeId(10L)
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .build();
        when(routeVersionMapper.selectById(1002L)).thenReturn(candidate);
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));

        assertEquals(PRO_ROUTE_SCHEDULE_CAPACITY_MODE_INVALID.getCode(), ex.getCode());
        verify(routeCandidateConfigService, never()).saveConfigSnapshot(anyLong(), anyString(), any());
        verify(routeScheduleConfigMapper, never()).updateById(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void saveConfig_shouldRejectStaleRouteVersion() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setRouteVersionId(99L);
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(new BigDecimal("12"));
        when(routeVersionMapper.selectById(99L)).thenReturn(
                MesProRouteVersionDO.builder().id(99L).routeId(10L).active(Boolean.FALSE).build());
        when(routeVersionMapper.selectActiveByRouteId(10L)).thenReturn(version());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));

        assertEquals(PRO_ROUTE_VERSION_STALE.getCode(), ex.getCode());
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
        verify(routeScheduleConfigMapper, never()).updateById(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void saveConfig_shouldRejectFiniteCapacityWhenHourlyCapacityIsNotPositive() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(BigDecimal.ZERO);

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));

        assertEquals(PRO_ROUTE_SCHEDULE_MANUAL_CAPACITY_REQUIRED.getCode(), ex.getCode());
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void saveConfig_shouldRejectLegacyFiniteHourlyModeAfterCapacityModeUnification() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("FINITE_HOURLY");
        reqVO.setHourlyCapacity(new BigDecimal("12"));

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));

        assertEquals(PRO_ROUTE_SCHEDULE_CAPACITY_MODE_INVALID.getCode(), ex.getCode());
        verify(routeScheduleConfigMapper, never()).updateById(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void saveConfig_shouldRejectMissingNightShiftFlag() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(new BigDecimal("12"));
        reqVO.setNightShiftEnabled(null);

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));

        assertEquals(1_040_271_043, ex.getCode());
        verify(routeScheduleConfigMapper, never()).updateById(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void getResourcePreview_shouldReturnMachineCapacityBlockerWhenMachineryProcessCapacityMissing() {
        when(routeProcessService.getRouteProcess(200L)).thenReturn(process());
        when(workstationService.getWorkstationListByProcessIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(MesMdWorkstationDO.builder()
                        .id(800L)
                        .code("WS-01")
                        .name("焊接工作站")
                        .processId(300L)
                        .productionLineId(600L)
                        .shiftHours(new BigDecimal("10.5"))
                        .build()));
        when(productionLineService.getProductionLineMap(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Map.of(600L, MesMdProductionLineDO.builder()
                        .id(600L)
                        .name("一号产线")
                        .build()));
        when(workstationMachineService.getWorkstationMachineListByWorkstationIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(MesMdWorkstationMachineDO.builder()
                        .id(900L)
                        .workstationId(800L)
                        .machineryId(901L)
                        .quantity(2)
                        .build()));
        when(workstationWorkerService.getWorkstationWorkerListByWorkstationIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of());
        when(machineryService.getMachineryMap(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Map.of(901L, MesDvMachineryDO.builder()
                        .id(901L)
                        .code("EQ-01")
                        .name("焊接机")
                        .build()));
        when(machineryProcessService.getMachineryProcessListByMachineryIdsAndProcessIds(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of());

        MesProRouteResourceCapacityPreviewRespVO preview = service.getResourcePreview(200L);

        assertEquals(200L, preview.getRouteProcessId());
        assertEquals(300L, preview.getProcessId());
        assertEquals("MACHINE", preview.getCapacitySource());
        assertEquals(BigDecimal.ZERO, preview.getResourceCapacityHourly());
        assertEquals(1, preview.getWorkstationRows().size());
        assertEquals("一号产线", preview.getWorkstationRows().get(0).getProductionLineName());
        assertEquals(1, preview.getBlockingIssues().size());
        assertEquals("BLOCKED_NO_MACHINERY_PROCESS_CAPACITY", preview.getBlockingIssues().get(0).getCode());
        assertEquals(901L, preview.getBlockingIssues().get(0).getMachineryId());
    }

    @Test
    void getResourcePreview_shouldUseManualWorkerCapacityWhenNoMachineBindingsExist() {
        when(routeProcessService.getRouteProcess(200L)).thenReturn(process());
        when(workstationService.getWorkstationListByProcessIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(MesMdWorkstationDO.builder()
                        .id(800L)
                        .code("WS-02")
                        .name("人工工作站")
                        .processId(300L)
                        .productionLineId(600L)
                        .singleStandardHourlyCapacity(new BigDecimal("4"))
                        .shiftHours(new BigDecimal("10.5"))
                        .build()));
        when(productionLineService.getProductionLineMap(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Map.of(600L, MesMdProductionLineDO.builder()
                        .id(600L)
                        .name("一号产线")
                        .build()));
        when(workstationMachineService.getWorkstationMachineListByWorkstationIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of());
        when(workstationWorkerService.getWorkstationWorkerListByWorkstationIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(MesMdWorkstationWorkerDO.builder()
                        .id(910L)
                        .workstationId(800L)
                        .quantity(null)
                        .build()));
        when(machineryService.getMachineryMap(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Map.of());
        when(machineryProcessService.getMachineryProcessListByMachineryIdsAndProcessIds(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of());

        MesProRouteResourceCapacityPreviewRespVO preview = service.getResourcePreview(200L);

        assertEquals("WORKER", preview.getCapacitySource());
        assertEquals(0, preview.getResourceCapacityHourly().compareTo(new BigDecimal("4")));
        assertEquals(0, preview.getBlockingIssues().size());
        assertEquals(0, preview.getWorkstationRows().get(0).getWorkerQuantity());
    }

    @Test
    void saveConfig_shouldAcceptManualOverrideAndKeepHourlyCapacityAsExplicitOverride() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(new BigDecimal("12"));
        reqVO.setNightShiftEnabled(Boolean.FALSE);
        reqVO.setInfiniteDurationQuantityFactor(new BigDecimal("2"));
        reqVO.setInfiniteDurationBaseMinutes(new BigDecimal("8"));

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L)).thenReturn(
                MesProRouteScheduleConfigDO.builder()
                        .id(701L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("MANUAL_OVERRIDE")
                        .hourlyCapacity(new BigDecimal("10"))
                        .build());

        service.saveConfig(reqVO);

        ArgumentCaptor<MesProRouteScheduleConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper).updateById(captor.capture());
        MesProRouteScheduleConfigDO saved = captor.getValue();
        assertEquals("MANUAL_OVERRIDE", saved.getCapacityMode());
        assertEquals(new BigDecimal("12"), saved.getHourlyCapacity());
        assertNull(saved.getInfiniteDurationQuantityFactor());
        assertNull(saved.getInfiniteDurationBaseMinutes());
    }

    @Test
    void getConfigRespListByRouteVersionId_shouldExposeShiftCapacityForManualOverrideConfig() {
        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeScheduleConfigMapper.selectListByRouteVersionId(100L)).thenReturn(List.of(
                MesProRouteScheduleConfigDO.builder()
                        .id(700L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("MANUAL_OVERRIDE")
                        .hourlyCapacity(new BigDecimal("47.619048"))
                        .build()
        ));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(process()));
        when(workstationService.getWorkstationListByProcessIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(MesMdWorkstationDO.builder()
                        .id(800L)
                        .processId(300L)
                        .shiftHours(new BigDecimal("10.5"))
                        .build()));

        List<MesProRouteScheduleConfigRespVO> rows = service.getConfigRespListByRouteVersionId(100L);

        assertEquals(1, rows.size());
        assertEquals(0, rows.get(0).getShiftHours().compareTo(new BigDecimal("10.5")));
        assertEquals(0, rows.get(0).getStandardShiftCapacity().compareTo(new BigDecimal("500.0000040")));
    }

    @Test
    void saveConfig_shouldRejectInfiniteFormulaWhenFactorOrBaseIsInvalid() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("INFINITE_FORMULA");
        reqVO.setInfiniteDurationQuantityFactor(new BigDecimal("-1"));
        reqVO.setInfiniteDurationBaseMinutes(new BigDecimal("5"));

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));

        assertEquals(PRO_ROUTE_SCHEDULE_INFINITE_DURATION_FORMULA_REQUIRED.getCode(), ex.getCode());
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void saveConfig_shouldUpdateInfiniteFormulaAndNightShiftRequirementWithoutItemDimension() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setId(108L);
        reqVO.setItemId(9001L);
        reqVO.setCapacityMode("INFINITE_FORMULA");
        reqVO.setInfiniteDurationQuantityFactor(new BigDecimal("2.5"));
        reqVO.setInfiniteDurationBaseMinutes(new BigDecimal("8"));
        reqVO.setNightShiftEnabled(Boolean.TRUE);

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L)).thenReturn(
                MesProRouteScheduleConfigDO.builder()
                        .id(700L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("10"))
                        .build());
        when(scheduleCalendarRuleMapper.selectByTenantId(1L)).thenReturn(MesProScheduleCalendarRuleDO.builder()
                .id(900L)
                .build());

        TenantContextHolder.setTenantId(1L);
        try {
            service.saveConfig(reqVO);
        } finally {
            TenantContextHolder.clear();
        }

        ArgumentCaptor<MesProRouteScheduleConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper).updateById(captor.capture());
        MesProRouteScheduleConfigDO saved = captor.getValue();
        assertNull(saved.getItemId());
        assertEquals("INFINITE_FORMULA", saved.getCapacityMode());
        assertEquals(new BigDecimal("2.5"), saved.getInfiniteDurationQuantityFactor());
        assertEquals(new BigDecimal("8"), saved.getInfiniteDurationBaseMinutes());
        assertEquals(Boolean.TRUE, saved.getNightShiftEnabled());
        assertEquals(900L, saved.getCalendarRuleId());
        assertEquals("DAY_AND_NIGHT", saved.getRemark());
        assertEquals(700L, saved.getId());
    }

    @Test
    void saveConfig_shouldUpdateSameRouteProcessConfigAcrossDifferentItems() {
        MesProRouteScheduleConfigSaveReqVO firstReq = baseReq();
        firstReq.setItemId(9001L);
        firstReq.setCapacityMode("MANUAL_OVERRIDE");
        firstReq.setHourlyCapacity(new BigDecimal("12"));
        MesProRouteScheduleConfigSaveReqVO secondReq = baseReq();
        secondReq.setItemId(9002L);
        secondReq.setCapacityMode("MANUAL_OVERRIDE");
        secondReq.setHourlyCapacity(new BigDecimal("25"));
        MesProRouteScheduleConfigDO existing = MesProRouteScheduleConfigDO.builder()
                .id(701L)
                .routeVersionId(100L)
                .routeProcessId(200L)
                .capacityMode("FINITE_HOURLY")
                .hourlyCapacity(new BigDecimal("12"))
                .build();

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L))
                .thenReturn(existing);

        service.saveConfig(firstReq);
        service.saveConfig(secondReq);

        ArgumentCaptor<MesProRouteScheduleConfigDO> updateCaptor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper, times(2)).updateById(updateCaptor.capture());
        assertEquals(701L, updateCaptor.getAllValues().get(0).getId());
        assertNull(updateCaptor.getAllValues().get(0).getItemId());
        assertEquals(0, updateCaptor.getAllValues().get(0).getHourlyCapacity().compareTo(new BigDecimal("12")));
        assertEquals(701L, updateCaptor.getAllValues().get(1).getId());
        assertNull(updateCaptor.getAllValues().get(1).getItemId());
        assertEquals(0, updateCaptor.getAllValues().get(1).getHourlyCapacity().compareTo(new BigDecimal("25")));
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void saveConfig_shouldSynchronizeOnlyMatchingActiveWipSnapshots() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(new BigDecimal("12"));
        reqVO.setNightShiftEnabled(Boolean.FALSE);
        MesProRouteScheduleConfigDO existing = MesProRouteScheduleConfigDO.builder()
                .id(701L)
                .routeVersionId(100L)
                .routeProcessId(200L)
                .capacityMode("FINITE_HOURLY")
                .hourlyCapacity(new BigDecimal("10"))
                .nightShiftEnabled(Boolean.TRUE)
                .calendarRuleId(900L)
                .build();
        MesProScheduleOrderDO targetOrder = MesProScheduleOrderDO.builder()
                .id(801L)
                .routeVersionId(100L)
                .manualFinished(Boolean.FALSE)
                .build();
        MesProScheduleOrderDO otherVersionOrder = MesProScheduleOrderDO.builder()
                .id(802L)
                .routeVersionId(101L)
                .manualFinished(Boolean.FALSE)
                .build();
        MesProScheduleOrderProcessDO targetProcess = MesProScheduleOrderProcessDO.builder()
                .id(901L)
                .scheduleOrderId(801L)
                .routeVersionId(100L)
                .routeProcessId(200L)
                .enabled(Boolean.TRUE)
                .progressPercent(new BigDecimal("20"))
                .shiftHours(new BigDecimal("10"))
                .build();
        MesProScheduleOrderProcessDO otherVersionProcess = MesProScheduleOrderProcessDO.builder()
                .id(902L)
                .scheduleOrderId(802L)
                .routeVersionId(101L)
                .routeProcessId(200L)
                .enabled(Boolean.TRUE)
                .progressPercent(new BigDecimal("20"))
                .shiftHours(new BigDecimal("10"))
                .build();

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L))
                .thenReturn(existing);
        when(scheduleOrderMapper.selectListForProcessWip()).thenReturn(List.of(targetOrder, otherVersionOrder));
        when(scheduleOrderProcessMapper.selectListByScheduleOrderIds(Set.of(801L)))
                .thenReturn(List.of(targetProcess));

        service.saveConfig(reqVO);

        ArgumentCaptor<MesProScheduleOrderProcessDO> captor =
                ArgumentCaptor.forClass(MesProScheduleOrderProcessDO.class);
        verify(scheduleOrderProcessMapper).updateById(captor.capture());
        assertEquals(901L, captor.getValue().getId());
        assertEquals(701L, captor.getValue().getRouteScheduleConfigId());
        assertEquals(new BigDecimal("12"), captor.getValue().getHourlyCapacityTotal());
        assertEquals(new BigDecimal("120"), captor.getValue().getShiftCapacityTotal());
        assertEquals(Boolean.FALSE, captor.getValue().getNightShiftEnabled());
        assertNull(captor.getValue().getCalendarRuleId());
    }

    @Test
    void saveConfig_shouldSynchronizeResourceCalculatedWipSnapshotFromCurrentResourcePreview() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("RESOURCE_CALCULATED");
        reqVO.setHourlyCapacity(new BigDecimal("99"));
        MesProRouteScheduleConfigDO existing = MesProRouteScheduleConfigDO.builder()
                .id(701L)
                .routeVersionId(100L)
                .routeProcessId(200L)
                .capacityMode("MANUAL_OVERRIDE")
                .hourlyCapacity(new BigDecimal("10"))
                .nightShiftEnabled(Boolean.FALSE)
                .build();
        MesProScheduleOrderDO targetOrder = MesProScheduleOrderDO.builder()
                .id(801L)
                .routeVersionId(100L)
                .manualFinished(Boolean.FALSE)
                .build();
        MesProScheduleOrderProcessDO targetProcess = MesProScheduleOrderProcessDO.builder()
                .id(901L)
                .scheduleOrderId(801L)
                .routeVersionId(100L)
                .routeProcessId(200L)
                .processId(300L)
                .enabled(Boolean.TRUE)
                .progressPercent(new BigDecimal("20"))
                .shiftHours(new BigDecimal("10"))
                .build();

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, 300L)).thenReturn(process());
        when(routeProcessService.getRouteProcess(200L)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L))
                .thenReturn(existing);
        when(scheduleOrderMapper.selectListForProcessWip()).thenReturn(List.of(targetOrder));
        when(scheduleOrderProcessMapper.selectListByScheduleOrderIds(Set.of(801L)))
                .thenReturn(List.of(targetProcess));
        when(workstationService.getWorkstationListByProcessIds(Set.of(300L))).thenReturn(List.of(
                MesMdWorkstationDO.builder()
                        .id(910L)
                        .processId(300L)
                        .code("WS-01")
                        .name("工位 01")
                        .productionLineId(920L)
                        .singleStandardHourlyCapacity(new BigDecimal("4"))
                        .shiftHours(new BigDecimal("10"))
                        .build()));
        when(workstationMachineService.getWorkstationMachineListByWorkstationIds(List.of(910L)))
                .thenReturn(List.of());
        when(workstationWorkerService.getWorkstationWorkerListByWorkstationIds(List.of(910L))).thenReturn(List.of(
                MesMdWorkstationWorkerDO.builder()
                        .id(911L)
                        .workstationId(910L)
                        .quantity(3)
                        .build()));
        when(productionLineService.getProductionLineMap(Set.of(920L))).thenReturn(Map.of(
                920L, MesMdProductionLineDO.builder().id(920L).name("一号产线").build()));
        when(machineryService.getMachineryMap(Set.of())).thenReturn(Map.of());
        when(machineryProcessService.getMachineryProcessListByMachineryIdsAndProcessIds(Set.of(), Set.of(300L)))
                .thenReturn(List.of());

        service.saveConfig(reqVO);

        ArgumentCaptor<MesProScheduleOrderProcessDO> captor =
                ArgumentCaptor.forClass(MesProScheduleOrderProcessDO.class);
        verify(scheduleOrderProcessMapper).updateById(captor.capture());
        assertEquals(901L, captor.getValue().getId());
        assertEquals("RESOURCE_CALCULATED", captor.getValue().getCapacityMode());
        assertEquals("WORKER", captor.getValue().getCapacitySource());
        assertEquals(new BigDecimal("4"), captor.getValue().getHourlyCapacityTotal());
        assertEquals(new BigDecimal("40"), captor.getValue().getShiftCapacityTotal());
        assertNotNull(captor.getValue().getResourceSnapshotJson());
        assertTrue(captor.getValue().getResourceSnapshotJson().contains("RESOURCE_CALCULATED"));
        assertTrue(captor.getValue().getResourceSnapshotJson().contains("\"hourlyCapacityTotal\":4"));
    }

    @Test
    void saveConfig_shouldIgnoreItemThatDoesNotBelongToRoute() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setItemId(9999L);
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(new BigDecimal("12"));

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L)).thenReturn(
                MesProRouteScheduleConfigDO.builder()
                        .id(701L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("10"))
                        .build());

        service.saveConfig(reqVO);

        ArgumentCaptor<MesProRouteScheduleConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper).updateById(captor.capture());
        assertNull(captor.getValue().getItemId());
    }

    @Test
    void saveConfig_shouldRejectMissingCanonicalConfig() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(new BigDecimal("12"));

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));

        assertEquals(PRO_ROUTE_SCHEDULE_CONFIG_REQUIRED.getCode(), ex.getCode());
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void saveConfig_shouldReturnBusinessErrorWhenNightShiftCalendarRuleIsMissing() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("MANUAL_OVERRIDE");
        reqVO.setHourlyCapacity(new BigDecimal("12"));
        reqVO.setNightShiftEnabled(Boolean.TRUE);

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessService.resolveCurrentRouteProcess(200L, 10L, null)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L)).thenReturn(
                MesProRouteScheduleConfigDO.builder()
                        .id(700L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("10"))
                        .build());
        when(scheduleCalendarRuleMapper.selectByTenantId(1L)).thenReturn(null);

        TenantContextHolder.setTenantId(1L);
        ServiceException ex;
        try {
            ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));
        } finally {
            TenantContextHolder.clear();
        }

        assertEquals(PRO_ROUTE_SCHEDULE_CALENDAR_RULE_REQUIRED.getCode(), ex.getCode());
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void getConfigRespListByRouteVersionId_shouldExposeShiftHoursAndStandardShiftCapacityForFiniteConfig() {
        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeScheduleConfigMapper.selectListByRouteVersionId(100L)).thenReturn(List.of(
                MesProRouteScheduleConfigDO.builder()
                        .id(700L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("47.619048"))
                        .build()
        ));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(process()));
        when(workstationService.getWorkstationListByProcessIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(MesMdWorkstationDO.builder()
                        .id(800L)
                        .processId(300L)
                        .shiftHours(new BigDecimal("10.5"))
                        .build()));

        List<MesProRouteScheduleConfigRespVO> rows = service.getConfigRespListByRouteVersionId(100L);

        assertEquals(1, rows.size());
        assertEquals(0, rows.get(0).getShiftHours().compareTo(new BigDecimal("10.5")));
        assertEquals(0, rows.get(0).getStandardShiftCapacity().compareTo(new BigDecimal("500.0000040")));
    }

    @Test
    void routeScheduleConfigResponse_shouldNotExposeProductDimensionFields() {
        Set<String> fieldNames = Arrays.stream(MesProRouteScheduleConfigRespVO.class.getDeclaredFields())
                .map(java.lang.reflect.Field::getName)
                .collect(Collectors.toSet());

        assertFalse(fieldNames.contains("itemId"));
        assertFalse(fieldNames.contains("itemCode"));
        assertFalse(fieldNames.contains("itemName"));
        assertFalse(fieldNames.contains("itemSpecification"));
    }

    @Test
    void routeScheduleConfigResponseJson_shouldNotSerializeProductDimensionFields() {
        MesProRouteScheduleConfigRespVO row = new MesProRouteScheduleConfigRespVO();
        row.setId(700L);
        row.setRouteVersionId(100L);
        row.setRouteProcessId(200L);
        row.setCapacityMode("FINITE_HOURLY");
        row.setHourlyCapacity(new BigDecimal("47.619048"));

        JsonNode json = new ObjectMapper().valueToTree(row);

        assertEquals(200L, json.path("routeProcessId").asLong());
        assertFalse(json.has("itemId"));
        assertFalse(json.has("itemCode"));
        assertFalse(json.has("itemName"));
        assertFalse(json.has("itemSpecification"));
    }

    @Test
    void getConfigRespListByRouteVersionId_shouldUseDefaultShiftHoursWhenMissing() {
        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeScheduleConfigMapper.selectListByRouteVersionId(100L)).thenReturn(List.of(
                MesProRouteScheduleConfigDO.builder()
                        .id(700L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("47.619048"))
                        .build()
        ));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(process()));
        when(workstationService.getWorkstationListByProcessIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of());

        List<MesProRouteScheduleConfigRespVO> rows = service.getConfigRespListByRouteVersionId(100L);

        assertEquals(1, rows.size());
        assertEquals(0, rows.get(0).getShiftHours().compareTo(new BigDecimal("10.5")));
        assertEquals(0, rows.get(0).getStandardShiftCapacity().compareTo(new BigDecimal("500.0000040")));
    }

    @Test
    void getConfigRespListByRouteVersionId_shouldReturnBusinessErrorWhenWorkstationShiftHoursConflict() {
        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeScheduleConfigMapper.selectListByRouteVersionId(100L)).thenReturn(List.of(
                MesProRouteScheduleConfigDO.builder()
                        .id(700L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("47.619048"))
                        .build()
        ));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(process()));
        when(workstationService.getWorkstationListByProcessIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(
                        MesMdWorkstationDO.builder()
                                .id(800L)
                                .processId(300L)
                                .shiftHours(new BigDecimal("10.5"))
                                .build(),
                        MesMdWorkstationDO.builder()
                                .id(801L)
                                .processId(300L)
                                .shiftHours(new BigDecimal("8"))
                                .build()));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.getConfigRespListByRouteVersionId(100L));

        assertEquals(PRO_ROUTE_SCHEDULE_SHIFT_HOURS_REQUIRED.getCode(), ex.getCode());
    }

    private MesProRouteScheduleConfigSaveReqVO baseReq() {
        MesProRouteScheduleConfigSaveReqVO reqVO = new MesProRouteScheduleConfigSaveReqVO();
        reqVO.setRouteVersionId(100L);
        reqVO.setRouteProcessId(200L);
        reqVO.setConfigVersion("CFG-1");
        reqVO.setNightShiftEnabled(Boolean.FALSE);
        return reqVO;
    }

    private MesProRouteVersionDO version() {
        return MesProRouteVersionDO.builder().id(100L).routeId(10L).active(Boolean.TRUE).build();
    }

    private MesProRouteProcessDO process() {
        return MesProRouteProcessDO.builder().id(200L).routeId(10L).processId(300L).build();
    }
}
