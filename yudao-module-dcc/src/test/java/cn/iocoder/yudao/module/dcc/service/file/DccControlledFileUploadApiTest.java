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
import org.springframework.test.util.ReflectionTestUtils;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    @Mock
    private DccOnlyOfficePreviewTokenService onlyOfficePreviewTokenService;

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
        assertEquals("PDF", respVO.getPreviewKind());
        assertEquals(3L, respVO.getFileSize());
        assertEquals("preview", respVO.getWatermark().getPurpose());
        assertEquals("quality.user", respVO.getWatermark().getActorAccount());
    }

    @Test
    void uploadPreviewFile_unknownBinary_successAsDownloadOnly() throws Exception {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "archive.zip", "application/octet-stream", "zip".getBytes())
        });
        when(fileService.createFile(eq("zip".getBytes()), eq("archive.zip"), eq("dcc/original"),
                eq("application/octet-stream")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/archive.zip");
        doReturn(FileDO.builder().id(102L).name("archive.zip").url("http://test.yudao.iocoder.cn/dcc/original/archive.zip").build())
                .when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                        eq("http://test.yudao.iocoder.cn/dcc/original/archive.zip"));
        when(watermarkService.build(99L, "preview", "archive.zip"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder().purpose("preview").build());

        DccControlledFileUploadRespVO respVO = uploadService.uploadPreviewFile(99L, reqVO);

        assertEquals(102L, respVO.getFileId());
        assertEquals("archive.zip", respVO.getFileName());
        assertEquals("application/octet-stream", respVO.getContentType());
        assertEquals("DOWNLOAD_ONLY", respVO.getPreviewKind());
        assertNull(respVO.getOnlyofficeBaseUrl());
        assertNull(respVO.getOnlyofficeDocumentUrl());
        assertNull(respVO.getPreviewUnavailableReason());
    }

    @Test
    void uploadPreviewFile_video_success() throws Exception {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "training.mp4", "video/mp4", "mp4".getBytes())
        });
        when(fileService.createFile(eq("mp4".getBytes()), eq("training.mp4"), eq("dcc/original"),
                eq("video/mp4")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/training.mp4");
        doReturn(FileDO.builder().id(103L).name("training.mp4").url("http://test.yudao.iocoder.cn/dcc/original/training.mp4").build())
                .when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                        eq("http://test.yudao.iocoder.cn/dcc/original/training.mp4"));
        when(watermarkService.build(99L, "preview", "training.mp4"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder().purpose("preview").build());

        DccControlledFileUploadRespVO respVO = uploadService.uploadPreviewFile(99L, reqVO);

        assertEquals("VIDEO", respVO.getPreviewKind());
        assertEquals(3L, respVO.getFileSize());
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
    void uploadPreviewFile_missingOriginalFilename_throws() {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "",
                        "application/octet-stream",
                        "docx".getBytes())
        });

        assertServiceException(() -> uploadService.uploadPreviewFile(99L, reqVO),
                CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED);
    }

    @Test
    void uploadPreviewFile_docx_success() throws Exception {
        DccOnlyOfficePreviewProperties properties = new DccOnlyOfficePreviewProperties();
        properties.setBaseUrl("http://onlyoffice.local");
        properties.setJwtSecret("secret-demo");
        properties.setPublicFileBaseUrl("http://127.0.0.1:48081");
        ReflectionTestUtils.setField(uploadService, "onlyOfficePreviewProperties", properties);
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "sample.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "docx".getBytes())
        });
        when(fileService.createFile(eq("docx".getBytes()), eq("sample.docx"), eq("dcc/original"),
                eq("application/vnd.openxmlformats-officedocument.wordprocessingml.document")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/sample.docx");
        doReturn(FileDO.builder().id(101L).name("sample.docx").url("http://test.yudao.iocoder.cn/dcc/original/sample.docx").build())
                .when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                        eq("http://test.yudao.iocoder.cn/dcc/original/sample.docx"));
        when(watermarkService.build(99L, "preview", "sample.docx"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder()
                        .label("受控预览")
                        .text("受控预览 | sample.docx")
                        .actorName("Quality User")
                        .actorAccount("quality.user")
                        .timestamp("2026-05-22 09:00:00")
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
        when(onlyOfficePreviewTokenService.issue(DccOnlyOfficePreviewTokenService.RESOURCE_UPLOAD_PREVIEW, 101L))
                .thenReturn("office-token");

        DccControlledFileUploadRespVO respVO = uploadService.uploadPreviewFile(99L, reqVO);

        assertEquals(101L, respVO.getFileId());
        assertEquals("sample.docx", respVO.getFileName());
        assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document", respVO.getContentType());
        assertEquals(4L, respVO.getFileSize());
        assertEquals("http://onlyoffice.local", respVO.getOnlyofficeBaseUrl());
        assertEquals("http://127.0.0.1:48081/admin-api/dcc/controlled-files/upload-preview/101/onlyoffice-file?token=office-token",
                respVO.getOnlyofficeDocumentUrl());
        assertEquals("preview", respVO.getWatermark().getPurpose());
    }

    @Test
    void uploadPreviewFile_docx_missingOnlyOfficeConfig_doesNotBlockUpload() throws Exception {
        ReflectionTestUtils.setField(uploadService, "onlyOfficePreviewProperties", new DccOnlyOfficePreviewProperties());
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "sample.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "docx".getBytes())
        });
        when(fileService.createFile(eq("docx".getBytes()), eq("sample.docx"), eq("dcc/original"),
                eq("application/vnd.openxmlformats-officedocument.wordprocessingml.document")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/sample.docx");
        doReturn(FileDO.builder().id(101L).name("sample.docx").url("http://test.yudao.iocoder.cn/dcc/original/sample.docx").build())
                .when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                        eq("http://test.yudao.iocoder.cn/dcc/original/sample.docx"));
        when(watermarkService.build(99L, "preview", "sample.docx"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder()
                        .label("受控预览")
                        .text("受控预览 | sample.docx")
                        .actorName("Quality User")
                        .actorAccount("quality.user")
                        .timestamp("2026-05-24 20:00:00")
                        .purpose("preview")
                        .build());

        DccControlledFileUploadRespVO respVO = uploadService.uploadPreviewFile(99L, reqVO);

        assertEquals(101L, respVO.getFileId());
        assertEquals("OFFICE", respVO.getPreviewKind());
        assertNull(respVO.getOnlyofficeBaseUrl());
        assertNull(respVO.getOnlyofficeDocumentUrl());
        assertEquals("OnlyOffice preview config is missing: yudao.dcc.preview.onlyoffice.base-url is missing",
                respVO.getPreviewUnavailableReason());
        assertEquals("preview", respVO.getWatermark().getPurpose());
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
