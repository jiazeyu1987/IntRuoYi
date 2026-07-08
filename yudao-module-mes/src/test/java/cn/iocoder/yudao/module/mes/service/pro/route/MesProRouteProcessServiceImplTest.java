package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteProcessServiceImplTest {

    @InjectMocks
    private MesProRouteProcessServiceImpl routeProcessService;

    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProRouteProductService routeProductService;
    @Mock
    private MesProProcessService processService;
    @Mock
    private MesProRouteService routeService;
    @Mock
    private MesProRouteProcessFlowService routeProcessFlowService;

    @Test
    void deleteRouteProcess_shouldCleanupFlowEdgesAndLayoutForDeletedProcess() {
        Long routeId = 9101L;
        Long routeProcessId = 9102L;
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(routeProcessId)
                .routeId(routeId)
                .processId(9103L)
                .sort(1)
                .build();
        when(routeProcessMapper.selectById(routeProcessId)).thenReturn(routeProcess);
        when(routeProcessMapper.selectListByRouteId(routeId)).thenReturn(List.of());

        routeProcessService.deleteRouteProcess(routeProcessId);

        verify(routeProcessMapper).deleteById(routeProcessId);
        verify(routeProcessFlowService).deleteByRouteProcessId(routeId, routeProcessId);
        verify(routeService).maintainRouteVersionAfterProcessChange(routeId);
    }
}
