package cn.iocoder.yudao.module.mes.controller.admin.pro.route;

import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseConfigSaveReqVO;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MesProRouteUseConfigControllerPermissionTest {

    @Test
    void processConfigList_allowsRouteAndProcessUseRouteQueryPermissions() throws Exception {
        Method method = MesProRouteUseConfigController.class.getDeclaredMethod(
                "getRouteUseProcessConfigList", Long.class, String.class);

        assertEquals(
                "@ss.hasAnyPermissions('mes:pro-route:query', 'mes:pro-schedule-order:query', 'mes:pro-schedule-route:query', 'mes:pro-batch-record-route:query')",
                method.getAnnotation(PreAuthorize.class).value());
    }

    @Test
    void save_allowsOnlyOriginalRouteOrProcessUseRouteUpdatePermissions() throws Exception {
        Method method = MesProRouteUseConfigController.class.getDeclaredMethod(
                "saveRouteUseConfig", MesProRouteUseConfigSaveReqVO.class);

        assertEquals(
                "@ss.hasAnyPermissions('mes:pro-route:update', 'mes:pro-schedule-order:create', 'mes:pro-schedule-route:update', 'mes:pro-batch-record-route:update')",
                method.getAnnotation(PreAuthorize.class).value());
    }
}
