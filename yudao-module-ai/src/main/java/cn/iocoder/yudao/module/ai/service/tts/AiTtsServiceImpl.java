package cn.iocoder.yudao.module.ai.service.tts;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.ai.enums.ErrorCodeConstants.TTS_TEST_AUDIO_EMPTY;
import static cn.iocoder.yudao.module.ai.enums.ErrorCodeConstants.TTS_TEST_REQUEST_FAILED;
import static cn.iocoder.yudao.module.ai.enums.ErrorCodeConstants.TTS_TEST_TARGET_NOT_CONFIGURED;

@Service
@Slf4j
public class AiTtsServiceImpl implements AiTtsService {

    private static final MediaType WAV_MEDIA_TYPE = MediaType.parseMediaType("audio/wav");

    @Resource
    private YudaoAiProperties yudaoAiProperties;
    @Resource
    private WindowsTtsSynthesizer windowsTtsSynthesizer;

    @Override
    public AudioPayload generateSpeech(String text) {
        try {
            YudaoAiProperties.Tts tts = resolveTtsConfig();
            byte[] audio = windowsTtsSynthesizer.synthesize(text, tts);
            if (audio == null || audio.length == 0) {
                throw exception(TTS_TEST_AUDIO_EMPTY);
            }
            return new AudioPayload(audio, WAV_MEDIA_TYPE);
        } catch (ServiceException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("[generateSpeech][Internal TTS request failed]", ex);
            throw exception(TTS_TEST_REQUEST_FAILED, StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        }
    }

    private YudaoAiProperties.Tts resolveTtsConfig() {
        YudaoAiProperties.Tts tts = yudaoAiProperties.getTts();
        if (tts == null || !tts.isEnable()) {
            throw exception(TTS_TEST_TARGET_NOT_CONFIGURED);
        }
        String provider = StrUtil.blankToDefault(tts.getProvider(), "").trim().toLowerCase();
        if (!"windows".equals(provider)) {
            throw exception(TTS_TEST_TARGET_NOT_CONFIGURED);
        }
        return tts;
    }

}
