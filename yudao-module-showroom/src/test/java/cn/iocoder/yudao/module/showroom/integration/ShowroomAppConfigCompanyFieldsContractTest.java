package cn.iocoder.yudao.module.showroom.integration;

import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.ai.framework.ai.core.model.AiModelFactory;
import cn.iocoder.yudao.module.ai.service.model.AiModelService;
import cn.iocoder.yudao.module.ai.service.tts.AiTtsAliyunNlsCredentialService;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPersistentPreviewAssetService;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetDraftCommand;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetFiles;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetTargetType;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanyDraft;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.controller.display.ShowroomDisplayController;
import cn.iocoder.yudao.module.showroom.cover.ShowroomProductCoverImageService;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductRevisionRelationMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.workflow.ShowroomChangeRequestMapper;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationCodexService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationTranslationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudienceType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudioDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationKey;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationLanguage;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationTargetType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationVersion;
import cn.iocoder.yudao.module.showroom.narration.ShowroomPersistentNarrationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomProductNarrationCodexService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomApprovalActorResolver;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomAssignmentService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowFacade;
import jakarta.annotation.Resource;
import jakarta.annotation.security.PermitAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;

import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@Import({
        ShowroomDisplayController.class,
        ShowroomApiRuntime.class,
        ShowroomPersistentContentService.class,
        ShowroomPersistentNarrationService.class,
        ShowroomPersistentPreviewAssetService.class
})
class ShowroomAppConfigCompanyFieldsContractTest extends BaseDbUnitTest {

    @Resource
    private ShowroomDisplayController displayController;

    @Resource
    private ShowroomPersistentContentService contentService;

    @Resource
    private ShowroomPersistentPreviewAssetService previewAssetService;

    @Resource
    private ShowroomPersistentNarrationService narrationService;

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
    private ShowroomCompanyNarrationCodexService narrationCodexService;
    @MockBean
    private ShowroomCompanyNarrationTranslationService narrationTranslationService;
    @MockBean
    private ShowroomProductNarrationCodexService productNarrationCodexService;
    @MockBean
    private FileMapper fileMapper;
    @MockBean
    private FileService fileService;
    @MockBean
    private AiTtsAliyunNlsCredentialService aliyunNlsCredentialService;
    @MockBean
    private YudaoAiProperties yudaoAiProperties;
    @MockBean
    private AiModelFactory aiModelFactory;
    @MockBean
    private AiModelService aiModelService;
    @MockBean
    private ShowroomProductRevisionRelationMapper productRevisionRelationMapper;
    @MockBean
    private ShowroomChangeRequestMapper changeRequestMapper;

    @Test
    void appConfigEndpointShouldRemainPublicWithinCurrentDisplaySurface() throws Exception {
        Method appConfigMethod = ShowroomDisplayController.class.getMethod("getAppConfig");
        Method homeMethod = ShowroomDisplayController.class.getMethod("getHome");
        Method companyMethod = ShowroomDisplayController.class.getMethod("getCompany");
        Method hallMethod = ShowroomDisplayController.class.getMethod("getHall", Long.class);
        Method productMethod = ShowroomDisplayController.class.getMethod("getProduct", Long.class);
        Method narrationMethod = ShowroomDisplayController.class.getMethod(
                "getNarration", String.class, Long.class, String.class, String.class);

        assertTrue(appConfigMethod.isAnnotationPresent(PermitAll.class));
        assertTrue(companyMethod.isAnnotationPresent(PermitAll.class));
        assertTrue(hallMethod.isAnnotationPresent(PermitAll.class));
        assertTrue(productMethod.isAnnotationPresent(PermitAll.class));
        assertTrue(narrationMethod.isAnnotationPresent(PermitAll.class));
        assertFalse(homeMethod.isAnnotationPresent(PermitAll.class));
    }

