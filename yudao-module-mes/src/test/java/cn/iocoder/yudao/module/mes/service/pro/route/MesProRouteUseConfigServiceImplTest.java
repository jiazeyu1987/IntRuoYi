package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseBatchRecordSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseProcessConfigMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteUseTypeEnum;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrPermissionGateService;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrOperationAuditService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.math.BigDecimal;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_BATCH_REPORT_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_ROUTE_DISABLED;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteUseConfigServiceImplTest {

    @InjectMocks
    private MesProRouteUseConfigServiceImpl service;

    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProProcessMapper processMapper;
    @Mock
    private MesProRouteUseConfigMapper routeUseConfigMapper;
    @Mock
    private MesProRouteUseProcessConfigMapper routeUseProcessConfigMapper;
    @Mock
    private MesProRouteUseProcessBatchRecordMapper routeUseProcessBatchRecordMapper;
    @Mock
    private MesProBatchRecordReportMapper batchRecordReportMapper;
    @Mock
    private MesProEdhrOperationAuditService operationAuditService;
    @Mock
    private MesProEdhrPermissionGateService permissionGateService;

    @Test
    void updateRouteUseEnabled_shouldRejectEnableWhenBaseRouteDisabled() {
        MesProRouteDO route = MesProRouteDO.builder()
                .id(10L).code("ROUTE-1").name("Route1").status(CommonStatusEnum.DISABLE.getStatus()).build();
        when(routeMapper.selectById(10L)).thenReturn(route);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.updateRouteUseEnabled(10L, MesProRouteUseTypeEnum.SCHEDULE.getType(), Boolean.TRUE));

        assertEquals(PRO_ROUTE_USE_CONFIG_ROUTE_DISABLED.getCode(), ex.getCode());
        verify(routeUseConfigMapper, never()).insert(any(MesProRouteUseConfigDO.class));
        verify(routeUseConfigMapper, never()).updateById(any(MesProRouteUseConfigDO.class));
    }

    @Test
    void updateRouteUseEnabled_shouldOnlyUpdateRequestedUseType() {
        MesProRouteDO route = MesProRouteDO.builder()
                .id(10L).code("ROUTE-1").name("Route1").status(CommonStatusEnum.ENABLE.getStatus()).build();
        MesProRouteUseConfigDO scheduleConfig = MesProRouteUseConfigDO.builder()
                .id(800L).routeId(10L).useType(MesProRouteUseTypeEnum.SCHEDULE.getType()).enabled(Boolean.FALSE).build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeUseConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.SCHEDULE.getType()))
                .thenReturn(scheduleConfig);

        service.updateRouteUseEnabled(10L, MesProRouteUseTypeEnum.SCHEDULE.getType(), Boolean.TRUE);

        verify(routeUseConfigMapper).updateById(argThat((MesProRouteUseConfigDO config) ->
                Long.valueOf(800L).equals(config.getId()) && Boolean.TRUE.equals(config.getEnabled())));
        verify(routeUseConfigMapper, never()).updateById(argThat((MesProRouteUseConfigDO config) ->
                Long.valueOf(900L).equals(config.getId())));
    }

    @Test
    void updateRouteUseEnabled_shouldCreateDisabledUseConfigWithoutProcessFallback() {
        MesProRouteDO route = MesProRouteDO.builder()
                .id(10L).code("ROUTE-1").name("Route1").status(CommonStatusEnum.ENABLE.getStatus()).build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeUseConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(null);

        service.updateRouteUseEnabled(10L, MesProRouteUseTypeEnum.BATCH.getType(), Boolean.FALSE);

        verify(routeUseConfigMapper).insert(argThat((MesProRouteUseConfigDO config) ->
                Long.valueOf(10L).equals(config.getRouteId())
                        && MesProRouteUseTypeEnum.BATCH.getType().equals(config.getUseType())
                        && Boolean.FALSE.equals(config.getEnabled())));
        verify(routeUseProcessConfigMapper, never()).insert(any(MesProRouteUseProcessConfigDO.class));
        verify(routeUseProcessConfigMapper, never()).updateById(any(MesProRouteUseProcessConfigDO.class));
    }

    @Test
    void getRouteUseProcessConfigList_shouldReturnDefaultDisabledRowWhenProcessUseConfigMissing() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).batchRecordReportId("BASE-REPORT").build();
        MesProProcessDO process = MesProProcessDO.builder().id(1000L).code("B010").name("吹球囊成型").build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        doReturn(List.of(process)).when(processMapper).selectBatchIds(anyCollection());
        when(routeUseProcessConfigMapper.selectListByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(List.of());
        when(routeUseProcessBatchRecordMapper.selectListByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(List.of());

        List<MesProRouteUseProcessConfigRespVO> result =
                service.getRouteUseProcessConfigList(10L, MesProRouteUseTypeEnum.BATCH.getType());

        assertEquals(1, result.size());
        MesProRouteUseProcessConfigRespVO row = result.get(0);
        assertEquals(100L, row.getRouteProcessId());
        assertEquals("BASE-REPORT", row.getBaseBatchRecordReportId());
        assertFalse(Boolean.TRUE.equals(row.getEnabled()));
        assertEquals("SEQUENTIAL", row.getExecutionMode());
        assertEquals(new BigDecimal("1.000000"), row.getProductionQuantityFactor());
        assertEquals(List.of(), row.getBatchRecordReports());
    }

    @Test
    void getRouteUseProcessConfigList_shouldReturnDefaultRowWhenAnyCurrentRouteProcessLacksUseConfig() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO firstProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).batchRecordReportId("BASE-REPORT-1").build();
        MesProRouteProcessDO secondProcess = MesProRouteProcessDO.builder()
                .id(101L).routeId(10L).processId(1001L).sort(2).batchRecordReportId("BASE-REPORT-2").build();
        MesProProcessDO processA = MesProProcessDO.builder().id(1000L).code("B010").name("吹球囊成型").build();
        MesProProcessDO processB = MesProProcessDO.builder().id(1001L).code("B020").name("焊接").build();
        MesProRouteUseProcessConfigDO existingConfig = MesProRouteUseProcessConfigDO.builder()
                .routeProcessId(100L)
                .enabled(Boolean.FALSE)
                .executionMode("PARALLEL")
                .productionQuantityFactor(new BigDecimal("3.000000"))
                .remark("隐藏首道工序")
                .build();
        MesProRouteUseProcessConfigDO staleConfig = MesProRouteUseProcessConfigDO.builder()
                .routeProcessId(999L)
                .enabled(Boolean.FALSE)
                .batchRecordReportId("STALE")
                .build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(firstProcess, secondProcess));
        doReturn(List.of(processA, processB)).when(processMapper).selectBatchIds(anyCollection());
        when(routeUseProcessConfigMapper.selectListByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(List.of(existingConfig, staleConfig));
        when(routeUseProcessBatchRecordMapper.selectListByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(List.of(MesProRouteUseProcessBatchRecordDO.builder()
                        .routeProcessId(100L)
                        .batchRecordDefinitionId(10L)
                        .batchRecordVersionId(20L)
                        .batchRecordReportId("BATCH-REPORT-1")
                        .recordCategory("BATCH_RECORD")
                        .validationProfile("CONTROLLED_BATCH")
                        .reportSort(1)
                        .build()));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1")));

        List<MesProRouteUseProcessConfigRespVO> result =
                service.getRouteUseProcessConfigList(10L, MesProRouteUseTypeEnum.BATCH.getType());

        assertEquals(2, result.size());
        assertEquals(100L, result.get(0).getRouteProcessId());
        assertEquals(Boolean.FALSE, result.get(0).getEnabled());
        assertEquals("PARALLEL", result.get(0).getExecutionMode());
        assertEquals(new BigDecimal("3.000000"), result.get(0).getProductionQuantityFactor());
        assertEquals(1, result.get(0).getBatchRecordReports().size());
        assertEquals(10L, result.get(0).getBatchRecordReports().get(0).getBatchRecordDefinitionId());
        assertEquals(20L, result.get(0).getBatchRecordReports().get(0).getBatchRecordVersionId());
        assertEquals(101L, result.get(1).getRouteProcessId());
        assertEquals("BASE-REPORT-2", result.get(1).getBaseBatchRecordReportId());
        assertFalse(Boolean.TRUE.equals(result.get(1).getEnabled()));
        assertEquals("SEQUENTIAL", result.get(1).getExecutionMode());
        assertEquals(new BigDecimal("1.000000"), result.get(1).getProductionQuantityFactor());
        assertEquals(List.of(), result.get(1).getBatchRecordReports());
    }

    @Test
    void saveRouteUseConfig_shouldCreateAndUpdateProcessConfigForBatchUse() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).batchRecordReportId("BASE-REPORT").build();
        MesProRouteUseConfigSaveReqVO reqVO = new MesProRouteUseConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteUseTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V1");
        MesProRouteUseProcessConfigSaveReqVO processConfig = new MesProRouteUseProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.FALSE);
        processConfig.setProductionQuantityFactor(new BigDecimal("3.000000"));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeUseConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType())).thenReturn(null);
        when(routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(null);
        doAnswer(invocation -> {
            MesProRouteUseConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeUseConfigMapper).insert(any(MesProRouteUseConfigDO.class));

        service.saveRouteUseConfig(reqVO);

        ArgumentCaptor<MesProRouteUseProcessConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteUseProcessConfigDO.class);
        verify(routeUseProcessConfigMapper).insert(captor.capture());
        MesProRouteUseProcessConfigDO saved = captor.getValue();
        assertEquals(900L, saved.getRouteUseConfigId());
        assertEquals("BATCH", saved.getUseType());
        assertEquals(Boolean.FALSE, saved.getEnabled());
        assertEquals("SEQUENTIAL", saved.getExecutionMode());
        assertEquals(new BigDecimal("3.000000"), saved.getProductionQuantityFactor());
        assertEquals(null, saved.getBatchRecordReportId());
        verify(routeUseProcessBatchRecordMapper).deleteByRouteProcessIdAndUseType(100L, "BATCH");
        verify(routeUseProcessBatchRecordMapper, never()).insert(any(MesProRouteUseProcessBatchRecordDO.class));
        verify(routeUseProcessConfigMapper, never()).updateById(any(MesProRouteUseProcessConfigDO.class));
        verify(operationAuditService).record(argThat(command ->
                "SAVE_RULE".equals(command.getOperationType())
                        && "ROUTE_USE_CONFIG".equals(command.getObjectType())
                        && "10:BATCH".equals(command.getObjectId())
                        && "SUCCESS".equals(command.getResultStatus())));
        verify(permissionGateService).requireAbility(argThat(command ->
                "ROUTE".equals(command.getObjectType())
                        && "10".equals(command.getObjectId())
                        && "ROUTE_EDIT".equals(command.getAbility())
                        && "mes:pro-batch-record-route:update".equals(command.getPermissionCode())));
    }

    @Test
    void saveRouteUseConfig_shouldRejectZeroProductionQuantityFactor() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteUseConfigSaveReqVO reqVO = new MesProRouteUseConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteUseTypeEnum.SCHEDULE.getType());
        MesProRouteUseProcessConfigSaveReqVO processConfig = new MesProRouteUseProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setProductionQuantityFactor(BigDecimal.ZERO);
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveRouteUseConfig(reqVO));

        assertEquals(cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_PRODUCTION_QUANTITY_FACTOR_INVALID.getCode(),
                ex.getCode());
        verify(routeUseProcessConfigMapper, never()).insert(any(MesProRouteUseProcessConfigDO.class));
        verify(routeUseProcessConfigMapper, never()).updateById(any(MesProRouteUseProcessConfigDO.class));
    }

    @Test
    void saveScheduleRouteUseConfig_shouldNotSyncBatchRouteUseEnabledState() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO firstProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteProcessDO secondProcess = MesProRouteProcessDO.builder()
                .id(101L).routeId(10L).processId(1001L).sort(2).build();
        MesProRouteUseConfigSaveReqVO reqVO = new MesProRouteUseConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteUseTypeEnum.SCHEDULE.getType());
        reqVO.setConfigVersion("ROUTE-1-SCHEDULE-V1");
        MesProRouteUseProcessConfigSaveReqVO firstConfig = new MesProRouteUseProcessConfigSaveReqVO();
        firstConfig.setRouteProcessId(100L);
        firstConfig.setEnabled(Boolean.FALSE);
        MesProRouteUseProcessConfigSaveReqVO secondConfig = new MesProRouteUseProcessConfigSaveReqVO();
        secondConfig.setRouteProcessId(101L);
        secondConfig.setEnabled(Boolean.TRUE);
        reqVO.setProcessConfigs(List.of(firstConfig, secondConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(firstProcess, secondProcess));
        when(routeUseConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.SCHEDULE.getType()))
                .thenReturn(MesProRouteUseConfigDO.builder().id(800L).routeId(10L)
                        .useType(MesProRouteUseTypeEnum.SCHEDULE.getType()).build());
        when(routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteUseTypeEnum.SCHEDULE.getType()))
                .thenReturn(MesProRouteUseProcessConfigDO.builder().id(801L).routeProcessId(100L)
                        .useType(MesProRouteUseTypeEnum.SCHEDULE.getType()).enabled(Boolean.TRUE).build());
        when(routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(101L, MesProRouteUseTypeEnum.SCHEDULE.getType()))
                .thenReturn(MesProRouteUseProcessConfigDO.builder().id(802L).routeProcessId(101L)
                        .useType(MesProRouteUseTypeEnum.SCHEDULE.getType()).enabled(Boolean.FALSE).build());

        service.saveRouteUseConfig(reqVO);

        verify(routeUseConfigMapper, never())
                .selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType());
        verify(routeUseProcessConfigMapper, never())
                .selectByRouteProcessIdAndUseType(100L, MesProRouteUseTypeEnum.BATCH.getType());
        verify(routeUseProcessConfigMapper, never())
                .selectByRouteProcessIdAndUseType(101L, MesProRouteUseTypeEnum.BATCH.getType());
        verify(routeUseProcessConfigMapper, never()).insert(argThat((MesProRouteUseProcessConfigDO config) ->
                MesProRouteUseTypeEnum.BATCH.getType().equals(config.getUseType())));
        verify(routeUseProcessConfigMapper, never()).updateById(argThat((MesProRouteUseProcessConfigDO config) ->
                Long.valueOf(901L).equals(config.getId()) || Long.valueOf(902L).equals(config.getId())));
    }

    @Test
    void saveRouteUseConfig_shouldAllowEnabledBatchProcessWithoutReportBinding() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(101L).routeId(10L).processId(1001L).sort(2).batchRecordReportId(null).build();
        MesProRouteUseConfigSaveReqVO reqVO = new MesProRouteUseConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteUseTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V1");
        MesProRouteUseProcessConfigSaveReqVO processConfig = new MesProRouteUseProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(101L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                mainBatchRecord("BATCH-REPORT-1", 1)));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeUseConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType())).thenReturn(null);
        when(routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(101L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(null);
        doAnswer(invocation -> {
            MesProRouteUseConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeUseConfigMapper).insert(any(MesProRouteUseConfigDO.class));

        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1")));

        service.saveRouteUseConfig(reqVO);

        ArgumentCaptor<MesProRouteUseProcessConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteUseProcessConfigDO.class);
        verify(routeUseProcessConfigMapper).insert(captor.capture());
        assertEquals(Boolean.TRUE, captor.getValue().getEnabled());
        assertEquals("SEQUENTIAL", captor.getValue().getExecutionMode());
        verify(routeUseProcessBatchRecordMapper).deleteByRouteProcessIdAndUseType(101L, "BATCH");
        verify(routeUseProcessBatchRecordMapper).insert(any(MesProRouteUseProcessBatchRecordDO.class));
    }

    @Test
    void saveRouteUseConfig_shouldPersistOrderedBatchRecordsAndExecutionModeForBatchUse() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteUseConfigSaveReqVO reqVO = new MesProRouteUseConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteUseTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V2");
        MesProRouteUseProcessConfigSaveReqVO processConfig = new MesProRouteUseProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                new MesProRouteUseBatchRecordSaveReqVO()
                        .setBatchRecordReportId("BATCH-REPORT-1")
                        .setFormSlotType("MAIN")
                        .setRecordCategory("BATCH_RECORD")
                        .setValidationProfile("CONTROLLED_BATCH")
                        .setReportSort(1),
                new MesProRouteUseBatchRecordSaveReqVO()
                        .setBatchRecordReportId("BATCH-REPORT-2")
                        .setFormSlotType("PROCESS_INSPECTION")
                        .setRecordCategory("BATCH_RECORD")
                        .setValidationProfile("CONTROLLED_BATCH")
                        .setPermissionScopeId(5002L)
                        .setOwnerRoleKey("QUALITY")
                        .setReportSort(2)));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeUseConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType())).thenReturn(null);
        when(routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(null);
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1"), report("BATCH-REPORT-2")));
        doAnswer(invocation -> {
            MesProRouteUseConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeUseConfigMapper).insert(any(MesProRouteUseConfigDO.class));
        doAnswer(invocation -> {
            MesProRouteUseProcessConfigDO data = invocation.getArgument(0);
            data.setId(901L);
            return 1;
        }).when(routeUseProcessConfigMapper).insert(any(MesProRouteUseProcessConfigDO.class));

        service.saveRouteUseConfig(reqVO);

        ArgumentCaptor<MesProRouteUseProcessConfigDO> configCaptor =
                ArgumentCaptor.forClass(MesProRouteUseProcessConfigDO.class);
        verify(routeUseProcessConfigMapper).insert(configCaptor.capture());
        assertEquals("SEQUENTIAL", configCaptor.getValue().getExecutionMode());

        ArgumentCaptor<MesProRouteUseProcessBatchRecordDO> reportCaptor =
                ArgumentCaptor.forClass(MesProRouteUseProcessBatchRecordDO.class);
        verify(routeUseProcessBatchRecordMapper).deleteByRouteProcessIdAndUseType(100L, "BATCH");
        verify(routeUseProcessBatchRecordMapper, times(2)).insert(reportCaptor.capture());
        List<MesProRouteUseProcessBatchRecordDO> savedReports = reportCaptor.getAllValues();
        assertEquals(901L, savedReports.get(0).getRouteUseProcessConfigId());
        assertEquals("BATCH-REPORT-1", savedReports.get(0).getBatchRecordReportId());
        assertEquals(1, savedReports.get(0).getReportSort());
        assertEquals("BATCH-REPORT-2", savedReports.get(1).getBatchRecordReportId());
        assertEquals(2, savedReports.get(1).getReportSort());
    }

    @Test
    void saveRouteUseConfig_shouldRejectMultipleMainBatchRecordsForOneProcess() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteUseConfigSaveReqVO reqVO = new MesProRouteUseConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteUseTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V2");
        MesProRouteUseProcessConfigSaveReqVO processConfig = new MesProRouteUseProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                mainBatchRecord("BATCH-REPORT-1", 1),
                mainBatchRecord("BATCH-REPORT-2", 2)));
        reqVO.setProcessConfigs(List.of(processConfig));
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeUseConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType())).thenReturn(null);

        ServiceException exception = assertThrows(ServiceException.class, () -> service.saveRouteUseConfig(reqVO));

        assertEquals(PRO_ROUTE_USE_CONFIG_BATCH_REPORT_DUPLICATE.getCode(), exception.getCode());
        verify(routeUseProcessBatchRecordMapper, never()).insert(any(MesProRouteUseProcessBatchRecordDO.class));
    }

    @Test
    void saveRouteUseConfig_shouldPersistInternalRecordMetadataForBatchUse() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteUseConfigSaveReqVO reqVO = new MesProRouteUseConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteUseTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V3");
        MesProRouteUseProcessConfigSaveReqVO processConfig = new MesProRouteUseProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                new MesProRouteUseBatchRecordSaveReqVO()
                        .setBatchRecordReportId("INTERNAL-TRACE-1")
                        .setFormSlotType("MAIN")
                        .setRecordCategory("INTERNAL_RECORD")
                        .setValidationProfile("INTERNAL_TRACE")
                        .setPermissionScopeId(5001L)
                        .setReportSort(1)));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeUseConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType())).thenReturn(null);
        when(routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(null);
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("INTERNAL-TRACE-1")));
        doAnswer(invocation -> {
            MesProRouteUseConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeUseConfigMapper).insert(any(MesProRouteUseConfigDO.class));
        doAnswer(invocation -> {
            MesProRouteUseProcessConfigDO data = invocation.getArgument(0);
            data.setId(901L);
            return 1;
        }).when(routeUseProcessConfigMapper).insert(any(MesProRouteUseProcessConfigDO.class));

        service.saveRouteUseConfig(reqVO);

        ArgumentCaptor<MesProRouteUseProcessBatchRecordDO> reportCaptor =
                ArgumentCaptor.forClass(MesProRouteUseProcessBatchRecordDO.class);
        verify(routeUseProcessBatchRecordMapper).insert(reportCaptor.capture());
        MesProRouteUseProcessBatchRecordDO saved = reportCaptor.getValue();
        assertEquals("INTERNAL-TRACE-1", saved.getBatchRecordReportId());
        assertEquals("INTERNAL_RECORD", saved.getRecordCategory());
        assertEquals("INTERNAL_TRACE", saved.getValidationProfile());
        assertEquals(5001L, saved.getPermissionScopeId());
    }

    @Test
    void saveRouteUseConfig_shouldPreserveExistingPermissionScopeWhenRequestOmitsScopeId() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteUseConfigSaveReqVO reqVO = new MesProRouteUseConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setUseType(MesProRouteUseTypeEnum.BATCH.getType());
        reqVO.setConfigVersion("ROUTE-1-BATCH-V4");
        MesProRouteUseProcessConfigSaveReqVO processConfig = new MesProRouteUseProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setExecutionMode("SEQUENTIAL");
        processConfig.setBatchRecordReports(List.of(
                new MesProRouteUseBatchRecordSaveReqVO()
                        .setBatchRecordReportId("BATCH-REPORT-1")
                        .setFormSlotType("MAIN")
                        .setRecordCategory("BATCH_RECORD")
                        .setValidationProfile("CONTROLLED_BATCH")
                        .setPermissionScopeId(null)
                        .setReportSort(1)));
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(routeUseConfigMapper.selectByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType())).thenReturn(null);
        when(routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(100L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(null);
        when(routeUseProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(
                List.of(100L), MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(List.of(MesProRouteUseProcessBatchRecordDO.builder()
                        .routeProcessId(100L)
                        .useType(MesProRouteUseTypeEnum.BATCH.getType())
                        .batchRecordReportId("BATCH-REPORT-1")
                        .recordCategory("BATCH_RECORD")
                        .validationProfile("CONTROLLED_BATCH")
                        .permissionScopeId(7001L)
                        .reportSort(1)
                        .build()));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("BATCH-REPORT-1")));
        doAnswer(invocation -> {
            MesProRouteUseConfigDO data = invocation.getArgument(0);
            data.setId(900L);
            return 1;
        }).when(routeUseConfigMapper).insert(any(MesProRouteUseConfigDO.class));
        doAnswer(invocation -> {
            MesProRouteUseProcessConfigDO data = invocation.getArgument(0);
            data.setId(901L);
            return 1;
        }).when(routeUseProcessConfigMapper).insert(any(MesProRouteUseProcessConfigDO.class));

        service.saveRouteUseConfig(reqVO);

        ArgumentCaptor<MesProRouteUseProcessBatchRecordDO> reportCaptor =
                ArgumentCaptor.forClass(MesProRouteUseProcessBatchRecordDO.class);
        verify(routeUseProcessBatchRecordMapper).insert(reportCaptor.capture());
        assertEquals(7001L, reportCaptor.getValue().getPermissionScopeId());
    }

    @Test
    void getRouteUseProcessConfigList_shouldReturnInternalRecordMetadata() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).batchRecordReportId("BASE-REPORT").build();
        MesProProcessDO process = MesProProcessDO.builder().id(1000L).code("B010").name("吹球囊成型").build();
        MesProRouteUseProcessConfigDO existingConfig = MesProRouteUseProcessConfigDO.builder()
                .routeProcessId(100L)
                .enabled(Boolean.TRUE)
                .executionMode("SEQUENTIAL")
                .build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        doReturn(List.of(process)).when(processMapper).selectBatchIds(anyCollection());
        when(routeUseProcessConfigMapper.selectListByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(List.of(existingConfig));
        when(routeUseProcessBatchRecordMapper.selectListByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(List.of(MesProRouteUseProcessBatchRecordDO.builder()
                        .routeProcessId(100L)
                        .batchRecordReportId("INTERNAL-TRACE-1")
                        .recordCategory("INTERNAL_RECORD")
                        .validationProfile("INTERNAL_TRACE")
                        .permissionScopeId(5001L)
                        .reportSort(1)
                        .build()));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("INTERNAL-TRACE-1")));

        List<MesProRouteUseProcessConfigRespVO> list =
                service.getRouteUseProcessConfigList(10L, MesProRouteUseTypeEnum.BATCH.getType());

        assertEquals(1, list.size());
        assertEquals("INTERNAL-TRACE-1", list.get(0).getBatchRecordReports().get(0).getBatchRecordReportId());
        assertEquals("INTERNAL_RECORD", list.get(0).getBatchRecordReports().get(0).getRecordCategory());
        assertEquals("INTERNAL_TRACE", list.get(0).getBatchRecordReports().get(0).getValidationProfile());
        assertEquals(5001L, list.get(0).getBatchRecordReports().get(0).getPermissionScopeId());
    }

    @Test
    void getRouteUseProcessConfigList_shouldRejectInvalidUseType() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.getRouteUseProcessConfigList(10L, "UNKNOWN"));
        assertEquals(PRO_ROUTE_USE_TYPE_INVALID.getCode(), ex.getCode());
    }

    private MesProBatchRecordReportDO report(String reportId) {
        MesProBatchRecordReportDO report = new MesProBatchRecordReportDO();
        report.setReportId(reportId);
        report.setReportCode(reportId);
        report.setReportName(reportId + "-name");
        report.setFormSlotType("MAIN");
        return report;
    }

    private MesProRouteUseBatchRecordSaveReqVO mainBatchRecord(String reportId, int reportSort) {
        return new MesProRouteUseBatchRecordSaveReqVO()
                .setBatchRecordReportId(reportId)
                .setFormSlotType("MAIN")
                .setRecordCategory("BATCH_RECORD")
                .setValidationProfile("CONTROLLED_BATCH")
                .setReportSort(reportSort);
    }

}
