package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledPreviewWatermarkOverlayRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledPreviewWatermarkRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadPreviewReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadRespVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.mock.web.MockMultipartFile;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_UPLOAD_PREVIEW_PDF_ONLY;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

class DccControlledFileUploadApiTest extends BaseMockitoUnitTest {

    @Mock
    private FileService fileService;
    @Mock
    private FileMapper fileMapper;
    @Mock
    private DccControlledPreviewWatermarkService watermarkService;

    @InjectMocks
    private DccControlledFileUploadServiceImpl uploadService;

    @Test
    void uploadPreviewFile_success() throws Exception {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "sample.pdf", "application/pdf", "pdf".getBytes())
        });
        when(fileService.createFile(eq("pdf".getBytes()), eq("sample.pdf"), eq("dcc/original"), eq("application/pdf")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/sample.pdf");
        doReturn(FileDO.builder().id(100L).name("sample.pdf").url("http://test.yudao.iocoder.cn/dcc/original/sample.pdf").build())
                .when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                        eq("http://test.yudao.iocoder.cn/dcc/original/sample.pdf"));
        when(watermarkService.build(99L, "preview", "sample.pdf"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder()
                        .label("受控预览")
                        .text("受控预览 | sample.pdf")
                        .actorName("Quality User")
                        .actorAccount("quality.user")
                        .timestamp("2026-05-16 12:00:00")
                        .purpose("preview")
                        .overlay(DccControlledPreviewWatermarkOverlayRespVO.builder()
                                .textColor("#6b7280")
                                .opacity(0.18D)
                                .rotationDeg(-24)
                                .gapX(260)
                                .gapY(180)
                                .fontSize(18)
                                .build())
                        .build());

        DccControlledFileUploadRespVO respVO = uploadService.uploadPreviewFile(99L, reqVO);

        assertEquals(100L, respVO.getFileId());
        assertEquals("sample.pdf", respVO.getFileName());
        assertEquals("application/pdf", respVO.getContentType());
        assertEquals(3L, respVO.getFileSize());
        assertEquals("preview", respVO.getWatermark().getPurpose());
        assertEquals("quality.user", respVO.getWatermark().getActorAccount());
    }

    @Test
    void uploadPreviewFile_multipleFiles_throws() {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "sample-a.pdf", "application/pdf", "a".getBytes()),
                new MockMultipartFile("files", "sample-b.pdf", "application/pdf", "b".getBytes())
        });

        assertServiceException(() -> uploadService.uploadPreviewFile(99L, reqVO),
                CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED);
    }

    @Test
    void uploadPreviewFile_nonPdf_throws() {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "sample.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "docx".getBytes())
        });

        assertServiceException(() -> uploadService.uploadPreviewFile(99L, reqVO),
                CONTROLLED_FILE_UPLOAD_PREVIEW_PDF_ONLY);
    }

    @Test
    void uploadPreviewFile_fileRecordMissing_throws() {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "sample.pdf", "application/pdf", "pdf".getBytes())
        });
        when(fileService.createFile(eq("pdf".getBytes()), eq("sample.pdf"), eq("dcc/original"), eq("application/pdf")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/sample.pdf");
        doReturn(null).when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                eq("http://test.yudao.iocoder.cn/dcc/original/sample.pdf"));

        assertThrows(Exception.class, () -> uploadService.uploadPreviewFile(99L, reqVO));
    }
}
