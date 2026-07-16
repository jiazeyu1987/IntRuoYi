package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowBatchRecordSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowProcessConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteFlowConfigTypeEnum;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrPermissionGateService;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrOperationAuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.math.BigDecimal;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_ROUTE_DISABLED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_STALE;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteFlowConfigServiceImplTest {

    @InjectMocks
    private MesProRouteFlowConfigServiceImpl service;

    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProRouteVersionMapper routeVersionMapper;
    @Mock
    private MesProRouteProcessService routeProcessService;
    @Mock
    private MesProProcessMapper processMapper;
    @Mock
    private MesProRouteFlowConfigMapper routeFlowConfigMapper;
    @Mock
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Mock
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Mock
    private MesProBatchRecordReportMapper batchRecordReportMapper;
    @Mock
    private MesProEdhrOperationAuditService operationAuditService;
    @Mock
    private MesProEdhrPermissionGateService permissionGateService;
    @Mock
    private MesProRouteCandidateConfigService routeCandidateConfigService;

    @BeforeEach
    void stubActiveRouteVersion() {
        lenient().when(routeVersionMapper.selectActiveByRouteId(10L)).thenReturn(activeRouteVersion(100L));
    }

    @Test
    void getRouteFlowProcessConfigList_shouldUseHistoricalConfigForCurrentRouteProcess() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO currentRouteProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigDO flowConfig = MesProRouteFlowConfigDO.builder()
                .id(800L).routeId(10L).useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                .enabled(Boolean.TRUE).build();
        MesProRouteFlowProcessConfigDO historicalConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(901L)
                .routeFlowConfigId(800L)
                .routeId(10L)
                .routeProcessId(99L)
                .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                .enabled(Boolean.TRUE)
                .productionQuantityFactor(BigDecimal.ONE)
                .build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(currentRouteProcess));
        doReturn(List.of(MesProProcessDO.builder().id(1000L).code("P1000").name("工序").build()))
                .when(processMapper).selectBatchIds(anyCollection());
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(flowConfig);
        when(routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(List.of(historicalConfig));
        when(routeProcessService.resolveCurrentRouteProcess(99L, 10L, null))
                .thenReturn(currentRouteProcess);

        List<MesProRouteFlowProcessConfigRespVO> result =
                service.getRouteFlowProcessConfigList(10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());

        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).getRouteProcessId());
        assertEquals(Boolean.TRUE, result.get(0).getEnabled());
    }

    @Test
    void saveRouteFlowConfig_shouldUpdateHistoricalProcessConfigInsteadOfInsertingDuplicate() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO currentRouteProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigDO flowConfig = MesProRouteFlowConfigDO.builder()
                .id(800L).routeId(10L).useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                .enabled(Boolean.TRUE).build();
        MesProRouteFlowProcessConfigDO historicalConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(901L)
                .routeFlowConfigId(800L)
                .routeId(10L)
                .routeProcessId(99L)
                .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                .enabled(Boolean.FALSE)
                .build();
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        reqVO.setProcessConfigs(List.of(processConfig));
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(currentRouteProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(flowConfig);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(
                100L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(null);
        when(routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())).thenReturn(List.of(historicalConfig));
        when(routeProcessService.resolveCurrentRouteProcess(99L, 10L, null))
                .thenReturn(currentRouteProcess);

        service.saveRouteFlowConfig(reqVO);

        verify(routeFlowProcessConfigMapper, never()).insert(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeFlowProcessConfigMapper).updateById(argThat((MesProRouteFlowProcessConfigDO config) ->
                Long.valueOf(901L).equals(config.getId())
                        && Long.valueOf(100L).equals(config.getRouteProcessId())
                        && Boolean.TRUE.equals(config.getEnabled())));
    }

    @Test
    void saveRouteFlowConfig_shouldRejectStaleRouteVersion() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setRouteVersionId(99L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        reqVO.setProcessConfigs(List.of(processConfig));
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeVersionMapper.selectActiveByRouteId(10L)).thenReturn(activeRouteVersion(100L));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveRouteFlowConfig(reqVO));

        assertEquals(PRO_ROUTE_VERSION_STALE.getCode(), ex.getCode());
        verify(routeFlowProcessConfigMapper, never()).insert(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeFlowProcessConfigMapper, never()).updateById(any(MesProRouteFlowProcessConfigDO.class));
    }

    @Test
    void updateRouteFlowConfigEnabled_shouldRejectEnableWhenBaseRouteDisabled() {
        MesProRouteDO route = MesProRouteDO.builder()
                .id(10L).code("ROUTE-1").name("Route1").status(CommonStatusEnum.DISABLE.getStatus()).build();
        when(routeMapper.selectById(10L)).thenReturn(route);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.updateRouteFlowConfigEnabled(10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType(), Boolean.TRUE));

        assertEquals(PRO_ROUTE_FLOW_CONFIG_ROUTE_DISABLED.getCode(), ex.getCode());
        verify(routeFlowConfigMapper, never()).insert(any(MesProRouteFlowConfigDO.class));
        verify(routeFlowConfigMapper, never()).updateById(any(MesProRouteFlowConfigDO.class));
    }

    @Test
    void updateRouteFlowConfigEnabled_shouldOnlyUpdateRequestedUseType() {
        MesProRouteDO route = MesProRouteDO.builder()
                .id(10L).code("ROUTE-1").name("Route1").status(CommonStatusEnum.ENABLE.getStatus()).build();
        MesProRouteFlowConfigDO scheduleConfig = MesProRouteFlowConfigDO.builder()
                .id(800L).routeId(10L).useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()).enabled(Boolean.FALSE).build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()))
                .thenReturn(scheduleConfig);

        service.updateRouteFlowConfigEnabled(10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType(), Boolean.TRUE);

        verify(routeFlowConfigMapper).updateById(argThat((MesProRouteFlowConfigDO config) ->
                Long.valueOf(800L).equals(config.getId()) && Boolean.TRUE.equals(config.getEnabled())));
        verify(routeFlowConfigMapper, never()).updateById(argThat((MesProRouteFlowConfigDO config) ->
                Long.valueOf(900L).equals(config.getId())));
    }

    @Test
    void updateRouteFlowConfigEnabled_shouldCreateDisabledUseConfigWithoutProcessFallback() {
        MesProRouteDO route = MesProRouteDO.builder()
                .id(10L).code("ROUTE-1").name("Route1").status(CommonStatusEnum.ENABLE.getStatus()).build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(null);

        service.updateRouteFlowConfigEnabled(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType(), Boolean.FALSE);

        verify(routeFlowConfigMapper).insert(argThat((MesProRouteFlowConfigDO config) ->
                Long.valueOf(10L).equals(config.getRouteId())
                        && MesProRouteFlowConfigTypeEnum.BATCH.getType().equals(config.getUseType())
                        && Boolean.FALSE.equals(config.getEnabled())));
        verify(routeFlowProcessConfigMapper, never()).insert(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeFlowProcessConfigMapper, never()).updateById(any(MesProRouteFlowProcessConfigDO.class));
    }

    @Test
    void getRouteFlowProcessConfigList_shouldReturnDefaultEnabledRowWhenProcessUseConfigMissing() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).batchRecordReportId("BASE-REPORT").build();
        MesProProcessDO process = MesProProcessDO.builder().id(1000L).code("B010").name("吹球囊成型").build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        doReturn(List.of(process)).when(processMapper).selectBatchIds(anyCollection());
        when(routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of());
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(MesProRouteFlowConfigDO.builder().id(800L).routeId(10L).useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                        .enabled(Boolean.TRUE).build());
        when(routeFlowProcessBatchRecordMapper.selectListByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of());

        List<MesProRouteFlowProcessConfigRespVO> result =
                service.getRouteFlowProcessConfigList(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType());

        assertEquals(1, result.size());
        MesProRouteFlowProcessConfigRespVO row = result.get(0);
        assertEquals(100L, row.getRouteProcessId());
        assertEquals("BASE-REPORT", row.getBaseBatchRecordReportId());
        assertEquals(Boolean.TRUE, row.getRouteConfigEnabled());
        assertTrue(Boolean.TRUE.equals(row.getEnabled()));
        assertEquals(null, row.getExecutionMode());
        assertEquals(new BigDecimal("1.000000"), row.getProductionQuantityFactor());
        assertEquals(List.of(), row.getBatchRecordReports());
    }

    @Test
    void getRouteFlowProcessConfigList_shouldReturnDefaultRowWhenAnyCurrentRouteProcessLacksUseConfig() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO firstProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).batchRecordReportId("BASE-REPORT-1").build();
        MesProRouteProcessDO secondProcess = MesProRouteProcessDO.builder()
                .id(101L).routeId(10L).processId(1001L).sort(2).batchRecordReportId("BASE-REPORT-2").build();
        MesProProcessDO processA = MesProProcessDO.builder().id(1000L).code("B010").name("吹球囊成型").build();
        MesProProcessDO processB = MesProProcessDO.builder().id(1001L).code("B020").name("焊接").build();
        MesProRouteFlowProcessConfigDO existingConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(901L)
                .routeFlowConfigId(800L)
                .routeId(10L)
                .routeProcessId(100L)
                .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .enabled(Boolean.FALSE)
                .executionMode("PARALLEL")
                .productionQuantityFactor(new BigDecimal("3.000000"))
                .remark("隐藏首道工序")
                .build();
        MesProRouteFlowProcessConfigDO staleConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(902L)
                .routeFlowConfigId(999L)
                .routeId(10L)
                .routeProcessId(999L)
                .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .enabled(Boolean.FALSE)
                .batchRecordReportId("STALE")
                .build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(firstProcess, secondProcess));
        doReturn(List.of(processA, processB)).when(processMapper).selectBatchIds(anyCollection());
        when(routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of(existingConfig, staleConfig));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(MesProRouteFlowConfigDO.builder()
                        .id(800L)
                        .routeId(10L)
                        .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                        .enabled(Boolean.TRUE)
                        .build());
        when(routeFlowProcessBatchRecordMapper.selectListByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of(MesProRouteFlowProcessBatchRecordDO.builder()
                        .routeFlowProcessConfigId(901L)
                        .routeId(10L)
                        .routeProcessId(100L)
                        .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                        .batchRecordDefinitionId(10L)
                        .batchRecordVersionId(20L)
                        .batchRecordReportId("BATCH-REPORT-1")
                        .recordCategory("BATCH_RECORD")
                        .validationProfile("CONTROLLED_BATCH")
                        .reportSort(1)
                        .build()));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1")));

        List<MesProRouteFlowProcessConfigRespVO> result =
                service.getRouteFlowProcessConfigList(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType());

        assertEquals(2, result.size());
        assertEquals(100L, result.get(0).getRouteProcessId());
        assertEquals(Boolean.TRUE, result.get(0).getEnabled());
        assertEquals(null, result.get(0).getExecutionMode());
        assertEquals(new BigDecimal("3.000000"), result.get(0).getProductionQuantityFactor());
        assertEquals(1, result.get(0).getBatchRecordReports().size());
        assertEquals(10L, result.get(0).getBatchRecordReports().get(0).getBatchRecordDefinitionId());
        assertEquals(20L, result.get(0).getBatchRecordReports().get(0).getBatchRecordVersionId());
        assertEquals(101L, result.get(1).getRouteProcessId());
        assertEquals("BASE-REPORT-2", result.get(1).getBaseBatchRecordReportId());
        assertTrue(Boolean.TRUE.equals(result.get(1).getEnabled()));
        assertEquals(null, result.get(1).getExecutionMode());
        assertEquals(new BigDecimal("1.000000"), result.get(1).getProductionQuantityFactor());
        assertEquals(List.of(), result.get(1).getBatchRecordReports());
    }

    @Test
    void getRouteFlowProcessConfigList_shouldIgnoreConfigOwnedByDifferentFlow() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProProcessDO process = MesProProcessDO.builder().id(1000L).code("B010").name("吹球囊成型").build();
        MesProRouteFlowConfigDO currentFlow = MesProRouteFlowConfigDO.builder()
                .id(800L).routeId(10L).useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .enabled(Boolean.TRUE).build();
        MesProRouteFlowProcessConfigDO wrongOwnerConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(901L).routeFlowConfigId(999L).routeId(10L).routeProcessId(100L)
                .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType()).enabled(Boolean.TRUE).build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        doReturn(List.of(process)).when(processMapper).selectBatchIds(anyCollection());
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(currentFlow);
        when(routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of(wrongOwnerConfig));
        when(routeFlowProcessBatchRecordMapper.selectListByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of());

        List<MesProRouteFlowProcessConfigRespVO> result =
                service.getRouteFlowProcessConfigList(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType());

        assertEquals(1, result.size());
        assertTrue(Boolean.TRUE.equals(result.get(0).getEnabled()));
    }

    @Test
    void saveRouteFlowConfig_shouldCreateAndUpdateProcessConfigForBatchUse() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).batchRecordReportId("BASE-REPORT").build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V1");
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.FALSE);
        processConfig.setProductionQuantityFactor(new BigDecimal("3.000000"));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType())).thenReturn(null);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(null);
        doAnswer(invocation -> {
            MesProRouteFlowConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeFlowConfigMapper).insert(any(MesProRouteFlowConfigDO.class));

        service.saveRouteFlowConfig(reqVO);

        ArgumentCaptor<MesProRouteFlowProcessConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessConfigDO.class);
        verify(routeFlowProcessConfigMapper).insert(captor.capture());
        MesProRouteFlowProcessConfigDO saved = captor.getValue();
        assertEquals(900L, saved.getRouteFlowConfigId());
        assertEquals("BATCH", saved.getUseType());
        assertEquals(Boolean.TRUE, saved.getEnabled());
        assertEquals(null, saved.getExecutionMode());
        assertEquals(new BigDecimal("3.000000"), saved.getProductionQuantityFactor());
        assertEquals(null, saved.getBatchRecordReportId());
        verify(routeFlowProcessBatchRecordMapper).deleteByRouteProcessIdAndUseType(100L, "BATCH");
        verify(routeFlowProcessBatchRecordMapper, never()).insert(any(MesProRouteFlowProcessBatchRecordDO.class));
        verify(routeFlowProcessConfigMapper, never()).updateById(any(MesProRouteFlowProcessConfigDO.class));
        verify(operationAuditService).record(argThat(command ->
                "SAVE_RULE".equals(command.getOperationType())
                        && "ROUTE_FLOW_CONFIG".equals(command.getObjectType())
                        && "10:BATCH".equals(command.getObjectId())
                        && "SUCCESS".equals(command.getResultStatus())));
        verify(permissionGateService).requireAbility(argThat(command ->
                "ROUTE".equals(command.getObjectType())
                        && "10".equals(command.getObjectId())
                        && "ROUTE_EDIT".equals(command.getAbility())
                        && "mes:pro-route:batch-record-config:update".equals(command.getPermissionCode())));
    }

    @Test
    void saveRouteFlowConfig_shouldRejectZeroProductionQuantityFactor() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setProductionQuantityFactor(BigDecimal.ZERO);
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveRouteFlowConfig(reqVO));

        assertEquals(cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_PRODUCTION_QUANTITY_FACTOR_INVALID.getCode(),
                ex.getCode());
        verify(routeFlowProcessConfigMapper, never()).insert(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeFlowProcessConfigMapper, never()).updateById(any(MesProRouteFlowProcessConfigDO.class));
    }

    @Test
    void saveScheduleRouteFlowConfig_shouldNotSyncBatchRouteFlowEnabledState() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO firstProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteProcessDO secondProcess = MesProRouteProcessDO.builder()
                .id(101L).routeId(10L).processId(1001L).sort(2).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        reqVO.setConfigVersion("ROUTE-1-SCHEDULE-V1");
        MesProRouteFlowProcessConfigSaveReqVO firstConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        firstConfig.setRouteProcessId(100L);
        firstConfig.setEnabled(Boolean.FALSE);
        MesProRouteFlowProcessConfigSaveReqVO secondConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        secondConfig.setRouteProcessId(101L);
        secondConfig.setEnabled(Boolean.TRUE);
        reqVO.setProcessConfigs(List.of(firstConfig, secondConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(firstProcess, secondProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()))
                .thenReturn(MesProRouteFlowConfigDO.builder().id(800L).routeId(10L)
                        .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()).build());
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()))
                .thenReturn(MesProRouteFlowProcessConfigDO.builder().id(801L).routeProcessId(100L)
                        .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()).enabled(Boolean.TRUE).build());
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(101L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()))
                .thenReturn(MesProRouteFlowProcessConfigDO.builder().id(802L).routeProcessId(101L)
                        .useType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType()).enabled(Boolean.FALSE).build());

        service.saveRouteFlowConfig(reqVO);

        verify(routeFlowConfigMapper, never())
                .selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType());
        verify(routeFlowProcessConfigMapper, never())
                .selectByRouteProcessIdAndUseType(100L, MesProRouteFlowConfigTypeEnum.BATCH.getType());
        verify(routeFlowProcessConfigMapper, never())
                .selectByRouteProcessIdAndUseType(101L, MesProRouteFlowConfigTypeEnum.BATCH.getType());
        verify(routeFlowProcessConfigMapper, never()).insert(argThat((MesProRouteFlowProcessConfigDO config) ->
                MesProRouteFlowConfigTypeEnum.BATCH.getType().equals(config.getUseType())));
        verify(routeFlowProcessConfigMapper, never()).updateById(argThat((MesProRouteFlowProcessConfigDO config) ->
                Long.valueOf(901L).equals(config.getId()) || Long.valueOf(902L).equals(config.getId())));
        verify(routeFlowProcessConfigMapper).updateById(argThat((MesProRouteFlowProcessConfigDO config) ->
                Long.valueOf(801L).equals(config.getId())
                        && Long.valueOf(800L).equals(config.getRouteFlowConfigId())
                        && Long.valueOf(10L).equals(config.getRouteId())
                        && MesProRouteFlowConfigTypeEnum.SCHEDULE.getType().equals(config.getUseType())));
    }

    @Test
    void saveRouteFlowConfig_shouldAllowEnabledBatchProcessWithoutReportBinding() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(101L).routeId(10L).processId(1001L).sort(2).batchRecordReportId(null).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V1");
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(101L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                mainBatchRecord("BATCH-REPORT-1", 1)));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType())).thenReturn(null);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(101L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(null);
        doAnswer(invocation -> {
            MesProRouteFlowConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeFlowConfigMapper).insert(any(MesProRouteFlowConfigDO.class));

        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1")));

        service.saveRouteFlowConfig(reqVO);

        ArgumentCaptor<MesProRouteFlowProcessConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessConfigDO.class);
        verify(routeFlowProcessConfigMapper).insert(captor.capture());
        assertEquals(Boolean.TRUE, captor.getValue().getEnabled());
        assertEquals(null, captor.getValue().getExecutionMode());
        verify(routeFlowProcessBatchRecordMapper).deleteByRouteProcessIdAndUseType(101L, "BATCH");
        verify(routeFlowProcessBatchRecordMapper).insert(any(MesProRouteFlowProcessBatchRecordDO.class));
    }

    @Test
    void saveRouteFlowConfig_shouldDefaultBatchRecordMetadataWhenOnlyReportSelected() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setBatchRecordReports(List.of(new MesProRouteFlowBatchRecordSaveReqVO()
                .setBatchRecordReportId("BATCH-REPORT-1")
                .setReportSort(1)));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(null);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(null);
        doAnswer(invocation -> {
            MesProRouteFlowConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeFlowConfigMapper).insert(any(MesProRouteFlowConfigDO.class));
        doAnswer(invocation -> {
            MesProRouteFlowProcessConfigDO data = invocation.getArgument(0);
            data.setId(901L);
            return 1;
        }).when(routeFlowProcessConfigMapper).insert(any(MesProRouteFlowProcessConfigDO.class));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1")));

        service.saveRouteFlowConfig(reqVO);

        ArgumentCaptor<MesProRouteFlowProcessBatchRecordDO> reportCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessBatchRecordDO.class);
        verify(routeFlowProcessBatchRecordMapper).insert(reportCaptor.capture());
        MesProRouteFlowProcessBatchRecordDO saved = reportCaptor.getValue();
        assertEquals("MAIN", saved.getFormSlotType());
        assertEquals("BATCH_RECORD", saved.getRecordCategory());
        assertEquals("CONTROLLED_BATCH", saved.getValidationProfile());
        assertEquals("REQUIRED", saved.getRequiredPolicy());
        assertEquals("FINAL_DHR", saved.getArchiveVisibility());
        assertEquals(1, saved.getReportSort());
    }

    @Test
    void saveRouteFlowConfig_shouldPersistOrderedBatchRecordsAndIgnoreLegacyExecutionModeForBatchUse() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V2");
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                new MesProRouteFlowBatchRecordSaveReqVO()
                        .setBatchRecordReportId("BATCH-REPORT-1")
                        .setFormSlotType("MAIN")
                        .setRecordCategory("BATCH_RECORD")
                        .setValidationProfile("CONTROLLED_BATCH")
                        .setReportSort(1),
                new MesProRouteFlowBatchRecordSaveReqVO()
                        .setBatchRecordReportId("BATCH-REPORT-2")
                        .setFormSlotType("PROCESS_INSPECTION")
                        .setReportSort(2)));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType())).thenReturn(null);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(null);
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1"), report("BATCH-REPORT-2")));
        doAnswer(invocation -> {
            MesProRouteFlowConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeFlowConfigMapper).insert(any(MesProRouteFlowConfigDO.class));
        doAnswer(invocation -> {
            MesProRouteFlowProcessConfigDO data = invocation.getArgument(0);
            data.setId(901L);
            return 1;
        }).when(routeFlowProcessConfigMapper).insert(any(MesProRouteFlowProcessConfigDO.class));

        service.saveRouteFlowConfig(reqVO);

        ArgumentCaptor<MesProRouteFlowProcessConfigDO> configCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessConfigDO.class);
        verify(routeFlowProcessConfigMapper).insert(configCaptor.capture());
        assertEquals(null, configCaptor.getValue().getExecutionMode());

        ArgumentCaptor<MesProRouteFlowProcessBatchRecordDO> reportCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessBatchRecordDO.class);
        verify(routeFlowProcessBatchRecordMapper).deleteByRouteProcessIdAndUseType(100L, "BATCH");
        verify(routeFlowProcessBatchRecordMapper, times(2)).insert(reportCaptor.capture());
        List<MesProRouteFlowProcessBatchRecordDO> savedReports = reportCaptor.getAllValues();
        assertEquals(901L, savedReports.get(0).getRouteFlowProcessConfigId());
        assertEquals("BATCH-REPORT-1", savedReports.get(0).getBatchRecordReportId());
        assertEquals("MAIN", savedReports.get(0).getFormSlotType());
        assertEquals("BATCH_RECORD", savedReports.get(0).getRecordCategory());
        assertEquals("CONTROLLED_BATCH", savedReports.get(0).getValidationProfile());
        assertEquals(1, savedReports.get(0).getReportSort());
        assertEquals("BATCH-REPORT-2", savedReports.get(1).getBatchRecordReportId());
        assertEquals("PROCESS_INSPECTION", savedReports.get(1).getFormSlotType());
        assertEquals("INTERNAL_RECORD", savedReports.get(1).getRecordCategory());
        assertEquals("INTERNAL_TRACE", savedReports.get(1).getValidationProfile());
        assertEquals("QUALITY", savedReports.get(1).getOwnerRoleKey());
        assertEquals(null, savedReports.get(1).getPermissionScopeId());
        assertEquals(2, savedReports.get(1).getReportSort());
    }

    @Test
    void saveRouteFlowConfig_shouldRejectMultipleMainBatchRecordsForOneProcess() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V2");
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                mainBatchRecord("BATCH-REPORT-1", 1),
                mainBatchRecord("BATCH-REPORT-2", 2)));
        reqVO.setProcessConfigs(List.of(processConfig));
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType())).thenReturn(null);

        ServiceException exception = assertThrows(ServiceException.class, () -> service.saveRouteFlowConfig(reqVO));

        assertEquals(PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_DUPLICATE.getCode(), exception.getCode());
        verify(routeFlowProcessBatchRecordMapper, never()).insert(any(MesProRouteFlowProcessBatchRecordDO.class));
    }

    @Test
    void saveRouteFlowConfig_shouldRejectDuplicateRecordTypeForOneProcess() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setBatchRecordReports(List.of(
                new MesProRouteFlowBatchRecordSaveReqVO()
                        .setBatchRecordReportId("PROCESS-REPORT-1")
                        .setFormSlotType("PROCESS_INSPECTION")
                        .setReportSort(1),
                new MesProRouteFlowBatchRecordSaveReqVO()
                        .setBatchRecordReportId("PROCESS-REPORT-2")
                        .setFormSlotType("PROCESS_INSPECTION")
                        .setReportSort(2)));
        reqVO.setProcessConfigs(List.of(processConfig));
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(null);

        ServiceException exception = assertThrows(ServiceException.class, () -> service.saveRouteFlowConfig(reqVO));

        assertEquals(PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_DUPLICATE.getCode(), exception.getCode());
        verify(routeFlowProcessBatchRecordMapper, never()).insert(any(MesProRouteFlowProcessBatchRecordDO.class));
    }

    @Test
    void saveRouteFlowConfig_shouldPersistInternalRecordMetadataForBatchUse() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V3");
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                new MesProRouteFlowBatchRecordSaveReqVO()
                        .setBatchRecordReportId("INTERNAL-TRACE-1")
                        .setFormSlotType("MAIN")
                        .setRecordCategory("INTERNAL_RECORD")
                        .setValidationProfile("INTERNAL_TRACE")
                        .setPermissionScopeId(5001L)
                        .setReportSort(1)));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType())).thenReturn(null);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(null);
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("INTERNAL-TRACE-1")));
        doAnswer(invocation -> {
            MesProRouteFlowConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeFlowConfigMapper).insert(any(MesProRouteFlowConfigDO.class));
        doAnswer(invocation -> {
            MesProRouteFlowProcessConfigDO data = invocation.getArgument(0);
            data.setId(901L);
            return 1;
        }).when(routeFlowProcessConfigMapper).insert(any(MesProRouteFlowProcessConfigDO.class));

        service.saveRouteFlowConfig(reqVO);

        ArgumentCaptor<MesProRouteFlowProcessBatchRecordDO> reportCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessBatchRecordDO.class);
        verify(routeFlowProcessBatchRecordMapper).insert(reportCaptor.capture());
        MesProRouteFlowProcessBatchRecordDO saved = reportCaptor.getValue();
        assertEquals("INTERNAL-TRACE-1", saved.getBatchRecordReportId());
        assertEquals("INTERNAL_RECORD", saved.getRecordCategory());
        assertEquals("INTERNAL_TRACE", saved.getValidationProfile());
        assertEquals(5001L, saved.getPermissionScopeId());
    }

    @Test
    void saveRouteFlowConfig_shouldPreserveExistingPermissionScopeWhenRequestOmitsScopeId() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigDO flowConfig = MesProRouteFlowConfigDO.builder()
                .id(900L)
                .routeId(10L)
                .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .build();
        MesProRouteFlowProcessConfigDO existingConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(901L)
                .routeFlowConfigId(900L)
                .routeId(10L)
                .routeProcessId(100L)
                .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .enabled(Boolean.TRUE)
                .executionMode("SEQUENTIAL")
                .build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V4");
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                new MesProRouteFlowBatchRecordSaveReqVO()
                        .setBatchRecordReportId("BATCH-REPORT-1")
                        .setFormSlotType("MAIN")
                        .setRecordCategory("BATCH_RECORD")
                        .setValidationProfile("CONTROLLED_BATCH")
                        .setPermissionScopeId(null)
                        .setReportSort(1)));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.BATCH.getType())).thenReturn(flowConfig);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(existingConfig);
        when(routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(
                List.of(100L), MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of(MesProRouteFlowProcessBatchRecordDO.builder()
                        .routeFlowProcessConfigId(901L)
                        .routeId(10L)
                        .routeProcessId(100L)
                        .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                        .batchRecordReportId("BATCH-REPORT-1")
                        .recordCategory("BATCH_RECORD")
                        .validationProfile("CONTROLLED_BATCH")
                        .permissionScopeId(7001L)
                        .reportSort(1)
                        .build()));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1")));

        service.saveRouteFlowConfig(reqVO);

        ArgumentCaptor<MesProRouteFlowProcessBatchRecordDO> reportCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessBatchRecordDO.class);
        verify(routeFlowProcessBatchRecordMapper).insert(reportCaptor.capture());
        assertEquals(7001L, reportCaptor.getValue().getPermissionScopeId());
    }

    @Test
    void saveRouteFlowConfig_shouldNotPreservePermissionScopeFromReplacedProcessConfig() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigDO flowConfig = MesProRouteFlowConfigDO.builder()
                .id(900L)
                .routeId(10L)
                .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .build();
        MesProRouteFlowProcessConfigDO currentConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(902L)
                .routeFlowConfigId(900L)
                .routeId(10L)
                .routeProcessId(100L)
                .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .enabled(Boolean.TRUE)
                .executionMode("SEQUENTIAL")
                .build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO()
                .setRouteId(10L)
                .setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .setConfigVersion("ROUTE-1-BATCH-V5")
                .setProcessConfigs(List.of(new MesProRouteFlowProcessConfigSaveReqVO()
                        .setRouteProcessId(100L)
                        .setEnabled(Boolean.TRUE)
                        .setExecutionMode("SEQUENTIAL")
                        .setBatchRecordReports(List.of(mainBatchRecord("BATCH-REPORT-1", 1)))));
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.BATCH.getType())).thenReturn(flowConfig);
        when(routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(
                100L, MesProRouteFlowConfigTypeEnum.BATCH.getType())).thenReturn(currentConfig);
        when(routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(
                List.of(100L), MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of(MesProRouteFlowProcessBatchRecordDO.builder()
                        .routeFlowProcessConfigId(901L)
                        .routeId(10L)
                        .routeProcessId(100L)
                        .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                        .batchRecordReportId("BATCH-REPORT-1")
                        .permissionScopeId(7001L)
                        .reportSort(1)
                        .build()));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1")));

        service.saveRouteFlowConfig(reqVO);

        ArgumentCaptor<MesProRouteFlowProcessBatchRecordDO> reportCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessBatchRecordDO.class);
        verify(routeFlowProcessBatchRecordMapper).insert(reportCaptor.capture());
        assertEquals(null, reportCaptor.getValue().getPermissionScopeId());
    }

    @Test
    void getRouteFlowProcessConfigList_shouldReturnInternalRecordMetadata() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).batchRecordReportId("BASE-REPORT").build();
        MesProProcessDO process = MesProProcessDO.builder().id(1000L).code("B010").name("吹球囊成型").build();
        MesProRouteFlowProcessConfigDO existingConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(901L)
                .routeFlowConfigId(800L)
                .routeId(10L)
                .routeProcessId(100L)
                .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .enabled(Boolean.TRUE)
                .executionMode("SEQUENTIAL")
                .build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        doReturn(List.of(process)).when(processMapper).selectBatchIds(anyCollection());
        when(routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of(existingConfig));
        when(routeFlowConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(MesProRouteFlowConfigDO.builder()
                        .id(800L).routeId(10L).useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                        .enabled(Boolean.TRUE).build());
        when(routeFlowProcessBatchRecordMapper.selectListByRouteIdAndUseType(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of(MesProRouteFlowProcessBatchRecordDO.builder()
                        .routeFlowProcessConfigId(901L)
                        .routeId(10L)
                        .routeProcessId(100L)
                        .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                        .batchRecordReportId("INTERNAL-TRACE-1")
                        .recordCategory("INTERNAL_RECORD")
                        .validationProfile("INTERNAL_TRACE")
                        .permissionScopeId(5001L)
                        .reportSort(1)
                        .build()));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("INTERNAL-TRACE-1")));

        List<MesProRouteFlowProcessConfigRespVO> list =
                service.getRouteFlowProcessConfigList(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType());

        assertEquals(1, list.size());
        assertEquals("INTERNAL-TRACE-1", list.get(0).getBatchRecordReports().get(0).getBatchRecordReportId());
        assertEquals("INTERNAL_RECORD", list.get(0).getBatchRecordReports().get(0).getRecordCategory());
        assertEquals("INTERNAL_TRACE", list.get(0).getBatchRecordReports().get(0).getValidationProfile());
        assertEquals(5001L, list.get(0).getBatchRecordReports().get(0).getPermissionScopeId());
    }

    @Test
    void getRouteFlowProcessConfigList_shouldIgnoreBindingOwnedByReplacedProcessConfig() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProProcessDO process = MesProProcessDO.builder().id(1000L).code("B010").name("吹球囊成型").build();
        MesProRouteFlowProcessConfigDO currentConfig = MesProRouteFlowProcessConfigDO.builder()
                .id(902L)
                .routeId(10L)
                .routeProcessId(100L)
                .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                .enabled(Boolean.TRUE)
                .executionMode("SEQUENTIAL")
                .build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        doReturn(List.of(process)).when(processMapper).selectBatchIds(anyCollection());
        when(routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of(currentConfig));
        when(routeFlowProcessBatchRecordMapper.selectListByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.BATCH.getType()))
                .thenReturn(List.of(MesProRouteFlowProcessBatchRecordDO.builder()
                        .routeFlowProcessConfigId(901L)
                        .routeId(10L)
                        .routeProcessId(100L)
                        .useType(MesProRouteFlowConfigTypeEnum.BATCH.getType())
                        .batchRecordReportId("STALE-REPORT")
                        .formSlotType("MAIN")
                        .recordCategory("BATCH_RECORD")
                        .validationProfile("CONTROLLED_BATCH")
                        .reportSort(1)
                        .build()));

        List<MesProRouteFlowProcessConfigRespVO> list =
                service.getRouteFlowProcessConfigList(10L, MesProRouteFlowConfigTypeEnum.BATCH.getType());

        assertEquals(1, list.size());
        assertTrue(list.get(0).getBatchRecordReports().isEmpty());
    }

    @Test
    void getRouteFlowProcessConfigList_shouldRejectInvalidUseType() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.getRouteFlowProcessConfigList(10L, "UNKNOWN"));
        assertEquals(PRO_ROUTE_FLOW_TYPE_INVALID.getCode(), ex.getCode());
    }

    private MesProBatchRecordReportDO report(String reportId) {
        MesProBatchRecordReportDO report = new MesProBatchRecordReportDO();
        report.setReportId(reportId);
        report.setReportCode(reportId);
        report.setReportName(reportId + "-name");
        report.setFormSlotType("MAIN");
        return report;
    }

    private MesProRouteFlowBatchRecordSaveReqVO mainBatchRecord(String reportId, int reportSort) {
        return new MesProRouteFlowBatchRecordSaveReqVO()
                .setBatchRecordReportId(reportId)
                .setFormSlotType("MAIN")
                .setRecordCategory("BATCH_RECORD")
                .setValidationProfile("CONTROLLED_BATCH")
                .setReportSort(reportSort);
    }

    @Test
    void saveRouteFlowConfig_shouldWriteDraftCandidateBatchUseSnapshotWithoutMutatingActiveBindings() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeVersionMapper.selectById(1002L)).thenReturn(MesProRouteVersionDO.builder()
                .id(1002L)
                .routeId(10L)
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .build());
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("REPORT-1")));

        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setRouteVersionId(1002L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("BATCH-CANDIDATE");
        reqVO.setProcessConfigs(List.of(new MesProRouteFlowProcessConfigSaveReqVO()
                .setRouteProcessId(100L)
                .setExecutionMode("SEQUENTIAL")
                .setBatchRecordReports(List.of(mainBatchRecord("REPORT-1", 1)))));

        service.saveRouteFlowConfig(reqVO);

        verify(routeCandidateConfigService).saveConfigSnapshot(eq(1002L), eq("batchUseConfigs"),
                argThat(snapshot -> snapshot instanceof List<?>
                        && snapshot.toString().contains("REPORT-1")));
        verify(routeFlowConfigMapper, never()).insert(any(MesProRouteFlowConfigDO.class));
        verify(routeFlowConfigMapper, never()).updateById(any(MesProRouteFlowConfigDO.class));
        verify(routeFlowProcessConfigMapper, never()).insert(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeFlowProcessConfigMapper, never()).updateById(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeFlowProcessBatchRecordMapper, never()).insert(any(MesProRouteFlowProcessBatchRecordDO.class));
    }

    private MesProRouteVersionDO activeRouteVersion(Long versionId) {
        return MesProRouteVersionDO.builder().id(versionId).routeId(10L).active(Boolean.TRUE).build();
    }

}
