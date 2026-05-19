package cn.iocoder.yudao.module.ai.service.tts;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.infra.controller.admin.config.vo.ConfigSaveReqVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.config.ConfigDO;
import cn.iocoder.yudao.module.infra.service.config.ConfigService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class AiTtsAliyunNlsCredentialService {

    public static final String ACCESS_TOKEN_CONFIG_KEY = "yudao.ai.tts.aliyun-nls.access-token";

    private static final String CATEGORY = "ai";
    private static final String NAME = "阿里云 NLS AccessToken";
    private static final String SOURCE_SAVED = "saved";
    private static final String SOURCE_RUNTIME = "runtime";
    private static final String SOURCE_MISSING = "missing";

    @Resource
    private ConfigService configService;

    public AccessTokenStatus getAccessTokenStatus(YudaoAiProperties.Tts tts) {
        ConfigDO savedConfig = getSavedConfig();
        String savedToken = savedConfig != null ? StrUtil.trim(savedConfig.getValue()) : "";
        if (StrUtil.isNotBlank(savedToken)) {
            return new AccessTokenStatus(true, true, SOURCE_SAVED, maskToken(savedToken));
        }
        String runtimeToken = resolveRuntimeAccessToken(tts);
        if (StrUtil.isNotBlank(runtimeToken)) {
            return new AccessTokenStatus(false, true, SOURCE_RUNTIME, maskToken(runtimeToken));
        }
        return new AccessTokenStatus(false, false, SOURCE_MISSING, "");
    }

    public String resolveAccessToken(YudaoAiProperties.Tts tts) {
        ConfigDO savedConfig = getSavedConfig();
        String savedToken = savedConfig != null ? StrUtil.trim(savedConfig.getValue()) : "";
        if (StrUtil.isNotBlank(savedToken)) {
            return savedToken;
        }
        return resolveRuntimeAccessToken(tts);
    }

    public void saveAccessToken(String accessToken) {
        String trimmedToken = StrUtil.trim(accessToken);
        ConfigDO savedConfig = getSavedConfig();
        ConfigSaveReqVO reqVO = new ConfigSaveReqVO();
        if (savedConfig != null) {
            reqVO.setId(savedConfig.getId());
        }
        reqVO.setCategory(CATEGORY);
        reqVO.setName(NAME);
        reqVO.setKey(ACCESS_TOKEN_CONFIG_KEY);
        reqVO.setValue(trimmedToken);
        reqVO.setVisible(false);
        reqVO.setRemark("TTS 测试页保存的阿里云 NLS AccessToken");
        if (savedConfig == null) {
            configService.createConfig(reqVO);
            return;
        }
        configService.updateConfig(reqVO);
    }

    private ConfigDO getSavedConfig() {
        return configService.getConfigByKey(ACCESS_TOKEN_CONFIG_KEY);
    }

    private static String resolveRuntimeAccessToken(YudaoAiProperties.Tts tts) {
        if (tts == null || tts.getAliyunNls() == null) {
            return "";
        }
        return StrUtil.trim(tts.getAliyunNls().getAccessToken());
    }

    private static String maskToken(String token) {
        String trimmed = StrUtil.trim(token);
        if (StrUtil.isBlank(trimmed)) {
            return "";
        }
        if (trimmed.length() <= 8) {
            return "****";
        }
        return trimmed.substring(0, 4) + "****" + trimmed.substring(trimmed.length() - 4);
    }

    public record AccessTokenStatus(boolean saved, boolean configured, String source, String maskedAccessToken) {
    }

}
