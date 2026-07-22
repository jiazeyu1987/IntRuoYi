package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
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
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductBomMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MesProRouteVersionPublishProjectionServiceImplTest {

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
    private MesProRouteProductBomMapper routeProductBomMapper;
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

    @Test
    void projectCandidate_shouldPreserveProcessFlagsFromSnapshotNodes() {
        MesProRouteVersionDO candidate = MesProRouteVersionDO.builder()
                .id(9201L)
                .routeId(9001L)
                .versionNo("V2")
                .routeSnapshotJson("""
                        {
                          "routeId": 9001,
                          "routeCode": "RT-PUBLISH-FLAGS",
                          "routeName": "发布保留工序标记",
                          "status": 1,
                          "configSnapshots": {
                            "flowGraph": {
                              "graphVersion": 3,
                              "nodes": [
                                {
                                  "routeProcessId": 9301,
                                  "processId": 9401,
                                  "sort": 1,
                                  "keyFlag": true,
                                  "checkFlag": true
                                }
                              ],
                              "edges": [],
                              "boundaryEdges": [],
                              "layouts": []
                            },
                            "products": [],
                            "productBoms": [],
                            "scheduleConfigs": [],
                            "batchUseConfigs": [],
                            "scheduleUseConfigs": []
                          }
                        }
                        """)
                .build();
        doAnswer(invocation -> {
            MesProRouteProcessDO process = invocation.getArgument(0);
            process.setId(9501L);
            return 1;
        }).when(routeProcessMapper).insert(any(MesProRouteProcessDO.class));

        service.projectCandidate(candidate);

        ArgumentCaptor<MesProRouteProcessDO> processCaptor =
                ArgumentCaptor.forClass(MesProRouteProcessDO.class);
        verify(routeProcessMapper).insert(processCaptor.capture());
        MesProRouteProcessDO inserted = processCaptor.getValue();
        assertEquals(Boolean.TRUE, inserted.getKeyFlag());
        assertEquals(Boolean.TRUE, inserted.getCheckFlag());
    }

    @Test
    void projectCandidate_shouldNormalizeBatchRecordDefaultsFromSnapshotReports() {
        MesProRouteVersionDO candidate = MesProRouteVersionDO.builder()
                .id(9202L)
                .routeId(9002L)
                .versionNo("V3")
                .routeSnapshotJson("""
                        {
                          "routeId": 9002,
                          "routeCode": "RT-PUBLISH-BATCH-DEFAULTS",
                          "routeName": "发布批记录默认字段",
                          "status": 1,
                          "configSnapshots": {
                            "flowGraph": {
                              "graphVersion": 3,
                              "nodes": [
                                {
                                  "routeProcessId": 9302,
                                  "processId": 9402,
                                  "sort": 1
                                }
                              ],
                              "edges": [],
                              "boundaryEdges": [],
                              "layouts": []
                            },
                            "products": [],
                            "productBoms": [],
                            "scheduleConfigs": [],
                            "batchUseConfigs": [
                              {
                                "routeProcessId": 9302,
                                "executionMode": "SEQUENTIAL",
                                "batchRecordReports": [
                                  {
                                    "batchRecordReportId": "RPT-IPQC-DEFAULTS",
                                    "formSlotType": "PROCESS_INSPECTION",
                                    "instanceScope": "BATCH_SHARED",
                                    "sharedFormKey": "IPQC_SHARED",
                                    "fillableScopeJson": "{\\"ranges\\":[{\\"sourceTableIndex\\":0,\\"startRow\\":0,\\"endRow\\":1}]}",
                                    "requiredPolicy": "OPTIONAL",
                                    "reportSort": 2
                                  }
                                ]
                              }
                            ],
                            "scheduleUseConfigs": []
                          }
                        }
                        """)
                .build();
        doAnswer(invocation -> {
            MesProRouteProcessDO process = invocation.getArgument(0);
            process.setId(9502L);
            return 1;
        }).when(routeProcessMapper).insert(any(MesProRouteProcessDO.class));

        service.projectCandidate(candidate);

        ArgumentCaptor<MesProRouteFlowProcessBatchRecordDO> batchRecordCaptor =
                ArgumentCaptor.forClass(MesProRouteFlowProcessBatchRecordDO.class);
        verify(routeFlowProcessBatchRecordMapper).insert(batchRecordCaptor.capture());
        MesProRouteFlowProcessBatchRecordDO inserted = batchRecordCaptor.getValue();
        assertEquals("RPT-IPQC-DEFAULTS", inserted.getBatchRecordReportId());
        assertEquals("PROCESS_INSPECTION", inserted.getFormSlotType());
        assertEquals("BATCH_SHARED", inserted.getInstanceScope());
        assertEquals("INTERNAL_RECORD", inserted.getRecordCategory());
        assertEquals("INTERNAL_TRACE", inserted.getValidationProfile());
        assertEquals("OPTIONAL", inserted.getRequiredPolicy());
        assertEquals("QUALITY", inserted.getOwnerRoleKey());
        assertEquals("FINAL_DHR", inserted.getArchiveVisibility());
    }
}
