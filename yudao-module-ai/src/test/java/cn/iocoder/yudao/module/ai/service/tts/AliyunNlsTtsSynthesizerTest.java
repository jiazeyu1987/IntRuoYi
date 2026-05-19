package cn.iocoder.yudao.module.ai.service.tts;

import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AliyunNlsTtsSynthesizerTest {

    @Test
    void synthesize_sendsNlsTokenAndParams_returnsAudioBytes() throws Exception {
        byte[] expectedAudio = new byte[] {'R', 'I', 'F', 'F', 1, 2, 3, 4};
        AtomicReference<String> observedQuery = new AtomicReference<>();
        AtomicReference<String> observedToken = new AtomicReference<>();
        AtomicReference<String> observedRequestId = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/stream/v1/tts", exchange -> {
            observedQuery.set(exchange.getRequestURI().getRawQuery());
            observedToken.set(exchange.getRequestHeaders().getFirst("X-NLS-Token"));
            observedRequestId.set(exchange.getRequestHeaders().getFirst("X-Request-ID"));
            exchange.sendResponseHeaders(200, expectedAudio.length);
            exchange.getResponseBody().write(expectedAudio);
            exchange.close();
        });
        server.start();
        try {
            AliyunNlsTtsSynthesizer synthesizer = new AliyunNlsTtsSynthesizer();
            YudaoAiProperties.Tts tts = buildTtsConfig("http://127.0.0.1:" + server.getAddress().getPort() + "/stream/v1/tts");

            byte[] audio = synthesizer.synthesize("中文测试", tts, "xiaoyun");

            assertArrayEquals(expectedAudio, audio);
            assertEquals("token-1", observedToken.get());
            assertTrue(observedRequestId.get() != null && !observedRequestId.get().isBlank());
            String decodedQuery = URLDecoder.decode(observedQuery.get(), StandardCharsets.UTF_8);
            assertTrue(decodedQuery.contains("appkey=appkey-1"));
            assertTrue(decodedQuery.contains("text=中文测试"));
            assertTrue(decodedQuery.contains("format=wav"));
            assertTrue(decodedQuery.contains("sample_rate=16000"));
            assertTrue(decodedQuery.contains("voice=xiaoyun"));
            assertTrue(decodedQuery.contains("volume=50"));
            assertTrue(!decodedQuery.contains("speech_rate="));
            assertTrue(!decodedQuery.contains("pitch_rate="));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void synthesize_whenAccessTokenMissing_failsFast() {
        AliyunNlsTtsSynthesizer synthesizer = new AliyunNlsTtsSynthesizer();
        YudaoAiProperties.Tts tts = buildTtsConfig("http://127.0.0.1:1/stream/v1/tts");
        tts.getAliyunNls().setAccessToken("");

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> synthesizer.synthesize("中文测试", tts, "xiaoyun"));

        assertEquals("aliyun_nls_access_token_missing", ex.getMessage());
    }

    @Test
    void synthesize_whenNlsStatusIsNotOk_failsFastWithStatusAndBody() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/stream/v1/tts", exchange -> {
            byte[] body = "token expired".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(403, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            AliyunNlsTtsSynthesizer synthesizer = new AliyunNlsTtsSynthesizer();
            YudaoAiProperties.Tts tts = buildTtsConfig("http://127.0.0.1:" + server.getAddress().getPort() + "/stream/v1/tts");

            IllegalStateException ex = assertThrows(
                    IllegalStateException.class,
                    () -> synthesizer.synthesize("中文测试", tts, "xiaoyun"));

            assertTrue(ex.getMessage().contains("aliyun_nls_tts_failed status=403"));
            assertTrue(ex.getMessage().contains("token expired"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void synthesize_whenNlsErrorMentionsAccessToken_masksTokenInMessage() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/stream/v1/tts", exchange -> {
            byte[] body = "The token 'token-1' has expired".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            AliyunNlsTtsSynthesizer synthesizer = new AliyunNlsTtsSynthesizer();
            YudaoAiProperties.Tts tts = buildTtsConfig("http://127.0.0.1:" + server.getAddress().getPort() + "/stream/v1/tts");

            IllegalStateException ex = assertThrows(
                    IllegalStateException.class,
                    () -> synthesizer.synthesize("中文测试", tts, "xiaoyun"));

            assertTrue(ex.getMessage().contains("aliyun_nls_tts_failed status=400"));
            assertFalse(ex.getMessage().contains("token-1"));
            assertTrue(ex.getMessage().contains("The token '****' has expired"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void synthesize_whenNlsErrorMentionsAppKey_masksAppKeyInMessage() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/stream/v1/tts", exchange -> {
            byte[] body = "The appkey 'appkey-1' is invalid".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            AliyunNlsTtsSynthesizer synthesizer = new AliyunNlsTtsSynthesizer();
            YudaoAiProperties.Tts tts = buildTtsConfig("http://127.0.0.1:" + server.getAddress().getPort() + "/stream/v1/tts");

            IllegalStateException ex = assertThrows(
                    IllegalStateException.class,
                    () -> synthesizer.synthesize("中文测试", tts, "xiaoyun"));

            assertTrue(ex.getMessage().contains("aliyun_nls_tts_failed status=400"));
            assertFalse(ex.getMessage().contains("appkey-1"));
            assertTrue(ex.getMessage().contains("The appkey '****' is invalid"));
        } finally {
            server.stop(0);
        }
    }

    private static YudaoAiProperties.Tts buildTtsConfig(String url) {
        YudaoAiProperties.Tts tts = new YudaoAiProperties.Tts();
        YudaoAiProperties.AliyunNls aliyunNls = new YudaoAiProperties.AliyunNls();
        aliyunNls.setUrl(url);
        aliyunNls.setAppkey("appkey-1");
        aliyunNls.setAccessToken("token-1");
        aliyunNls.setVoice("xiaoyun");
        aliyunNls.setFormat("wav");
        aliyunNls.setSampleRate(16000);
        aliyunNls.setVolume(50);
        aliyunNls.setTimeoutMs(30000L);
        tts.setAliyunNls(aliyunNls);
        return tts;
    }

}
