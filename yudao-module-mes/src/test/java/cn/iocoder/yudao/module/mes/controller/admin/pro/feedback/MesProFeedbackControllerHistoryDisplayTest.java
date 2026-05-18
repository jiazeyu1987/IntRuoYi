package cn.iocoder.yudao.module.mes.controller.admin.pro.feedback;

import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.unitmeasure.MesMdUnitMeasureService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.pro.feedback.MesProFeedbackService;
import cn.iocoder.yudao.module.mes.service.pro.feedback.importer.ThirdPartyFeedbackImportService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import cn.iocoder.yudao.module.mes.service.pro.task.MesProTaskService;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProFeedbackControllerHistoryDisplayTest {

    @Mock
    private MesProFeedbackService feedbackService;
    @Mock
    private MesMdWorkstationService workstationService;
    @Mock
    private MesProRouteService routeService;
    @Mock
    private MesProProcessService processService;
    @Mock
    private MesProWorkOrderService workOrderService;
    @Mock
    private MesMdItemService itemService;
    @Mock
    private MesMdUnitMeasureService unitMeasureService;
    @Mock
    private MesProRouteProcessService routeProcessService;
    @Mock
    private MesProTaskService taskService;
    @Mock
    private AdminUserApi adminUserApi;
    @Mock
    private ThirdPartyFeedbackImportService thirdPartyFeedbackImportService;

    @InjectMocks
    private MesProFeedbackController controller;

    @Test
    @SuppressWarnings("unchecked")
    void buildFeedbackRespVOList_usesIgnoreDeletedRouteDataForHistoryRows() throws Exception {
        MesProFeedbackDO feedback = new MesProFeedbackDO();
        feedback.setId(1L);
        feedback.setRouteId(11L);
        feedback.setProcessId(22L);

        MesProRouteDO deletedRoute = new MesProRouteDO();
        deletedRoute.setId(11L);
        deletedRoute.setCode("TPFBRT-DELETED");

        MesProRouteProcessDO deletedRouteProcess = new MesProRouteProcessDO();
        deletedRouteProcess.setRouteId(11L);
        deletedRouteProcess.setProcessId(22L);
        deletedRouteProcess.setCheckFlag(Boolean.TRUE);

        when(taskService.getTaskMap(anyCollection())).thenReturn(Collections.emptyMap());
        when(itemService.getItemMap(anyCollection())).thenReturn(Collections.emptyMap());
        when(unitMeasureService.getUnitMeasureMap(anyCollection())).thenReturn(Collections.emptyMap());
        when(workOrderService.getWorkOrderMap(anyCollection())).thenReturn(Collections.emptyMap());
        when(workstationService.getWorkstationMap(anyCollection())).thenReturn(Collections.emptyMap());
        when(routeService.getRouteMapIgnoreDeleted(Set.of(11L))).thenReturn(Map.of(11L, deletedRoute));
        when(processService.getProcessMap(anyCollection())).thenReturn(Collections.emptyMap());
        when(routeProcessService.getRouteProcessListByRouteIdsIgnoreDeleted(Set.of(11L)))
                .thenReturn(List.of(deletedRouteProcess));
        when(adminUserApi.getUserMap(anyCollection())).thenReturn(Collections.emptyMap());

        Method method = MesProFeedbackController.class.getDeclaredMethod("buildFeedbackRespVOList", List.class);
        method.setAccessible(true);

        List<?> result = (List<?>) method.invoke(controller, List.of(feedback));
        assertEquals(1, result.size());

        Object vo = result.get(0);
        Method getRouteCode = vo.getClass().getMethod("getRouteCode");
        Method getCheckFlag = vo.getClass().getMethod("getCheckFlag");

        assertEquals("TPFBRT-DELETED", getRouteCode.invoke(vo));
        assertTrue((Boolean) getCheckFlag.invoke(vo));
        verify(routeService).getRouteMapIgnoreDeleted(Set.of(11L));
        verify(routeProcessService).getRouteProcessListByRouteIdsIgnoreDeleted(Set.of(11L));
    }
}
