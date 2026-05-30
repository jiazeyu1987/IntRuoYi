package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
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
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_DRAWING_PDF_FILE_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SOURCE_FILE_TYPE_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    void uploadPreviewFile_sourceDocx_success() throws Exception {
        ReflectionTestUtils.setField(uploadService, "onlyOfficePreviewProperties", new DccOnlyOfficePreviewProperties());
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setPurpose("SOURCE");
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "sample.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "docx".getBytes())
        });
        when(fileService.createFile(eq("docx".getBytes()), eq("sample.docx"), eq("dcc/original"),
                eq("application/vnd.openxmlformats-officedocument.wordprocessingml.document")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/sample.docx");
        doReturn(FileDO.builder().id(100L).name("sample.docx").url("http://test.yudao.iocoder.cn/dcc/original/sample.docx").build())
                .when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                        eq("http://test.yudao.iocoder.cn/dcc/original/sample.docx"));
        when(watermarkService.build(99L, "preview", "sample.docx"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder()
                        .label("受控预览")
                        .text("受控预览 | sample.docx")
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
        assertEquals("sample.docx", respVO.getFileName());
        assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document", respVO.getContentType());
        assertEquals("OFFICE", respVO.getPreviewKind());
        assertEquals(4L, respVO.getFileSize());
        assertEquals("preview", respVO.getWatermark().getPurpose());
        assertEquals("quality.user", respVO.getWatermark().getActorAccount());
    }

    @Test
    void uploadPreviewFile_sourceZip_throws() {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setPurpose("SOURCE");
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "archive.zip", "application/octet-stream", "zip".getBytes())
        });

        assertServiceException(() -> uploadService.uploadPreviewFile(99L, reqVO),
                CONTROLLED_FILE_SOURCE_FILE_TYPE_INVALID);
    }

    @Test
    void uploadPreviewFile_drawingPdf_success() throws Exception {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setPurpose("DRAWING_PDF");
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "drawing.pdf", "application/pdf", "%PDF-1.4".getBytes())
        });
        when(fileService.createFile(eq("%PDF-1.4".getBytes()), eq("drawing.pdf"), eq("dcc/original"), eq("application/pdf")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/drawing.pdf");
        doReturn(FileDO.builder().id(102L).name("drawing.pdf").url("http://test.yudao.iocoder.cn/dcc/original/drawing.pdf").build())
                .when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                        eq("http://test.yudao.iocoder.cn/dcc/original/drawing.pdf"));
        when(watermarkService.build(99L, "preview", "drawing.pdf"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder().purpose("preview").build());

        DccControlledFileUploadRespVO respVO = uploadService.uploadPreviewFile(99L, reqVO);

        assertEquals(102L, respVO.getFileId());
        assertEquals("drawing.pdf", respVO.getFileName());
        assertEquals("application/pdf", respVO.getContentType());
        assertEquals("PDF", respVO.getPreviewKind());
    }

    @Test
    void uploadPreviewFile_drawingPdfTxt_throws() {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setPurpose("DRAWING_PDF");
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "drawing.txt", "text/plain", "txt".getBytes())
        });

        assertServiceException(() -> uploadService.uploadPreviewFile(99L, reqVO),
                CONTROLLED_FILE_DRAWING_PDF_FILE_INVALID);
    }

    @Test
    void uploadPreviewFile_existingGenericPdfWithoutPurpose_success() throws Exception {
        ReflectionTestUtils.setField(uploadService, "onlyOfficePreviewProperties", new DccOnlyOfficePreviewProperties());
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "stamped.pdf", "application/pdf", "%PDF-1.4".getBytes())
        });
        when(fileService.createFile(eq("%PDF-1.4".getBytes()), eq("stamped.pdf"), eq("dcc/original"), eq("application/pdf")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/stamped.pdf");
        doReturn(FileDO.builder().id(103L).name("stamped.pdf").url("http://test.yudao.iocoder.cn/dcc/original/stamped.pdf").build())
                .when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                        eq("http://test.yudao.iocoder.cn/dcc/original/stamped.pdf"));
        when(watermarkService.build(99L, "preview", "stamped.pdf"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder().purpose("preview").build());

        DccControlledFileUploadRespVO respVO = uploadService.uploadPreviewFile(99L, reqVO);

        assertEquals(103L, respVO.getFileId());
        assertEquals("stamped.pdf", respVO.getFileName());
        assertEquals("PDF", respVO.getPreviewKind());
    }

    @Test
    void uploadPreviewFile_sourceVideo_throws() {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setPurpose("SOURCE");
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "training.mp4", "video/mp4", "mp4".getBytes())
        });

        assertServiceException(() -> uploadService.uploadPreviewFile(99L, reqVO),
                CONTROLLED_FILE_SOURCE_FILE_TYPE_INVALID);
    }

    @Test
    void uploadPreviewFile_multipleFiles_throws() {
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setPurpose("SOURCE");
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
        reqVO.setPurpose("SOURCE");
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
        reqVO.setPurpose("SOURCE");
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
        assertFalse(respVO.getOnlyofficeDocumentUrl().contains("/admin-api/infra/file/"));
        assertEquals("preview", respVO.getWatermark().getPurpose());
    }

    @Test
    void readUploadPreviewOnlyOfficeFile_shouldResolveFileUnderTokenTenant() throws Exception {
        DccOnlyOfficePreviewProperties properties = new DccOnlyOfficePreviewProperties();
        properties.setBaseUrl("http://onlyoffice.local");
        properties.setJwtSecret("secret-demo");
        properties.setPublicFileBaseUrl("http://127.0.0.1:48081");
        ReflectionTestUtils.setField(uploadService, "onlyOfficePreviewProperties", properties);
        DccOnlyOfficePreviewTokenService.PreviewTokenPayload payload =
                new DccOnlyOfficePreviewTokenService.PreviewTokenPayload();
        payload.setTenantId(1L);
        when(onlyOfficePreviewTokenService.verify("tenant-one-token",
                DccOnlyOfficePreviewTokenService.RESOURCE_UPLOAD_PREVIEW, 101L)).thenReturn(payload);
        when(fileMapper.selectById(101L)).thenAnswer(invocation -> {
            assertEquals(1L, TenantContextHolder.getTenantId());
            return FileDO.builder()
                    .id(101L)
                    .configId(1L)
                    .path("dcc/original/sample.docx")
                    .name("sample.docx")
                    .type("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                    .build();
        });
        when(fileService.getFileContent(1L, "dcc/original/sample.docx")).thenReturn("docx".getBytes());

        TenantContextHolder.clear();
        DccControlledFileBinary result = uploadService.readUploadPreviewOnlyOfficeFile(101L, "tenant-one-token");

        assertEquals("sample.docx", result.fileName());
        assertArrayEquals("docx".getBytes(), result.bytes());
        assertNull(TenantContextHolder.getTenantId());
    }

    @Test
    void uploadPreviewFile_docx_missingOnlyOfficeConfig_doesNotBlockUpload() throws Exception {
        ReflectionTestUtils.setField(uploadService, "onlyOfficePreviewProperties", new DccOnlyOfficePreviewProperties());
        DccControlledFileUploadPreviewReqVO reqVO = new DccControlledFileUploadPreviewReqVO();
        reqVO.setPurpose("SOURCE");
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
        reqVO.setPurpose("SOURCE");
        reqVO.setFiles(new MockMultipartFile[]{
                new MockMultipartFile("files", "sample.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "docx".getBytes())
        });
        when(fileService.createFile(eq("docx".getBytes()), eq("sample.docx"), eq("dcc/original"),
                eq("application/vnd.openxmlformats-officedocument.wordprocessingml.document")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/sample.docx");
        doReturn(null).when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                eq("http://test.yudao.iocoder.cn/dcc/original/sample.docx"));

        assertThrows(Exception.class, () -> uploadService.uploadPreviewFile(99L, reqVO));
    }
}
