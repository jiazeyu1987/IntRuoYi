package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.test.core.util.AssertUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo.MesProSchedulerWorkbenchPolicySettingsRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProScheduleCalendarRuleDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProScheduleCalendarRuleMapper;
import cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteFlowConfigTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleCapacityModeEnum;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.pro.schedulerworkbench.MesProSchedulerWorkbenchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteServiceImplTest {

    @InjectMocks
    private MesProRouteServiceImpl routeService;

    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProRouteVersionMapper routeVersionMapper;
    @Mock
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Mock
    private MesProRouteFlowConfigMapper routeFlowConfigMapper;
    @Mock
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Mock
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Mock
    private MesProRouteProcessService routeProcessService;
    @Mock
    private MesProRouteProcessFlowService routeProcessFlowService;
    @Mock
    private MesProRouteProductService routeProductService;
    @Mock
    private MesProRouteProductBomService routeProductBomService;
    @Mock
    private MesMdItemService itemService;
    @Mock
    private MesProSchedulerWorkbenchService schedulerWorkbenchService;
    @Mock
    private MesProScheduleCalendarRuleMapper scheduleCalendarRuleMapper;

    @Test
    void updateRouteStatus_shouldEnableRouteEvenWithoutRouteProductBomConsumption() {
        Long routeId = 1001L;
        Long productId = 2001L;

        MesProRouteDO route = MesProRouteDO.builder()
                .id(routeId)
                .status(CommonStatusEnum.DISABLE.getStatus())
                .build();
        MesProRouteProcessDO process = MesProRouteProcessDO.builder()
                .id(3001L)
                .routeId(routeId)
                .keyFlag(true)
                .build();
        MesProRouteProductDO product = MesProRouteProductDO.builder()
                .id(4001L)
                .routeId(routeId)
                .itemId(productId)
                .build();
        MesMdItemDO item = MesMdItemDO.builder()
                .id(productId)
                .name("冠状动脉棘突球囊扩张导管")
                .build();

        when(routeMapper.selectById(routeId)).thenReturn(route);
        when(routeProcessService.getRouteProcessListByRouteId(routeId)).thenReturn(List.of(process));
        lenient().when(routeProductService.getRouteProductListByRouteId(routeId)).thenReturn(List.of(product));
        lenient().when(routeProductBomService.getRouteProductBomList(routeId, null, productId)).thenReturn(emptyList());
        lenient().when(itemService.validateItemExists(productId)).thenReturn(item);

        assertDoesNotThrow(() -> routeService.updateRouteStatus(routeId, CommonStatusEnum.ENABLE.getStatus()));

        verify(routeProductService, never()).getRouteProductListByRouteId(eq(routeId));
        verify(routeProductBomService, never()).getRouteProductBomList(any(), any(), any());
        verify(itemService, never()).validateItemExists(any());
        verify(routeMapper).updateById(any(MesProRouteDO.class));
    }

    @Test
    void updateRouteStatus_shouldKeepKeyProcessRequirement() {
        Long routeId = 1002L;

        MesProRouteDO route = MesProRouteDO.builder()
                .id(routeId)
                .status(CommonStatusEnum.DISABLE.getStatus())
                .build();
        MesProRouteProcessDO process = MesProRouteProcessDO.builder()
                .id(3002L)
                .routeId(routeId)
                .keyFlag(false)
                .build();

        when(routeMapper.selectById(routeId)).thenReturn(route);
        when(routeProcessService.getRouteProcessListByRouteId(routeId)).thenReturn(List.of(process));

        AssertUtils.assertServiceException(
                () -> routeService.updateRouteStatus(routeId, CommonStatusEnum.ENABLE.getStatus()),
                ErrorCodeConstants.PRO_ROUTE_ENABLE_NO_KEY_PROCESS
        );

        verify(routeMapper, never()).updateById(any(MesProRouteDO.class));
        verify(routeProductService, never()).getRouteProductListByRouteId(eq(routeId));
        verify(routeProductBomService, never()).getRouteProductBomList(any(), any(), any());
    }

    @Test
    void ensureDefaultScheduleArtifacts_shouldCreateDefaultUseConfigAndScheduleConfig() {
        Long routeId = 2001L;
        Long routeProcessId = 3001L;
        MesProRouteDO route = MesProRouteDO.builder().id(routeId).code("ROUTE-AUTO").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(routeProcessId).routeId(routeId).processId(4001L).sort(1).build();
        cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO routeVersion =
                cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO.builder()
                        .id(5001L).routeId(routeId).active(Boolean.TRUE).versionNo("V1").build();

        when(routeMapper.selectById(routeId)).thenReturn(route);
        when(routeProcessMapper.selectById(routeProcessId)).thenReturn(routeProcess);
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(routeId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()))
                .thenReturn(null);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(routeProcessId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()))
                .thenReturn(null);
        when(routeVersionMapper.selectActiveByRouteId(routeId)).thenReturn(routeVersion);
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(routeVersion.getId(), routeProcessId))
                .thenReturn(null);
        when(schedulerWorkbenchService.getPolicySettings()).thenReturn(defaultPolicySettings());
        when(scheduleCalendarRuleMapper.selectByTenantId(1L)).thenReturn(MesProScheduleCalendarRuleDO.builder()
                .id(7001L)
                .build());
        org.mockito.Mockito.doAnswer(invocation -> {
            MesProRouteFlowConfigDO data = invocation.getArgument(0);
            data.setId(6001L);
            return 1;
        }).when(routeFlowConfigMapper).insert(any(MesProRouteFlowConfigDO.class));

        TenantContextHolder.setTenantId(1L);
        try {
            routeService.ensureDefaultScheduleArtifacts(routeId, routeProcessId);
        } finally {
            TenantContextHolder.clear();
        }

        ArgumentCaptor<MesProRouteFlowConfigDO> useConfigCaptor = ArgumentCaptor.forClass(MesProRouteFlowConfigDO.class);
        verify(routeFlowConfigMapper).insert(useConfigCaptor.capture());
        MesProRouteFlowConfigDO useConfig = useConfigCaptor.getValue();
        assertEquals(routeId, useConfig.getRouteId());
        assertEquals(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType(), useConfig.getUseType());
        assertEquals("AUTO-SCHEDULE", useConfig.getConfigVersion());
        assertEquals("[AUTO_DEFAULT_SCHEDULE_USE]", useConfig.getRemark());

        ArgumentCaptor<MesProRouteFlowProcessConfigDO> processConfigCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessConfigDO.class);
        verify(routeFlowProcessConfigMapper).insert(processConfigCaptor.capture());
        MesProRouteFlowProcessConfigDO processConfig = processConfigCaptor.getValue();
        assertEquals(6001L, processConfig.getRouteFlowConfigId());
        assertEquals(routeId, processConfig.getRouteId());
        assertEquals(routeProcessId, processConfig.getRouteProcessId());
        assertEquals(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType(), processConfig.getUseType());
        assertEquals(Boolean.TRUE, processConfig.getEnabled());
        assertEquals("SEQUENTIAL", processConfig.getExecutionMode());
        assertEquals("[AUTO_DEFAULT_SCHEDULE_USE]", processConfig.getRemark());

        ArgumentCaptor<MesProRouteScheduleConfigDO> scheduleConfigCaptor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper).insert(scheduleConfigCaptor.capture());
        MesProRouteScheduleConfigDO scheduleConfig = scheduleConfigCaptor.getValue();
        assertEquals(routeVersion.getId(), scheduleConfig.getRouteVersionId());
        assertEquals(routeProcessId, scheduleConfig.getRouteProcessId());
        assertEquals(MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode(), scheduleConfig.getCapacityMode());
        assertEquals(new BigDecimal("88"), scheduleConfig.getHourlyCapacity());
        assertNull(scheduleConfig.getInfiniteDurationQuantityFactor());
        assertNull(scheduleConfig.getInfiniteDurationBaseMinutes());
        assertEquals(Boolean.TRUE, scheduleConfig.getNightShiftEnabled());
        assertEquals(7001L, scheduleConfig.getCalendarRuleId());
        assertEquals(MesProRouteServiceImpl.DEFAULT_SCHEDULE_CONFIG_VERSION, scheduleConfig.getConfigVersion());
        assertEquals("[AUTO_DEFAULT_SCHEDULE_CONFIG]", scheduleConfig.getRemark());
    }

    @Test
    void ensureDefaultScheduleArtifacts_shouldRebindProcessConfigOwnedByDifferentFlow() {
        Long routeId = 2002L;
        Long routeProcessId = 3002L;
        MesProRouteDO route = MesProRouteDO.builder().id(routeId).code("ROUTE-REBIND").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(routeProcessId).routeId(routeId).processId(4002L).sort(1).build();
        MesProRouteFlowConfigDO currentFlow = MesProRouteFlowConfigDO.builder()
                .id(6002L)
                .routeId(routeId)
                .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                .enabled(Boolean.TRUE)
                .build();
        MesProRouteFlowProcessConfigDO staleProcessConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(6102L)
                .routeFlowConfigId(9999L)
                .routeId(routeId)
                .routeProcessId(routeProcessId)
                .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                .enabled(Boolean.TRUE)
                .build();
        cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO routeVersion =
                cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO.builder()
                        .id(5002L).routeId(routeId).active(Boolean.TRUE).versionNo("V1").build();
        MesProRouteScheduleConfigDO scheduleConfig = MesProRouteScheduleConfigDO.builder()
                .id(7002L).routeVersionId(routeVersion.getId()).routeProcessId(routeProcessId).build();

        when(routeMapper.selectById(routeId)).thenReturn(route);
        when(routeProcessMapper.selectById(routeProcessId)).thenReturn(routeProcess);
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(
                routeId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(currentFlow);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(
                routeProcessId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(staleProcessConfig);
        when(routeVersionMapper.selectActiveByRouteId(routeId)).thenReturn(routeVersion);
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(
                routeVersion.getId(), routeProcessId)).thenReturn(scheduleConfig);
        when(schedulerWorkbenchService.getPolicySettings()).thenReturn(defaultPolicySettings());

        routeService.ensureDefaultScheduleArtifacts(routeId, routeProcessId);

        verify(routeFlowProcessConfigMapper).updateById(
                org.mockito.ArgumentMatchers.<MesProRouteFlowProcessConfigDO>argThat(config ->
                Long.valueOf(6102L).equals(config.getId())
                        && Long.valueOf(6002L).equals(config.getRouteFlowConfigId())
                        && routeId.equals(config.getRouteId())
                        && routeProcessId.equals(config.getRouteProcessId())
                        && MesProRouteFlowConfigTypeEnum.SCHEDULE.getType().equals(config.getUseType())));
        verify(routeFlowProcessConfigMapper, never()).insert(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    private MesProSchedulerWorkbenchPolicySettingsRespVO defaultPolicySettings() {
        MesProSchedulerWorkbenchPolicySettingsRespVO respVO = new MesProSchedulerWorkbenchPolicySettingsRespVO();
        respVO.setErpWorkOrderSyncTime("02:00");
        respVO.setNightlyReplanTime("03:00");
        respVO.setPriorityRule("PROMISE_DATE");
        respVO.setProtectReportedTasks(true);
        respVO.setProtectCompletedTasks(true);
        respVO.setProtectLockedTasks(true);
        respVO.setDefaultScheduleUseEnabled(true);
        respVO.setDefaultScheduleCapacityMode("FINITE_HOURLY");
        respVO.setDefaultFiniteHourlyCapacity(new BigDecimal("88"));
        respVO.setDefaultNightShiftEnabled(true);
        respVO.setDefaultWorkerQuantity(5);
        respVO.setDefaultWorkerSingleHourlyCapacity(new BigDecimal("30"));
        return respVO;
    }
}
