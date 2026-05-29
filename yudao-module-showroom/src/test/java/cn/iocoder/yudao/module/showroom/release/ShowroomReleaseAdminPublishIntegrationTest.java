package cn.iocoder.yudao.module.showroom.release;

import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.ai.service.tts.AiTtsAliyunNlsCredentialService;
import cn.iocoder.yudao.module.infra.service.config.ConfigService;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomHallProductMapping;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import cn.iocoder.yudao.module.showroom.controller.display.ShowroomDisplayController;
import cn.iocoder.yudao.module.showroom.cover.ShowroomProductCoverBatchTaskService;
import cn.iocoder.yudao.module.showroom.cover.ShowroomProductCoverImageService;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductRevisionRelationMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.workflow.ShowroomChangeRequestMapper;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationCodexService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationTranslationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomProductNarrationCodexService;
import cn.iocoder.yudao.module.showroom.prompt.ShowroomImagePromptVersionService;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import static cn.iocoder.yudao.module.showroom.release.ShowroomReleaseAutoPublishService.AUTO_PUBLISH_STATE_KEY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Import({
        ShowroomAdminController.class,
        ShowroomApiRuntime.class,
        ShowroomDisplayController.class,
        ShowroomReleaseAutoPublishService.class
})
class ShowroomReleaseAdminPublishIntegrationTest extends AbstractShowroomReleaseDbTest {

    @Resource
    private ShowroomAdminController adminController;
    @Resource
    private ShowroomLegacyWebsiteConfigProjector legacyProjector;

    @MockBean
    private ShowroomWorkflowFacade workflowFacade;
    @MockBean
    private ShowroomApprovalActorResolver approvalActorResolver;
    @MockBean
    private ShowroomAssignmentService assignmentService;
    @MockBean
    private ShowroomProductCommentService commentService;
    @MockBean
    private SecurityFrameworkService securityFrameworkService;
    @MockBean
    private ShowroomProductCoverBatchTaskService productCoverBatchTaskService;
    @MockBean
    private ShowroomProductCoverImageService productCoverImageService;
    @MockBean
    private ShowroomCompanyNarrationCodexService narrationCodexService;
    @MockBean
    private ShowroomCompanyNarrationTranslationService narrationTranslationService;
    @MockBean
    private ShowroomProductNarrationCodexService productNarrationCodexService;
    @MockBean
    private ShowroomImagePromptVersionService imagePromptVersionService;
    @MockBean
    private ShowroomVersionBundleService versionBundleService;
    @MockBean
    private ShowroomProductRevisionRelationMapper productRevisionRelationMapper;
    @MockBean
    private ShowroomChangeRequestMapper changeRequestMapper;
    @MockBean
    private AiTtsAliyunNlsCredentialService aliyunNlsCredentialService;
    @MockBean
    private YudaoAiProperties yudaoAiProperties;
    @MockBean
    private ConfigService configService;
    @MockBean
    private ShowroomPublicReleaseReadbackVerifier publicReleaseReadbackVerifier;

    @BeforeEach
    void setUpSecurityRoles() {
        when(securityFrameworkService.hasRole(anyString())).thenAnswer(invocation -> {
            String roleCode = invocation.getArgument(0);
            return ShowroomAdminController.SHOWROOM_PUBLICITY_ROLE_CODE.equals(roleCode);
        });
    }

