package cn.iocoder.yudao.module.showroom.integration;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai.service.model.AiModelService;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.ai.service.tts.AiTtsAliyunNlsCredentialService;
import cn.iocoder.yudao.module.ai.service.tts.AliyunNlsTtsSynthesizer;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPersistentPreviewAssetService;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetDraftCommand;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetFiles;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetTargetType;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCommentAnchorType;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanyDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductRevision;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import cn.iocoder.yudao.module.showroom.controller.display.ShowroomDisplayController;
import cn.iocoder.yudao.module.showroom.foundation.contract.ShowroomRoleModelContract;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudienceType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudioDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationKey;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationLanguage;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationTargetType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationVersion;
import cn.iocoder.yudao.module.showroom.narration.ShowroomAliyunNlsAudioGenerationAdapter;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationTranslationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomProductNarrationCodexService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomPersistentNarrationService;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomApprovalDetail;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomAssignmentService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomApprovalActorResolver;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomPersistentWorkflowService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowFacade;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.notify.NotifyTemplateDO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.UserRoleDO;
import cn.iocoder.yudao.module.system.dal.mysql.dept.DeptMapper;
import cn.iocoder.yudao.module.system.dal.mysql.notify.NotifyMessageMapper;
import cn.iocoder.yudao.module.system.dal.mysql.notify.NotifyTemplateMapper;
import cn.iocoder.yudao.module.system.dal.mysql.permission.RoleMapper;
import cn.iocoder.yudao.module.system.dal.mysql.permission.UserRoleMapper;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import cn.iocoder.yudao.module.system.service.notify.NotifyMessageServiceImpl;
import cn.iocoder.yudao.module.system.service.notify.NotifySendServiceImpl;
import cn.iocoder.yudao.module.system.service.notify.NotifyTemplateServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.enums.CommonStatusEnum.ENABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@Import({
        ShowroomAdminController.class,
        ShowroomDisplayController.class,
        ShowroomApiRuntime.class,
        ShowroomPersistentContentService.class,
        ShowroomPersistentNarrationService.class,
        ShowroomAliyunNlsAudioGenerationAdapter.class,
        ShowroomCompanyNarrationTranslationService.class,
        ShowroomPersistentPreviewAssetService.class,
        ShowroomPersistentWorkflowService.class,
        ShowroomWorkflowFacade.class,
        ShowroomAssignmentService.class,
        ShowroomApprovalActorResolver.class,
        ShowroomProductCommentService.class,
        NotifyMessageSendApiImpl.class,
        NotifySendServiceImpl.class,
        NotifyMessageServiceImpl.class,
        NotifyTemplateServiceImpl.class
})
class ShowroomHttpApiIntegrationTest extends BaseDbUnitTest {

    private static final String ASSIGNMENT_TEMPLATE_CODE = "SHOWROOM_ASSIGNMENT";

    @Resource
    private ShowroomAdminController adminController;

    @Resource
    private ShowroomPersistentContentService contentService;

    @Resource
    private ShowroomDisplayController displayController;

    @Resource
    private ShowroomPersistentPreviewAssetService previewAssetService;
    @Resource
    private ShowroomPersistentNarrationService narrationService;

    @MockBean
    private FileMapper fileMapper;
    @MockBean
    private FileService fileService;
    @MockBean
    private AliyunNlsTtsSynthesizer aliyunNlsTtsSynthesizer;
    @MockBean
    private AiTtsAliyunNlsCredentialService aliyunNlsCredentialService;
    @MockBean
    private YudaoAiProperties yudaoAiProperties;
    @MockBean
    private AiModelService aiModelService;
    @MockBean
    private SecurityFrameworkService securityFrameworkService;
    @MockBean
    private ShowroomCompanyNarrationTranslationService narrationTranslationService;
    @MockBean
    private ShowroomProductNarrationCodexService productNarrationCodexService;

    @Resource
    private AdminUserMapper adminUserMapper;
    @Resource
    private DeptMapper deptMapper;
    @Resource
    private RoleMapper roleMapper;
    @Resource
    private UserRoleMapper userRoleMapper;
    @Resource
    private NotifyTemplateMapper notifyTemplateMapper;
    @Resource
    private NotifyMessageMapper notifyMessageMapper;

    @Test
    void controllersShouldExposeRealAdminAndDisplayRoutes() {
        assertTrue(ShowroomAdminController.class.isAnnotationPresent(RestController.class));
        assertTrue(ShowroomDisplayController.class.isAnnotationPresent(RestController.class));
        assertEquals("/showroom", ShowroomAdminController.class.getAnnotation(RequestMapping.class).value()[0]);
        assertEquals("/showroom/display",
                ShowroomDisplayController.class.getAnnotation(RequestMapping.class).value()[0]);
    }

