package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.test.core.util.AssertUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.MesProRouteSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo.MesProSchedulerWorkbenchPolicySettingsRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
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
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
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

    @BeforeEach
    void stubCurrentRouteProcessIdentity() {
        lenient().when(routeProcessService.resolveCurrentRouteProcess(
                        anyLong(), nullable(Long.class), nullable(Long.class)))
                .thenAnswer(invocation -> MesProRouteProcessDO.builder()
                        .id(invocation.getArgument(0))
                        .routeId(invocation.getArgument(1))
                        .processId(invocation.getArgument(2))
                        .build());
    }

    @Test
    void createRoute_shouldRejectDuplicateNameAndSkipCreate() {
        MesProRouteSaveReqVO reqVO = new MesProRouteSaveReqVO();
        reqVO.setCode("ROUTE-DUP-NAME");
        reqVO.setName("重复工艺路线");

        when(routeMapper.selectByCode(reqVO.getCode())).thenReturn(null);
        when(routeMapper.selectByName(reqVO.getName())).thenReturn(MesProRouteDO.builder()
                .id(9001L)
                .code("ROUTE-EXISTING")
                .name(reqVO.getName())
                .build());

        AssertUtils.assertServiceException(
                () -> routeService.createRoute(reqVO),
                ErrorCodeConstants.PRO_ROUTE_NAME_DUPLICATE
        );

        verify(routeMapper, never()).insert(any(MesProRouteDO.class));
        verify(routeVersionMapper, never()).insert(any(cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO.class));
    }

    @Test
    void updateRoute_shouldRejectDuplicateNameAndSkipUpdate() {
        MesProRouteSaveReqVO reqVO = new MesProRouteSaveReqVO();
        reqVO.setId(9002L);
        reqVO.setCode("ROUTE-UPDATE");
        reqVO.setName("重复工艺路线");

        when(routeMapper.selectById(reqVO.getId())).thenReturn(MesProRouteDO.builder()
                .id(reqVO.getId())
                .code(reqVO.getCode())
                .name("原工艺路线")
                .build());
        when(routeMapper.selectByName(reqVO.getName())).thenReturn(MesProRouteDO.builder()
                .id(9003L)
                .code("ROUTE-EXISTING")
                .name(reqVO.getName())
                .build());

        AssertUtils.assertServiceException(
                () -> routeService.updateRoute(reqVO),
                ErrorCodeConstants.PRO_ROUTE_NAME_DUPLICATE
        );

        verify(routeMapper).updateById(any(MesProRouteDO.class));
        verify(routeVersionMapper, never()).insert(any(cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO.class));
    }

    @Test
    void updateRoute_shouldCreateDraftCandidateVersionWithoutInactivatingActiveVersion() {
        MesProRouteSaveReqVO reqVO = new MesProRouteSaveReqVO();
        reqVO.setId(9101L);
        reqVO.setCode("ROUTE-CANDIDATE");
        reqVO.setName("候选路线");
        reqVO.setDescription("候选变更");

        MesProRouteDO oldRoute = MesProRouteDO.builder()
                .id(reqVO.getId())
                .code(reqVO.getCode())
                .name("原路线")
                .description("原说明")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        MesProRouteVersionDO activeVersion = MesProRouteVersionDO.builder()
                .id(9201L)
                .routeId(reqVO.getId())
                .versionNo("V1")
                .active(Boolean.TRUE)
                .lifecycleStatus("ACTIVE")
                .build();

        when(routeMapper.selectById(reqVO.getId())).thenReturn(oldRoute);
        when(routeMapper.selectByCode(reqVO.getCode())).thenReturn(oldRoute);
        when(routeMapper.selectByName(reqVO.getName())).thenReturn(null);
        when(routeVersionMapper.selectActiveByRouteId(reqVO.getId())).thenReturn(activeVersion);
        when(routeVersionMapper.selectMaxVersionNoByRouteId(reqVO.getId())).thenReturn("V1");

        routeService.updateRoute(reqVO);

        verify(routeMapper, never()).updateById(any(MesProRouteDO.class));
        verify(routeVersionMapper, never()).updateById(any(MesProRouteVersionDO.class));
        ArgumentCaptor<MesProRouteVersionDO> versionCaptor = ArgumentCaptor.forClass(MesProRouteVersionDO.class);
        verify(routeVersionMapper).insert(versionCaptor.capture());
        MesProRouteVersionDO candidate = versionCaptor.getValue();
        assertEquals(reqVO.getId(), candidate.getRouteId());
        assertEquals("V2", candidate.getVersionNo());
        assertEquals(Boolean.FALSE, candidate.getActive());
        assertEquals("DRAFT", candidate.getLifecycleStatus());
        assertEquals(activeVersion.getId(), candidate.getSourceRouteVersionId());
        JSONObject snapshot = JSON.parseObject(candidate.getRouteSnapshotJson());
        assertEquals(reqVO.getId(), snapshot.getLong("routeId"));
        assertEquals(reqVO.getCode(), snapshot.getString("routeCode"));
        assertEquals(reqVO.getName(), snapshot.getString("routeName"));
    }

    @Test
    void copyRoute_shouldRejectDuplicateNameAndSkipCreate() {
        Long sourceRouteId = 9004L;
        String targetCode = "ROUTE-COPY";
        String targetName = "重复工艺路线";

        when(routeMapper.selectById(sourceRouteId)).thenReturn(MesProRouteDO.builder()
                .id(sourceRouteId)
                .code("ROUTE-SOURCE")
                .name("源工艺路线")
                .build());
        when(routeMapper.selectByName(targetName)).thenReturn(MesProRouteDO.builder()
                .id(9005L)
                .code("ROUTE-EXISTING")
                .name(targetName)
                .build());

        AssertUtils.assertServiceException(
                () -> routeService.copyRoute(sourceRouteId, targetCode, targetName),
                ErrorCodeConstants.PRO_ROUTE_NAME_DUPLICATE
        );

        verify(routeMapper, never()).insert(any(MesProRouteDO.class));
        verify(routeVersionMapper, never()).insert(any(cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO.class));
    }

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
        when(routeProcessService.resolveCurrentRouteProcess(routeProcessId, routeId, null)).thenReturn(routeProcess);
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
        when(routeProcessService.resolveCurrentRouteProcess(routeProcessId, routeId, null)).thenReturn(routeProcess);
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

    @Test
    void ensureDefaultScheduleArtifacts_shouldNormalizeHistoricalProcessConfigs() {
        Long routeId = 2003L;
        Long routeProcessId = 3003L;
        Long historicalRouteProcessId = 2999L;
        MesProRouteDO route = MesProRouteDO.builder().id(routeId).code("ROUTE-HISTORICAL").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(routeProcessId).routeId(routeId).processId(4003L).sort(1).build();
        MesProRouteFlowConfigDO currentFlow = MesProRouteFlowConfigDO.builder()
                .id(6003L)
                .routeId(routeId)
                .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                .enabled(Boolean.TRUE)
                .build();
        MesProRouteFlowProcessConfigDO historicalProcessConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(6103L)
                .routeFlowConfigId(currentFlow.getId())
                .routeId(routeId)
                .routeProcessId(historicalRouteProcessId)
                .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                .enabled(Boolean.TRUE)
                .build();
        cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO routeVersion =
                cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO.builder()
                        .id(5003L).routeId(routeId).active(Boolean.TRUE).versionNo("V1").build();
        MesProRouteScheduleConfigDO historicalScheduleConfig = MesProRouteScheduleConfigDO.builder()
                .id(7003L)
                .routeVersionId(routeVersion.getId())
                .routeProcessId(historicalRouteProcessId)
                .capacityMode(MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode())
                .hourlyCapacity(new BigDecimal("88"))
                .build();

        when(routeMapper.selectById(routeId)).thenReturn(route);
        when(routeProcessService.resolveCurrentRouteProcess(routeProcessId, routeId, null)).thenReturn(routeProcess);
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(
                routeId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(currentFlow);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(
                routeProcessId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(null);
        lenient().when(routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(
                routeId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()))
                .thenReturn(List.of(historicalProcessConfig));
        when(routeVersionMapper.selectActiveByRouteId(routeId)).thenReturn(routeVersion);
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(
                routeVersion.getId(), routeProcessId)).thenReturn(null);
        lenient().when(routeScheduleConfigMapper.selectListByRouteVersionId(routeVersion.getId()))
                .thenReturn(List.of(historicalScheduleConfig));
        lenient().when(routeProcessService.resolveCurrentRouteProcess(
                historicalRouteProcessId, routeId, null)).thenReturn(routeProcess);
        when(schedulerWorkbenchService.getPolicySettings()).thenReturn(defaultPolicySettings());
        lenient().when(scheduleCalendarRuleMapper.selectByTenantId(1L))
                .thenReturn(MesProScheduleCalendarRuleDO.builder().id(7004L).build());

        TenantContextHolder.setTenantId(1L);
        try {
            routeService.ensureDefaultScheduleArtifacts(routeId, routeProcessId);
        } finally {
            TenantContextHolder.clear();
        }

        verify(routeFlowProcessConfigMapper).updateById(
                org.mockito.ArgumentMatchers.<MesProRouteFlowProcessConfigDO>argThat(config ->
                        Long.valueOf(6103L).equals(config.getId())
                                && routeProcessId.equals(config.getRouteProcessId())));
        verify(routeFlowProcessConfigMapper, never()).insert(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeScheduleConfigMapper).updateById(
                org.mockito.ArgumentMatchers.<MesProRouteScheduleConfigDO>argThat(config ->
                        Long.valueOf(7003L).equals(config.getId())
                                && routeProcessId.equals(config.getRouteProcessId())));
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void ensureDefaultScheduleArtifacts_shouldNormalizeHistoricalRequestedRouteProcess() {
        Long routeId = 2004L;
        Long historicalRouteProcessId = 2998L;
        Long currentRouteProcessId = 3004L;
        MesProRouteDO route = MesProRouteDO.builder().id(routeId).code("ROUTE-HISTORICAL-REQ").build();
        MesProRouteProcessDO currentRouteProcess = MesProRouteProcessDO.builder()
                .id(currentRouteProcessId).routeId(routeId).processId(4004L).sort(1).build();
        MesProRouteFlowConfigDO currentFlow = MesProRouteFlowConfigDO.builder()
                .id(6004L)
                .routeId(routeId)
                .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                .enabled(Boolean.TRUE)
                .build();
        cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO routeVersion =
                cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO.builder()
                        .id(5004L).routeId(routeId).active(Boolean.TRUE).versionNo("V1").build();

        when(routeMapper.selectById(routeId)).thenReturn(route);
        when(routeProcessService.resolveCurrentRouteProcess(historicalRouteProcessId, routeId, null))
                .thenReturn(currentRouteProcess);
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(
                routeId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(currentFlow);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(
                currentRouteProcessId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(null);
        when(routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(
                routeId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(List.of());
        when(routeVersionMapper.selectActiveByRouteId(routeId)).thenReturn(routeVersion);
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(
                routeVersion.getId(), currentRouteProcessId)).thenReturn(null);
        when(routeScheduleConfigMapper.selectListByRouteVersionId(routeVersion.getId())).thenReturn(List.of());
        when(schedulerWorkbenchService.getPolicySettings()).thenReturn(defaultPolicySettings());
        when(scheduleCalendarRuleMapper.selectByTenantId(1L))
                .thenReturn(MesProScheduleCalendarRuleDO.builder().id(7005L).build());

        TenantContextHolder.setTenantId(1L);
        try {
            routeService.ensureDefaultScheduleArtifacts(routeId, historicalRouteProcessId);
        } finally {
            TenantContextHolder.clear();
        }

        verify(routeFlowProcessConfigMapper).insert(
                org.mockito.ArgumentMatchers.<MesProRouteFlowProcessConfigDO>argThat(config ->
                        currentRouteProcessId.equals(config.getRouteProcessId())));
        verify(routeScheduleConfigMapper).insert(
                org.mockito.ArgumentMatchers.<MesProRouteScheduleConfigDO>argThat(config ->
                        currentRouteProcessId.equals(config.getRouteProcessId())));
    }

    @Test
    void resolveCopiedRouteProcessId_shouldMapHistoricalSourceIdentity() {
        Long routeId = 2100L;
        MesProRouteProcessDO currentRouteProcess = MesProRouteProcessDO.builder()
                .id(3100L)
                .routeId(routeId)
                .processId(4100L)
                .build();
        when(routeProcessService.resolveCurrentRouteProcess(3099L, routeId, null))
                .thenReturn(currentRouteProcess);

        Long result = ReflectionTestUtils.invokeMethod(
                routeService, "resolveCopiedRouteProcessId", routeId, 3099L, Map.of(3100L, 3200L));

        assertEquals(3200L, result);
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
