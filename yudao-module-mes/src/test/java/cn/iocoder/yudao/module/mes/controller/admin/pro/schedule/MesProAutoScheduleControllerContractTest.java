package cn.iocoder.yudao.module.mes.controller.admin.pro.schedule;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.MesProAutoScheduleDependencyReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.task.vo.GanttLinkRespVO;
import cn.iocoder.yudao.module.mes.service.pro.schedule.MesProAutoScheduleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProAutoScheduleControllerContractTest {

    @Mock
    private MesProAutoScheduleService autoScheduleService;

    @InjectMocks
    private MesProAutoScheduleController controller;

    @Test
    void dependencies_shouldAcceptPostJsonBodyForLargeWorkOrderScopes() throws Exception {
        Method method = MesProAutoScheduleController.class.getDeclaredMethod(
                "getDependencies", MesProAutoScheduleDependencyReqVO.class);

        assertArrayEquals(new String[]{"/dependencies"}, method.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasAnyPermissions('mes:pro-task:query', 'mes:pro-schedule-order:query')",
                method.getAnnotation(PreAuthorize.class).value());
        assertTrue(hasParameterAnnotation(method, 0, RequestBody.class));

        MesProAutoScheduleDependencyReqVO reqVO = new MesProAutoScheduleDependencyReqVO();
        reqVO.setWorkOrderIds(List.of(1L, 2L, 3L));
        reqVO.setTaskIds(List.of(10L, 11L));
        List<GanttLinkRespVO> links = List.of(new GanttLinkRespVO());
        when(autoScheduleService.getDependencies(reqVO.getWorkOrderIds(), reqVO.getTaskIds())).thenReturn(links);

        CommonResult<List<GanttLinkRespVO>> response = controller.getDependencies(reqVO);

        assertEquals(0, response.getCode());
        assertEquals(links, response.getData());
        verify(autoScheduleService).getDependencies(reqVO.getWorkOrderIds(), reqVO.getTaskIds());
    }

    @Test
    void latestReplanExplanation_shouldUseWorkbenchQueryPermission() throws Exception {
        Method method = MesProAutoScheduleController.class.getDeclaredMethod("getLatestReplanExplanation");

        assertArrayEquals(new String[]{"/replan/explanation/latest"}, method.getAnnotation(GetMapping.class).value());
        assertEquals("@ss.hasPermission('mes:pro-scheduler-workbench:query')",
                method.getAnnotation(PreAuthorize.class).value());
    }

    private boolean hasParameterAnnotation(
            Method method, int parameterIndex, Class<? extends Annotation> annotationType) {
        for (Annotation annotation : method.getParameterAnnotations()[parameterIndex]) {
            if (annotation.annotationType().equals(annotationType)) {
                return true;
            }
        }
        return false;
    }

}
