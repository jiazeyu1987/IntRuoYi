package cn.iocoder.yudao.module.showroom.integration;

import cn.idev.excel.EasyExcel;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.ai.service.tts.AiTtsAliyunNlsCredentialService;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.config.ConfigService;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetOperations;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import cn.iocoder.yudao.module.showroom.controller.admin.vo.product.ShowroomProductExcelVO;
import cn.iocoder.yudao.module.showroom.cover.ShowroomProductCoverBatchTaskService;
import cn.iocoder.yudao.module.showroom.cover.ShowroomProductCoverImageService;
import cn.iocoder.yudao.module.showroom.dal.mysql.asset.ShowroomPreviewAssetVersionMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductRevisionRelationMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.workflow.ShowroomChangeRequestMapper;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationCodexService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationTranslationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationKey;
import cn.iocoder.yudao.module.showroom.narration.ShowroomPersistentNarrationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomProductNarrationCodexService;
import cn.iocoder.yudao.module.showroom.prompt.ShowroomImagePromptVersionService;
import cn.iocoder.yudao.module.showroom.release.ShowroomLegacyWebsiteConfigProjector;
import cn.iocoder.yudao.module.showroom.release.ShowroomVersionBundleService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomApprovalActorResolver;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomAssignmentService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowFacade;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Import({
        ShowroomAdminController.class,
        ShowroomApiRuntime.class,
        ShowroomPersistentContentService.class
})
class ShowroomProductExcelImportExportIntegrationTest extends BaseDbUnitTest {

    @Resource
    private ShowroomAdminController adminController;

    @Resource
    private ShowroomPersistentContentService contentService;

    @MockBean
    private ShowroomWorkflowFacade workflowFacade;
    @MockBean
    private ShowroomAssignmentService assignmentService;
    @MockBean
    private ShowroomApprovalActorResolver approvalActorResolver;
    @MockBean
    private ShowroomProductCommentService commentService;
    @MockBean
    private SecurityFrameworkService securityFrameworkService;
    @MockBean
    private ShowroomProductCoverImageService productCoverImageService;
    @MockBean
    private ShowroomProductCoverBatchTaskService productCoverBatchTaskService;
    @MockBean
    private ShowroomImagePromptVersionService imagePromptVersionService;
    @MockBean
    private ShowroomVersionBundleService versionBundleService;
    @MockBean
    private ShowroomPersistentNarrationService narrationService;
    @MockBean
    private ShowroomCompanyNarrationCodexService narrationCodexService;
    @MockBean
    private ShowroomCompanyNarrationTranslationService narrationTranslationService;
    @MockBean
    private ShowroomProductNarrationCodexService productNarrationCodexService;
    @MockBean
    private ShowroomPreviewAssetVersionMapper previewAssetVersionMapper;
    @MockBean
    private ShowroomPreviewAssetOperations previewAssetService;
    @MockBean
    private FileMapper fileMapper;
    @MockBean
    private ConfigService configService;
    @MockBean
    private AiTtsAliyunNlsCredentialService aliyunNlsCredentialService;
    @MockBean
    private YudaoAiProperties yudaoAiProperties;
    @MockBean
    private ShowroomProductRevisionRelationMapper productRevisionRelationMapper;
    @MockBean
    private ShowroomChangeRequestMapper changeRequestMapper;
    @MockBean
    private ShowroomLegacyWebsiteConfigProjector legacyWebsiteConfigProjector;

    @BeforeEach
    void setUp() {
        when(commentService.pageByProduct(anyLong(), any(), any(), any())).thenReturn(List.of());
        when(narrationService.live(any(ShowroomNarrationKey.class))).thenReturn(Optional.empty());
        when(assignmentService.getLatestOpenWholeProductAssignment(anyLong())).thenReturn(null);
        when(changeRequestMapper.selectListByTarget(anyString(), anyLong())).thenReturn(List.of());
        when(productRevisionRelationMapper.selectListByProductRevisionId(anyLong())).thenReturn(List.of());
        when(securityFrameworkService.hasRole(anyString())).thenAnswer(invocation -> {
            String roleCode = invocation.getArgument(0);
            Long loginUserId = SecurityFrameworkUtils.getLoginUserId();
            if (loginUserId == null) {
                return false;
            }
            return switch (roleCode) {
                case "showroom_publicity" -> loginUserId == 300L;
                case "super_admin" -> loginUserId == 1L;
                default -> false;
            };
        });
    }

