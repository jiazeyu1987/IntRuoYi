package cn.iocoder.yudao.module.mes.controller.admin.pro.workorder;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MesProWorkOrderControllerTest {

    @Mock
    private MesProWorkOrderService workOrderService;

    @InjectMocks
    private MesProWorkOrderController controller;

    @Test
    void updateTemporaryFrozenRow_delegatesToService() {
        MesProWorkOrderUpdateTemporaryFrozenReqVO reqVO = new MesProWorkOrderUpdateTemporaryFrozenReqVO();
        reqVO.setId(100L);
        reqVO.setTemporaryFrozen(true);

        CommonResult<Boolean> result = controller.updateWorkOrderTemporaryFrozen(reqVO);

        assertTrue(result.isSuccess());
        assertTrue(result.getData());
        verify(workOrderService).updateWorkOrderTemporaryFrozen(100L, true);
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
