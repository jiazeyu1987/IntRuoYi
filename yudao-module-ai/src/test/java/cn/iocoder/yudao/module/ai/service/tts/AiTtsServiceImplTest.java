package cn.iocoder.yudao.module.ai.service.tts;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.ai.enums.ErrorCodeConstants.TTS_TEST_AUDIO_EMPTY;
import static cn.iocoder.yudao.module.ai.enums.ErrorCodeConstants.TTS_TEST_TARGET_NOT_CONFIGURED;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class AiTtsServiceImplTest extends BaseMockitoUnitTest {

    @Mock
    private YudaoAiProperties yudaoAiProperties;
    @Mock
    private WindowsTtsSynthesizer windowsTtsSynthesizer;

    @InjectMocks
    private AiTtsServiceImpl aiTtsService;

    @Test
    void generateSpeech_whenModelReturnsAudio_returnsBytesAndMimeType() {
        String text = "测试一句内部 TTS";
        byte[] expectedAudio = new byte[] {1, 2, 3, 4};
        YudaoAiProperties.Tts tts = new YudaoAiProperties.Tts();
        tts.setEnable(true);
        tts.setProvider("windows");
        when(yudaoAiProperties.getTts()).thenReturn(tts);
        when(windowsTtsSynthesizer.synthesize(text, tts)).thenReturn(expectedAudio);

        AiTtsService.AudioPayload payload = aiTtsService.generateSpeech(text);

        assertArrayEquals(expectedAudio, payload.audioBytes());
        assertEquals("audio/wav", payload.contentType().toString());
    }

    @Test
    void generateSpeech_whenModelReturnsEmptyAudio_throwsServiceException() {
        YudaoAiProperties.Tts tts = new YudaoAiProperties.Tts();
        tts.setEnable(true);
        tts.setProvider("windows");
        when(yudaoAiProperties.getTts()).thenReturn(tts);
        when(windowsTtsSynthesizer.synthesize("测试一句内部 TTS", tts)).thenReturn(new byte[0]);

        assertServiceException(() -> aiTtsService.generateSpeech("测试一句内部 TTS"), TTS_TEST_AUDIO_EMPTY);
    }

    @Test
    void generateSpeech_whenProviderIsNotWindows_throwsServiceException() {
        YudaoAiProperties.Tts tts = new YudaoAiProperties.Tts();
        tts.setEnable(true);
        tts.setProvider("openai");
        when(yudaoAiProperties.getTts()).thenReturn(tts);

        assertServiceException(() -> aiTtsService.generateSpeech("测试一句内部 TTS"), TTS_TEST_TARGET_NOT_CONFIGURED);
    }

}