    @Test
    void publishReleaseEndpointShouldSwitchCurrentPointerAndExposeReadableContracts() throws Exception {
        seedPublishedFixture();
        bindDefaultSiteStage();

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(300L);

            var publish = adminController.publishRelease(scopedPublishReq());

            assertEquals(0, publish.getCode());
            assertNotNull(publish.getData());
            assertNotNull(publish.getData().releaseId());
            assertNotNull(publish.getData().manifestHash());
            verify(publicReleaseReadbackVerifier).verify(eq(DEFAULT_SITE_KEY), eq(DEFAULT_STAGE),
                    eq(publish.getData().releaseId()), eq(publish.getData().manifestHash()),
                    eq(publish.getData().rootDocumentId()));

            var current = manifestQueryService.getCurrentResponse(DEFAULT_SITE_KEY, DEFAULT_STAGE, new HttpHeaders());
            assertEquals(HttpStatus.OK, current.getStatusCode());
            assertTrue(current.getBody().contains("\"releaseId\":\"" + publish.getData().releaseId() + "\""));

            var websiteConfig = legacyProjector.projectCurrentPayload(defaultReleaseScope());
            assertEquals(0, websiteConfig.getCode());
            assertEquals("盈泰医疗", websiteConfig.getData().company().name());
            assertEquals(1, websiteConfig.getData().showrooms().size());
        }
    }

    @Test
    void hallUpdateShouldMarkReleaseDirtyForAutoPublish() throws Exception {
        var fixture = seedPublishedFixture();
        reset(configService);

        contentService.updateHall(fixture.hallId(), "神经介植入展厅", "Neuro Intervention Hall", "主分支联调", "Main branch");

        verify(configService).createConfig(argThat(req ->
                AUTO_PUBLISH_STATE_KEY.equals(req.getKey())
                        && req.getValue() != null
                        && req.getValue().contains("\"dirty\":true")
                        && req.getValue().contains("\"lastDirtyReason\":\"HALL_UPDATED\"")));
    }

    @Test
    void publishReleaseShouldFailFastWhenMappedProductHasNoLiveRevision() throws Exception {
        var fixture = seedPublishedFixture();
        bindDefaultSiteStage();
        var invalidProduct = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "P-SKIP-001", "缺少发布版本产品", "Product Without Live Revision",
                java.util.Map.of("target_market", "must-block")));

        contentService.replaceHallProductMappings(fixture.hallId(), java.util.List.of(
                new ShowroomHallProductMapping(fixture.productId(), 1),
                new ShowroomHallProductMapping(invalidProduct.productId(), 2)
        ));
        var invalidOnlyHall = contentService.createHall("HALL_SKIP_ONLY", "仅坏产品展厅", "Invalid Only Hall", "", "");
        contentService.replaceHallProductMappings(invalidOnlyHall.hallId(), java.util.List.of(
                new ShowroomHallProductMapping(invalidProduct.productId(), 1)
        ));

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(300L);

            IllegalStateException exception = assertThrows(IllegalStateException.class,
                    () -> adminController.publishRelease(scopedPublishReq()));

            assertTrue(exception.getMessage().contains("SHOWROOM_RELEASE_PRODUCT_BLOCKED"));
            assertTrue(exception.getMessage().contains("P-SKIP-001"));
            assertTrue(exception.getMessage().contains("live product revision not found"));
        }
    }

    @Test
    void publishReleaseShouldFailWhenPublicWebsiteReadbackFails() throws Exception {
        seedPublishedFixture();
        bindDefaultSiteStage();
        doThrow(new IllegalStateException("SHOWROOM_RELEASE_PUBLIC_READBACK_FAILED: Website current readback failed"))
                .when(publicReleaseReadbackVerifier)
                .verify(eq(DEFAULT_SITE_KEY), eq(DEFAULT_STAGE), anyString(), anyString(), anyString());

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(300L);

            IllegalStateException exception = assertThrows(IllegalStateException.class,
                    () -> adminController.publishRelease(scopedPublishReq()));

            assertTrue(exception.getMessage().contains("SHOWROOM_RELEASE_PUBLIC_READBACK_FAILED"));
        }
    }

    @Test
    void publishReleaseShouldReuseLogicallyDeletedAssetRows() throws Exception {
        PublishedFixture fixture = seedPublishedFixture();
        bindDefaultSiteStage();
        ShowroomMaterializedRelease firstRelease = publisherService.publishRelease(900L, fixture.publishedAt(),
                DEFAULT_SITE_KEY, DEFAULT_STAGE);
        ShowroomMaterializedRelease.MaterializedAsset productPreviewAsset = firstRelease.assets().stream()
                .filter(asset -> ("product-" + fixture.productId() + "-preview").equals(asset.assetId()))
                .findFirst()
                .orElseThrow();
        var existingAsset = releaseAssetMapper.selectByAssetIdAndContentHash(
                productPreviewAsset.assetId(), productPreviewAsset.contentHash());
        assertNotNull(existingAsset);
        releaseAssetMapper.deleteById(existingAsset.getId());

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(300L);

            var publish = adminController.publishRelease(scopedPublishReq());

            assertEquals(0, publish.getCode());
            assertNotNull(releaseAssetMapper.selectByAssetIdAndContentHash(
                    productPreviewAsset.assetId(), productPreviewAsset.contentHash()));
        }
    }

    @Test
    void selectAnyByAssetIdAndContentHashShouldSeeLogicallyDeletedAssets() throws Exception {
        PublishedFixture fixture = seedPublishedFixture();
        bindDefaultSiteStage();
        ShowroomMaterializedRelease firstRelease = publisherService.publishRelease(900L, fixture.publishedAt(),
                DEFAULT_SITE_KEY, DEFAULT_STAGE);
        ShowroomMaterializedRelease.MaterializedAsset productPreviewAsset = firstRelease.assets().stream()
                .filter(asset -> ("product-" + fixture.productId() + "-preview").equals(asset.assetId()))
                .findFirst()
                .orElseThrow();
        var existingAsset = releaseAssetMapper.selectByAssetIdAndContentHash(
                productPreviewAsset.assetId(), productPreviewAsset.contentHash());
        assertNotNull(existingAsset);
        releaseAssetMapper.deleteById(existingAsset.getId());

        var deletedAsset = releaseAssetMapper.selectAnyByAssetIdAndContentHash(
                productPreviewAsset.assetId(), productPreviewAsset.contentHash());

        assertNotNull(deletedAsset);
        assertTrue(Boolean.TRUE.equals(deletedAsset.getDeleted()));
    }

    private ShowroomAdminController.ReleasePublishReqVO scopedPublishReq() {
        return new ShowroomAdminController.ReleasePublishReqVO(DEFAULT_SITE_KEY, DEFAULT_STAGE);
    }
}
