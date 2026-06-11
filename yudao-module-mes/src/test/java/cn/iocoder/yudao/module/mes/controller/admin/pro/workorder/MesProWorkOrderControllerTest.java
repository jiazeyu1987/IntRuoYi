package cn.iocoder.yudao.module.mes.controller.admin.pro.workorder;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.MesProWorkOrderSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.MesProWorkOrderTemporaryFreezeReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.MesProWorkOrderUpdateTemporaryFrozenReqVO;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PutMapping;

import java.lang.reflect.Method;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_WORK_ORDER_MANUAL_OPERATION_FORBIDDEN;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class MesProWorkOrderControllerTest {

    @Mock
    private MesProWorkOrderService workOrderService;

    @InjectMocks
    private MesProWorkOrderController controller;

    @Test
    void manualWriteEndpoints_rejectAndDoNotCallService() {
        MesProWorkOrderUpdateTemporaryFrozenReqVO reqVO = new MesProWorkOrderUpdateTemporaryFrozenReqVO();
        reqVO.setId(100L);
        reqVO.setTemporaryFrozen(true);
        MesProWorkOrderTemporaryFreezeReqVO freezeReqVO = new MesProWorkOrderTemporaryFreezeReqVO();
        freezeReqVO.setEnabled(true);

        assertManualWriteForbidden(() -> controller.createWorkOrder(new MesProWorkOrderSaveReqVO()));
        assertManualWriteForbidden(() -> controller.updateWorkOrder(new MesProWorkOrderSaveReqVO()));
        assertManualWriteForbidden(() -> controller.deleteWorkOrder(100L));
        assertManualWriteForbidden(() -> controller.updateTemporaryFreeze(freezeReqVO));
        assertManualWriteForbidden(() -> controller.updateWorkOrderTemporaryFrozen(reqVO));
        assertManualWriteForbidden(() -> controller.confirmWorkOrder(100L));
        assertManualWriteForbidden(() -> controller.finishWorkOrder(100L));
        assertManualWriteForbidden(() -> controller.cancelWorkOrder(100L));

        verifyNoInteractions(workOrderService);
    }

    private void assertManualWriteForbidden(Runnable runnable) {
        ServiceException exception = assertThrows(ServiceException.class, runnable::run);
        assertEquals(PRO_WORK_ORDER_MANUAL_OPERATION_FORBIDDEN.getCode(), exception.getCode());
        assertTrue(exception.getMessage().contains("生产工单由金蝶同步生成"));
    }

    @Test
    void contractMappings_exposeRowTemporaryFreezeEndpoint() throws Exception {
        Method method = MesProWorkOrderController.class.getDeclaredMethod(
                "updateWorkOrderTemporaryFrozen",
                MesProWorkOrderUpdateTemporaryFrozenReqVO.class);

        assertArrayEquals(new String[]{"/update-temporary-frozen"}, method.getAnnotation(PutMapping.class).value());
        assertEquals("@ss.hasPermission('mes:pro-work-order:update')",
                method.getAnnotation(PreAuthorize.class).value());
    }
}