    @Test
    void exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns() throws Exception {
        var first = contentService.publishProductRevision(contentService.saveProductDraft(new ShowroomProductDraft(
                null, "EXCEL-001", "产品一", "Product One",
                java.util.Map.of(
                        "owner_company_id", "1",
                        "product_owner_type", "YINGTAI",
                        "lifecycle_stage", "REGISTERED",
                        "target_market", "市场一",
                        "cover_image", "/admin-api/infra/file/28/get/showroom/product/cover-1.png")))
                .revisionId(), 901L);
        var second = contentService.publishProductRevision(contentService.saveProductDraft(new ShowroomProductDraft(
                null, "EXCEL-002", "产品二", "Product Two",
                java.util.Map.of(
                        "owner_company_id", "1",
                        "product_owner_type", "YINGTAI",
                        "lifecycle_stage", "R_AND_D",
                        "target_market", "市场二")))
                .revisionId(), 902L);

        MockHttpServletResponse response = new MockHttpServletResponse();
        withLoginUser(300L, () -> {
            adminController.exportProductExcel(
                    new ShowroomAdminController.PageQueryReqVO("EXCEL-", 1, 1, null,
                            null, null, null, null, null),
                    response);
            return null;
        });

        List<ShowroomProductExcelVO> rows = ExcelUtils.read(
                new ByteArrayInputStream(response.getContentAsByteArray()),
                ShowroomProductExcelVO.class
        );
        List<String> header = readHeader(response.getContentAsByteArray());

        assertEquals(2, rows.size());
        assertTrue(rows.stream().anyMatch(row -> "EXCEL-001".equals(row.getProductCode())));
        assertTrue(rows.stream().anyMatch(row -> "EXCEL-002".equals(row.getProductCode())));
        assertTrue(header.contains("持证人"));
        assertFalse(header.contains("产品归属/类型"));
        assertFalse(header.contains("音频"));
        assertFalse(header.contains("封面"));
        assertFalse(header.contains("讲解稿"));
        assertEquals(first.productId(), contentService.getCurrentOrLatestProductRevision(first.productId()).productId());
        assertEquals(second.productId(), contentService.getCurrentOrLatestProductRevision(second.productId()).productId());
    }

    @Test
    void getProductImportTemplateShouldExposeTextOnlyExcelContract() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        withLoginUser(300L, () -> {
            adminController.getProductImportTemplate(response);
            return null;
        });

