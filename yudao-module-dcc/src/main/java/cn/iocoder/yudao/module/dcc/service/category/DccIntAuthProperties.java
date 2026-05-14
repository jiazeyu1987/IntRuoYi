package cn.iocoder.yudao.module.dcc.service.category;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.INTAUTH_FILE_CATEGORY_SYNC_CONFIG_MISSING;

@Data
@Component
@ConfigurationProperties(prefix = "yudao.dcc.int-auth")
public class DccIntAuthProperties {

    private String baseUrl;
    private String internalServiceToken;

    public void validateFileCategorySyncConfig() {
        requireNotBlank(baseUrl, "yudao.dcc.int-auth.base-url");
        requireNotBlank(internalServiceToken, "yudao.dcc.int-auth.internal-service-token");
    }

    private static void requireNotBlank(String value, String propertyName) {
        if (StrUtil.isBlank(value)) {
            throw exception(INTAUTH_FILE_CATEGORY_SYNC_CONFIG_MISSING, propertyName);
        }
    }

}
