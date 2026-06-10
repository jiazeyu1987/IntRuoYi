package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionCloseReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionOpenOrCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionReviewTimelineRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionTaskOpenReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionTaskOpenRespVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProEdhrBatchExecutionControllerTest {

    @Mock
    private MesProEdhrBatchExecutionService batchExecutionService;
    @InjectMocks
    private MesProEdhrBatchExecutionController controller;

    @Test
    void listGetOpenTaskAndClose_delegateToService() {
        EdhrBatchExecutionRespVO batch = new EdhrBatchExecutionRespVO().setId(1L).setBatchCode("BATCH-1");
        when(batchExecutionService.getPage(any())).thenReturn(new PageResult<>(List.of(batch), 1L));
        when(batchExecutionService.get(1L)).thenReturn(batch);
        when(batchExecutionService.openOrCreate(any())).thenReturn(batch);
        when(batchExecutionService.close(any())).thenReturn(batch);
        when(batchExecutionService.getReviewTimeline(1L)).thenReturn(new EdhrBatchExecutionReviewTimelineRespVO()
                .setBatchExecutionId(1L));
        EdhrBatchExecutionTaskOpenRespVO taskOpen = new EdhrBatchExecutionTaskOpenRespVO()
                .setTaskId(11L)
                .setExecutionId(22L);
        when(batchExecutionService.openTask(any())).thenReturn(taskOpen);

        assertSame(batch, controller.getPage(new EdhrBatchExecutionPageReqVO()).getData().getList().get(0));
        assertSame(batch, controller.get(1L).getData());
        assertSame(batch, controller.openOrCreate(new EdhrBatchExecutionOpenOrCreateReqVO()).getData());
        assertSame(taskOpen, controller.openTask(new EdhrBatchExecutionTaskOpenReqVO()).getData());
        assertSame(batch, controller.close(new EdhrBatchExecutionCloseReqVO()).getData());
        assertEquals(1L, controller.reviewTimeline(1L).getData().getBatchExecutionId());

        verify(batchExecutionService).close(any());
        verify(batchExecutionService).getReviewTimeline(1L);
    }

    @Test
    void contractMappings_matchBatchExecutionEndpointsAndPermissions() throws Exception {
        Method page = MesProEdhrBatchExecutionController.class.getDeclaredMethod("getPage",
                EdhrBatchExecutionPageReqVO.class);
        assertArrayEquals(new String[]{"/page"}, page.getAnnotation(GetMapping.class).value());
        assertEquals("@ss.hasPermission('mes:pro-edhr-batch-execution:query')",
                page.getAnnotation(PreAuthorize.class).value());

        Method get = MesProEdhrBatchExecutionController.class.getDeclaredMethod("get", Long.class);
        assertArrayEquals(new String[]{"/get"}, get.getAnnotation(GetMapping.class).value());
        assertEquals("id", get.getParameters()[0].getAnnotation(RequestParam.class).value());

        Method open = MesProEdhrBatchExecutionController.class.getDeclaredMethod("openOrCreate",
                EdhrBatchExecutionOpenOrCreateReqVO.class);
        assertArrayEquals(new String[]{"/open-or-create"}, open.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('mes:pro-edhr-batch-execution:create')",
                open.getAnnotation(PreAuthorize.class).value());

        Method openTask = MesProEdhrBatchExecutionController.class.getDeclaredMethod("openTask",
                EdhrBatchExecutionTaskOpenReqVO.class);
        assertArrayEquals(new String[]{"/task/open"}, openTask.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('mes:pro-edhr-batch-execution:update')",
                openTask.getAnnotation(PreAuthorize.class).value());

        Method close = MesProEdhrBatchExecutionController.class.getDeclaredMethod("close",
                EdhrBatchExecutionCloseReqVO.class);
        assertArrayEquals(new String[]{"/close"}, close.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('mes:pro-edhr-batch-execution:close')",
                close.getAnnotation(PreAuthorize.class).value());

        Method reviewTimeline = MesProEdhrBatchExecutionController.class.getDeclaredMethod("reviewTimeline",
                Long.class);
        assertArrayEquals(new String[]{"/review-timeline"}, reviewTimeline.getAnnotation(GetMapping.class).value());
        assertEquals("id", reviewTimeline.getParameters()[0].getAnnotation(RequestParam.class).value());
        assertEquals("@ss.hasPermission('mes:pro-edhr-batch-execution:query')",
                reviewTimeline.getAnnotation(PreAuthorize.class).value());
    }

    @Test
    void reviewTimelineVo_exposesExecutionSignatureRecords() throws Exception {
        EdhrBatchExecutionReviewTimelineRespVO.ExecutionReview.class.getDeclaredMethod("getSignatureRecords");
        EdhrBatchExecutionReviewTimelineRespVO.ExecutionReview.class.getDeclaredMethod("setSignatureRecords",
                List.class);
        EdhrBatchExecutionReviewTimelineRespVO.SignatureRecord.class.getDeclaredMethod("getExecutionId");
        EdhrBatchExecutionReviewTimelineRespVO.SignatureRecord.class.getDeclaredMethod("getExecutionCode");
    }

    @Test
    void reviewTimelineVo_exposesSignatureCellMarkers() throws Exception {
        EdhrBatchExecutionReviewTimelineRespVO.FormViewModel.class.getDeclaredMethod("getSignatureCellMarkers");
        EdhrBatchExecutionReviewTimelineRespVO.FormViewModel.class.getDeclaredMethod("setSignatureCellMarkers",
                List.class);
        EdhrBatchExecutionReviewTimelineRespVO.SignatureCellMarker.class.getDeclaredMethod("getRowIndex");
        EdhrBatchExecutionReviewTimelineRespVO.SignatureCellMarker.class.getDeclaredMethod("getColumnIndex");
        EdhrBatchExecutionReviewTimelineRespVO.SignatureCellMarker.class.getDeclaredMethod("getActionType");
    }
}