    @Test
    void appConfigShouldAggregateCompanyHallProductAndBilingualMedia() {
        var liveCompany = contentService.publishCompanyRevision(contentService.saveCompanyDraft(
                new ShowroomCompanyDraft(null, "MAIN", "盈泰医疗",
                        Map.of("development_history", "盈泰医疗发展历程")))
                .revisionId(), 901L);
        mockFile(501L, 28L, "showroom/preview/company-home.png", "image/png");
        mockFile(511L, 29L, "showroom/narration/company-zh.wav", "audio/wav");
        mockFile(512L, 29L, "showroom/narration/company-en.wav", "audio/wav");
        publishPreviewAsset(ShowroomPreviewAssetTargetType.COMPANY, liveCompany.companyId(),
                liveCompany.revisionId(), 501L);
        publishNarration(ShowroomNarrationTargetType.COMPANY, liveCompany.companyId(), liveCompany.revisionId(),
                ShowroomNarrationLanguage.ZH, "公司中文讲解", 511L, "ruoxi");
        publishNarration(ShowroomNarrationTargetType.COMPANY, liveCompany.companyId(), liveCompany.revisionId(),
                ShowroomNarrationLanguage.EN, "English company narration", 512L, "ruoxi");

        var firstProduct = contentService.publishProductRevision(contentService.saveProductDraft(
                new ShowroomProductDraft(null, "P-101", "导丝系统", "Guidewire System",
                        Map.of("target_market", "冠脉市场", "core_selling_points", "更顺滑",
                                "registration_certificate", "注册证 A")))
                .revisionId(), 902L);
        var secondProduct = contentService.publishProductRevision(contentService.saveProductDraft(
                new ShowroomProductDraft(null, "P-102", "导管系统", "Catheter System",
                        Map.of("target_market", "外周市场", "core_selling_points", "更稳定",
                                "registration_certificate", "注册证 B")))
                .revisionId(), 903L);

        mockFile(601L, 28L, "showroom/preview/hall-cardiology.png", "image/png");
        mockFile(611L, 28L, "showroom/preview/product-101.png", "image/png");
        mockFile(612L, 28L, "showroom/preview/product-102.png", "image/png");
        mockFile(621L, 29L, "showroom/narration/product-101-zh.wav", "audio/wav");
        mockFile(622L, 29L, "showroom/narration/product-101-en.wav", "audio/wav");
        mockFile(623L, 29L, "showroom/narration/product-102-zh.wav", "audio/wav");
        mockFile(624L, 29L, "showroom/narration/product-102-en.wav", "audio/wav");

        publishPreviewAsset(ShowroomPreviewAssetTargetType.PRODUCT, firstProduct.productId(),
                firstProduct.revisionId(), 611L);
        publishPreviewAsset(ShowroomPreviewAssetTargetType.PRODUCT, secondProduct.productId(),
                secondProduct.revisionId(), 612L);
        publishNarration(ShowroomNarrationTargetType.PRODUCT, firstProduct.productId(), firstProduct.revisionId(),
                ShowroomNarrationLanguage.ZH, "产品一中文讲解", 621L, "ruoxi");
        publishNarration(ShowroomNarrationTargetType.PRODUCT, firstProduct.productId(), firstProduct.revisionId(),
                ShowroomNarrationLanguage.EN, "English product narration one", 622L, "ruoxi");
        publishNarration(ShowroomNarrationTargetType.PRODUCT, secondProduct.productId(), secondProduct.revisionId(),
                ShowroomNarrationLanguage.ZH, "产品二中文讲解", 623L, "ruoxi");
        publishNarration(ShowroomNarrationTargetType.PRODUCT, secondProduct.productId(), secondProduct.revisionId(),
                ShowroomNarrationLanguage.EN, "English product narration two", 624L, "ruoxi");

        var hall = adminController.createHall(new ShowroomAdminController.HallSaveReqVO(
                "CARDIOLOGY", "心内介入展厅", "心内展厅说明")).getCheckedData();
        publishPreviewAsset(ShowroomPreviewAssetTargetType.HALL, hall.hallId(), hall.hallId(), 601L);
        adminController.updateHallProductMapping(new ShowroomAdminController.HallMappingReqVO(
                hall.hallId(), List.of(
                new ShowroomAdminController.HallProductMappingReqVO(secondProduct.productId(), 2),
                new ShowroomAdminController.HallProductMappingReqVO(firstProduct.productId(), 1))));

        ShowroomDisplayController.AppConfigPayload payload = displayController.getAppConfig().getCheckedData();

        assertEquals("盈泰医疗", payload.company().name());
        assertEquals("/admin-api/infra/file/28/get/showroom/preview/company-home.png",
                payload.company().homeImageUrl());
        assertEquals("公司中文讲解", payload.company().subtitleZh());
        assertEquals("English company narration", payload.company().subtitleEn());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/company-zh.wav",
                payload.company().audioZhUrl());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/company-en.wav",
                payload.company().audioEnUrl());

        assertEquals(1, payload.showrooms().size());
        var showroom = payload.showrooms().get(0);
        assertEquals("CARDIOLOGY", showroom.hallCode());
        assertEquals("心内介入展厅", showroom.name());
        assertEquals("心内展厅说明", showroom.description());
        assertEquals("/admin-api/infra/file/28/get/showroom/preview/hall-cardiology.png",
                showroom.previewImageUrl());

        assertEquals(2, showroom.products().size());
        assertEquals(firstProduct.productId(), showroom.products().get(0).productId());
        assertEquals(secondProduct.productId(), showroom.products().get(1).productId());
        assertEquals("导丝系统", showroom.products().get(0).nameCn());
        assertEquals("Guidewire System", showroom.products().get(0).nameEn());
        assertEquals("/admin-api/infra/file/28/get/showroom/preview/product-101.png",
                showroom.products().get(0).previewImageUrl());
        assertEquals("产品一中文讲解", showroom.products().get(0).subtitleZh());
        assertEquals("English product narration one", showroom.products().get(0).subtitleEn());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/product-101-zh.wav",
                showroom.products().get(0).audioZhUrl());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/product-101-en.wav",
                showroom.products().get(0).audioEnUrl());
    }

    @Test
    void appConfigShouldFailFastWhenLiveProductPreviewAssetIsMissingInsteadOfFallingBackToCoverImage() {
        var liveCompany = contentService.publishCompanyRevision(contentService.saveCompanyDraft(
                new ShowroomCompanyDraft(null, "MAIN", "盈泰医疗",
                        Map.of("development_history", "盈泰医疗发展历程")))
                .revisionId(), 901L);
        mockFile(701L, 28L, "showroom/preview/company-home.png", "image/png");
        mockFile(711L, 29L, "showroom/narration/company-zh.wav", "audio/wav");
        mockFile(712L, 29L, "showroom/narration/company-en.wav", "audio/wav");
        publishPreviewAsset(ShowroomPreviewAssetTargetType.COMPANY, liveCompany.companyId(),
                liveCompany.revisionId(), 701L);
        publishNarration(ShowroomNarrationTargetType.COMPANY, liveCompany.companyId(), liveCompany.revisionId(),
                ShowroomNarrationLanguage.ZH, "公司中文讲解", 711L, "ruoxi");
        publishNarration(ShowroomNarrationTargetType.COMPANY, liveCompany.companyId(), liveCompany.revisionId(),
                ShowroomNarrationLanguage.EN, "English company narration", 712L, "ruoxi");

        var product = contentService.publishProductRevision(contentService.saveProductDraft(
                new ShowroomProductDraft(null, "P-201", "仅封面产品", "Cover Only Product",
                        Map.of("target_market", "冠脉市场",
                                "cover_image", "https://cdn.example.com/products/cover-only.png",
                                "core_selling_points", "只有封面，没有预览图",
                                "registration_certificate", "注册证 C")))
                .revisionId(), 904L);
        mockFile(721L, 28L, "showroom/preview/hall-cover-only.png", "image/png");
        mockFile(731L, 29L, "showroom/narration/product-201-zh.wav", "audio/wav");
        mockFile(732L, 29L, "showroom/narration/product-201-en.wav", "audio/wav");
        publishNarration(ShowroomNarrationTargetType.PRODUCT, product.productId(), product.revisionId(),
                ShowroomNarrationLanguage.ZH, "产品中文讲解", 731L, "ruoxi");
        publishNarration(ShowroomNarrationTargetType.PRODUCT, product.productId(), product.revisionId(),
                ShowroomNarrationLanguage.EN, "English product narration", 732L, "ruoxi");

        var hall = adminController.createHall(new ShowroomAdminController.HallSaveReqVO(
                "COVER_ONLY", "仅封面展厅", "用于验证不允许回退")).getCheckedData();
        publishPreviewAsset(ShowroomPreviewAssetTargetType.HALL, hall.hallId(), hall.hallId(), 721L);
        adminController.updateHallProductMapping(new ShowroomAdminController.HallMappingReqVO(
                hall.hallId(), List.of(new ShowroomAdminController.HallProductMappingReqVO(product.productId(), 1))));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> displayController.getAppConfig().getCheckedData());

        assertTrue(exception.getMessage().contains("preview asset"));
        assertFalse(exception.getMessage().contains("cover-only.png"));
    }

    @Test
    void companyPublishShouldRequirePublicityRoleAndPublishDirectly() {
        when(securityFrameworkService.hasRole(anyString())).thenReturn(false);
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1131L);
            ServiceException denied = assertThrows(ServiceException.class, () -> adminController.publishCompany(
                    new ShowroomAdminController.CompanyDraftReqVO(null, "MAIN", "瑛泰",
                            Map.of("development_history", "企宣版本"))));
            assertEquals(403, denied.getCode());
        }

        var baseline = contentService.saveCompanyDraft(new ShowroomCompanyDraft(
                null, "MAIN", "瑛泰", Map.of("development_history", "初始版本")));
        contentService.publishCompanyRevision(baseline.revisionId(), 901L);

        when(securityFrameworkService.hasRole(ShowroomAdminController.SHOWROOM_PUBLICITY_ROLE_CODE)).thenReturn(true);
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1131L);
            var published = adminController.publishCompany(new ShowroomAdminController.CompanyDraftReqVO(
                    baseline.companyId(), "MAIN", "瑛泰医疗",
                    Map.of("development_history", "企宣直发版本"))).getCheckedData();

            assertEquals("瑛泰医疗", published.displayName());
            assertEquals("PUBLISHED", published.status());
            assertTrue(published.live());
            assertEquals("企宣直发版本", published.fields().get("development_history"));
            assertEquals(published.revisionId(),
                    contentService.requireCurrentCompanyRevision().revisionId());
            assertFalse(contentService.versionAudits("COMPANY", baseline.companyId()).isEmpty());
        }
    }

    @Test
    void companyNarrationGenerateAndPublishShouldRequirePublicityRoleAndPersistZhEnAudio() throws Exception {
        var baseline = contentService.saveCompanyDraft(new ShowroomCompanyDraft(
                null, "MAIN", "瑛泰", Map.of("development_history", "公司发展介绍")));
        var liveCompany = contentService.publishCompanyRevision(baseline.revisionId(), 901L);

        when(securityFrameworkService.hasRole(anyString())).thenReturn(false);
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1131L);
            ServiceException denied = assertThrows(ServiceException.class,
                    () -> adminController.generateCompanyNarrationAudio(
                            new ShowroomAdminController.CompanyNarrationGenerateReqVO(
                                    liveCompany.companyId(), liveCompany.revisionId(), "中文公司语音介绍")));
            assertEquals(403, denied.getCode());
        }

        when(securityFrameworkService.hasRole(ShowroomAdminController.SHOWROOM_PUBLICITY_ROLE_CODE)).thenReturn(true);
        when(narrationTranslationService.translateZhToEn("中文公司语音介绍"))
                .thenReturn("English company narration");

        YudaoAiProperties.Tts tts = new YudaoAiProperties.Tts();
        tts.getAliyunNls().setFormat("wav");
        when(yudaoAiProperties.getTts()).thenReturn(tts);
        when(aliyunNlsCredentialService.resolveVoice(tts, null)).thenReturn("ruoxi");
        when(aliyunNlsCredentialService.resolveAccessToken(tts)).thenReturn("saved-token");
        when(aliyunNlsCredentialService.resolveAppKey(tts)).thenReturn("saved-appkey");
        when(aliyunNlsTtsSynthesizer.synthesize("中文公司语音介绍", tts, "ruoxi", "saved-token", "saved-appkey"))
                .thenReturn(buildSilentWavBytes(2));
        when(aliyunNlsTtsSynthesizer.synthesize("English company narration", tts, "ruoxi", "saved-token", "saved-appkey"))
                .thenReturn(buildSilentWavBytes(3));
        when(fileService.createFileAndReturnId(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.contains("company-" + liveCompany.companyId()),
                org.mockito.ArgumentMatchers.eq("showroom/narration"),
                org.mockito.ArgumentMatchers.eq("audio/wav")))
                .thenReturn(99311L)
                .thenReturn(99312L);

        FileDO zhAudioFile = FileDO.builder()
                .id(99311L)
                .configId(29L)
                .name("company-zh-ruoxi.wav")
                .path("showroom/narration/generated/company-zh-ruoxi.wav")
                .url("http://127.0.0.1:9000/yudao/showroom/narration/generated/company-zh-ruoxi.wav")
                .type("audio/wav")
                .size(500L)
                .build();
        FileDO enAudioFile = FileDO.builder()
                .id(99312L)
                .configId(29L)
                .name("company-en-ruoxi.wav")
                .path("showroom/narration/generated/company-en-ruoxi.wav")
                .url("http://127.0.0.1:9000/yudao/showroom/narration/generated/company-en-ruoxi.wav")
                .type("audio/wav")
                .size(700L)
                .build();
        when(fileMapper.selectById(99311L)).thenReturn(zhAudioFile);
        when(fileMapper.selectById(99312L)).thenReturn(enAudioFile);

        ShowroomAdminController.CompanyNarrationGenerateRespVO generated;
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1131L);
            generated = adminController.generateCompanyNarrationAudio(
                    new ShowroomAdminController.CompanyNarrationGenerateReqVO(
                            liveCompany.companyId(), liveCompany.revisionId(), "中文公司语音介绍"))
                    .getCheckedData();
        }

        assertEquals(liveCompany.companyId(), generated.companyId());
        assertEquals("English company narration", generated.introTextEn());
        assertEquals("ruoxi", generated.voice());
        assertEquals("ZH", generated.zhNarration().language());
        assertEquals("EN", generated.enNarration().language());
        assertEquals(99311L, generated.zhNarration().audioFileId());
        assertEquals(99312L, generated.enNarration().audioFileId());

        when(securityFrameworkService.hasRole(anyString())).thenReturn(false);
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1131L);
            ServiceException denied = assertThrows(ServiceException.class,
                    () -> adminController.publishCompanyNarration(
                            new ShowroomAdminController.CompanyNarrationPublishReqVO(
                                    generated.zhNarration().narrationVersionId(),
                                    generated.enNarration().narrationVersionId())));
            assertEquals(403, denied.getCode());
        }

        when(securityFrameworkService.hasRole(ShowroomAdminController.SHOWROOM_PUBLICITY_ROLE_CODE)).thenReturn(true);
        ShowroomAdminController.CompanyNarrationPublishRespVO published;
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1131L);
            published = adminController.publishCompanyNarration(
                    new ShowroomAdminController.CompanyNarrationPublishReqVO(
                            generated.zhNarration().narrationVersionId(),
                            generated.enNarration().narrationVersionId()))
                    .getCheckedData();
        }

        assertEquals(liveCompany.companyId(), published.companyId());
        var zhLive = displayController.getNarration("COMPANY", liveCompany.companyId(), "PUBLIC", "ZH")
                .getCheckedData();
        var enLive = displayController.getNarration("COMPANY", liveCompany.companyId(), "PUBLIC", "EN")
                .getCheckedData();
        assertEquals("中文公司语音介绍", zhLive.text());
        assertEquals("English company narration", enLive.text());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/generated/company-zh-ruoxi.wav",
                zhLive.audioUrl());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/generated/company-en-ruoxi.wav",
                enLive.audioUrl());
    }

    @Test
    void approvalGetShouldReturnDiffRichDetailInsteadOfBareRequest() {
        var liveRevision = publishBaselineProduct();
        var draftRevision = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 V2", "Introducer Sheath Set",
                Map.of("target_market", "新市场", "registration_certificate", "注册证 V2")));

        var submitted = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                draftRevision.productId(), draftRevision.revisionId(),
                List.of("name_cn", "target_market", "registration_certificate"),
                "product", 100L, 8L, 200L, null)).getCheckedData();

        ShowroomApprovalDetail detail = adminController.getApproval(submitted.changeRequestId()).getCheckedData();

        assertEquals(submitted.changeRequestId(), detail.changeRequest().changeRequestId());
        assertEquals("PENDING_SUPERVISOR_REVIEW", detail.changeRequest().status());
        assertEquals(300L, detail.changeRequest().gaoxinUserId());
        assertEquals("CONTENT_UPDATE", detail.changeRequest().requestType());
        assertEquals("MANUAL", detail.changeRequest().submissionSource());
        assertEquals(3, detail.fieldDiffs().size());
        assertEquals("PENDING", detail.fieldDiffs().get(0).approvalStatus());
        assertEquals(liveRevision.revisionId(), detail.targetPreview().liveRevisionId());
        assertEquals(draftRevision.revisionId(), detail.targetPreview().targetRevisionId());
        assertEquals("导管鞘组 V1", detail.targetPreview().liveFields().get("name_cn"));
        assertEquals("导管鞘组 V2", detail.targetPreview().targetFields().get("name_cn"));
        assertTrue(detail.versionDiffs().stream().anyMatch(audit -> "name_cn".equals(audit.fieldCode())));
    }

    @Test
    void productAdminApisShouldReadLatestDraftRevisionWhileKeepingLiveRevisionPointer() {
        var liveRevision = publishBaselineProduct();
        var draftRevision = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 Draft", "Introducer Sheath Set",
                Map.of("target_market", "草稿市场")));

        var detail = adminController.getProduct(liveRevision.productId()).getCheckedData();
        assertEquals(liveRevision.revisionId(), detail.currentRevisionId());
        assertEquals(draftRevision.revisionId(), detail.revisionId());
        assertEquals("导管鞘组 Draft", detail.nameCn());
        assertEquals("DRAFT", detail.status());

        var page = adminController.getProductPage(
                new ShowroomAdminController.PageQueryReqVO(null, 1, 20, null, null, null, null, null))
                .getCheckedData();
        var row = page.stream()
                .filter(item -> item.productId().equals(liveRevision.productId()))
                .findFirst()
                .orElseThrow();
        assertEquals(liveRevision.revisionId(), row.currentRevisionId());
        assertEquals(draftRevision.revisionId(), row.revision().revisionId());
        assertEquals("导管鞘组 Draft", row.revision().nameCn());
        assertEquals("DRAFT", row.revision().status());
    }

    @Test
    void productSubmitShouldAllowWholeDraftDiffWithoutExplicitFieldCodes() {
        seedPublicityApproverRole(300L);
        var liveRevision = publishBaselineProduct();
        var draftRevision = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 Full Draft", "Introducer Sheath Set",
                Map.of("target_market", "整版草稿市场", "registration_certificate", "整版注册证")));

        var submitted = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                draftRevision.productId(), draftRevision.revisionId(), List.of(),
                "product", 100L, 8L, 200L, null)).getCheckedData();

        assertEquals("PENDING_SUPERVISOR_REVIEW", submitted.status());
        assertEquals(300L, submitted.gaoxinUserId());
        assertTrue(submitted.items().stream().anyMatch(item -> "name_cn".equals(item.fieldCode())));
        assertTrue(submitted.items().stream().anyMatch(item -> "target_market".equals(item.fieldCode())));
        assertTrue(submitted.items().stream()
                .anyMatch(item -> "registration_certificate".equals(item.fieldCode())));
    }

    @Test
    void approvalRejectAndPublishEndpointsShouldPersistWorkflowState() {
        seedPublicityApproverRole(300L);
        var liveRevision = publishBaselineProduct();

        var rejectDraft = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 Reject", "Introducer Sheath Set",
                Map.of("target_market", "驳回市场")));
        var rejectRequest = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                rejectDraft.productId(), rejectDraft.revisionId(), List.of("name_cn"),
                "product", 100L, 8L, 200L, null)).getCheckedData();
        var supervisorRejected = adminController.supervisorReject(
                new ShowroomAdminController.ApprovalRejectReqVO(
                        rejectRequest.changeRequestId(), 200L, "主管驳回")).getCheckedData();
        assertEquals("REJECTED", supervisorRejected.status());
        assertEquals("主管驳回", supervisorRejected.rejectionReason());
        assertEquals(liveRevision.revisionId(),
                contentService.requireCurrentProductRevision(liveRevision.productId()).revisionId());

        var gaoxinRejectDraft = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 Gaoxin Reject", "Introducer Sheath Set",
                Map.of("target_market", "高新驳回市场")));
        var gaoxinRejectRequest = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                gaoxinRejectDraft.productId(), gaoxinRejectDraft.revisionId(), List.of("target_market"),
                "product", 100L, 8L, 200L, null)).getCheckedData();
        adminController.supervisorApprove(new ShowroomAdminController.ApprovalActionReqVO(
                gaoxinRejectRequest.changeRequestId(), 200L));
        var gaoxinRejected = adminController.gaoxinReject(new ShowroomAdminController.ApprovalRejectReqVO(
                gaoxinRejectRequest.changeRequestId(), 300L, "高新驳回")).getCheckedData();
        assertEquals("REJECTED", gaoxinRejected.status());
        assertEquals("高新驳回", gaoxinRejected.rejectionReason());
        assertEquals(liveRevision.revisionId(),
                contentService.requireCurrentProductRevision(liveRevision.productId()).revisionId());

        var publishDraft = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 Publish", "Introducer Sheath Set",
                Map.of("target_market", "已发布市场")));
        var publishRequest = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                publishDraft.productId(), publishDraft.revisionId(), List.of("name_cn", "target_market"),
                "product", 100L, 8L, 200L, null)).getCheckedData();
        adminController.supervisorApprove(new ShowroomAdminController.ApprovalActionReqVO(
                publishRequest.changeRequestId(), 200L));
        var published = adminController.gaoxinApprove(new ShowroomAdminController.ApprovalActionReqVO(
                publishRequest.changeRequestId(), 300L)).getCheckedData();

        assertEquals("PUBLISHED", published.status());
        assertEquals(publishDraft.revisionId(),
                contentService.requireCurrentProductRevision(liveRevision.productId()).revisionId());
        assertFalse(contentService.versionAudits("PRODUCT", liveRevision.productId()).isEmpty());
        assertTrue(contentService.versionAudits("PRODUCT", liveRevision.productId()).stream()
                .anyMatch(audit -> "target_market".equals(audit.fieldCode())));
    }

    @Test
    void assignmentEndpointsShouldPersistNotifyLinkageAndAutoSubmit() {
        seedAssignmentActors(true);
        seedPublicityApproverRole(300L);
        seedNotifyTemplate();
        var liveRevision = publishBaselineProduct();

        var assignment = adminController.createAssignment(new ShowroomAdminController.AssignmentCreateReqVO(
                "PRODUCT", liveRevision.productId(), "core_selling_points", 700L, 100L))
                .getCheckedData();
        assertNotNull(assignment.notifyMessageId());
        assertEquals("OPEN", assignment.status());
        assertNotNull(notifyMessageMapper.selectById(assignment.notifyMessageId()));

        var detail = adminController.getAssignment(assignment.assignmentId()).getCheckedData();
        assertEquals("旧卖点", detail.currentDraftValue());
        assertEquals(ASSIGNMENT_TEMPLATE_CODE, detail.notifyTemplateCode());

        var page = adminController.getAssignmentPage(new ShowroomAdminController.AssignmentPageReqVO(
                "PRODUCT", liveRevision.productId(), 700L, null, 1, 20)).getCheckedData();
        assertEquals(1, page.size());

        var result = adminController.completeAndSubmitAssignment(
                new ShowroomAdminController.AssignmentCompleteReqVO(
                        assignment.assignmentId(), "补充后的卖点", 700L, null)).getCheckedData();
        assertEquals("AUTO_SUBMITTED", result.assignment().status());
        assertEquals("PENDING_SUPERVISOR_REVIEW", result.changeRequest().status());
        assertEquals(300L, result.changeRequest().gaoxinUserId());
        assertEquals(assignment.assignmentId(), result.changeRequest().sourceAssignmentId());

        var updated = adminController.getAssignment(assignment.assignmentId()).getCheckedData();
        assertEquals("AUTO_SUBMITTED", updated.status());
        assertEquals("补充后的卖点", updated.currentDraftValue());
        assertNotNull(updated.lastChangeRequestId());
    }

    @Test
    void productCommentEndpointsShouldCreateReplyAndResolveThread() {
        var liveRevision = publishBaselineProduct();
        ShowroomChangeRequest request = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                liveRevision.productId(), liveRevision.revisionId(), List.of("target_market"),
                "product", 100L, 8L, 200L, 300L)).getCheckedData();

        var thread = withLoginUser(100L, () -> adminController.createProductComment(
                new ShowroomAdminController.ProductCommentCreateReqVO(
                        liveRevision.productId(), liveRevision.revisionId(), request.changeRequestId(),
                        ShowroomCommentAnchorType.CHANGE_REQUEST.name(), null, 100L, "审批讨论")))
                .getCheckedData();
        var reply = withLoginUser(200L, () -> adminController.replyProductComment(
                new ShowroomAdminController.ProductCommentReplyReqVO(
                        thread.commentId(), 200L, "已补充"))).getCheckedData();
        var resolved = withLoginUser(300L, () -> adminController.resolveProductComment(
                new ShowroomAdminController.ProductCommentResolveReqVO(
                        thread.commentId(), 300L))).getCheckedData();

        assertEquals(thread.productId(), reply.productId());
        assertEquals(thread.changeRequestId(), reply.changeRequestId());
        assertEquals("RESOLVED", resolved.status());

        var page = withLoginUser(200L, () -> adminController.getProductCommentPage(
                new ShowroomAdminController.ProductCommentPageReqVO(
                        liveRevision.productId(), ShowroomCommentAnchorType.CHANGE_REQUEST.name(), null,
                        request.changeRequestId(), "RESOLVED"))).getCheckedData();
        assertEquals(2, page.size());
    }

    @Test
    void productCommentEndpointsShouldDenyUsersOutsideProductModificationParticipants() {
        var liveRevision = publishBaselineProduct();
        ShowroomChangeRequest request = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                liveRevision.productId(), liveRevision.revisionId(), List.of("target_market"),
                "product", 100L, 8L, 200L, 300L)).getCheckedData();

        var thread = withLoginUser(100L, () -> adminController.createProductComment(
                new ShowroomAdminController.ProductCommentCreateReqVO(
                        liveRevision.productId(), liveRevision.revisionId(), request.changeRequestId(),
                        ShowroomCommentAnchorType.CHANGE_REQUEST.name(), null, 100L, "审批讨论")))
                .getCheckedData();

        IllegalStateException deniedCreate = assertThrows(IllegalStateException.class,
                () -> withLoginUser(999L, () -> adminController.createProductComment(
                        new ShowroomAdminController.ProductCommentCreateReqVO(
                                liveRevision.productId(), liveRevision.revisionId(), request.changeRequestId(),
                                ShowroomCommentAnchorType.CHANGE_REQUEST.name(), null, 999L, "越权发起")))
                        .getCheckedData());
        assertTrue(deniedCreate.getMessage().contains("SHOWROOM_DISCUSSION_ACCESS_DENIED"));

        IllegalStateException deniedPage = assertThrows(IllegalStateException.class,
                () -> withLoginUser(999L, () -> adminController.getProductCommentPage(
                        new ShowroomAdminController.ProductCommentPageReqVO(
                                liveRevision.productId(), ShowroomCommentAnchorType.CHANGE_REQUEST.name(),
                                null, request.changeRequestId(), null))).getCheckedData());
        assertTrue(deniedPage.getMessage().contains("SHOWROOM_DISCUSSION_ACCESS_DENIED"));

        IllegalStateException deniedReply = assertThrows(IllegalStateException.class,
                () -> withLoginUser(999L, () -> adminController.replyProductComment(
                        new ShowroomAdminController.ProductCommentReplyReqVO(
                                thread.commentId(), 999L, "越权回复"))).getCheckedData());
        assertTrue(deniedReply.getMessage().contains("SHOWROOM_DISCUSSION_ACCESS_DENIED"));

        var supervisorPage = withLoginUser(200L, () -> adminController.getProductCommentPage(
                new ShowroomAdminController.ProductCommentPageReqVO(
                        liveRevision.productId(), ShowroomCommentAnchorType.CHANGE_REQUEST.name(),
                        null, request.changeRequestId(), null))).getCheckedData();
        assertEquals(1, supervisorPage.size());

        var reply = withLoginUser(200L, () -> adminController.replyProductComment(
                new ShowroomAdminController.ProductCommentReplyReqVO(
                        thread.commentId(), 200L, "主管已查看"))).getCheckedData();
        assertEquals(thread.commentId(), reply.parentCommentId());

        IllegalStateException deniedResolve = assertThrows(IllegalStateException.class,
                () -> withLoginUser(999L, () -> adminController.resolveProductComment(
                        new ShowroomAdminController.ProductCommentResolveReqVO(
                                thread.commentId(), 999L))).getCheckedData());
        assertTrue(deniedResolve.getMessage().contains("SHOWROOM_DISCUSSION_ACCESS_DENIED"));

        var resolved = withLoginUser(300L, () -> adminController.resolveProductComment(
                new ShowroomAdminController.ProductCommentResolveReqVO(
                        thread.commentId(), 300L))).getCheckedData();
        assertEquals("RESOLVED", resolved.status());
    }

    @Test
    void narrationSubmitShouldStayPendingUntilManualApprovalsAndPublish() {
        var liveRevision = publishBaselineProduct();
        var draft = adminController.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", liveRevision.productId(), liveRevision.revisionId(), "PUBLIC", "ZH",
                "待人工审批的产品中文讲解", 99121L, 66, false)).getCheckedData();

        var submitted = adminController.submitNarration(new ShowroomAdminController.NarrationSubmitReqVO(
                draft.id(), 200L, 300L, true)).getCheckedData();

        assertEquals("PENDING_SUPERVISOR_REVIEW", submitted.status().name());
        assertFalse(submitted.live());

        var latest = adminController.getNarration("PRODUCT", liveRevision.productId(), "PUBLIC", "ZH")
                .getCheckedData();
        assertEquals("PENDING_SUPERVISOR_REVIEW", latest.status().name());
        assertFalse(latest.live());

        assertTrue(narrationService.live(new ShowroomNarrationKey(
                ShowroomNarrationTargetType.PRODUCT, liveRevision.productId(),
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH)).isEmpty());
    }

    @Test
    void narrationSubmitShouldRequireManualConfirmation() {
        var liveRevision = publishBaselineProduct();
        var draft = adminController.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", liveRevision.productId(), liveRevision.revisionId(), "PUBLIC", "ZH",
                "未人工确认的产品中文讲解", 99122L, 67, false)).getCheckedData();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> adminController.submitNarration(new ShowroomAdminController.NarrationSubmitReqVO(
                        draft.id(), 200L, 300L, false)));

        assertTrue(exception.getMessage().contains("SHOWROOM_MANUAL_CONFIRMATION_REQUIRED"));
        assertTrue(narrationService.live(new ShowroomNarrationKey(
                ShowroomNarrationTargetType.PRODUCT, liveRevision.productId(),
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH)).isEmpty());
    }

    @Test
    void narrationGetAndDisplayPayloadShouldExposePersistedLiveAssets() {
        var liveRevision = publishBaselineProduct();
        FileDO previewFile = FileDO.builder()
                .id(99001L)
                .configId(28L)
                .name("preview.png")
                .path("showroom/preview/temp/20260519/preview.png")
                .url("http://127.0.0.1:9000/yudao/showroom/preview/temp/20260519/preview.png")
                .type("image/png")
                .size(123L)
                .build();
        when(fileMapper.selectById(99001L)).thenReturn(previewFile);
        FileDO narrationAudioFile = FileDO.builder()
                .id(99101L)
                .configId(29L)
                .name("product-audio.wav")
                .path("showroom/narration/test/product-audio.wav")
                .url("http://127.0.0.1:9000/yudao/showroom/narration/test/product-audio.wav")
                .type("audio/wav")
                .size(456L)
                .build();
        when(fileMapper.selectById(99101L)).thenReturn(narrationAudioFile);
        var narrationDraft = adminController.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", liveRevision.productId(), liveRevision.revisionId(), "PUBLIC", "ZH",
                "产品中文讲解", 9001L, 66, true)).getCheckedData();
        var submitted = adminController.submitNarration(new ShowroomAdminController.NarrationSubmitReqVO(
                narrationDraft.id(), 200L, 300L, true)).getCheckedData();
        assertEquals("PENDING_SUPERVISOR_REVIEW", submitted.status().name());
        var supervisorApproved = adminController.supervisorApproveNarration(
                new ShowroomAdminController.NarrationApprovalReqVO(narrationDraft.id(), 200L)).getCheckedData();
        assertEquals("PENDING_GAOXIN_APPROVAL", supervisorApproved.status().name());
        var gaoxinApproved = adminController.gaoxinApproveNarration(
                new ShowroomAdminController.NarrationApprovalReqVO(narrationDraft.id(), 300L)).getCheckedData();
        assertEquals("APPROVED", gaoxinApproved.status().name());
        var published = adminController.publishNarration(
                new ShowroomAdminController.NarrationPublishReqVO(narrationDraft.id())).getCheckedData();
        assertEquals("PUBLISHED", published.status().name());

        var previewDraft = previewAssetService.bindStaticPreviewAssets(new ShowroomPreviewAssetDraftCommand(
                ShowroomPreviewAssetTargetType.PRODUCT, liveRevision.productId(), liveRevision.revisionId(),
                new ShowroomPreviewAssetFiles(99001L, 99002L, 99003L)));
        previewAssetService.publish(previewAssetService.gaoxinApprove(
                previewAssetService.supervisorApprove(previewAssetService.submit(previewDraft.id()).id(), 200L).id(),
                300L).id());

        var hall = adminController.createHall(new ShowroomAdminController.HallSaveReqVO(
                "cardiology", "心内介入类", "心内介入产品展厅")).getCheckedData();
        adminController.updateHallProductMapping(new ShowroomAdminController.HallMappingReqVO(
                hall.hallId(), List.of(new ShowroomAdminController.HallProductMappingReqVO(
                liveRevision.productId(), 1))));

        var narration = adminController.getNarration("PRODUCT", liveRevision.productId(), "PUBLIC", "ZH")
                .getCheckedData();
        assertEquals("产品中文讲解", narration.scriptText());
        assertTrue(narration.audioFileId() != null);

        var displayProduct = displayController.getProduct(liveRevision.productId()).getCheckedData();
        assertEquals("/admin-api/infra/file/28/get/showroom/preview/temp/20260519/preview.png",
                displayProduct.productCard().previewImageUrl());
        assertFalse(displayProduct.productCard().previewImageUrl().contains("/infra/file/get?id="));

        var displayHall = displayController.getHall(hall.hallId()).getCheckedData();
        assertEquals("/admin-api/infra/file/28/get/showroom/preview/temp/20260519/preview.png",
                displayHall.productCards().get(0).previewImageUrl());
        assertFalse(displayHall.productCards().get(0).previewImageUrl().contains("/infra/file/get?id="));
    }

    @Test
    void displayProductShouldFallbackToCoverImageWhenPreviewAssetIsAbsent() {
        var liveRevision = contentService.publishProductRevision(contentService.saveProductDraft(
                new ShowroomProductDraft(null, "YT-COVER-001", "封面导管", "Cover Catheter",
                        Map.of("target_market", "市场一",
                                "cover_image", "https://cdn.example.com/showroom/product-cover.png")))
                .revisionId(), 901L);

        var displayProduct = displayController.getProduct(liveRevision.productId()).getCheckedData();

        assertEquals("https://cdn.example.com/showroom/product-cover.png",
                displayProduct.productCard().previewImageUrl());
    }

    @Test
    void narrationGenerateAudioShouldUseSharedAliyunNlsDefaultsAndPersistMetadata() throws Exception {
        var liveRevision = publishBaselineProduct();
        var draft = adminController.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", liveRevision.productId(), liveRevision.revisionId(), "PUBLIC", "ZH",
                "产品自动讲解", null, null, true)).getCheckedData();

        YudaoAiProperties.Tts tts = new YudaoAiProperties.Tts();
        tts.getAliyunNls().setFormat("wav");
        when(yudaoAiProperties.getTts()).thenReturn(tts);
        when(aliyunNlsCredentialService.resolveVoice(tts, null)).thenReturn("ruoxi");
        when(aliyunNlsCredentialService.resolveAccessToken(tts)).thenReturn("saved-token");
        when(aliyunNlsCredentialService.resolveAppKey(tts)).thenReturn("saved-appkey");
        when(aliyunNlsTtsSynthesizer.synthesize("产品自动讲解", tts, "ruoxi", "saved-token", "saved-appkey"))
                .thenReturn(buildSilentWavBytes(2));
        when(fileService.createFileAndReturnId(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq("showroom/narration"),
                org.mockito.ArgumentMatchers.eq("audio/wav"))).thenReturn(99111L);
        FileDO narrationAudioFile = FileDO.builder()
                .id(99111L)
                .configId(29L)
                .name("product-88-zh-ruoxi.wav")
                .path("showroom/narration/20260519/product-88-zh-ruoxi.wav")
                .url("http://127.0.0.1:9000/yudao/showroom/narration/20260519/product-88-zh-ruoxi.wav")
                .type("audio/wav")
                .size(2048L)
                .build();
        when(fileMapper.selectById(99111L)).thenReturn(narrationAudioFile);

        var generated = adminController.generateNarrationAudio(
                new ShowroomAdminController.NarrationAudioGenerateReqVO(draft.id())).getCheckedData();

        assertEquals(99111L, generated.audioFileId());
        assertEquals(2, generated.audioDurationSeconds());
        assertEquals("ruoxi", generated.voice());
        assertEquals("AUDIO_GENERATED", generated.generationStatus().name());

        narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(generated.id()).id(), 200L).id(), 300L).id());

        var row = adminController.getProductPage(new ShowroomAdminController.PageQueryReqVO(null, 1, 20))
                .getCheckedData().stream()
                .filter(item -> item.productId().equals(liveRevision.productId()))
                .findFirst()
                .orElseThrow();
        assertNotNull(row.latestNarration());
        assertTrue(row.latestNarration().audioReady());
        assertEquals("ruoxi", row.latestNarration().voice());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/20260519/product-88-zh-ruoxi.wav",
                row.latestNarration().audioUrl());
    }

    @Test
    void narrationTtsDefaultsEndpointsShouldExposeAndSaveSharedConfig() {
        YudaoAiProperties.Tts tts = new YudaoAiProperties.Tts();
        when(yudaoAiProperties.getTts()).thenReturn(tts);
        when(aliyunNlsCredentialService.getVoiceStatus(tts))
                .thenReturn(new AiTtsAliyunNlsCredentialService.VoiceStatus(true, true, "saved", "ruoxi"));
        when(aliyunNlsCredentialService.getAccessTokenStatus(tts))
                .thenReturn(new AiTtsAliyunNlsCredentialService.AccessTokenStatus(true, true, "saved", "test****abcd"));
        when(aliyunNlsCredentialService.getAppKeyStatus(tts))
                .thenReturn(new AiTtsAliyunNlsCredentialService.AppKeyStatus(true, true, "saved", "i0nm****UXM9"));

        var defaults = adminController.getNarrationTtsDefaults().getCheckedData();

        assertEquals("ruoxi", defaults.defaultVoice());
        assertTrue(defaults.voiceSaved());
        assertEquals("saved", defaults.voiceSource());
        assertTrue(defaults.tokenConfigured());
        assertEquals("saved", defaults.tokenSource());
        assertEquals("test****abcd", defaults.maskedAccessToken());
        assertTrue(defaults.appKeyConfigured());
        assertEquals("saved", defaults.appKeySource());
        assertEquals("i0nm****UXM9", defaults.maskedAppKey());

        adminController.saveNarrationTtsDefaultVoice(
                new ShowroomAdminController.NarrationTtsDefaultVoiceReqVO("xiaoyun"));
        adminController.saveNarrationTtsDefaultToken(
                new ShowroomAdminController.NarrationTtsDefaultTokenReqVO("new-token"));
        adminController.saveNarrationTtsDefaultAppKey(
                new ShowroomAdminController.NarrationTtsDefaultAppKeyReqVO("new-appkey"));
    }

    @Test
    void productGenerateNarrationAudioShouldGenerateZhAndEnWithSharedDefaultVoice() throws Exception {
        var liveRevision = publishBaselineProduct();
        ShowroomNarrationVersion zhDraft = adminController.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", liveRevision.productId(), liveRevision.revisionId(), "PUBLIC", "ZH",
                "中文讲解稿", null, null, false)).getCheckedData();
        when(productNarrationCodexService.translateZhToEn("中文讲解稿"))
                .thenReturn("English narration script");

        YudaoAiProperties.Tts tts = new YudaoAiProperties.Tts();
        tts.getAliyunNls().setFormat("wav");
        when(yudaoAiProperties.getTts()).thenReturn(tts);
        when(aliyunNlsCredentialService.resolveVoice(tts, null)).thenReturn("ruoxi");
        when(aliyunNlsCredentialService.resolveAccessToken(tts)).thenReturn("saved-token");
        when(aliyunNlsCredentialService.resolveAppKey(tts)).thenReturn("saved-appkey");
        when(aliyunNlsTtsSynthesizer.synthesize("中文讲解稿", tts, "ruoxi", "saved-token", "saved-appkey"))
                .thenReturn(buildSilentWavBytes(2));
        when(aliyunNlsTtsSynthesizer.synthesize("English narration script", tts, "ruoxi", "saved-token", "saved-appkey"))
                .thenReturn(buildSilentWavBytes(3));
        when(fileService.createFileAndReturnId(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.contains("product-" + liveRevision.productId()),
                org.mockito.ArgumentMatchers.eq("showroom/narration"),
                org.mockito.ArgumentMatchers.eq("audio/wav")))
                .thenReturn(99211L)
                .thenReturn(99212L);

        FileDO zhAudioFile = FileDO.builder()
                .id(99211L)
                .configId(29L)
                .name("product-zh-ruoxi.wav")
                .path("showroom/narration/generated/product-zh-ruoxi.wav")
                .url("http://127.0.0.1:9000/yudao/showroom/narration/generated/product-zh-ruoxi.wav")
                .type("audio/wav")
                .size(500L)
                .build();
        FileDO enAudioFile = FileDO.builder()
                .id(99212L)
                .configId(29L)
                .name("product-en-ruoxi.wav")
                .path("showroom/narration/generated/product-en-ruoxi.wav")
                .url("http://127.0.0.1:9000/yudao/showroom/narration/generated/product-en-ruoxi.wav")
                .type("audio/wav")
                .size(700L)
                .build();
        when(fileMapper.selectById(99211L)).thenReturn(zhAudioFile);
        when(fileMapper.selectById(99212L)).thenReturn(enAudioFile);

        var generated = adminController.generateProductNarrationAudio(
                new ShowroomAdminController.ProductNarrationGenerateReqVO(liveRevision.productId()))
                .getCheckedData();

        assertEquals(liveRevision.productId(), generated.productId());
        assertEquals(zhDraft.id(), generated.zhNarrationVersionId());
        assertEquals("ruoxi", generated.voice());

        var zhNarration = adminController.getNarration("PRODUCT", liveRevision.productId(), "PUBLIC", "ZH")
                .getCheckedData();
        var enNarration = adminController.getNarration("PRODUCT", liveRevision.productId(), "PUBLIC", "EN")
                .getCheckedData();

        assertEquals(99211L, zhNarration.audioFileId());
        assertEquals(99212L, enNarration.audioFileId());
        assertEquals("English narration script", enNarration.scriptText());
        assertEquals(enNarration.id(), generated.enNarrationVersionId());
        assertEquals("ruoxi", zhNarration.voice());
        assertEquals("ruoxi", enNarration.voice());

        var row = adminController.getProductPage(new ShowroomAdminController.PageQueryReqVO(null, 1, 20))
                .getCheckedData().stream()
                .filter(item -> item.productId().equals(liveRevision.productId()))
                .findFirst()
                .orElseThrow();
        assertNotNull(row.latestNarration());
        assertEquals("ruoxi", row.latestNarration().voice());
        assertTrue(row.latestNarration().audioReady());
    }

    @Test
    void productGenerateNarrationAudioShouldFailWhenChineseNarrationMissing() {
        var liveRevision = publishBaselineProduct();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> adminController.generateProductNarrationAudio(
                        new ShowroomAdminController.ProductNarrationGenerateReqVO(liveRevision.productId())));

        assertTrue(exception.getMessage().contains("latest ZH narration"));
    }

    @Test
    void productGenerateNarrationScriptShouldUseCodexCliAndPersistZhDraft() {
        var liveRevision = publishBaselineProduct();
        when(productNarrationCodexService.generateScript(contentService.getProduct(liveRevision.productId()), liveRevision))
                .thenReturn("基于产品资料生成的中文讲解稿");

        var generated = adminController.generateProductNarrationScript(
                new ShowroomAdminController.ProductNarrationGenerateReqVO(liveRevision.productId()))
                .getCheckedData();

        assertEquals(ShowroomNarrationTargetType.PRODUCT, generated.key().targetType());
        assertEquals(ShowroomNarrationLanguage.ZH, generated.key().language());
        assertEquals(liveRevision.productId(), generated.key().targetId());
        assertEquals(liveRevision.revisionId(), generated.sourceRevisionId());
        assertEquals("基于产品资料生成的中文讲解稿", generated.scriptText());
        assertTrue(generated.generatedByAi());
    }

    @Test
    void productPageShouldExposeLatestZhNarrationAudioAndVoiceWithoutFallback() {
        var withAudioRevision = publishBaselineProduct();
        FileDO zhAudioFile = FileDO.builder()
                .id(99101L)
                .configId(29L)
                .name("product-audio.wav")
                .path("showroom/narration/test/product-audio.wav")
                .url("http://127.0.0.1:9000/yudao/showroom/narration/test/product-audio.wav")
                .type("audio/wav")
                .size(456L)
                .build();
        FileDO enAudioFile = FileDO.builder()
                .id(99102L)
                .configId(29L)
                .name("product-audio-en.wav")
                .path("showroom/narration/test/product-audio-en.wav")
                .url("http://127.0.0.1:9000/yudao/showroom/narration/test/product-audio-en.wav")
                .type("audio/wav")
                .size(457L)
                .build();
        when(fileMapper.selectById(99101L)).thenReturn(zhAudioFile);
        when(fileMapper.selectById(99102L)).thenReturn(enAudioFile);
        ShowroomNarrationKey zhKeyWithAudio = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT,
                withAudioRevision.productId(), ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH);
        ShowroomNarrationKey enKeyWithAudio = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT,
                withAudioRevision.productId(), ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.EN);

        ShowroomNarrationVersion zhWithAudio = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                zhKeyWithAudio.targetType(), zhKeyWithAudio.targetId(), withAudioRevision.revisionId(),
                zhKeyWithAudio.audienceType(), zhKeyWithAudio.language(), "中文讲解", true));
        zhWithAudio = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(
                zhWithAudio.id(), 99101L, 65, "ruoxi"));
        narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(zhWithAudio.id()).id(), 200L).id(), 300L).id());

        ShowroomNarrationVersion enWithAudio = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                enKeyWithAudio.targetType(), enKeyWithAudio.targetId(), withAudioRevision.revisionId(),
                enKeyWithAudio.audienceType(), enKeyWithAudio.language(), "English narration", true));
        enWithAudio = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(
                enWithAudio.id(), 99102L, 66, "xiaoyun"));
        narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(enWithAudio.id()).id(), 201L).id(), 301L).id());

        var noAudioLatestRevision = contentService.publishProductRevision(contentService.saveProductDraft(
                new ShowroomProductDraft(null, "YT-GW-002", "导管鞘组 V2", "Introducer Sheath Set II",
                        Map.of("target_market", "市场二", "registration_certificate", "注册证 V2",
                                "core_selling_points", "卖点二")))
                .revisionId(), 902L);
        ShowroomNarrationKey zhKeyNoAudio = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT,
                noAudioLatestRevision.productId(), ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH);

        ShowroomNarrationVersion zhPublishedOld = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                zhKeyNoAudio.targetType(), zhKeyNoAudio.targetId(), noAudioLatestRevision.revisionId(),
                zhKeyNoAudio.audienceType(), zhKeyNoAudio.language(), "旧中文讲解", false));
        zhPublishedOld = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(
                zhPublishedOld.id(), 99201L, 67, "ruoxi"));
        narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(zhPublishedOld.id()).id(), 202L).id(), 302L).id());

        ShowroomNarrationVersion zhLatestWithoutAudio = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                zhKeyNoAudio.targetType(), zhKeyNoAudio.targetId(), noAudioLatestRevision.revisionId(),
                zhKeyNoAudio.audienceType(), zhKeyNoAudio.language(), "新中文讲解无音频", false));

        var page = adminController.getProductPage(new ShowroomAdminController.PageQueryReqVO(null, 1, 20))
                .getCheckedData();
        var withAudioRow = page.stream().filter(row -> row.productId().equals(withAudioRevision.productId())).findFirst().orElseThrow();
        var noAudioRow = page.stream().filter(row -> row.productId().equals(noAudioLatestRevision.productId())).findFirst().orElseThrow();

        assertNotNull(withAudioRow.latestNarration());
        assertEquals(zhWithAudio.id(), withAudioRow.latestNarration().narrationVersionId());
        assertEquals("ZH", withAudioRow.latestNarration().language());
        assertEquals("PUBLIC", withAudioRow.latestNarration().audienceType());
        assertTrue(withAudioRow.latestNarration().audioReady());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/test/product-audio.wav",
                withAudioRow.latestNarration().audioUrl());
        assertEquals("ruoxi", withAudioRow.latestNarration().voice());

        assertNotNull(noAudioRow.latestNarration());
        assertEquals(zhLatestWithoutAudio.id(), noAudioRow.latestNarration().narrationVersionId());
        assertFalse(noAudioRow.latestNarration().audioReady());
        assertEquals("", noAudioRow.latestNarration().audioUrl());
        assertEquals("", noAudioRow.latestNarration().voice());
    }

    private ShowroomProductRevision publishBaselineProduct() {
        seedPublicityApproverRole(300L);
        var baseline = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "YT-GW-001", "导管鞘组 V1", "Introducer Sheath Set",
                Map.of("target_market", "旧市场", "registration_certificate", "注册证 V1",
                        "core_selling_points", "旧卖点")));
        return contentService.publishProductRevision(baseline.revisionId(), 901L);
    }

    private void mockFile(Long fileId, Long configId, String path, String type) {
        FileDO file = FileDO.builder()
                .id(fileId)
                .configId(configId)
                .name(path.substring(path.lastIndexOf('/') + 1))
                .path(path)
                .url("http://127.0.0.1:9000/yudao/" + path)
                .type(type)
                .size(128L)
                .build();
        when(fileMapper.selectById(fileId)).thenReturn(file);
    }

    private void publishPreviewAsset(ShowroomPreviewAssetTargetType targetType, Long targetId,
                                     Long sourceRevisionId, Long imageFileId) {
        var draft = previewAssetService.bindStaticPreviewAssets(new ShowroomPreviewAssetDraftCommand(
                targetType, targetId, sourceRevisionId,
                new ShowroomPreviewAssetFiles(imageFileId, imageFileId, imageFileId)));
        previewAssetService.publish(previewAssetService.gaoxinApprove(
                previewAssetService.supervisorApprove(previewAssetService.submit(draft.id()).id(), 200L).id(),
                300L).id());
    }

    private void publishNarration(ShowroomNarrationTargetType targetType, Long targetId, Long sourceRevisionId,
                                  ShowroomNarrationLanguage language, String scriptText, Long audioFileId,
                                  String voice) {
        ShowroomNarrationVersion draft = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                targetType, targetId, sourceRevisionId, ShowroomNarrationAudienceType.PUBLIC, language,
                scriptText, false));
        draft = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(
                draft.id(), audioFileId, 60, voice));
        narrationService.publishDirectly(draft.id());
    }

    private void seedNotifyTemplate() {
        NotifyTemplateDO template = NotifyTemplateDO.builder()
                .name("展厅指派提醒")
                .code(ASSIGNMENT_TEMPLATE_CODE)
                .nickname("展厅系统")
                .content("请处理{fieldCode}")
                .params(List.of("fieldCode"))
                .type(1)
                .status(ENABLE.getStatus())
                .remark("assignment notify")
                .build();
        notifyTemplateMapper.insert(template);
    }

    private void seedAssignmentActors(boolean assignEditorRole) {
        deptMapper.deleteById(10L);
        adminUserMapper.deleteById(200L);
        adminUserMapper.deleteById(700L);
        roleMapper.deleteById(30L);
        userRoleMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserRoleDO>()
                .eq(UserRoleDO::getUserId, 700L));

        var leader = new cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO();
        leader.setId(200L);
        leader.setUsername("leader");
        leader.setPassword("pwd");
        leader.setNickname("部门负责人");
        leader.setDeptId(10L);
        leader.setStatus(ENABLE.getStatus());
        leader.setCreateTime(LocalDateTime.now());
        adminUserMapper.insert(leader);

        var assignee = new cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO();
        assignee.setId(700L);
        assignee.setUsername("editor");
        assignee.setPassword("pwd");
        assignee.setNickname("编辑");
        assignee.setDeptId(10L);
        assignee.setStatus(ENABLE.getStatus());
        assignee.setCreateTime(LocalDateTime.now());
        adminUserMapper.insert(assignee);

        var dept = new cn.iocoder.yudao.module.system.dal.dataobject.dept.DeptDO();
        dept.setId(10L);
        dept.setName("展厅部");
        dept.setParentId(0L);
        dept.setSort(1);
        dept.setLeaderUserId(200L);
        dept.setStatus(ENABLE.getStatus());
        dept.setCreateTime(LocalDateTime.now());
        deptMapper.insert(dept);

        var role = new cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO();
        role.setId(30L);
        role.setName("编辑角色");
        role.setCode("EDITOR");
        role.setSort(1);
        role.setStatus(ENABLE.getStatus());
        role.setType(2);
        role.setDataScope(1);
        role.setCreateTime(LocalDateTime.now());
        roleMapper.insert(role);

        if (assignEditorRole) {
            UserRoleDO userRole = new UserRoleDO();
            userRole.setUserId(700L);
            userRole.setRoleId(30L);
            userRoleMapper.insert(userRole);
        }
    }

    private void seedPublicityApproverRole(Long userId) {
        var user = adminUserMapper.selectById(userId);
        if (user == null) {
            user = new cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO();
            user.setId(userId);
            user.setUsername("publicity-" + userId);
            user.setPassword("pwd");
            user.setNickname("企宣审批人");
            user.setDeptId(20L);
            user.setStatus(ENABLE.getStatus());
            user.setCreateTime(LocalDateTime.now());
            adminUserMapper.insert(user);
        }

        if (deptMapper.selectById(20L) == null) {
            var publicityDept = new cn.iocoder.yudao.module.system.dal.dataobject.dept.DeptDO();
            publicityDept.setId(20L);
            publicityDept.setName("企宣部");
            publicityDept.setParentId(0L);
            publicityDept.setSort(2);
            publicityDept.setLeaderUserId(userId);
            publicityDept.setStatus(ENABLE.getStatus());
            publicityDept.setCreateTime(LocalDateTime.now());
            deptMapper.insert(publicityDept);
        }

        var role = roleMapper.selectByCode("showroom_publicity");
        if (role == null) {
            role = new cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO();
            role.setId(31L);
            role.setName("企宣角色");
            role.setCode("showroom_publicity");
            role.setSort(2);
            role.setStatus(ENABLE.getStatus());
            role.setType(2);
            role.setDataScope(1);
            role.setCreateTime(LocalDateTime.now());
            roleMapper.insert(role);
        }

        Long publicityRoleId = role.getId();
        boolean bound = userRoleMapper.selectListByUserId(userId).stream()
                .anyMatch(userRole -> publicityRoleId.equals(userRole.getRoleId()));
        if (!bound) {
            UserRoleDO userRole = new UserRoleDO();
            userRole.setUserId(userId);
            userRole.setRoleId(publicityRoleId);
            userRoleMapper.insert(userRole);
        }
    }

    private static byte[] buildSilentWavBytes(int durationSeconds) throws IOException {
        AudioFormat format = new AudioFormat(8000F, 16, 1, true, false);
        int frameCount = 8000 * durationSeconds;
        byte[] pcm = new byte[frameCount * format.getFrameSize()];
        try (ByteArrayInputStream input = new ByteArrayInputStream(pcm);
             AudioInputStream audioInputStream = new AudioInputStream(input, format, frameCount);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            AudioSystem.write(audioInputStream, AudioFileFormat.Type.WAVE, output);
            return output.toByteArray();
        }
    }

    private <T> T withLoginUser(Long userId, CheckedSupplier<T> supplier) {
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(userId);
            return supplier.get();
        } catch (RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    @FunctionalInterface
    private interface CheckedSupplier<T> {
        T get() throws Exception;
    }
}
