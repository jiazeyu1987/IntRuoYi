package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSaveDraftReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSubmitReqVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProBatchRecordExecutionControllerTest {

    @Mock
    private MesProBatchRecordExecutionService executionService;

    @InjectMocks
    private MesProBatchRecordExecutionController executionController;

    @Test
    void createPageGetSaveDraftSubmit_delegateToService() {
        MesProBatchRecordExecutionCreateRespVO createRespVO = new MesProBatchRecordExecutionCreateRespVO()
                .setId(1L).setExecutionCode("BRE001").setStatus(0);
        when(executionService.createBatchRecordExecution(any())).thenReturn(createRespVO);

        CommonResult<MesProBatchRecordExecutionCreateRespVO> createResult =
                executionController.createExecution(new MesProBatchRecordExecutionCreateReqVO());
        assertTrue(createResult.isSuccess());
        assertSame(createRespVO, createResult.getData());

        MesProBatchRecordExecutionRespVO detail = new MesProBatchRecordExecutionRespVO();
        when(executionService.getBatchRecordExecution(1L)).thenReturn(detail);
        when(executionService.getBatchRecordExecutionPage(any()))
                .thenReturn(new PageResult<>(List.of(detail), 1L));

        assertSame(detail, executionController.getExecution(1L).getData());
        assertEquals(1L, executionController.getExecutionPage(new MesProBatchRecordExecutionPageReqVO())
                .getData().getTotal());

        MesProBatchRecordExecutionSaveDraftReqVO saveDraftReqVO = new MesProBatchRecordExecutionSaveDraftReqVO();
        CommonResult<Boolean> saveResult = executionController.saveDraft(saveDraftReqVO);
        assertTrue(saveResult.getData());
        verify(executionService).saveBatchRecordExecutionDraft(saveDraftReqVO);

        MesProBatchRecordExecutionSubmitReqVO submitReqVO = new MesProBatchRecordExecutionSubmitReqVO().setId(1L);
        CommonResult<Boolean> submitResult = executionController.submit(submitReqVO);
        assertTrue(submitResult.getData());
        verify(executionService).submitBatchRecordExecution(1L);
    }

    @Test
    void contractMappings_matchLockedPhaseTwoEndpoints() throws Exception {
        Method createMethod = MesProBatchRecordExecutionController.class.getDeclaredMethod("createExecution",
                MesProBatchRecordExecutionCreateReqVO.class);
        assertArrayEquals(new String[]{"/create"}, createMethod.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('mes:pro-batch-record-execution:create')",
                createMethod.getAnnotation(PreAuthorize.class).value());

        Method pageMethod = MesProBatchRecordExecutionController.class.getDeclaredMethod("getExecutionPage",
                MesProBatchRecordExecutionPageReqVO.class);
        assertArrayEquals(new String[]{"/page"}, pageMethod.getAnnotation(GetMapping.class).value());

        Method getMethod = MesProBatchRecordExecutionController.class.getDeclaredMethod("getExecution", Long.class);
        assertArrayEquals(new String[]{"/get"}, getMethod.getAnnotation(GetMapping.class).value());
        assertEquals("id", getMethod.getParameters()[0].getAnnotation(RequestParam.class).value());

        Method saveDraftMethod = MesProBatchRecordExecutionController.class.getDeclaredMethod("saveDraft",
                MesProBatchRecordExecutionSaveDraftReqVO.class);
        assertArrayEquals(new String[]{"/save-draft"}, saveDraftMethod.getAnnotation(PutMapping.class).value());

        Method submitMethod = MesProBatchRecordExecutionController.class.getDeclaredMethod("submit",
                MesProBatchRecordExecutionSubmitReqVO.class);
        assertArrayEquals(new String[]{"/submit"}, submitMethod.getAnnotation(PutMapping.class).value());
    }
}
