package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessFlowBoundaryEdgeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessFlowEdgeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessFlowLayoutDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessFlowBoundaryEdgeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessFlowEdgeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessFlowLayoutMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteVersionPublishProjectionServiceTest {

    @InjectMocks
    private MesProRouteVersionPublishProjectionServiceImpl service;

    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProRouteProcessFlowEdgeMapper flowEdgeMapper;
    @Mock
    private MesProRouteProcessFlowBoundaryEdgeMapper boundaryEdgeMapper;
    @Mock
    private MesProRouteProcessFlowLayoutMapper flowLayoutMapper;
    @Mock
    private MesProRouteProductMapper routeProductMapper;
    @Mock
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Mock
    private MesProRouteFlowConfigMapper routeFlowConfigMapper;
    @Mock
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Mock
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Mock
    private MesProProcessMapper processMapper;
    @Mock
    private MesMdItemMapper itemMapper;

    @BeforeEach
    void setUpIds() {
        AtomicLong routeProcessIds = new AtomicLong(3000L);
        when(routeProcessMapper.insert(any(MesProRouteProcessDO.class))).thenAnswer(invocation -> {
            MesProRouteProcessDO row = invocation.getArgument(0);
            row.setId(routeProcessIds.incrementAndGet());
            return 1;
        });
        lenient().when(routeFlowConfigMapper.insert(any(MesProRouteFlowConfigDO.class))).thenAnswer(invocation -> {
            MesProRouteFlowConfigDO row = invocation.getArgument(0);
            row.setId(4001L);
            return 1;
        });
        lenient().when(routeFlowProcessConfigMapper.insert(any(MesProRouteFlowProcessConfigDO.class))).thenAnswer(invocation -> {
            MesProRouteFlowProcessConfigDO row = invocation.getArgument(0);
            row.setId(5001L);
            return 1;
        });
    }

    @Test
    void projectCandidate_shouldProjectRouteProcessesFlowProductsAndBatchUseConfig() {
        MesProRouteVersionDO candidate = MesProRouteVersionDO.builder()
                .id(2002L)
                .routeId(9001L)
                .versionNo("V2")
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .routeSnapshotJson("""
                        {
                          "routeId": 9001,
                          "routeCode": "RT-9001-V2",
                          "routeName": "V2 路线",
                          "status": 0,
                          "configSnapshots": {
                            "flowGraph": {
                              "graphVersion": 7,
                              "nodes": [
                                {"sort": 1, "processName": "称量"},
                                {"sort": 2, "processName": "混合"}
                              ],
                              "edges": [
                                {"sourceSort": 1, "targetSort": 2, "relationType": "NORMAL", "sort": 1}
                              ]
                            },
                            "products": ["产品A"],
                            "scheduleConfigs": [],
                            "batchUseConfigs": [
                              {
                                "sort": 1,
                                "processName": "称量",
                                "useType": "BATCH",
                                "enabled": true,
                                "executionMode": "SEQUENTIAL",
                                "productionQuantityFactor": 1.25,
                                "reportId": "RPT-001",
                                "batchRecordDefinitionId": 7001,
                                "batchRecordVersionId": 7002,
                                "formSlotType": "MAIN",
                                "reportSort": 1
                              }
                            ]
                          }
                        }
                        """)
                .build();
        when(processMapper.selectByName("称量")).thenReturn(MesProProcessDO.builder().id(101L).name("称量").build());
        when(processMapper.selectByName("混合")).thenReturn(MesProProcessDO.builder().id(102L).name("混合").build());
        when(itemMapper.selectListByName("产品A")).thenReturn(List.of(MesMdItemDO.builder().id(501L).name("产品A").build()));

        service.projectCandidate(candidate);

        ArgumentCaptor<MesProRouteDO> routeCaptor = ArgumentCaptor.forClass(MesProRouteDO.class);
        verify(routeMapper).updateById(routeCaptor.capture());
        assertEquals(9001L, routeCaptor.getValue().getId());
        assertEquals("RT-9001-V2", routeCaptor.getValue().getCode());
        assertEquals("V2 路线", routeCaptor.getValue().getName());

        verify(routeProcessMapper).deleteByRouteId(9001L);
        ArgumentCaptor<MesProRouteProcessDO> processCaptor = ArgumentCaptor.forClass(MesProRouteProcessDO.class);
        verify(routeProcessMapper, org.mockito.Mockito.times(2)).insert(processCaptor.capture());
        assertEquals(101L, processCaptor.getAllValues().get(0).getProcessId());
        assertEquals(102L, processCaptor.getAllValues().get(1).getProcessId());

        verify(flowEdgeMapper).deleteByRouteId(9001L);
        ArgumentCaptor<MesProRouteProcessFlowEdgeDO> edgeCaptor =
                ArgumentCaptor.forClass(MesProRouteProcessFlowEdgeDO.class);
        verify(flowEdgeMapper).insert(edgeCaptor.capture());
        assertEquals(7L, edgeCaptor.getValue().getGraphVersion());
        assertEquals("NORMAL", edgeCaptor.getValue().getRelationType());

        verify(routeProductMapper).deleteByRouteId(9001L);
        ArgumentCaptor<MesProRouteProductDO> productCaptor = ArgumentCaptor.forClass(MesProRouteProductDO.class);
        verify(routeProductMapper).insert(productCaptor.capture());
        assertEquals(501L, productCaptor.getValue().getItemId());

        verify(routeFlowConfigMapper).deleteByRouteIdAndUseType(9001L, "BATCH");
        ArgumentCaptor<MesProRouteFlowProcessConfigDO> processConfigCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessConfigDO.class);
        verify(routeFlowProcessConfigMapper).insert(processConfigCaptor.capture());
        assertEquals("BATCH", processConfigCaptor.getValue().getUseType());
        assertEquals("SEQUENTIAL", processConfigCaptor.getValue().getExecutionMode());

        ArgumentCaptor<MesProRouteFlowProcessBatchRecordDO> batchRecordCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessBatchRecordDO.class);
        verify(routeFlowProcessBatchRecordMapper).insert(batchRecordCaptor.capture());
        assertEquals("RPT-001", batchRecordCaptor.getValue().getBatchRecordReportId());
        assertEquals(7002L, batchRecordCaptor.getValue().getBatchRecordVersionId());
    }

    @Test
    void projectCandidate_shouldProjectScheduleBoundaryAndLayoutSnapshots() {
        MesProRouteVersionDO candidate = MesProRouteVersionDO.builder()
                .id(2102L)
                .routeId(9101L)
                .versionNo("V2")
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .routeSnapshotJson("""
                        {
                          "routeId": 9101,
                          "routeCode": "RT-9101-V2",
                          "routeName": "V2 路线",
                          "status": 0,
                          "configSnapshots": {
                            "flowGraph": {
                              "graphVersion": 8,
                              "nodes": [
                                {"sort": 1, "processName": "配液"},
                                {"sort": 2, "processName": "灌装"}
                              ],
                              "edges": [
                                {"sourceSort": 1, "targetSort": 2, "relationType": "NORMAL", "sort": 1}
                              ],
                              "boundaryEdges": [
                                {"boundaryType": "START", "routeProcessSort": 1, "sort": 1},
                                {"boundaryType": "END", "routeProcessSort": 2, "sort": 1}
                              ],
                              "layouts": [
                                {"routeProcessSort": 1, "x": 120, "y": 80, "width": 180, "height": 72},
                                {"routeProcessSort": 2, "x": 380, "y": 80, "width": 180, "height": 72}
                              ]
                            },
                            "products": [],
                            "scheduleConfigs": [
                              {
                                "sort": 1,
                                "capacityMode": "FINITE_HOURLY",
                                "hourlyCapacity": 10.5,
                                "nightShiftEnabled": true,
                                "calendarRuleId": 301,
                                "configVersion": "CFG-V2",
                                "remark": "候选排产配置"
                              }
                            ],
                            "batchUseConfigs": []
                          }
                        }
                        """)
                .build();
        when(processMapper.selectByName("配液")).thenReturn(MesProProcessDO.builder().id(201L).name("配液").build());
        when(processMapper.selectByName("灌装")).thenReturn(MesProProcessDO.builder().id(202L).name("灌装").build());

        service.projectCandidate(candidate);

        verify(routeScheduleConfigMapper).deleteByRouteVersionId(candidate.getId());
        ArgumentCaptor<MesProRouteScheduleConfigDO> scheduleCaptor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper).insert(scheduleCaptor.capture());
        assertEquals(candidate.getId(), scheduleCaptor.getValue().getRouteVersionId());
        assertEquals("FINITE_HOURLY", scheduleCaptor.getValue().getCapacityMode());
        assertEquals(0, scheduleCaptor.getValue().getHourlyCapacity().compareTo(new java.math.BigDecimal("10.5")));
        assertEquals(3001L, scheduleCaptor.getValue().getRouteProcessId());

        ArgumentCaptor<MesProRouteProcessFlowBoundaryEdgeDO> boundaryCaptor =
                ArgumentCaptor.forClass(MesProRouteProcessFlowBoundaryEdgeDO.class);
        verify(boundaryEdgeMapper, org.mockito.Mockito.times(2)).insert(boundaryCaptor.capture());
        assertEquals("START", boundaryCaptor.getAllValues().get(0).getBoundaryType());
        assertEquals(3001L, boundaryCaptor.getAllValues().get(0).getRouteProcessId());
        assertEquals("END", boundaryCaptor.getAllValues().get(1).getBoundaryType());
        assertEquals(3002L, boundaryCaptor.getAllValues().get(1).getRouteProcessId());

        ArgumentCaptor<MesProRouteProcessFlowLayoutDO> layoutCaptor =
                ArgumentCaptor.forClass(MesProRouteProcessFlowLayoutDO.class);
        verify(flowLayoutMapper, org.mockito.Mockito.times(2)).insert(layoutCaptor.capture());
        assertEquals(120, layoutCaptor.getAllValues().get(0).getX());
        assertEquals(3001L, layoutCaptor.getAllValues().get(0).getRouteProcessId());
        assertEquals(380, layoutCaptor.getAllValues().get(1).getX());
        assertEquals(3002L, layoutCaptor.getAllValues().get(1).getRouteProcessId());
    }
}
