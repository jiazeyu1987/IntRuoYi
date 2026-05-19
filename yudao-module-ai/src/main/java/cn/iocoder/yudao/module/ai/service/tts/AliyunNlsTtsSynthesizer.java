package cn.iocoder.yudao.module.ai.service.tts;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class AliyunNlsTtsSynthesizer {

    public static final Set<String> SUPPORTED_VOICES = Set.of(
            "xiaoyun",
            "xiaogang",
            "ruoxi",
            "siqi"
    );

    private static final Set<String> SUPPORTED_FORMATS = Set.of("wav", "mp3");
    private static final String DEFAULT_REGION = "cn-shanghai";

    public byte[] synthesize(String text, YudaoAiProperties.Tts tts, String selectedVoice) {
        return synthesize(text, tts, selectedVoice, null, null);
    }

    public byte[] synthesize(String text, YudaoAiProperties.Tts tts, String selectedVoice, String accessTokenOverride) {
        return synthesize(text, tts, selectedVoice, accessTokenOverride, null);
    }

    public byte[] synthesize(String text, YudaoAiProperties.Tts tts, String selectedVoice,
                             String accessTokenOverride, String appKeyOverride) {
        YudaoAiProperties.AliyunNls config = tts != null && tts.getAliyunNls() != null
                ? tts.getAliyunNls() : new YudaoAiProperties.AliyunNls();
        String appkey = required(StrUtil.blankToDefault(appKeyOverride, config.getAppkey()),
                "aliyun_nls_appkey_missing");
        String accessToken = required(StrUtil.blankToDefault(accessTokenOverride, config.getAccessToken()),
                "aliyun_nls_access_token_missing");
        String voice = resolveVoice(config, selectedVoice);
        String format = resolveFormat(config);
        int sampleRate = resolveSampleRate(config);
        long timeoutMs = resolveTimeoutMs(config);

        Map<String, String> params = new LinkedHashMap<>();
        params.put("appkey", appkey);
        params.put("text", String.valueOf(text == null ? "" : text));
        params.put("format", format);
        params.put("sample_rate", String.valueOf(sampleRate));
        params.put("voice", voice);
        putIfPresent(params, "speech_rate", config.getSpeechRate());
        putIfPresent(params, "pitch_rate", config.getPitchRate());
        putIfPresent(params, "volume", resolveVolume(config));

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();
        HttpRequest request = HttpRequest.newBuilder(buildUri(config, params))
                .timeout(Duration.ofMillis(timeoutMs))
                .header("X-NLS-Token", accessToken)
                .header("X-Request-ID", UUID.randomUUID().toString())
                .GET()
                .build();
        try {
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("aliyun_nls_tts_failed status=" + response.statusCode()
                        + " body=" + responseBodyPreview(response.body(), accessToken, appkey));
            }
            return response.body();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("aliyun_nls_tts_interrupted", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("aliyun_nls_tts_io_failed:" + ex.getMessage(), ex);
        }
    }

    private static String required(String value, String message) {
        String trimmed = StrUtil.trim(value);
        if (StrUtil.isBlank(trimmed)) {
            throw new IllegalStateException(message);
        }
        return trimmed;
    }

    private static String resolveVoice(YudaoAiProperties.AliyunNls config, String selectedVoice) {
        String voice = StrUtil.trim(selectedVoice);
        if (StrUtil.isBlank(voice)) {
            voice = StrUtil.trim(config.getVoice());
        }
        if (StrUtil.isBlank(voice)) {
            throw new IllegalStateException("aliyun_nls_voice_missing");
        }
        if (!SUPPORTED_VOICES.contains(voice)) {
            throw new IllegalStateException("aliyun_nls_voice_unsupported:" + voice);
        }
        return voice;
    }

    private static String resolveFormat(YudaoAiProperties.AliyunNls config) {
        String format = StrUtil.blankToDefault(StrUtil.trim(config.getFormat()), "wav").toLowerCase();
        if (!SUPPORTED_FORMATS.contains(format)) {
            throw new IllegalArgumentException("aliyun_nls_format_unsupported:" + format);
        }
        return format;
    }

    private static int resolveSampleRate(YudaoAiProperties.AliyunNls config) {
        Integer sampleRate = config.getSampleRate();
        if (sampleRate == null || (!Integer.valueOf(8000).equals(sampleRate) && !Integer.valueOf(16000).equals(sampleRate))) {
            throw new IllegalArgumentException("aliyun_nls_sample_rate_invalid");
        }
        return sampleRate;
    }

    private static Integer resolveVolume(YudaoAiProperties.AliyunNls config) {
        Integer volume = config.getVolume();
        if (volume == null) {
            return null;
        }
        if (volume < 0 || volume > 100) {
            throw new IllegalArgumentException("aliyun_nls_volume_invalid");
        }
        return volume;
    }

    private static long resolveTimeoutMs(YudaoAiProperties.AliyunNls config) {
        Long timeoutMs = config.getTimeoutMs();
        if (timeoutMs == null || timeoutMs < 1000L) {
            throw new IllegalArgumentException("aliyun_nls_timeout_ms_invalid");
        }
        return timeoutMs;
    }

    private static void putIfPresent(Map<String, String> params, String key, Object value) {
        if (value == null || StrUtil.isBlank(String.valueOf(value))) {
            return;
        }
        params.put(key, String.valueOf(value));
    }

    private static URI buildUri(YudaoAiProperties.AliyunNls config, Map<String, String> params) {
        String url = StrUtil.trim(config.getUrl());
        if (StrUtil.isBlank(url)) {
            String region = StrUtil.blankToDefault(StrUtil.trim(config.getRegion()), DEFAULT_REGION);
            url = "https://nls-gateway-" + region + ".aliyuncs.com/stream/v1/tts";
        }
        String separator = url.contains("?") ? "&" : "?";
        return URI.create(url + separator + encodeParams(params));
    }

    private static String encodeParams(Map<String, String> params) {
        StringBuilder builder = new StringBuilder();
        params.forEach((key, value) -> {
            if (!builder.isEmpty()) {
                builder.append('&');
            }
            builder.append(encode(key)).append('=').append(encode(value));
        });
        return builder.toString();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("*", "%2A")
                .replace("%7E", "~");
    }

    private static String responseBodyPreview(byte[] body, String accessToken, String appKey) {
        if (body == null || body.length == 0) {
            return "";
        }
        String text = new String(body, StandardCharsets.UTF_8);
        if (StrUtil.isNotBlank(accessToken)) {
            text = text.replace(accessToken, "****");
        }
        if (StrUtil.isNotBlank(appKey)) {
            text = text.replace(appKey, "****");
        }
        return text.length() > 200 ? text.substring(0, 200) : text;
    }

}
