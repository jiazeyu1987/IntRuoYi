package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseProcessConfigMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteUseTypeEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_TYPE_INVALID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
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

    @Test
    void getRouteUseProcessConfigList_shouldDeriveBatchDefaultsFromBaseRouteProcessWhenNoUseConfigExists() {
        MesProRouteDO route = MesProRouteDO.builder().id(10L).code("ROUTE-1").name("Route1").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(100L).routeId(10L).processId(1000L).sort(1).batchRecordReportId("BASE-REPORT").build();
        MesProProcessDO process = MesProProcessDO.builder().id(1000L).code("B010").name("吹球囊成型").build();
        when(routeMapper.selectById(10L)).thenReturn(route);
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(routeProcess));
        doReturn(List.of(process)).when(processMapper).selectBatchIds(anyCollection());
        when(routeUseProcessConfigMapper.selectListByRouteIdAndUseType(10L, MesProRouteUseTypeEnum.BATCH.getType()))
                .thenReturn(List.of());

        List<MesProRouteUseProcessConfigRespVO> list =
                service.getRouteUseProcessConfigList(10L, MesProRouteUseTypeEnum.BATCH.getType());

        assertEquals(1, list.size());
        assertEquals(100L, list.get(0).getRouteProcessId());
        assertEquals("B010", list.get(0).getProcessCode());
        assertEquals(Boolean.TRUE, list.get(0).getEnabled());
        assertEquals("BASE-REPORT", list.get(0).getBatchRecordReportId());
    }

    @Test
    void getRouteUseProcessConfigList_shouldDeriveFromCurrentRouteProcessesAndIgnoreStaleConfig() {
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
                .batchRecordReportId("BATCH-REPORT-1")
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

        List<MesProRouteUseProcessConfigRespVO> list =
                service.getRouteUseProcessConfigList(10L, MesProRouteUseTypeEnum.BATCH.getType());

        assertEquals(2, list.size());
        assertEquals(100L, list.get(0).getRouteProcessId());
        assertEquals("B010", list.get(0).getProcessCode());
        assertEquals(Boolean.FALSE, list.get(0).getEnabled());
        assertEquals("BATCH-REPORT-1", list.get(0).getBatchRecordReportId());
        assertEquals("隐藏首道工序", list.get(0).getRemark());
        assertEquals(101L, list.get(1).getRouteProcessId());
        assertEquals("B020", list.get(1).getProcessCode());
        assertEquals(Boolean.TRUE, list.get(1).getEnabled());
        assertEquals("BASE-REPORT-2", list.get(1).getBatchRecordReportId());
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
        processConfig.setBatchRecordReportId("BATCH-REPORT-1");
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
        assertEquals("BATCH-REPORT-1", saved.getBatchRecordReportId());
        verify(routeUseProcessConfigMapper, never()).updateById(any(MesProRouteUseProcessConfigDO.class));
    }

    @Test
    void getRouteUseProcessConfigList_shouldRejectInvalidUseType() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.getRouteUseProcessConfigList(10L, "UNKNOWN"));
        assertEquals(PRO_ROUTE_USE_TYPE_INVALID.getCode(), ex.getCode());
    }

}
