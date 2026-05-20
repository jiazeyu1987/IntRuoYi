package cn.iocoder.yudao.module.showroom.integration;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.ai.framework.ai.core.model.AiModelFactory;
import cn.iocoder.yudao.module.ai.service.model.AiModelService;
import cn.iocoder.yudao.module.ai.service.tts.AiTtsAliyunNlsCredentialService;
import cn.iocoder.yudao.module.ai.service.tts.AliyunNlsTtsSynthesizer;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductRevision;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import cn.iocoder.yudao.module.showroom.cover.ShowroomProductCoverImageService;
import cn.iocoder.yudao.module.showroom.dal.mysql.asset.ShowroomPreviewAssetVersionMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductRevisionRelationMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.workflow.ShowroomChangeRequestMapper;
import cn.iocoder.yudao.module.showroom.narration.ShowroomAliyunNlsAudioGenerationAdapter;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationTranslationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationLanguage;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationTargetType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationVersion;
import cn.iocoder.yudao.module.showroom.narration.ShowroomPersistentNarrationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomProductNarrationCodexService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomApprovalActorResolver;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomAssignmentService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowFacade;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Import({
        ShowroomAdminController.class,
        ShowroomApiRuntime.class,
        ShowroomPersistentContentService.class,
        ShowroomPersistentNarrationService.class,
        ShowroomAliyunNlsAudioGenerationAdapter.class
})
class ShowroomProductNarrationRegressionTest extends BaseDbUnitTest {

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
    private ShowroomCompanyNarrationTranslationService narrationTranslationService;
    @MockBean
    private ShowroomProductNarrationCodexService productNarrationCodexService;
    @MockBean
    private ShowroomPreviewAssetVersionMapper previewAssetVersionMapper;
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
    @MockBean
    private AliyunNlsTtsSynthesizer aliyunNlsTtsSynthesizer;

    @Test
    void productGenerateNarrationScriptShouldPersistZhAndEnDrafts() {
        var liveRevision = publishBaselineProduct();
        when(securityFrameworkService.hasRole(anyString())).thenReturn(true);
        when(productNarrationCodexService.generateScript(contentService.getProduct(liveRevision.productId()), liveRevision))
                .thenReturn("基于产品资料生成的中文讲解稿");
        when(productNarrationCodexService.translateZhToEn("基于产品资料生成的中文讲解稿"))
                .thenReturn("Generated English narration script");

        var generated = withLoginUser(1131L, () -> adminController.generateProductNarrationScript(
                new ShowroomAdminController.ProductNarrationGenerateReqVO(liveRevision.productId())))
                .getCheckedData();
        var generatedEn = adminController.getNarration("PRODUCT", liveRevision.productId(), "PUBLIC", "EN")
                .getCheckedData();

        assertEquals(ShowroomNarrationTargetType.PRODUCT, generated.key().targetType());
        assertEquals(ShowroomNarrationLanguage.ZH, generated.key().language());
        assertEquals(liveRevision.productId(), generated.key().targetId());
        assertEquals(liveRevision.revisionId(), generated.sourceRevisionId());
        assertEquals("基于产品资料生成的中文讲解稿", generated.scriptText());
        assertTrue(generated.generatedByAi());
        assertEquals(ShowroomNarrationLanguage.EN, generatedEn.key().language());
        assertEquals(liveRevision.productId(), generatedEn.key().targetId());
        assertEquals(liveRevision.revisionId(), generatedEn.sourceRevisionId());
        assertEquals("Generated English narration script", generatedEn.scriptText());
        assertTrue(generatedEn.generatedByAi());
    }