        List<String> header = readHeader(response.getContentAsByteArray());
        assertTrue(header.contains("产品编码"));
        assertTrue(header.contains("中文名称"));
        assertTrue(header.contains("持证人"));
        assertFalse(header.contains("产品归属/类型"));
        assertTrue(header.contains("注册证"));
        assertTrue(header.contains("临床效果"));
        assertTrue(header.contains("FIM状态"));
        assertFalse(header.contains("音频"));
        assertFalse(header.contains("封面"));
        assertFalse(header.contains("讲解稿"));
    }

    @Test
    void importProductExcelShouldPublishChangedRowsSkipUnchangedRowsAndPreserveMediaFields() throws Exception {
        var changed = contentService.publishProductRevision(contentService.saveProductDraft(new ShowroomProductDraft(
                null, "IMPORT-001", "导入前产品一", "Import Product One",
                java.util.Map.of(
                        "owner_company_id", "1",
                        "product_owner_type", "YINGTAI",
                        "lifecycle_stage", "REGISTERED",
                        "target_market", "旧市场",
                        "pipeline_layout", "旧布局",
                        "registration_certificate", "旧注册证",
                        "cover_image", "/admin-api/infra/file/28/get/showroom/product/cover-1.png")))
                .revisionId(), 903L);
        var unchanged = contentService.publishProductRevision(contentService.saveProductDraft(new ShowroomProductDraft(
                null, "IMPORT-002", "导入前产品二", "Import Product Two",
                java.util.Map.of(
                        "owner_company_id", "1",
                        "product_owner_type", "YINGTAI",
                        "lifecycle_stage", "REGISTERED",
                        "target_market", "保持不变",
                        "registration_certificate", "保持不变注册证")))
                .revisionId(), 904L);

        byte[] excelBytes = buildImportExcel(List.of(
                showroomRow("IMPORT-001", "导入后产品一", "Import Product One",
                        "瑛泰医疗", "YINGTAI", "REGISTERED",
                        "", "新布局", "新适应症", "新卖点", "新型号", "新注册证", "", "进行中"),
                showroomRow("IMPORT-002", "导入前产品二", "Import Product Two",
                        "瑛泰医疗", "YINGTAI", "REGISTERED",
                        "保持不变", "", "", "", "", "保持不变注册证", "", ""),
                showroomRow("IMPORT-404", "不存在产品", "Missing Product",
                        "瑛泰医疗", "YINGTAI", "REGISTERED",
                        "无", "", "", "", "", "", "", "")
        ));
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "showroom-product-import.xlsx",
                "application/vnd.ms-excel",
                excelBytes
        );

        ShowroomAdminController.ShowroomProductImportRespVO response = withLoginUser(300L,
                () -> adminController.importProductExcel(file).getCheckedData());

        assertEquals(3, response.totalRows());
        assertEquals(1, response.successCount());
        assertEquals(1, response.skippedCount());
        assertEquals(1, response.failureCount());
        assertEquals(List.of("IMPORT-001"), response.successProductCodes());
        assertEquals(List.of("IMPORT-002"), response.skippedProductCodes());
        assertEquals("IMPORT-404", response.failures().get(0).productCode());

        var changedCurrent = contentService.requireCurrentProductRevision(changed.productId());
        assertEquals(2, changedCurrent.revisionNo());
        assertEquals("PUBLISHED", changedCurrent.status());
        assertEquals("导入后产品一", changedCurrent.nameCn());
        assertEquals("", responseOrEmpty(changedCurrent.fields().get("target_market")));
        assertEquals("新布局", changedCurrent.fields().get("pipeline_layout"));
        assertEquals("新注册证", changedCurrent.fields().get("registration_certificate"));
        assertEquals("/admin-api/infra/file/28/get/showroom/product/cover-1.png",
                changedCurrent.fields().get("cover_image"));

        var unchangedCurrent = contentService.requireCurrentProductRevision(unchanged.productId());
        assertEquals(1, unchangedCurrent.revisionNo());
        assertEquals("导入前产品二", unchangedCurrent.nameCn());

        verify(narrationService, never()).generateAudio(anyLong());
        verify(productNarrationCodexService, never()).translateZhToEn(anyString());
    }

    private static ShowroomProductExcelVO showroomRow(String productCode, String nameCn, String nameEn,
                                                      String ownerCompanyName, String productOwnerType,
                                                      String lifecycleStage, String targetMarket,
                                                      String pipelineLayout, String indicationContent,
                                                      String coreSellingPoints, String modelSpecification,
                                                      String registrationCertificate, String clinicalEffect,
                                                      String fimStatus) {
        return ShowroomProductExcelVO.builder()
                .productCode(productCode)
                .nameCn(nameCn)
                .nameEn(nameEn)
                .ownerCompanyName(ownerCompanyName)
                .productOwnerType(productOwnerType)
                .lifecycleStage(lifecycleStage)
                .targetMarket(targetMarket)
                .pipelineLayout(pipelineLayout)
                .indicationContent(indicationContent)
                .coreSellingPoints(coreSellingPoints)
                .modelSpecification(modelSpecification)
                .registrationCertificate(registrationCertificate)
                .clinicalEffect(clinicalEffect)
                .fimStatus(fimStatus)
                .build();
    }

    private static byte[] buildImportExcel(List<ShowroomProductExcelVO> rows) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            EasyExcel.write(outputStream, ShowroomProductExcelVO.class)
                    .sheet("产品列表")
                    .doWrite(rows);
            return outputStream.toByteArray();
        }
    }

    private static List<String> readHeader(byte[] bytes) throws IOException {
        try (org.apache.poi.ss.usermodel.Workbook workbook =
                     org.apache.poi.ss.usermodel.WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            org.apache.poi.ss.usermodel.Row row = workbook.getSheetAt(0).getRow(0);
            java.util.List<String> headers = new java.util.ArrayList<>();
            for (int cellIndex = 0; cellIndex < row.getLastCellNum(); cellIndex++) {
                headers.add(row.getCell(cellIndex).getStringCellValue());
            }
            return headers;
        }
    }

    private static String responseOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private <T> T withLoginUser(Long userId, CheckedSupplier<T> supplier) throws Exception {
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(userId);
            return supplier.get();
        }
    }

    @FunctionalInterface
    private interface CheckedSupplier<T> {
        T get() throws Exception;
    }
}
