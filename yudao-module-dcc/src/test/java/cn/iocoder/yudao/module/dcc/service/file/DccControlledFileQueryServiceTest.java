package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledPreviewWatermarkOverlayRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledPreviewWatermarkRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePreviewMetadataRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadDirectoryTreeRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileAccessLogDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDistributionDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDistributionRecipientDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileRouteSnapshotDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileSignatureDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileTrainingAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileTrainingProgressDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileTrainingDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileAccessLogMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileDistributionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileDistributionRecipientMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileRouteSnapshotMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileSignatureMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileTrainingAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileTrainingProgressMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileTrainingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccExternalFileReviewMapper;
import cn.iocoder.yudao.module.dcc.enums.DccAccessTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileProcessTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileTrainingStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccDistributionMediumEnum;
import cn.iocoder.yudao.module.dcc.enums.DccFileCategoryPermissionActionEnum;
import cn.iocoder.yudao.module.dcc.service.directory.DccDirectoryAccessPermissionService;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_ACCESS_DENIED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_DOWNLOAD_WARNING_UNCONFIRMED;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileQueryServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccFileCategoryMapper categoryMapper;
    @Mock
    private DccCategoryDirectoryBindingMapper categoryDirectoryBindingMapper;
    @Mock
    private DccFileDirectoryMapper directoryMapper;
    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private DccControlledFileRouteSnapshotMapper routeSnapshotMapper;
    @Mock
    private DccControlledFileDistributionMapper distributionMapper;
    @Mock
    private DccControlledFileDistributionRecipientMapper distributionRecipientMapper;
    @Mock
    private DccControlledFileTrainingMapper trainingMapper;
    @Mock
    private DccControlledFileTrainingAssignmentMapper trainingAssignmentMapper;
    @Mock
    private DccControlledFileTrainingProgressMapper trainingProgressMapper;
    @Mock
    private DccControlledFileSignatureMapper signatureMapper;
    @Mock
    private DccExternalFileReviewMapper externalReviewMapper;
    @Mock
    private DccControlledFileAccessLogMapper accessLogMapper;
    @Mock
    private DccControlledFileCategoryPermissionSupport permissionSupport;
    @Mock
    private DccDirectoryAccessPermissionService directoryAccessPermissionService;
    @Mock
    private FileMapper fileMapper;
    @Mock
    private FileService fileService;
    @Mock
    private DccControlledPreviewWatermarkService watermarkService;
    @Mock
    private DccOnlyOfficePreviewTokenService onlyOfficePreviewTokenService;

    @InjectMocks
    private DccControlledFileQueryServiceImpl queryService;

    @BeforeEach
    void setUpDirectoryAccessDefaults() {
        lenient().when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.QUERY))
                .thenReturn(Set.of(20L));
        lenient().when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.PREVIEW))
                .thenReturn(Set.of(20L));
        lenient().when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.DOWNLOAD))
                .thenReturn(Set.of(20L));
    }

    @Test
    void getUploadDirectoryTree_returnsBindingPathAndSubtree() {
        when(categoryMapper.selectById(10L)).thenReturn(DccFileCategoryDO.builder()
                .id(10L)
                .active(Boolean.TRUE)
                .build());
        when(categoryDirectoryBindingMapper.selectActiveByCategoryId(10L)).thenReturn(
                DccCategoryDirectoryBindingDO.builder().id(1L).categoryId(10L).directoryId(20L).active(Boolean.TRUE).build());
        when(directoryMapper.selectEnabledList()).thenReturn(List.of(
                directory(1L, null, "3.DMR"),
                directory(20L, 1L, "01.图纸"),
                directory(21L, 20L, "二级目录"),
                directory(22L, 21L, "三级叶子"),
                directory(30L, null, "其他根目录")));

        DccControlledFileUploadDirectoryTreeRespVO result = queryService.getUploadDirectoryTree(10L);

        assertEquals(20L, result.getBindingDirectoryId());
        assertEquals("3.DMR/01.图纸", result.getBindingDirectoryPath());
        assertFalse(Boolean.TRUE.equals(result.getLeafBinding()));
        assertEquals(1, result.getChildren().size());
        assertEquals(21L, result.getChildren().get(0).getId());
        assertEquals(1, result.getChildren().get(0).getChildren().size());
        assertEquals(22L, result.getChildren().get(0).getChildren().get(0).getId());
    }

    @Test
    void getPreviewMetadata_officeFileReturnsOnlyOfficeLink() {
        DccOnlyOfficePreviewProperties properties = new DccOnlyOfficePreviewProperties();
        properties.setBaseUrl("http://onlyoffice.local");
        properties.setJwtSecret("secret-demo");
        properties.setPublicFileBaseUrl("http://127.0.0.1:48081");
        ReflectionTestUtils.setField(queryService, "onlyOfficePreviewProperties", properties);

        when(controlledFileMapper.selectById(990L)).thenReturn(DccControlledFileDO.builder()
                .id(990L)
                .categoryId(10L)
                .directoryId(20L)
                .publishedFileId(7001L)
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        when(fileMapper.selectById(7001L)).thenReturn(FileDO.builder()
                .id(7001L)
                .configId(1L)
                .path("dcc/original/spec.docx")
                .name("Spec.docx")
                .type("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                .build());
        when(onlyOfficePreviewTokenService.issue(DccOnlyOfficePreviewTokenService.RESOURCE_CONTROLLED_FILE, 990L))
                .thenReturn("office-token");
        when(watermarkService.build(99L, "preview", "Spec.docx"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder()
                        .label("受控预览")
                        .text("受控预览 | Spec.docx")
                        .actorName("Quality User")
                        .actorAccount("quality.user")
                        .timestamp("2026-05-22 10:00:00")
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

        DccControlledFilePreviewMetadataRespVO result = queryService.getPreviewMetadata(99L, 990L);

        assertEquals("OFFICE", result.getPreviewKind());
        assertEquals("Spec.docx", result.getFileName());
        assertEquals("http://onlyoffice.local", result.getOnlyofficeBaseUrl());
        assertEquals("http://127.0.0.1:48081/admin-api/dcc/controlled-files/990/onlyoffice-file?token=office-token",
                result.getOnlyofficeDocumentUrl());
        assertFalse(result.getOnlyofficeDocumentUrl().contains("/admin-api/infra/file/"));
        assertEquals("preview", result.getWatermark().getPurpose());
    }

    @Test
    void readOnlyOfficePreviewFile_shouldResolveFileUnderTokenTenant() throws Exception {
        DccOnlyOfficePreviewProperties properties = new DccOnlyOfficePreviewProperties();
        properties.setBaseUrl("http://onlyoffice.local");
        properties.setJwtSecret("secret-demo");
        properties.setPublicFileBaseUrl("http://127.0.0.1:48081");
        ReflectionTestUtils.setField(queryService, "onlyOfficePreviewProperties", properties);
        DccOnlyOfficePreviewTokenService.PreviewTokenPayload payload =
                new DccOnlyOfficePreviewTokenService.PreviewTokenPayload();
        payload.setTenantId(1L);
        when(onlyOfficePreviewTokenService.verify("tenant-one-token",
                DccOnlyOfficePreviewTokenService.RESOURCE_CONTROLLED_FILE, 990L)).thenReturn(payload);
        when(controlledFileMapper.selectById(990L)).thenAnswer(invocation -> {
            assertEquals(1L, TenantContextHolder.getTenantId());
            return DccControlledFileDO.builder()
                    .id(990L)
                    .categoryId(10L)
                    .directoryId(20L)
                    .publishedFileId(7001L)
                    .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                    .build();
        });
        when(fileMapper.selectById(7001L)).thenAnswer(invocation -> {
            assertEquals(1L, TenantContextHolder.getTenantId());
            return FileDO.builder()
                    .id(7001L)
                    .configId(1L)
                    .path("dcc/published/spec.docx")
                    .name("Spec.docx")
                    .type("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                    .build();
        });
        when(fileService.getFileContent(1L, "dcc/published/spec.docx")).thenReturn("docx".getBytes());

        TenantContextHolder.clear();
        DccControlledFileBinary result = queryService.readOnlyOfficePreviewFile(990L, "tenant-one-token");

        assertEquals("Spec.docx", result.fileName());
        assertArrayEquals("docx".getBytes(), result.bytes());
        assertNull(TenantContextHolder.getTenantId());
    }

    @Test
    void getPreviewMetadata_officeFileWithoutOnlyOfficeConfig_returnsUnavailableReason() {
        ReflectionTestUtils.setField(queryService, "onlyOfficePreviewProperties", new DccOnlyOfficePreviewProperties());

        when(controlledFileMapper.selectById(990L)).thenReturn(DccControlledFileDO.builder()
                .id(990L)
                .categoryId(10L)
                .directoryId(20L)
                .publishedFileId(7001L)
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        when(fileMapper.selectById(7001L)).thenReturn(FileDO.builder()
                .id(7001L)
                .configId(1L)
                .path("dcc/original/spec.docx")
                .name("Spec.docx")
                .type("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                .build());
        when(watermarkService.build(99L, "preview", "Spec.docx"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder().purpose("preview").build());

        DccControlledFilePreviewMetadataRespVO result = queryService.getPreviewMetadata(99L, 990L);

        assertEquals("OFFICE", result.getPreviewKind());
        assertEquals("Spec.docx", result.getFileName());
        assertNull(result.getOnlyofficeBaseUrl());
        assertNull(result.getOnlyofficeDocumentUrl());
        assertEquals("OnlyOffice preview config is missing: yudao.dcc.preview.onlyoffice.base-url is missing",
                result.getPreviewUnavailableReason());
        assertEquals("preview", result.getWatermark().getPurpose());
    }

    @Test
    void getPreviewMetadata_videoFileReturnsVideoKind() {
        when(controlledFileMapper.selectById(991L)).thenReturn(DccControlledFileDO.builder()
                .id(991L)
                .categoryId(10L)
                .directoryId(20L)
                .publishedFileId(7002L)
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        when(fileMapper.selectById(7002L)).thenReturn(FileDO.builder()
                .id(7002L)
                .configId(1L)
                .path("dcc/original/training.mp4")
                .name("training.mp4")
                .type("video/mp4")
                .build());
        when(watermarkService.build(99L, "preview", "training.mp4"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder().purpose("preview").build());

        DccControlledFilePreviewMetadataRespVO result = queryService.getPreviewMetadata(99L, 991L);

        assertEquals("VIDEO", result.getPreviewKind());
        assertEquals("training.mp4", result.getFileName());
        assertEquals("video/mp4", result.getContentType());
        assertNull(result.getOnlyofficeBaseUrl());
        assertNull(result.getOnlyofficeDocumentUrl());
    }

    @Test
    void readPreviewFile_activeAndSupersededUseProtectedPublishedBinary() throws Exception {
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        when(fileMapper.selectById(501L)).thenReturn(FileDO.builder()
                .id(501L)
                .configId(1L)
                .path("dcc/published/sample.pdf")
                .name("sample.pdf")
                .type("application/pdf")
                .build());
        when(fileService.getFileContent(1L, "dcc/published/sample.pdf")).thenReturn("pdf".getBytes());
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

        for (String status : List.of(DccControlledFileStatusEnum.ACTIVE.getStatus(),
                DccControlledFileStatusEnum.SUPERSEDED.getStatus())) {
            when(controlledFileMapper.selectById(900L)).thenReturn(DccControlledFileDO.builder()
                    .id(900L)
                    .categoryId(10L)
                    .directoryId(20L)
                    .publishedFileId(501L)
                    .status(status)
                    .build());

            DccControlledFileBinary binary = queryService.readPreviewFile(99L, 900L);

            assertEquals("sample.pdf", binary.fileName());
            assertEquals("application/pdf", binary.contentType());
            assertArrayEquals("pdf".getBytes(), binary.bytes());
            assertEquals("preview", binary.watermark().getPurpose());
        }
    }

    @Test
    void readPreviewFile_pendingRevisionRequesterReadsOriginalBinary() throws Exception {
        when(fileMapper.selectById(601L)).thenReturn(FileDO.builder()
                .id(601L)
                .configId(1L)
                .path("dcc/original/pending.pdf")
                .name("pending.pdf")
                .type("application/pdf")
                .build());
        when(fileService.getFileContent(1L, "dcc/original/pending.pdf")).thenReturn("pending".getBytes());
        when(watermarkService.build(99L, "preview", "pending.pdf"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder()
                        .label("受控预览")
                        .text("受控预览 | pending.pdf")
                        .actorName("Quality User")
                        .actorAccount("quality.user")
                        .timestamp("2026-05-16 12:10:00")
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
        when(controlledFileMapper.selectById(905L)).thenReturn(DccControlledFileDO.builder()
                .id(905L)
                .categoryId(10L)
                .directoryId(20L)
                .requesterId(99L)
                .originalFileId(601L)
                .status(DccControlledFileStatusEnum.PENDING_DOC_CONTROL_REVIEW.getStatus())
                .build());

        DccControlledFileBinary binary = queryService.readPreviewFile(99L, 905L);

        assertEquals("pending.pdf", binary.fileName());
        assertArrayEquals("pending".getBytes(), binary.bytes());
        assertEquals("preview", binary.watermark().getPurpose());
    }

    @Test
    void readDownloadFile_supersededRevisionDenied() {
        when(controlledFileMapper.selectById(901L)).thenReturn(DccControlledFileDO.builder()
                .id(901L)
                .categoryId(10L)
                .publishedFileId(502L)
                .status(DccControlledFileStatusEnum.SUPERSEDED.getStatus())
                .build());

        assertServiceException(() -> queryService.readDownloadFile(99L, 901L, true), CONTROLLED_FILE_ACCESS_DENIED);

        verify(accessLogMapper).insert(org.mockito.ArgumentMatchers.any(DccControlledFileAccessLogDO.class));
    }

    @Test
    void readDownloadFile_withoutWarningConfirmationDeniedBeforeContentRead() {
        when(controlledFileMapper.selectById(904L)).thenReturn(DccControlledFileDO.builder()
                .id(904L)
                .categoryId(10L)
                .publishedFileId(505L)
                .fileNumber("SOP-004")
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());

        assertServiceException(() -> queryService.readDownloadFile(99L, 904L, false),
                CONTROLLED_FILE_DOWNLOAD_WARNING_UNCONFIRMED);

        verify(accessLogMapper).insert(org.mockito.ArgumentMatchers.<DccControlledFileAccessLogDO>argThat(log ->
                "WARNING_UNCONFIRMED".equals(log.getReason())));
    }

    @Test
    void readDownloadFile_activeSystemRecordAllowsAnyLoggedInUserWhenConfirmed() throws Exception {
        when(controlledFileMapper.selectById(905L)).thenReturn(DccControlledFileDO.builder()
                .id(905L)
                .categoryId(10L)
                .directoryId(20L)
                .publishedFileId(506L)
                .fileNumber("INT/RE-001")
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(fileMapper.selectById(506L)).thenReturn(FileDO.builder()
                .id(506L)
                .configId(1L)
                .path("dcc/published/system-record.pdf")
                .name("system-record.pdf")
                .type("application/pdf")
                .build());
        when(fileService.getFileContent(1L, "dcc/published/system-record.pdf")).thenReturn("pdf".getBytes());

        DccControlledFileBinary binary = queryService.readDownloadFile(99L, 905L, true);

        assertEquals("system-record.pdf", binary.fileName());
        assertArrayEquals("pdf".getBytes(), binary.bytes());
        verify(accessLogMapper).insert(org.mockito.ArgumentMatchers.<DccControlledFileAccessLogDO>argThat(log ->
                "DOWNLOAD".equals(log.getActionType()) && "ALLOWED".equals(log.getResult())));
    }

    @Test
    void getControlledFile_deniedWhenDirectoryCanQueryFalseEvenWithCategoryView() {
        when(controlledFileMapper.selectById(950L)).thenReturn(DccControlledFileDO.builder()
                .id(950L)
                .categoryId(10L)
                .directoryId(20L)
                .requesterId(88L)
                .publishedFileId(510L)
                .title("Directory denied detail")
                .fileNumber("SOP-950")
                .versionNo("1.0")
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(false);
        lenient().when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.QUERY))
                .thenReturn(Set.of(21L));
        lenient().when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        lenient().when(fileMapper.selectById(510L)).thenReturn(FileDO.builder()
                .id(510L)
                .name("directory-denied-detail.pdf")
                .type("application/pdf")
                .build());
        stubEmptyDetailRelations(950L);

        assertServiceException(() -> queryService.getControlledFile(99L, 950L), CONTROLLED_FILE_ACCESS_DENIED);
    }

    @Test
    void readPreviewFile_activeFileDeniedWhenDirectoryCanPreviewFalseEvenWithCategoryView() throws Exception {
        when(controlledFileMapper.selectById(951L)).thenReturn(DccControlledFileDO.builder()
                .id(951L)
                .categoryId(10L)
                .directoryId(20L)
                .requesterId(88L)
                .publishedFileId(511L)
                .fileNumber("SOP-951")
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        lenient().when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.PREVIEW))
                .thenReturn(Set.of(21L));
        lenient().when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        lenient().when(fileMapper.selectById(511L)).thenReturn(FileDO.builder()
                .id(511L)
                .configId(1L)
                .path("dcc/published/directory-denied-preview.pdf")
                .name("directory-denied-preview.pdf")
                .type("application/pdf")
                .build());
        lenient().when(fileService.getFileContent(1L, "dcc/published/directory-denied-preview.pdf"))
                .thenReturn("preview".getBytes());
        lenient().when(watermarkService.build(99L, "preview", "directory-denied-preview.pdf"))
                .thenReturn(DccControlledPreviewWatermarkRespVO.builder().purpose("preview").build());

        assertServiceException(() -> queryService.readPreviewFile(99L, 951L), CONTROLLED_FILE_ACCESS_DENIED);

        verify(accessLogMapper).insert(org.mockito.ArgumentMatchers.<DccControlledFileAccessLogDO>argThat(log ->
                Long.valueOf(951L).equals(log.getControlledFileId())
                        && Long.valueOf(99L).equals(log.getUserId())
                        && "PREVIEW".equals(log.getActionType())
                        && "DENIED".equals(log.getResult())
                        && "ACCESS_DENIED".equals(log.getReason())));
    }

    @Test
    void readDownloadFile_activeFileDeniedWhenDirectoryCanDownloadFalseEvenWithCategoryDownload() throws Exception {
        when(controlledFileMapper.selectById(952L)).thenReturn(DccControlledFileDO.builder()
                .id(952L)
                .categoryId(10L)
                .directoryId(20L)
                .requesterId(88L)
                .publishedFileId(512L)
                .fileNumber("SOP-952")
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        lenient().when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.DOWNLOAD))
                .thenReturn(Set.of(21L));
        lenient().when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DOWNLOAD))
                .thenReturn(true);
        lenient().when(fileMapper.selectById(512L)).thenReturn(FileDO.builder()
                .id(512L)
                .configId(1L)
                .path("dcc/published/directory-denied-download.pdf")
                .name("directory-denied-download.pdf")
                .type("application/pdf")
                .build());
        lenient().when(fileService.getFileContent(1L, "dcc/published/directory-denied-download.pdf"))
                .thenReturn("download".getBytes());

        assertServiceException(() -> queryService.readDownloadFile(99L, 952L, true), CONTROLLED_FILE_ACCESS_DENIED);

        verify(accessLogMapper).insert(org.mockito.ArgumentMatchers.<DccControlledFileAccessLogDO>argThat(log ->
                Long.valueOf(952L).equals(log.getControlledFileId())
                        && Long.valueOf(99L).equals(log.getUserId())
                        && "DOWNLOAD".equals(log.getActionType())
                        && "DENIED".equals(log.getResult())
                        && "ACCESS_DENIED".equals(log.getReason())));
    }

    @Test
    void getControlledFile_setsCanPreviewAndCanDownloadFromDirectoryAccessRules() {
        when(controlledFileMapper.selectById(953L)).thenReturn(DccControlledFileDO.builder()
                .id(953L)
                .categoryId(10L)
                .directoryId(20L)
                .requesterId(88L)
                .publishedFileId(513L)
                .title("Directory denied actions")
                .fileNumber("SOP-953")
                .versionNo("1.0")
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(false);
        lenient().when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.QUERY))
                .thenReturn(Set.of(20L));
        lenient().when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.PREVIEW))
                .thenReturn(Set.of(21L));
        lenient().when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.DOWNLOAD))
                .thenReturn(Set.of(21L));
        lenient().when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        lenient().when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DOWNLOAD))
                .thenReturn(true);
        when(fileMapper.selectById(513L)).thenReturn(FileDO.builder()
                .id(513L)
                .name("directory-denied-actions.pdf")
                .type("application/pdf")
                .build());
        stubEmptyDetailRelations(953L);

        DccControlledFileRespVO respVO = queryService.getControlledFile(99L, 953L);

        assertFalse(Boolean.TRUE.equals(respVO.getCanPreview()));
        assertFalse(Boolean.TRUE.equals(respVO.getCanDownload()));
    }

    @Test
    void getControlledFile_activeCurrentVersionWithPendingNewVersionMarksModifying() {
        when(controlledFileMapper.selectById(906L)).thenReturn(DccControlledFileDO.builder()
                .id(906L)
                .masterId(720L)
                .categoryId(10L)
                .directoryId(20L)
                .requesterId(88L)
                .publishedFileId(507L)
                .title("SOP-005")
                .fileNumber("SOP-005")
                .versionNo("1.0")
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .effectiveDate(LocalDate.of(2026, 5, 20))
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        when(controlledFileMapper.selectListByMasterId(720L)).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(906L)
                        .masterId(720L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .publishedFileId(507L)
                        .title("SOP-005")
                        .fileNumber("SOP-005")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 20))
                        .build(),
                DccControlledFileDO.builder()
                        .id(907L)
                        .masterId(720L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .originalFileId(508L)
                        .title("SOP-005")
                        .fileNumber("SOP-005")
                        .versionNo("2.0")
                        .status(DccControlledFileStatusEnum.PENDING_DOC_CONTROL_REVIEW.getStatus())
                        .effectiveDate(LocalDate.of(2026, 6, 1))
                        .build()));

        DccControlledFileRespVO respVO = queryService.getControlledFile(99L, 906L);

        assertTrue(Boolean.TRUE.equals(respVO.getModifying()));
    }

    @Test
    void getControlledFilePage_excludesObsoleteRowsForOrdinaryUser() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        reqVO.setDirectoryId(20L);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(false);
        when(directoryAccessPermissionService.getAuthorizedDirectoryIds(eq(99L), any())).thenReturn(Set.of(20L));
        when(controlledFileMapper.selectWorkflowList(reqVO, Set.of(20L))).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(900L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .requesterId(11L)
                        .title("Visible")
                        .versionNo("2.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 1))
                        .build(),
                DccControlledFileDO.builder()
                        .id(901L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .requesterId(12L)
                        .title("Obsolete")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.OBSOLETE.getStatus())
                        .effectiveDate(LocalDate.of(2025, 5, 1))
                        .build()));
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.OBSOLETE))
                .thenReturn(false);

        PageResult<DccControlledFileRespVO> result = queryService.getControlledFilePage(99L, reqVO);

        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getList().size());
        assertEquals(900L, result.getList().get(0).getId());
        assertFalse(Boolean.TRUE.equals(result.getList().get(0).getCanDownload()));
    }

    @Test
    void getControlledFilePage_includeDescendantDirectories_returnsFilesFromParentSubtree() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        reqVO.setDirectoryId(20L);
        reqVO.setIncludeDescendantDirectories(true);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(true);
        when(directoryMapper.selectEnabledList()).thenReturn(List.of(
                directory(20L, null, "父目录"),
                directory(21L, 20L, "子目录A"),
                directory(22L, 20L, "子目录B")));
        when(controlledFileMapper.selectWorkflowList(any(DccControlledFilePageReqVO.class), eq(Set.of(20L, 21L, 22L))))
                .thenReturn(List.of(
                        DccControlledFileDO.builder()
                                .id(910L)
                                .categoryId(10L)
                                .directoryId(21L)
                                .requesterId(11L)
                                .title("A")
                                .versionNo("1.0")
                                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                                .effectiveDate(LocalDate.of(2026, 5, 1))
                                .build(),
                        DccControlledFileDO.builder()
                                .id(911L)
                                .categoryId(10L)
                                .directoryId(22L)
                                .requesterId(12L)
                                .title("B")
                                .versionNo("1.0")
                                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                                .effectiveDate(LocalDate.of(2026, 5, 2))
                                .build()));

        PageResult<DccControlledFileRespVO> result = queryService.getControlledFilePage(99L, reqVO);

        assertEquals(2L, result.getTotal());
        assertEquals(List.of(910L, 911L), result.getList().stream().map(DccControlledFileRespVO::getId).toList());
    }

    @Test
    void getControlledFilePage_includeDescendantDirectories_preservesProcessTypeFilter() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        reqVO.setDirectoryId(20L);
        reqVO.setProcessType(DccControlledFileProcessTypeEnum.EXTERNAL_REVIEW.getCode());
        reqVO.setIncludeDescendantDirectories(true);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(true);
        when(directoryMapper.selectEnabledList()).thenReturn(List.of(
                directory(20L, null, "父目录"),
                directory(21L, 20L, "子目录A")));
        when(controlledFileMapper.selectWorkflowList(any(DccControlledFilePageReqVO.class), eq(Set.of(20L, 21L))))
                .thenReturn(List.of());

        queryService.getControlledFilePage(99L, reqVO);

        ArgumentCaptor<DccControlledFilePageReqVO> reqCaptor = ArgumentCaptor.forClass(DccControlledFilePageReqVO.class);
        verify(controlledFileMapper).selectWorkflowList(reqCaptor.capture(), eq(Set.of(20L, 21L)));
        assertNull(reqCaptor.getValue().getDirectoryId());
        assertEquals(DccControlledFileProcessTypeEnum.EXTERNAL_REVIEW.getCode(), reqCaptor.getValue().getProcessType());
    }

    @Test
    void getControlledFilePage_includeDescendantDirectories_forOrdinaryUserIntersectsAuthorizedSubtree() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        reqVO.setDirectoryId(20L);
        reqVO.setIncludeDescendantDirectories(true);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(false);
        when(directoryAccessPermissionService.getAuthorizedDirectoryIds(eq(99L), any())).thenReturn(Set.of(21L));
        when(directoryMapper.selectEnabledList()).thenReturn(List.of(
                directory(20L, null, "父目录"),
                directory(21L, 20L, "授权目录"),
                directory(22L, 20L, "未授权目录")));
        when(controlledFileMapper.selectWorkflowList(any(DccControlledFilePageReqVO.class), eq(Set.of(21L))))
                .thenReturn(List.of(
                        DccControlledFileDO.builder()
                                .id(920L)
                                .categoryId(10L)
                                .directoryId(21L)
                                .requesterId(11L)
                                .title("授权文件")
                                .versionNo("1.0")
                                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                                .effectiveDate(LocalDate.of(2026, 5, 3))
                                .build()));
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);

        PageResult<DccControlledFileRespVO> result = queryService.getControlledFilePage(99L, reqVO);

        assertEquals(1L, result.getTotal());
        assertEquals(920L, result.getList().get(0).getId());
    }

    @Test
    void getControlledFilePage_latestVersionOnly_returnsLatestRowPerMasterForBrowserView() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        reqVO.setDirectoryId(20L);
        reqVO.setLatestVersionOnly(Boolean.TRUE);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(true);
        when(controlledFileMapper.selectWorkflowList(reqVO)).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(930L)
                        .masterId(700L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .requesterId(11L)
                        .publishedFileId(503L)
                        .title("SOP-001")
                        .fileNumber("FI-001")
                        .versionNo("2.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 14))
                        .build(),
                DccControlledFileDO.builder()
                        .id(929L)
                        .masterId(700L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .requesterId(11L)
                        .publishedFileId(502L)
                        .title("SOP-001")
                        .fileNumber("FI-001")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.SUPERSEDED.getStatus())
                        .effectiveDate(LocalDate.of(2025, 5, 14))
                        .build(),
                DccControlledFileDO.builder()
                        .id(931L)
                        .masterId(701L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .requesterId(12L)
                        .publishedFileId(504L)
                        .title("SOP-002")
                        .fileNumber("FI-002")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 15))
                        .build()));
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DOWNLOAD))
                .thenReturn(true);
        when(controlledFileMapper.selectListByMasterId(700L)).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(930L)
                        .masterId(700L)
                        .categoryId(10L)
                        .publishedFileId(503L)
                        .title("SOP-001")
                        .fileNumber("FI-001")
                        .versionNo("2.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 14))
                        .build(),
                DccControlledFileDO.builder()
                        .id(929L)
                        .masterId(700L)
                        .categoryId(10L)
                        .publishedFileId(502L)
                        .title("SOP-001")
                        .fileNumber("FI-001")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.SUPERSEDED.getStatus())
                        .effectiveDate(LocalDate.of(2025, 5, 14))
                        .build()));
        when(controlledFileMapper.selectListByMasterId(701L)).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(931L)
                        .masterId(701L)
                        .categoryId(10L)
                        .publishedFileId(504L)
                        .title("SOP-002")
                        .fileNumber("FI-002")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 15))
                        .build()));

        PageResult<DccControlledFileRespVO> result = queryService.getControlledFilePage(99L, reqVO);

        assertEquals(2L, result.getTotal());
        assertEquals(List.of(930L, 931L), result.getList().stream().map(DccControlledFileRespVO::getId).toList());
        assertEquals(2, result.getList().get(0).getVersionHistory().size());
        assertEquals("2.0", result.getList().get(0).getVersionNo());
    }

    @Test
    void getControlledFilePage_latestVersionOnly_mapsOnlyCurrentPageRows() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(1);
        reqVO.setDirectoryId(20L);
        reqVO.setLatestVersionOnly(Boolean.TRUE);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(true);
        when(controlledFileMapper.selectWorkflowList(reqVO)).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(932L)
                        .masterId(702L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .requesterId(11L)
                        .title("Page Row")
                        .fileNumber("FI-003")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 16))
                        .build(),
                DccControlledFileDO.builder()
                        .id(933L)
                        .masterId(703L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .requesterId(12L)
                        .title("Off Page Row")
                        .fileNumber("FI-004")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 17))
                        .build()));
        when(controlledFileMapper.selectListByMasterId(702L)).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(932L)
                        .masterId(702L)
                        .categoryId(10L)
                        .title("Page Row")
                        .fileNumber("FI-003")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 16))
                        .build()));

        PageResult<DccControlledFileRespVO> result = queryService.getControlledFilePage(99L, reqVO);

        assertEquals(2L, result.getTotal());
        assertEquals(List.of(932L), result.getList().stream().map(DccControlledFileRespVO::getId).toList());
        verify(controlledFileMapper).selectListByMasterId(702L);
        verify(controlledFileMapper, never()).selectListByMasterId(703L);
    }

    @Test
    void getControlledFilePage_withoutLatestVersionOnly_keepsRequesterRecordRows() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        reqVO.setRequesterId(99L);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(false);
        when(controlledFileMapper.selectWorkflowList(reqVO)).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(940L)
                        .masterId(710L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .requesterId(99L)
                        .title("SOP-003")
                        .fileNumber("FI-003")
                        .versionNo("2.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 16))
                        .build(),
                DccControlledFileDO.builder()
                        .id(939L)
                        .masterId(710L)
                        .categoryId(10L)
                        .directoryId(20L)
                        .requesterId(99L)
                        .title("SOP-003")
                        .fileNumber("FI-003")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.SUPERSEDED.getStatus())
                        .effectiveDate(LocalDate.of(2025, 5, 16))
                        .build()));
        when(controlledFileMapper.selectListByMasterId(710L)).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(940L)
                        .masterId(710L)
                        .categoryId(10L)
                        .title("SOP-003")
                        .fileNumber("FI-003")
                        .versionNo("2.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 16))
                        .build(),
                DccControlledFileDO.builder()
                        .id(939L)
                        .masterId(710L)
                        .categoryId(10L)
                        .title("SOP-003")
                        .fileNumber("FI-003")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.SUPERSEDED.getStatus())
                        .effectiveDate(LocalDate.of(2025, 5, 16))
                        .build()));

        PageResult<DccControlledFileRespVO> result = queryService.getControlledFilePage(99L, reqVO);

        assertEquals(2L, result.getTotal());
        assertEquals(List.of(940L, 939L), result.getList().stream().map(DccControlledFileRespVO::getId).toList());
    }

    @Test
    void getControlledFile_includesVersionHistoryRouteSnapshotsAndDownstreamSummaries() {
        LocalDateTime signedAt = LocalDateTime.of(2026, 5, 14, 9, 0);
        when(controlledFileMapper.selectById(902L)).thenReturn(DccControlledFileDO.builder()
                .id(902L)
                .masterId(700L)
                .categoryId(10L)
                .directoryId(20L)
                .requesterId(88L)
                .trainingRecordFileId(600L)
                .publishedFileId(503L)
                .title("SOP-001")
                .fileNumber("FI-001")
                .versionNo("2.0")
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .effectiveDate(LocalDate.of(2026, 5, 14))
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DOWNLOAD))
                .thenReturn(true);
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.OBSOLETE))
                .thenReturn(true);
        when(routeSnapshotMapper.selectListByControlledFileId(902L)).thenReturn(List.of(
                DccControlledFileRouteSnapshotDO.builder()
                        .id(1001L)
                        .controlledFileId(902L)
                        .stageNo(1)
                        .stageCode("DOC_CONTROL_REVIEW")
                        .stageName("Doc Control Review")
                        .resolvedUserIds("11,12")
                        .build()));
        when(controlledFileMapper.selectListByMasterId(700L)).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(902L)
                        .masterId(700L)
                        .categoryId(10L)
                        .title("SOP-001")
                        .fileNumber("FI-001")
                        .versionNo("2.0")
                        .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                        .effectiveDate(LocalDate.of(2026, 5, 14))
                        .build(),
                DccControlledFileDO.builder()
                        .id(801L)
                        .masterId(700L)
                        .categoryId(10L)
                        .title("SOP-001")
                        .fileNumber("FI-001")
                        .versionNo("1.0")
                        .status(DccControlledFileStatusEnum.SUPERSEDED.getStatus())
                        .effectiveDate(LocalDate.of(2025, 5, 14))
                        .build()));
        when(distributionMapper.selectListByControlledFileId(902L)).thenReturn(List.of(
                DccControlledFileDistributionDO.builder()
                        .id(301L)
                        .controlledFileId(902L)
                        .departmentId(500L)
                        .distributionMedium(DccDistributionMediumEnum.PAPER.getCode())
                        .acknowledgedBy(88L)
                        .acknowledgedAt(signedAt)
                        .status("PENDING")
                        .build()));
        when(distributionRecipientMapper.selectListByDistributionId(301L)).thenReturn(List.of(
                DccControlledFileDistributionRecipientDO.builder()
                        .id(401L)
                        .distributionId(301L)
                        .userId(91L)
                        .build()));
        when(trainingMapper.selectListByControlledFileId(902L)).thenReturn(List.of(
                DccControlledFileTrainingDO.builder()
                        .id(302L)
                        .controlledFileId(902L)
                        .departmentId(600L)
                        .status(DccControlledFileTrainingStatusEnum.ACKNOWLEDGED.getCode())
                        .build()));
        when(trainingAssignmentMapper.selectListByTrainingId(302L)).thenReturn(List.of(
                DccControlledFileTrainingAssignmentDO.builder()
                        .id(402L)
                        .trainingId(302L)
                        .userId(99L)
                        .status(DccControlledFileTrainingStatusEnum.ACKNOWLEDGED.getCode())
                        .acknowledgedAt(signedAt)
                        .build()));
        when(trainingProgressMapper.selectByControlledFileIdAndUserId(902L, 99L)).thenReturn(
                DccControlledFileTrainingProgressDO.builder()
                        .id(9001L)
                        .controlledFileId(902L)
                        .userId(99L)
                        .requiredViewSeconds(600)
                        .accumulatedViewSeconds(600)
                        .acknowledgedAt(signedAt)
                        .build());
        when(signatureMapper.selectListByControlledFileId(902L)).thenReturn(List.of(
                DccControlledFileSignatureDO.builder()
                        .id(501L)
                        .controlledFileId(902L)
                        .actorId(77L)
                        .actionType("APPROVE")
                        .signatureMode("PASSWORD")
                        .signedAt(signedAt)
                        .comment("Approved")
                        .build()));

        DccControlledFileRespVO respVO = queryService.getControlledFile(99L, 902L);

        assertEquals(600L, respVO.getTrainingRecordFileId());
        assertEquals(2, respVO.getVersionHistory().size());
        assertEquals(1, respVO.getRouteSnapshots().size());
        assertEquals(1, respVO.getDistributionStatuses().size());
        assertEquals(1, respVO.getTrainingStatuses().size());
        assertEquals(1, respVO.getSignatureSummaries().size());
        assertTrue(Boolean.TRUE.equals(respVO.getCanPreview()));
        assertTrue(Boolean.TRUE.equals(respVO.getCanDownload()));
        assertTrue(Boolean.TRUE.equals(respVO.getCanObsolete()));
        assertFalse(Boolean.TRUE.equals(respVO.getHasPendingTrainingAcknowledgement()));
        assertEquals(600, respVO.getTrainingStatuses().get(0).getAssignments().get(0).getAccumulatedViewSeconds());
        assertEquals(600, respVO.getTrainingStatuses().get(0).getAssignments().get(0).getRequiredViewSeconds());
        assertFalse(Boolean.TRUE.equals(respVO.getTrainingStatuses().get(0).getAssignments().get(0).getEligibleToAcknowledge()));
    }

    @Test
    void getControlledFile_pendingManualDistribution_exposesManualReleaseFlag() {
        when(controlledFileMapper.selectById(903L)).thenReturn(DccControlledFileDO.builder()
                .id(903L)
                .masterId(701L)
                .categoryId(10L)
                .directoryId(20L)
                .requesterId(88L)
                .publishedFileId(504L)
                .title("SOP-002")
                .fileNumber("FI-002")
                .versionNo("3.0")
                .status(DccControlledFileStatusEnum.PENDING_MANUAL_DISTRIBUTION.getStatus())
                .effectiveDate(LocalDate.of(2026, 5, 15))
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(true);
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DISTRIBUTE))
                .thenReturn(true);
        when(trainingMapper.selectListByControlledFileId(903L)).thenReturn(List.of(
                DccControlledFileTrainingDO.builder()
                        .id(303L)
                        .controlledFileId(903L)
                        .departmentId(600L)
                        .status(DccControlledFileTrainingStatusEnum.ACKNOWLEDGED.getCode())
                        .build()));
        when(trainingAssignmentMapper.selectListByTrainingId(303L)).thenReturn(List.of(
                DccControlledFileTrainingAssignmentDO.builder()
                        .id(403L)
                        .trainingId(303L)
                        .userId(99L)
                        .status(DccControlledFileTrainingStatusEnum.ACKNOWLEDGED.getCode())
                        .acknowledgedAt(LocalDateTime.of(2026, 5, 15, 9, 0))
                        .build()));
        when(trainingProgressMapper.selectByControlledFileIdAndUserId(903L, 99L)).thenReturn(
                DccControlledFileTrainingProgressDO.builder()
                        .id(9002L)
                        .controlledFileId(903L)
                        .userId(99L)
                        .requiredViewSeconds(600)
                        .accumulatedViewSeconds(600)
                        .acknowledgedAt(LocalDateTime.of(2026, 5, 15, 9, 0))
                        .build());

        DccControlledFileRespVO respVO = queryService.getControlledFile(99L, 903L);

        assertTrue(Boolean.TRUE.equals(respVO.getCanManualRelease()));
        assertFalse(Boolean.TRUE.equals(respVO.getCanDownload()));
        assertFalse(Boolean.TRUE.equals(respVO.getCanPreview()));
    }

    private DccFileDirectoryDO directory(Long id, Long parentId, String name) {
        return DccFileDirectoryDO.builder()
                .id(id)
                .parentId(parentId)
                .code("DIR-" + id)
                .name(name)
                .active(Boolean.TRUE)
                .sort(1)
                .build();
    }

    private void stubEmptyDetailRelations(Long controlledFileId) {
        lenient().when(routeSnapshotMapper.selectListByControlledFileId(controlledFileId)).thenReturn(List.of());
        lenient().when(distributionMapper.selectListByControlledFileId(controlledFileId)).thenReturn(List.of());
        lenient().when(trainingMapper.selectListByControlledFileId(controlledFileId)).thenReturn(List.of());
        lenient().when(signatureMapper.selectListByControlledFileId(controlledFileId)).thenReturn(List.of());
    }
}
