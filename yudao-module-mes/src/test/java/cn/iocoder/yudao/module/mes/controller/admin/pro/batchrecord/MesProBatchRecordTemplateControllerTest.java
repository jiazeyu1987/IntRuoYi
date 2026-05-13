package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportParseRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplatePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateUpdateReqVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordTemplateImportService;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordTemplateService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProBatchRecordTemplateControllerTest {

    @Mock
    private MesProBatchRecordTemplateImportService importService;
    @Mock
    private MesProBatchRecordTemplateService templateService;

    @InjectMocks
    private MesProBatchRecordTemplateImportController importController;
    @InjectMocks
    private MesProBatchRecordTemplateController templateController;

    @Test
    void importParseAndCommit_delegateToServiceWithLockedContractShape() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "pressure-pump-record.doc", "application/msword",
                new byte[]{1, 2, 3});
        MesProBatchRecordTemplateImportParseRespVO parseRespVO = new MesProBatchRecordTemplateImportParseRespVO();
        when(importService.parseImportPreview(any())).thenReturn(parseRespVO);

        CommonResult<MesProBatchRecordTemplateImportParseRespVO> parseResult = importController.parse(file);

        assertTrue(parseResult.isSuccess());
        assertSame(parseRespVO, parseResult.getData());
        verify(importService).parseImportPreview(eq(file));

        MesProBatchRecordTemplateImportCommitReqVO reqVO = new MesProBatchRecordTemplateImportCommitReqVO();
        when(importService.commitImport(reqVO))
                .thenReturn(new MesProBatchRecordTemplateImportCommitRespVO().setCreatedCount(1));

        CommonResult<MesProBatchRecordTemplateImportCommitRespVO> commitResult = importController.commit(reqVO);

        assertTrue(commitResult.isSuccess());
        assertEquals(1, commitResult.getData().getCreatedCount());
        verify(importService).commitImport(reqVO);
    }

    @Test
    void pageGetUpdateDelete_delegateToService() {
        MesProBatchRecordTemplateRespVO respVO = new MesProBatchRecordTemplateRespVO();
        when(templateService.getBatchRecordTemplate(1L)).thenReturn(respVO);
        when(templateService.getBatchRecordTemplatePage(any()))
                .thenReturn(new PageResult<>(List.of(respVO), 1L));

        assertSame(respVO, templateController.getTemplate(1L).getData());
        assertEquals(1L, templateController.getTemplatePage(new MesProBatchRecordTemplatePageReqVO()).getData().getTotal());

        MesProBatchRecordTemplateUpdateReqVO updateReqVO = new MesProBatchRecordTemplateUpdateReqVO();
        CommonResult<Boolean> updateResult = templateController.updateTemplate(updateReqVO);
        CommonResult<Boolean> deleteResult = templateController.deleteTemplate(1L);

        assertTrue(updateResult.getData());
        assertTrue(deleteResult.getData());
        verify(templateService).updateBatchRecordTemplate(updateReqVO);
        verify(templateService).deleteBatchRecordTemplate(1L);
    }

    @Test
    void contractMappings_matchLockedPhaseOneEndpoints() throws Exception {
        Method parseMethod = MesProBatchRecordTemplateImportController.class.getDeclaredMethod("parse",
                org.springframework.web.multipart.MultipartFile.class);
        assertArrayEquals(new String[]{"/parse"}, parseMethod.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('mes:pro-batch-record-template:import')",
                parseMethod.getAnnotation(PreAuthorize.class).value());
        assertEquals("file", parseMethod.getParameters()[0].getAnnotation(RequestParam.class).value());

        Method commitMethod = MesProBatchRecordTemplateImportController.class.getDeclaredMethod("commit",
                MesProBatchRecordTemplateImportCommitReqVO.class);
        assertArrayEquals(new String[]{"/commit"}, commitMethod.getAnnotation(PostMapping.class).value());

        Method pageMethod = MesProBatchRecordTemplateController.class.getDeclaredMethod("getTemplatePage",
                MesProBatchRecordTemplatePageReqVO.class);
        assertArrayEquals(new String[]{"/page"}, pageMethod.getAnnotation(GetMapping.class).value());

        Method getMethod = MesProBatchRecordTemplateController.class.getDeclaredMethod("getTemplate", Long.class);
        assertArrayEquals(new String[]{"/get"}, getMethod.getAnnotation(GetMapping.class).value());

        Method updateMethod = MesProBatchRecordTemplateController.class.getDeclaredMethod("updateTemplate",
                MesProBatchRecordTemplateUpdateReqVO.class);
        assertArrayEquals(new String[]{"/update"}, updateMethod.getAnnotation(PutMapping.class).value());

        Method deleteMethod = MesProBatchRecordTemplateController.class.getDeclaredMethod("deleteTemplate", Long.class);
        assertArrayEquals(new String[]{"/delete"}, deleteMethod.getAnnotation(DeleteMapping.class).value());
    }
}