    @Test
    void appConfigShouldAggregateCompanyPublicFieldsInDisplayOrder() {
        var liveCompany = contentService.publishCompanyRevision(contentService.saveCompanyDraft(
                new ShowroomCompanyDraft(null, "MAIN", "盈泰医疗", "Yingtai Medical",
                        Map.of(
                                "development_history", "盈泰医疗发展历程",
                                "honors_awards", "国家高新技术企业"
                        )))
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

        ShowroomDisplayController.AppConfigPayload payload = displayController.getAppConfig().getCheckedData();

        assertEquals("盈泰医疗", payload.company().name());
        assertEquals("Yingtai Medical", payload.company().nameEn());
        assertEquals("/admin-api/infra/file/28/get/showroom/preview/company-home.png",
                payload.company().homeImageUrl());
        assertEquals("公司中文讲解", payload.company().subtitleZh());
        assertEquals("English company narration", payload.company().subtitleEn());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/company-zh.wav",
                payload.company().audioZhUrl());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/company-en.wav",
                payload.company().audioEnUrl());
        assertEquals(2, payload.company().publicFields().size());
        assertEquals("发展历程", payload.company().publicFields().get(0).label());
        assertEquals("盈泰医疗发展历程", payload.company().publicFields().get(0).value());
        assertEquals("荣誉资质", payload.company().publicFields().get(1).label());
        assertEquals("国家高新技术企业", payload.company().publicFields().get(1).value());
    }

    @Test
    void appConfigShouldReturnExplicitEmptyCompanyPublicFieldsWhenNoFieldHasValue() {
        var liveCompany = contentService.publishCompanyRevision(contentService.saveCompanyDraft(
                new ShowroomCompanyDraft(null, "MAIN", "盈泰医疗", "Yingtai Medical", Map.of()))
                .revisionId(), 901L);
        mockFile(801L, 28L, "showroom/preview/company-home.png", "image/png");
        mockFile(811L, 29L, "showroom/narration/company-zh.wav", "audio/wav");
        mockFile(812L, 29L, "showroom/narration/company-en.wav", "audio/wav");

        publishPreviewAsset(ShowroomPreviewAssetTargetType.COMPANY, liveCompany.companyId(),
                liveCompany.revisionId(), 801L);
        publishNarration(ShowroomNarrationTargetType.COMPANY, liveCompany.companyId(), liveCompany.revisionId(),
                ShowroomNarrationLanguage.ZH, "公司中文讲解", 811L, "ruoxi");
        publishNarration(ShowroomNarrationTargetType.COMPANY, liveCompany.companyId(), liveCompany.revisionId(),
                ShowroomNarrationLanguage.EN, "English company narration", 812L, "ruoxi");

        ShowroomDisplayController.AppConfigPayload payload = displayController.getAppConfig().getCheckedData();

        assertNotNull(payload.company().publicFields());
        assertTrue(payload.company().publicFields().isEmpty());
    }

    @Test
    void appConfigShouldNotExposeCompanyCoverImageAsPublicTextField() {
        var liveCompany = contentService.publishCompanyRevision(contentService.saveCompanyDraft(
                new ShowroomCompanyDraft(null, "MAIN", "盈泰医疗", "Yingtai Medical",
                        Map.of(
                                "development_history", "盈泰医疗发展历程",
                                "cover_image", "/admin-api/infra/file/28/get/showroom/company/cover.png"
                        )))
                .revisionId(), 901L);
        mockFile(901L, 28L, "showroom/preview/company-home.png", "image/png");
        mockFile(911L, 29L, "showroom/narration/company-zh.wav", "audio/wav");
        mockFile(912L, 29L, "showroom/narration/company-en.wav", "audio/wav");

        publishPreviewAsset(ShowroomPreviewAssetTargetType.COMPANY, liveCompany.companyId(),
                liveCompany.revisionId(), 901L);
        publishNarration(ShowroomNarrationTargetType.COMPANY, liveCompany.companyId(), liveCompany.revisionId(),
                ShowroomNarrationLanguage.ZH, "公司中文讲解", 911L, "ruoxi");
        publishNarration(ShowroomNarrationTargetType.COMPANY, liveCompany.companyId(), liveCompany.revisionId(),
                ShowroomNarrationLanguage.EN, "English company narration", 912L, "ruoxi");

        ShowroomDisplayController.AppConfigPayload payload = displayController.getAppConfig().getCheckedData();

        assertEquals(1, payload.company().publicFields().size());
        assertEquals("发展历程", payload.company().publicFields().get(0).label());
        assertEquals("盈泰医疗发展历程", payload.company().publicFields().get(0).value());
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
}