    @Test
    void productGenerateNarrationAudioShouldReuseRecordedEnglishNarrationAndSharedDefaultVoice() throws Exception {
        var liveRevision = publishBaselineProduct();
        when(securityFrameworkService.hasRole(anyString())).thenReturn(true);
        ShowroomNarrationVersion zhDraft = adminController.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", liveRevision.productId(), liveRevision.revisionId(), "PUBLIC", "ZH",
                "中文讲解稿", null, null, false)).getCheckedData();
        ShowroomNarrationVersion enDraft = adminController.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", liveRevision.productId(), liveRevision.revisionId(), "PUBLIC", "EN",
                "Recorded English narration script", null, null, false)).getCheckedData();
        when(productNarrationCodexService.translateZhToEn("中文讲解稿"))
                .thenReturn("Fallback generated English narration script");

        YudaoAiProperties.Tts tts = new YudaoAiProperties.Tts();
        tts.getAliyunNls().setFormat("wav");
        when(yudaoAiProperties.getTts()).thenReturn(tts);
        when(aliyunNlsCredentialService.resolveVoice(tts, null)).thenReturn("ruoxi");
        when(aliyunNlsCredentialService.resolveAccessToken(tts)).thenReturn("saved-token");
        when(aliyunNlsCredentialService.resolveAppKey(tts)).thenReturn("saved-appkey");
        when(aliyunNlsTtsSynthesizer.synthesize("中文讲解稿", tts, "ruoxi", "saved-token", "saved-appkey"))
                .thenReturn(buildSilentWavBytes(2));
        when(aliyunNlsTtsSynthesizer.synthesize("Recorded English narration script", tts, "ruoxi",
                "saved-token", "saved-appkey"))
                .thenReturn(buildSilentWavBytes(3));
        when(fileService.createFileAndReturnId(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.contains("product-" + liveRevision.productId()),
                org.mockito.ArgumentMatchers.eq("showroom/narration"),
                org.mockito.ArgumentMatchers.eq("audio/wav")))
                .thenReturn(99211L)
                .thenReturn(99212L);

        var generated = withLoginUser(1131L, () -> adminController.generateProductNarrationAudio(
                new ShowroomAdminController.ProductNarrationGenerateReqVO(liveRevision.productId())))
                .getCheckedData();
        var zhNarration = adminController.getNarration("PRODUCT", liveRevision.productId(), "PUBLIC", "ZH")
                .getCheckedData();
        var enNarration = adminController.getNarration("PRODUCT", liveRevision.productId(), "PUBLIC", "EN")
                .getCheckedData();

        assertEquals(liveRevision.productId(), generated.productId());
        assertEquals(zhDraft.id(), generated.zhNarrationVersionId());
        assertEquals(enDraft.id(), generated.enNarrationVersionId());
        assertEquals("ruoxi", generated.voice());
        assertEquals(99211L, zhNarration.audioFileId());
        assertEquals(99212L, enNarration.audioFileId());
        assertEquals("Recorded English narration script", enNarration.scriptText());
        assertEquals("ruoxi", zhNarration.voice());
        assertEquals("ruoxi", enNarration.voice());
        verify(productNarrationCodexService, never()).translateZhToEn(anyString());
    }

    @Test
    void productGenerateNarrationAudioShouldFailWhenEnglishNarrationMissing() {
        var liveRevision = publishBaselineProduct();
        when(securityFrameworkService.hasRole(anyString())).thenReturn(true);
        adminController.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", liveRevision.productId(), liveRevision.revisionId(), "PUBLIC", "ZH",
                "只有中文讲解稿", null, null, false)).getCheckedData();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> withLoginUser(1131L, () -> adminController.generateProductNarrationAudio(
                        new ShowroomAdminController.ProductNarrationGenerateReqVO(liveRevision.productId())))
                        .getCheckedData());

        assertTrue(exception.getMessage().contains("latest EN narration"));
    }

    private ShowroomProductRevision publishBaselineProduct() {
        var baseline = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "YT-GW-001", "导管鞘组 V1", "Introducer Sheath Set",
                Map.of("target_market", "旧市场", "registration_certificate", "注册证 V1",
                        "core_selling_points", "旧卖点")));
        return contentService.publishProductRevision(baseline.revisionId(), 901L);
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
        try (MockedStatic<SecurityFrameworkUtils> security = org.mockito.Mockito.mockStatic(SecurityFrameworkUtils.class)) {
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
