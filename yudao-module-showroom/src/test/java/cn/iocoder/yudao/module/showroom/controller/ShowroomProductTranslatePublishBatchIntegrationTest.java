package cn.iocoder.yudao.module.showroom.controller;

import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomProductTranslatePublishBatchIntegrationTest {

    @Test
    void controllerShouldExposeTranslatePublishBatchEndpointsAndContracts() {
        assertTrue(hasMethod(ShowroomAdminController.class, "startBatchTranslatePublishProducts"));
        assertTrue(hasMethod(ShowroomAdminController.class, "getProductBatchTranslatePublishStatus"));
        assertTrue(Arrays.stream(ShowroomAdminController.class.getDeclaredClasses())
                .anyMatch(type -> type.getSimpleName().equals("ProductTranslatePublishBatchTaskRespVO")));
    }

    @Test
    void runtimeShouldExposeTranslatePublishBatchTaskEntryPoints() {
        assertTrue(hasMethod(ShowroomApiRuntime.class, "startBatchTranslatePublishProducts"));
        assertTrue(hasMethod(ShowroomApiRuntime.class, "getProductBatchTranslatePublishStatus"));
    }

    private static boolean hasMethod(Class<?> type, String name) {
        for (Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }
}
