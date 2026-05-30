package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import lombok.Data;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;

@Service
public class DccOnlyOfficePreviewTokenService {

    public static final String RESOURCE_CONTROLLED_FILE = "CONTROLLED_FILE";
    public static final String RESOURCE_UPLOAD_PREVIEW = "UPLOAD_PREVIEW";

    @Resource
    private DccOnlyOfficePreviewProperties properties;

    public String issue(String resourceType, Long resourceId) {
        requireConfigured();
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        long expiresAt = Instant.now().plusSeconds(Math.max(properties.getTokenExpireSeconds(), 60)).getEpochSecond();
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(JsonUtils.toJsonString(Map.of(
                        "tenantId", tenantId,
                        "resourceType", resourceType,
                        "resourceId", resourceId,
                        "expiresAt", expiresAt
                )).getBytes(StandardCharsets.UTF_8));
        return payload + "." + sign(payload);
    }

    public PreviewTokenPayload verify(String token, String expectedResourceType, Long expectedResourceId) {
        requireConfigured();
        if (StrUtil.isBlank(token) || !token.contains(".")) {
            throw new IllegalStateException("OnlyOffice preview token is invalid");
        }
        String[] parts = token.split("\\.", 2);
        if (!Objects.equals(sign(parts[0]), parts[1])) {
            throw new IllegalStateException("OnlyOffice preview token signature is invalid");
        }
        String json = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        PreviewTokenPayload payload = JsonUtils.parseObject(json, PreviewTokenPayload.class);
        if (payload == null
                || !Objects.equals(payload.getResourceType(), expectedResourceType)
                || !Objects.equals(payload.getResourceId(), expectedResourceId)
                || payload.getTenantId() == null
                || payload.getTenantId() <= 0) {
            throw new IllegalStateException("OnlyOffice preview token payload is invalid");
        }
        if (payload.getExpiresAt() == null || payload.getExpiresAt() < Instant.now().getEpochSecond()) {
            throw new IllegalStateException("OnlyOffice preview token expired");
        }
        Long currentTenantId = TenantContextHolder.getTenantId();
        if (currentTenantId != null && !Objects.equals(currentTenantId, payload.getTenantId())) {
            throw new IllegalStateException("OnlyOffice preview token tenant is invalid");
        }
        return payload;
    }

    private void requireConfigured() {
        if (!properties.isConfigured()) {
            throw new IllegalStateException(properties.missingReason());
        }
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getJwtSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("OnlyOffice preview token signing failed", ex);
        }
    }

    @Data
    public static class PreviewTokenPayload {
        private Long tenantId;
        private String resourceType;
        private Long resourceId;
        private Long expiresAt;
    }
}
