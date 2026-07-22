package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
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
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.math.BigDecimal;
import java.lang.reflect.Field;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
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
    private MesProEdhrPermissionGateService permissionGateService;
    @Mock
    private MesProRouteCandidateConfigService routeCandidateConfigService;

    @BeforeEach
    void stubActiveRouteVersion() {
        lenient().when(routeVersionMapper.selectActiveByRouteId(10L)).thenReturn(activeRouteVersion(100L));
    }

    @Test
    void permissionGateService_shouldBeSpringInjected() throws NoSuchFieldException {
        Field field = MesProRouteFlowConfigServiceImpl.class.getDeclaredField("permissionGateService");

        assertTrue(field.isAnnotationPresent(Resource.class));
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
    void getRouteFlowProcessConfigList_shouldReadDraftCandidateUseConfigSnapshot() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeVersionMapper.selectById(1002L)).thenReturn(MesProRouteVersionDO.builder()
                .id(1002L)
                .routeId(10L)
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .routeSnapshotJson("""
                        {
                          "routeId": 10,
                          "configSnapshots": {
                            "flowGraph": {
                              "nodes": [
                                {"routeProcessId": 100, "processId": 1000, "sort": 1, "keyFlag": true, "checkFlag": false}
                              ]
                            },
                            "scheduleUseConfigs": [
                              {"routeProcessId": 100, "enabled": true, "productionQuantityFactor": 2.5, "remark": "候选排产配置"}
                            ]
                          }
                        }
                        """)
                .build());
        doReturn(List.of(MesProProcessDO.builder().id(1000L).code("P1000").name("候选工序").build()))
                .when(processMapper).selectBatchIds(anyCollection());

        List<MesProRouteFlowProcessConfigRespVO> result =
                service.getRouteFlowProcessConfigList(
                        10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType(), 1002L);

        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).getRouteProcessId());
        assertEquals("P1000", result.get(0).getProcessCode());
        assertEquals("候选工序", result.get(0).getProcessName());
        assertEquals(new BigDecimal("2.500000"), result.get(0).getProductionQuantityFactor());
        assertEquals("候选排产配置", result.get(0).getRemark());
        verify(routeProcessMapper, never()).selectListByRouteId(10L);
        verify(routeFlowProcessConfigMapper, never()).selectListByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
    }

    @Test
    void getRouteFlowProcessConfigList_shouldReadPendingApprovalCandidateUseConfigSnapshot() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeVersionMapper.selectById(160L)).thenReturn(MesProRouteVersionDO.builder()
                .id(160L)
                .routeId(10L)
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_PENDING_APPROVAL)
                .routeSnapshotJson("""
                        {
                          "routeId": 10,
                          "configSnapshots": {
                            "flowGraph": {
                              "nodes": [
                                {"routeProcessId": 100, "processId": 1000, "sort": 1, "keyFlag": true, "checkFlag": false}
                              ]
                            },
                            "scheduleUseConfigs": [
                              {"routeProcessId": 100, "enabled": true, "productionQuantityFactor": 1.25, "remark": "审批中候选排产配置"}
                            ]
                          }
                        }
                        """)
                .build());
        doReturn(List.of(MesProProcessDO.builder().id(1000L).code("P1000").name("审批中候选工序").build()))
                .when(processMapper).selectBatchIds(anyCollection());

        List<MesProRouteFlowProcessConfigRespVO> result =
                service.getRouteFlowProcessConfigList(
                        10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType(), 160L);

        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).getRouteProcessId());
        assertEquals("P1000", result.get(0).getProcessCode());
        assertEquals("审批中候选工序", result.get(0).getProcessName());
        assertEquals(new BigDecimal("1.250000"), result.get(0).getProductionQuantityFactor());
        assertEquals("审批中候选排产配置", result.get(0).getRemark());
        verify(routeProcessMapper, never()).selectListByRouteId(10L);
        verify(routeFlowProcessConfigMapper, never()).selectListByRouteIdAndUseType(
                10L, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        verify(routeCandidateConfigService, never()).saveConfigSnapshot(any(), any(), any());
    }

    @Test
    void getRouteFlowProcessConfigList_shouldPreserveCandidateBatchSharedFields() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeVersionMapper.selectById(1002L)).thenReturn(MesProRouteVersionDO.builder()
                .id(1002L)
                .routeId(10L)
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .routeSnapshotJson("""
                        {
                          "routeId": 10,
                          "configSnapshots": {
                            "flowGraph": {
                              "nodes": [
                                {"routeProcessId": 100, "processId": 1000, "sort": 1, "keyFlag": true, "checkFlag": false}
                              ]
                            },
                            "batchUseConfigs": [
                              {
                                "routeProcessId": 100,
                                "enabled": true,
                                "batchRecordReports": [
                                  {
                                    "batchRecordReportId": "REPORT-A",
                                    "formSlotType": "MAIN",
                                    "instanceScope": "BATCH_SHARED",
                                    "sharedFormKey": "shared-a",
                                    "fillableScopeJson": "{\\"ranges\\":[{\\"sourceTableIndex\\":0,\\"startRow\\":0,\\"endRow\\":1}]}",
                                    "reportSort": 1
                                  }
                                ]
                              }
                            ]
                          }
                        }
                        """)
                .build());
        doReturn(List.of(MesProProcessDO.builder().id(1000L).code("P1000").name("候选工序").build()))
                .when(processMapper).selectBatchIds(anyCollection());
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("REPORT-A")));

        List<MesProRouteFlowProcessConfigRespVO> result =
                service.getRouteFlowProcessConfigList(
                        10L, MesProRouteFlowConfigTypeEnum.BATCH.getType(), 1002L);

        assertEquals(1, result.size());
        assertEquals(1, result.get(0).getBatchRecordReports().size());
        var report = result.get(0).getBatchRecordReports().get(0);
        assertEquals("BATCH_SHARED", report.getInstanceScope());
        assertEquals("shared-a", report.getSharedFormKey());
        assertEquals("{\"ranges\":[{\"sourceTableIndex\":0,\"startRow\":0,\"endRow\":1}]}",
                report.getFillableScopeJson());
    }

    @Test
    void saveRouteFlowConfig_shouldWriteDraftCandidateScheduleUseSnapshotWithoutMutatingActiveBindings() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO currentRouteProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setRouteVersionId(1002L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        reqVO.setProcessConfigs(List.of(processConfig));
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeVersionMapper.selectById(1002L)).thenReturn(draftRouteVersion(1002L));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(currentRouteProcess));

        service.saveRouteFlowConfig(reqVO);

        verify(routeCandidateConfigService).saveConfigSnapshot(eq(1002L), eq("scheduleUseConfigs"),
                argThat(snapshot -> snapshot instanceof List<?>
                        && snapshot.toString().contains("routeProcessId=100")));
        verify(routeFlowConfigMapper, never()).insert(any(MesProRouteFlowConfigDO.class));
        verify(routeFlowConfigMapper, never()).updateById(any(MesProRouteFlowConfigDO.class));
        verify(routeFlowProcessConfigMapper, never()).insert(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeFlowProcessConfigMapper, never()).updateById(any(MesProRouteFlowProcessConfigDO.class));
    }

    @Test
    void saveRouteFlowConfig_shouldRejectNonDraftRouteVersion() {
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
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(
                MesProRouteProcessDO.builder().id(100L).routeId(10L).processId(1000L).sort(1).build()));
        when(routeVersionMapper.selectById(99L)).thenReturn(activeRouteVersion(99L));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveRouteFlowConfig(reqVO));

        assertEquals(PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE.getCode(), ex.getCode());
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
    void saveRouteFlowConfig_shouldRejectZeroProductionQuantityFactor() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setRouteVersionId(1002L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        MesProRouteFlowProcessConfigSaveReqVO processConfig = new MesProRouteFlowProcessConfigSaveReqVO();
        processConfig.setRouteProcessId(100L);
        processConfig.setEnabled(Boolean.TRUE);
        processConfig.setProductionQuantityFactor(BigDecimal.ZERO);
        reqVO.setProcessConfigs(List.of(processConfig));

        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeVersionMapper.selectById(1002L)).thenReturn(draftRouteVersion(1002L));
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
        reqVO.setRouteVersionId(1002L);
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
        when(routeVersionMapper.selectById(1002L)).thenReturn(draftRouteVersion(1002L));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(firstProcess, secondProcess));

        service.saveRouteFlowConfig(reqVO);

        verify(routeCandidateConfigService).saveConfigSnapshot(eq(1002L), eq("scheduleUseConfigs"),
                argThat(snapshot -> snapshot instanceof List<?>
                        && snapshot.toString().contains("routeProcessId=100")
                        && snapshot.toString().contains("routeProcessId=101")));
        verify(routeFlowConfigMapper, never()).insert(any(MesProRouteFlowConfigDO.class));
        verify(routeFlowConfigMapper, never()).updateById(any(MesProRouteFlowConfigDO.class));
        verify(routeFlowProcessConfigMapper, never()).insert(any(MesProRouteFlowProcessConfigDO.class));
        verify(routeFlowProcessConfigMapper, never()).updateById(any(MesProRouteFlowProcessConfigDO.class));
    }

    @Test
    void saveRouteFlowConfig_shouldRejectMultipleMainBatchRecordsForOneProcess() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setRouteVersionId(1002L);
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
        when(routeVersionMapper.selectById(1002L)).thenReturn(draftRouteVersion(1002L));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));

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
        reqVO.setRouteVersionId(1002L);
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
        when(routeVersionMapper.selectById(1002L)).thenReturn(draftRouteVersion(1002L));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));

        ServiceException exception = assertThrows(ServiceException.class, () -> service.saveRouteFlowConfig(reqVO));

        assertEquals(PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_DUPLICATE.getCode(), exception.getCode());
        verify(routeFlowProcessBatchRecordMapper, never()).insert(any(MesProRouteFlowProcessBatchRecordDO.class));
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
    void saveRouteFlowConfig_shouldMergeDraftCandidateBatchUseSnapshotByRouteProcessId() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO firstProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).build();
        MesProRouteProcessDO secondProcess = MesProRouteProcessDO.builder()
                .id(101L).routeId(10L).processId(1001L).sort(2).build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeVersionMapper.selectById(1002L)).thenReturn(MesProRouteVersionDO.builder()
                .id(1002L)
                .routeId(10L)
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .routeSnapshotJson("""
                        {
                          "routeId": 10,
                          "configSnapshots": {
                            "batchUseConfigs": [
                              {
                                "routeProcessId": 100,
                                "enabled": true,
                                "batchRecordReports": [
                                  {
                                    "batchRecordReportId": "REPORT-A",
                                    "formSlotType": "MAIN",
                                    "instanceScope": "BATCH_SHARED",
                                    "sharedFormKey": "shared-a",
                                    "fillableScopeJson": "{\\"ranges\\":[{\\"sourceTableIndex\\":0,\\"startRow\\":0,\\"endRow\\":1}]}",
                                    "reportSort": 1
                                  }
                                ]
                              }
                            ]
                          }
                        }
                        """)
                .build());
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(firstProcess, secondProcess));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection()))
                .thenReturn(List.of(report("REPORT-B")));

        MesProRouteFlowConfigSaveReqVO reqVO = new MesProRouteFlowConfigSaveReqVO();
        reqVO.setRouteId(10L);
        reqVO.setRouteVersionId(1002L);
        reqVO.setUseType(MesProRouteFlowConfigTypeEnum.BATCH.getType());
        reqVO.setProcessConfigs(List.of(new MesProRouteFlowProcessConfigSaveReqVO()
                .setRouteProcessId(101L)
                .setBatchRecordReports(List.of(mainBatchRecord("REPORT-B", 1)))));

        service.saveRouteFlowConfig(reqVO);

        verify(routeCandidateConfigService).saveConfigSnapshot(eq(1002L), eq("batchUseConfigs"),
                argThat(snapshot -> snapshot instanceof List<?>
                        && snapshot.toString().contains("routeProcessId=100")
                        && snapshot.toString().contains("REPORT-A")
                        && snapshot.toString().contains("BATCH_SHARED")
                        && snapshot.toString().contains("shared-a")
                        && snapshot.toString().contains("routeProcessId=101")
                        && snapshot.toString().contains("REPORT-B")));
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

    @Test
    void saveRouteFlowConfig_shouldDefaultBatchExecutionModeWhenSavingFormOnlyCandidateSnapshot() {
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
        reqVO.setProcessConfigs(List.of(new MesProRouteFlowProcessConfigSaveReqVO()
                .setRouteProcessId(100L)
                .setBatchRecordReports(List.of(mainBatchRecord("REPORT-1", 1)))));

        service.saveRouteFlowConfig(reqVO);

        verify(routeCandidateConfigService).saveConfigSnapshot(eq(1002L), eq("batchUseConfigs"),
                argThat(snapshot -> snapshot instanceof List<?>
                        && snapshot.toString().contains("REPORT-1")
                        && snapshot.toString().contains("executionMode=SEQUENTIAL")));
    }

    private MesProRouteVersionDO activeRouteVersion(Long versionId) {
        return MesProRouteVersionDO.builder().id(versionId).routeId(10L).active(Boolean.TRUE).build();
    }

    private MesProRouteVersionDO draftRouteVersion(Long versionId) {
        return MesProRouteVersionDO.builder()
                .id(versionId)
                .routeId(10L)
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .build();
    }

}
