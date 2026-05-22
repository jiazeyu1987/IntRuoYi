package cn.iocoder.yudao.module.mes.controller.admin.pro.route;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.process.MesProRouteProcessRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteProcessControllerWorkstationViewTest {

    @Mock
    private MesProRouteProcessService routeProcessService;
    @Mock
    private MesProProcessService processService;
    @Mock
    private MesMdWorkstationService workstationService;
    @Mock
    private MesProBatchRecordReportMapper batchRecordReportMapper;
    @InjectMocks
    private MesProRouteProcessController controller;

    @Test
    void getRouteProcessListByRoute_returnsWorkstationFieldsWhenPresent() {
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(1L).routeId(10L).processId(101L).sort(1).build();
        when(routeProcessService.getRouteProcessListByRouteId(10L)).thenReturn(List.of(routeProcess));
        when(processService.getProcessList(any()))
                .thenReturn(List.of(MesProProcessDO.builder().id(101L).code("P101").name("吹球囊成型").build()));
        when(workstationService.getWorkstationListByProcessIds(any()))
                .thenReturn(List.of(MesMdWorkstationDO.builder().id(201L).processId(101L)
                        .code("WS-P101").name("吹球囊成型-工位").build()));

        CommonResult<List<MesProRouteProcessRespVO>> response = controller.getRouteProcessListByRoute(10L);

        MesProRouteProcessRespVO vo = response.getData().get(0);
        assertEquals(201L, vo.getWorkstationId());
        assertEquals("WS-P101", vo.getWorkstationCode());
        assertEquals("吹球囊成型-工位", vo.getWorkstationName());
    }

    @Test
    void getRouteProcessListByRoute_keepsWorkstationFieldsEmptyWhenAbsent() {
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(2L).routeId(11L).processId(102L).sort(1).build();
        when(routeProcessService.getRouteProcessListByRouteId(11L)).thenReturn(List.of(routeProcess));
        when(processService.getProcessList(any()))
                .thenReturn(List.of(MesProProcessDO.builder().id(102L).code("P102").name("无工位工序").build()));
        when(workstationService.getWorkstationListByProcessIds(any())).thenReturn(List.of());

        CommonResult<List<MesProRouteProcessRespVO>> response = controller.getRouteProcessListByRoute(11L);

        MesProRouteProcessRespVO vo = response.getData().get(0);
        assertNull(vo.getWorkstationId());
        assertNull(vo.getWorkstationCode());
        assertNull(vo.getWorkstationName());
    }

    @Test
    void getRouteProcessListByRoute_returnsBatchRecordFieldsWhenBound() {
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(3L).routeId(12L).processId(103L).sort(1)
                .batchRecordReportId("ebr-report-1")
                .build();
        when(routeProcessService.getRouteProcessListByRouteId(12L)).thenReturn(List.of(routeProcess));
        when(processService.getProcessList(any()))
                .thenReturn(List.of(MesProProcessDO.builder().id(103L).code("P103").name("焊接").build()));
        when(workstationService.getWorkstationListByProcessIds(any())).thenReturn(List.of());
        when(batchRecordReportMapper.selectListByReportIds(any()))
                .thenReturn(List.of(report("ebr-report-1", "EBR_A_T01", "电子批记录[A]-表1")));

        CommonResult<List<MesProRouteProcessRespVO>> response = controller.getRouteProcessListByRoute(12L);

        MesProRouteProcessRespVO vo = response.getData().get(0);
        assertEquals("ebr-report-1", vo.getBatchRecordReportId());
        assertEquals("EBR_A_T01", vo.getBatchRecordReportCode());
        assertEquals("电子批记录[A]-表1", vo.getBatchRecordReportName());
    }

    private MesProBatchRecordReportDO report(String reportId, String reportCode, String reportName) {
        MesProBatchRecordReportDO report = new MesProBatchRecordReportDO();
        report.setReportId(reportId);
        report.setReportCode(reportCode);
        report.setReportName(reportName);
        return report;
    }
}
