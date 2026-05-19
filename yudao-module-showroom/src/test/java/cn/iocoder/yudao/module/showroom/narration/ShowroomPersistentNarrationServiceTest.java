package cn.iocoder.yudao.module.showroom.narration;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.showroom.dal.mysql.narration.ShowroomNarrationVersionMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import({ShowroomPersistentNarrationService.class, ShowroomPersistentNarrationServiceTest.AudioAdapterConfig.class})
class ShowroomPersistentNarrationServiceTest extends BaseDbUnitTest {

    @Resource
    private ShowroomPersistentNarrationService narrationService;

    @Resource
    private ShowroomNarrationVersionMapper narrationVersionMapper;

    @TestConfiguration
    static class AudioAdapterConfig {

        @Bean
        ShowroomAudioGenerationAdapter showroomAudioGenerationAdapter() {
            return request -> new ShowroomGeneratedAudio(9101L, 77);
        }

    }

    @Test
    void publishedNarrationShouldSurviveFreshServiceInstance() {
        ShowroomNarrationKey key = new ShowroomNarrationKey(ShowroomNarrationTargetType.COMPANY, 1L,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH);

        ShowroomNarrationVersion draft = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                key.targetType(), key.targetId(), 101L, key.audienceType(), key.language(), "公司讲解版本一", false));
        draft = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(draft.id(), 9001L, 60));
        ShowroomNarrationVersion published = narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(draft.id()).id(), 30L).id(), 40L).id());

        ShowroomPersistentNarrationService restartedService = new ShowroomPersistentNarrationService(
                narrationVersionMapper);
        ShowroomNarrationVersion live = restartedService.live(key).orElseThrow();

        assertEquals(published.id(), live.id());
        assertEquals("公司讲解版本一", live.scriptText());
        assertEquals(9001L, live.audioFileId());
        assertTrue(live.live());
    }

    @Test
    void latestPublishedNarrationShouldWinAfterFreshServiceInstance() {
        ShowroomNarrationKey key = new ShowroomNarrationKey(ShowroomNarrationTargetType.COMPANY, 1L,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH);

        ShowroomNarrationVersion v1 = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                key.targetType(), key.targetId(), 101L, key.audienceType(), key.language(), "公司讲解版本一", false));
        v1 = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(v1.id(), 9001L, 60));
        narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(v1.id()).id(), 30L).id(), 40L).id());

        ShowroomNarrationVersion v2 = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                key.targetType(), key.targetId(), 102L, key.audienceType(), key.language(), "公司讲解版本二", false));
        v2 = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(v2.id(), 9002L, 65));
        ShowroomNarrationVersion latestPublished = narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(v2.id()).id(), 31L).id(), 41L).id());

        ShowroomPersistentNarrationService restartedService = new ShowroomPersistentNarrationService(
                narrationVersionMapper);
        ShowroomNarrationVersion live = restartedService.live(key).orElseThrow();

        assertEquals(latestPublished.id(), live.id());
        assertEquals("公司讲解版本二", live.scriptText());
        assertEquals(9002L, live.audioFileId());
        assertTrue(restartedService.version(latestPublished.id()).live());
        assertFalse(restartedService.version(v1.id()).live());
    }

    @Test
    void generateAudioShouldUseInjectedAdapterAndPersistAudioMetadata() {
        ShowroomNarrationVersion draft = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.PRODUCT, 88L, 103L,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH,
                "产品讲解脚本", true));

        ShowroomNarrationVersion generated = narrationService.generateAudio(draft.id());

        assertEquals(9101L, generated.audioFileId());
        assertEquals(77, generated.audioDurationSeconds());
        assertEquals(ShowroomNarrationGenerationStatus.AUDIO_GENERATED, generated.generationStatus());
        assertEquals(generated.audioFileId(), narrationVersionMapper.selectById(generated.id()).getAudioFileId());
    }

}
