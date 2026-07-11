package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FENBEITONG_SOURCE_AUTH_FAILED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FENBEITONG_SOURCE_CONFIG_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FENBEITONG_SOURCE_REQUEST_FAILED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FENBEITONG_SOURCE_REQUEST_REJECTED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FENBEITONG_SOURCE_RESPONSE_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FENBEITONG_SOURCE_TOKEN_MISSING;

@Component
@RequiredArgsConstructor
public class FenbeitongOpenApiClientImpl implements FenbeitongOpenApiClient {

    private static final String BUSINESS_BILL_LIST_PATH = "/openapi/bill/business/v1/list";
    private static final String BUSINESS_BILL_DETAIL_PATH = "/openapi/bill/business/v1/detail";
    private static final String REIMBURSEMENT_LIST_PATH = "/openapi/reimbursement/v1/list";
    private static final String REIMBURSEMENT_DETAIL_PATH = "/openapi/reimbursement/v2/detail";
    private static final String SUCCESS_CODE = "0";

    @Qualifier("erpKingdeeRestTemplate")
    private final RestTemplate restTemplate;

    @Override
    public JsonNode queryBusinessBillList(FenbeitongOpenApiProperties properties,
                                          Map<String, Object> requestPayload) {
        return post(properties, BUSINESS_BILL_LIST_PATH, requestPayload,
                "Fenbeitong business bill list response");
    }

    @Override
    public JsonNode queryBusinessBillDetail(FenbeitongOpenApiProperties properties,
                                            Map<String, Object> requestPayload) {
        return post(properties, BUSINESS_BILL_DETAIL_PATH, requestPayload,
                "Fenbeitong business bill detail response");
    }

    @Override
    public JsonNode queryReimbursementList(FenbeitongOpenApiProperties properties,
                                           Map<String, Object> requestPayload) {
        return post(properties, REIMBURSEMENT_LIST_PATH, requestPayload,
                "Fenbeitong reimbursement list response");
    }

    @Override
    public JsonNode queryReimbursementDetail(FenbeitongOpenApiProperties properties,
                                             Map<String, Object> requestPayload) {
        return post(properties, REIMBURSEMENT_DETAIL_PATH, requestPayload,
                "Fenbeitong reimbursement detail response");
    }

    private JsonNode post(FenbeitongOpenApiProperties properties,
                          String path,
                          Map<String, Object> requestPayload,
                          String label) {
        validateProperties(properties);
        String payloadJson = serializePayload(requestPayload);

        ResponseEntity<String> response;
        try {
            response = restTemplate.postForEntity(
                    buildUrl(properties.getBaseUrl(), path),
                    new HttpEntity<>(payloadJson, buildHeaders(properties.getAccessToken())),
                    String.class);
        } catch (ResourceAccessException ex) {
            throw exception(FENBEITONG_SOURCE_REQUEST_FAILED, ex.getMessage());
        }

        JsonNode responseJson = parseJson(response.getBody(), label);
        validateBusinessResponse(responseJson);
        return responseJson.deepCopy();
    }

    private void validateProperties(FenbeitongOpenApiProperties properties) {
        if (properties == null) {
            throw exception(FENBEITONG_SOURCE_CONFIG_INVALID, "properties are required");
        }
        if (StrUtil.isBlank(properties.getBaseUrl())) {
            throw exception(FENBEITONG_SOURCE_CONFIG_INVALID, "baseUrl is required");
        }
        if (StrUtil.isBlank(properties.getAccessToken())) {
            throw exception(FENBEITONG_SOURCE_TOKEN_MISSING, "accessToken is required");
        }
    }

    private String serializePayload(Map<String, Object> requestPayload) {
        if (requestPayload == null) {
            throw exception(FENBEITONG_SOURCE_CONFIG_INVALID, "request payload is required");
        }
        try {
            return JsonUtils.toJsonString(requestPayload);
        } catch (RuntimeException ex) {
            throw exception(FENBEITONG_SOURCE_CONFIG_INVALID,
                    "request payload is not serializable");
        }
    }

    private HttpHeaders buildHeaders(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("access-token", accessToken);
        return headers;
    }

    private String buildUrl(String baseUrl, String path) {
        return StrUtil.removeSuffix(StrUtil.trim(baseUrl), "/") + path;
    }

    private JsonNode parseJson(String body, String label) {
        if (StrUtil.isBlank(body)) {
            throw exception(FENBEITONG_SOURCE_RESPONSE_INVALID, label + " is blank");
        }
        try {
            return JsonUtils.parseTree(body);
        } catch (RuntimeException ex) {
            throw exception(FENBEITONG_SOURCE_RESPONSE_INVALID,
                    label + " is not valid JSON");
        }
    }

    private void validateBusinessResponse(JsonNode responseJson) {
        JsonNode codeNode = responseJson.get("code");
        if (codeNode == null || codeNode.isNull()) {
            throw exception(FENBEITONG_SOURCE_RESPONSE_INVALID,
                    "Fenbeitong response missing code");
        }
        String code = StrUtil.trim(codeNode.asText());
        if (SUCCESS_CODE.equals(code)) {
            return;
        }
        String message = responseMessage(responseJson);
        if (isAuthFailure(code, message)) {
            throw exception(FENBEITONG_SOURCE_AUTH_FAILED, message);
        }
        throw exception(FENBEITONG_SOURCE_REQUEST_REJECTED,
                "code=" + code + ", msg=" + message);
    }

    private String responseMessage(JsonNode responseJson) {
        String msg = optionalText(responseJson, "msg");
        if (StrUtil.isNotBlank(msg)) {
            return msg;
        }
        String message = optionalText(responseJson, "message");
        return StrUtil.isBlank(message) ? responseJson.toString() : message;
    }

    private String optionalText(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        return value == null || value.isNull() ? "" : StrUtil.trim(value.asText());
    }

    private boolean isAuthFailure(String code, String message) {
        String combined = (StrUtil.nullToEmpty(code) + " " + StrUtil.nullToEmpty(message))
                .toLowerCase();
        return combined.contains("401")
                || combined.contains("403")
                || combined.contains("token")
                || combined.contains("auth")
                || combined.contains("unauthorized")
                || combined.contains("forbidden");
    }

}
