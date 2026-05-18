package cn.iocoder.yudao.module.ai.framework.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Yudao AI properties.
 */
@ConfigurationProperties(prefix = "yudao.ai")
@Data
public class YudaoAiProperties {

    private CodexCli codexCli;
    private Gemini gemini;
    private DouBao doubao;
    private HunYuan hunyuan;
    private SiliconFlow siliconflow;
    private XingHuo xinghuo;
    private BaiChuan baichuan;
    private Midjourney midjourney;
    private Suno suno;
    private Grok grok;
    private WebSearch webSearch;
    private Tts tts = new Tts();

    @Data
    public static class CodexCli {

        private boolean enable = true;
        private String command;
        private Long timeoutMs = 240000L;
        private String workingDirectory;
        private String model;

    }

    @Data
    public static class Gemini {

        private String enable;
        private String apiKey;
        private String model;
        private Double temperature;
        private Integer maxTokens;
        private Double topP;

    }

    @Data
    public static class DouBao {

        private String enable;
        private String apiKey;
        private String model;
        private Double temperature;
        private Integer maxTokens;
        private Double topP;

    }

    @Data
    public static class HunYuan {

        private String enable;
        private String baseUrl;
        private String apiKey;
        private String model;
        private Double temperature;
        private Integer maxTokens;
        private Double topP;

    }

    @Data
    public static class SiliconFlow {

        private String enable;
        private String apiKey;
        private String model;
        private Double temperature;
        private Integer maxTokens;
        private Double topP;

    }

    @Data
    public static class XingHuo {

        private String enable;
        private String appId;
        private String appKey;
        private String secretKey;
        private String model;
        private Double temperature;
        private Integer maxTokens;
        private Double topP;

    }

    @Data
    public static class BaiChuan {

        private String enable;
        private String apiKey;
        private String model;
        private Double temperature;
        private Integer maxTokens;
        private Double topP;

    }

    @Data
    public static class Midjourney {

        private String enable;
        private String baseUrl;
        private String apiKey;
        private String notifyUrl;

    }

    @Data
    public static class Suno {

        private boolean enable;
        private String baseUrl;

    }

    @Data
    public static class Grok {

        private String enable;
        private String apiKey;
        private String baseUrl;
        private String model;
        private Double temperature;
        private Integer maxTokens;
        private Double topP;

    }

    @Data
    public static class WebSearch {

        private boolean enable;
        private String apiKey;

    }

    @Data
    public static class Tts {

        private boolean enable = true;
        private String provider = "windows";
        private String voice = "";
        private Integer rate = 0;
        private Integer volume = 100;
        private Long timeoutMs = 30000L;

    }

}
