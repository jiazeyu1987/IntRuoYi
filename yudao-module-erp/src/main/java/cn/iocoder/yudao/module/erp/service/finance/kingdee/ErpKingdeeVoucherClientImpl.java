package cn.iocoder.yudao.module.erp.service.finance.kingdee;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_REQUEST_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_REQUEST_REJECTED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_RESPONSE_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_RESULT_UNKNOWN;

@Component
@RequiredArgsConstructor
public class ErpKingdeeVoucherClientImpl implements ErpKingdeeVoucherClient {

    static final String FORM_ID = "GL_VOUCHER";

    private static final String AUTH_SERVICE =
            "Kingdee.BOS.WebApi.ServicesStub.AuthService.ValidateUser.common.kdsvc";
    private static final String QUERY_SERVICE =
            "Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.ExecuteBillQuery.common.kdsvc";
    private static final String VIEW_SERVICE =
            "Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.View.common.kdsvc";
    private static final String BUSINESS_INFO_SERVICE =
            "Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.QueryBusinessInfo.common.kdsvc";
    private static final String SAVE_SERVICE =
            "Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.Save.common.kdsvc";

    @Qualifier("erpKingdeeRestTemplate")
    private final RestTemplate restTemplate;

    @Override
    public ErpKingdeeVoucherSaveResult saveVoucher(ErpKingdeeProperties properties,
                                                   Map<String, Object> savePayload) {
        validateProperties(properties);
        String payloadJson = serializeSavePayload(savePayload);
        String cookieHeader = login(properties);

        JsonNode response;
        try {
            response = postDynamicFormData(properties, cookieHeader, SAVE_SERVICE,
                    payloadJson, "GL_VOUCHER Save response");
        } catch (ResourceAccessException ex) {
            throw exception(KINGDEE_VOUCHER_RESULT_UNKNOWN,
                    "GL_VOUCHER Save result is unknown after request dispatch: " + ex.getMessage());
        }
        return parseSaveResult(response);
    }

    @Override
    public ErpKingdeeVoucherViewResult viewVoucher(ErpKingdeeProperties properties, String erpFid) {
        validateProperties(properties);
        String normalizedFid = StrUtil.trim(erpFid);
        if (StrUtil.isBlank(normalizedFid)) {
            throw exception(KINGDEE_VOUCHER_REQUEST_INVALID, "erpFid is required");
        }

        Map<String, Object> viewPayload = new LinkedHashMap<>();
        viewPayload.put("Number", "");
        viewPayload.put("Id", normalizedFid);
        viewPayload.put("CreateOrgId", 0);

        String cookieHeader = login(properties);
        JsonNode response = postDynamicFormData(properties, cookieHeader, VIEW_SERVICE,
                JsonUtils.toJsonString(viewPayload), "GL_VOUCHER View response");
        JsonNode status = responseStatus(response, "GL_VOUCHER View");
        if (!status.path("IsSuccess").asBoolean(false)) {
            throw exception(KINGDEE_VOUCHER_REQUEST_REJECTED,
                    "GL_VOUCHER View failed: " + responseErrors(status));
        }
        JsonNode model = response.path("Result").path("Result");
        if (!model.isObject()) {
            throw exception(KINGDEE_VOUCHER_RESPONSE_INVALID,
                    "GL_VOUCHER View response missing Result.Result");
        }
        return ErpKingdeeVoucherViewResult.builder()
                .erpFid(normalizedFid)
                .model(model.deepCopy())
                .build();
    }

    @Override
    public JsonNode queryVouchers(ErpKingdeeProperties properties, Map<String, Object> queryPayload) {
        validateProperties(properties);
        String payloadJson = serializeQueryPayload(queryPayload);
        String cookieHeader = login(properties);
        JsonNode response = postJsonData(properties, cookieHeader, QUERY_SERVICE,
                payloadJson, "GL_VOUCHER ExecuteBillQuery response");
        return parseQueryRows(response);
    }

    @Override
    public JsonNode queryVoucherBusinessInfo(ErpKingdeeProperties properties) {
        validateProperties(properties);
        String cookieHeader = login(properties);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("FormId", FORM_ID);
        JsonNode response = postDynamicFormData(properties, cookieHeader, BUSINESS_INFO_SERVICE,
                JsonUtils.toJsonString(payload), "GL_VOUCHER QueryBusinessInfo response");
        JsonNode status = responseStatus(response, "GL_VOUCHER QueryBusinessInfo");
        if (!status.path("IsSuccess").asBoolean(false)) {
            throw exception(KINGDEE_VOUCHER_REQUEST_REJECTED,
                    "GL_VOUCHER QueryBusinessInfo failed: " + responseErrors(status));
        }
        return response.deepCopy();
    }

    private void validateProperties(ErpKingdeeProperties properties) {
        if (properties == null) {
            throw exception(KINGDEE_VOUCHER_REQUEST_INVALID, "Kingdee properties are required");
        }
        properties.validateBaseConfig();
    }

    private String serializeSavePayload(Map<String, Object> savePayload) {
        if (savePayload == null || savePayload.isEmpty()) {
            throw exception(KINGDEE_VOUCHER_REQUEST_INVALID, "Save payload is required");
        }
        Object model = savePayload.get("Model");
        if (!(model instanceof Map<?, ?> modelMap) || modelMap.isEmpty()) {
            throw exception(KINGDEE_VOUCHER_REQUEST_INVALID, "Save payload Model is required");
        }
        try {
            return JsonUtils.toJsonString(savePayload);
        } catch (RuntimeException ex) {
            throw exception(KINGDEE_VOUCHER_REQUEST_INVALID, "Save payload is not serializable");
        }
    }

    private String serializeQueryPayload(Map<String, Object> queryPayload) {
        if (queryPayload == null || queryPayload.isEmpty()) {
            throw exception(KINGDEE_VOUCHER_REQUEST_INVALID, "Query payload is required");
        }
        Object fieldKeys = queryPayload.get("FieldKeys");
        if (!(fieldKeys instanceof String fieldKeyText) || StrUtil.isBlank(fieldKeyText)) {
            throw exception(KINGDEE_VOUCHER_REQUEST_INVALID, "Query payload FieldKeys is required");
        }
        Map<String, Object> normalizedPayload = new LinkedHashMap<>(queryPayload);
        normalizedPayload.put("FormId", FORM_ID);
        try {
            return JsonUtils.toJsonString(normalizedPayload);
        } catch (RuntimeException ex) {
            throw exception(KINGDEE_VOUCHER_REQUEST_INVALID, "Query payload is not serializable");
        }
    }

    private String login(ErpKingdeeProperties properties) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("acctID", properties.getAcctId());
        form.put("username", properties.getUsername());
        form.put("password", properties.getPassword());
        form.put("lcid", String.valueOf(properties.getLcid()));

        ResponseEntity<String> response;
        try {
            response = restTemplate.postForEntity(
                    buildServiceUrl(properties.getBaseUrl(), AUTH_SERVICE),
                    new HttpEntity<>(toFormUrlEncodedBody(form), buildFormHeaders(null)),
                    String.class);
        } catch (ResourceAccessException ex) {
            throw exception(KINGDEE_VOUCHER_REQUEST_REJECTED,
                    "ValidateUser request failed before voucher operation: " + ex.getMessage());
        }
        JsonNode responseJson = parseJson(response.getBody(), "ValidateUser response");
        if (!isLoginSuccess(responseJson)) {
            throw exception(KINGDEE_VOUCHER_REQUEST_REJECTED, "ValidateUser rejected credentials");
        }
        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        if (cookies == null || cookies.isEmpty()) {
            throw exception(KINGDEE_VOUCHER_RESPONSE_INVALID,
                    "ValidateUser response missing Set-Cookie");
        }
        return cookies.stream()
                .map(cookie -> StrUtil.subBefore(cookie, ";", false))
                .collect(Collectors.joining("; "));
    }

    private ErpKingdeeVoucherSaveResult parseSaveResult(JsonNode response) {
        JsonNode status = responseStatus(response, "GL_VOUCHER Save");
        if (!status.path("IsSuccess").asBoolean(false)) {
            throw exception(KINGDEE_VOUCHER_REQUEST_REJECTED,
                    "GL_VOUCHER Save failed: " + responseErrors(status));
        }
        JsonNode successEntities = status.path("SuccessEntitys");
        if (!successEntities.isArray() || successEntities.isEmpty()) {
            throw exception(KINGDEE_VOUCHER_RESPONSE_INVALID,
                    "GL_VOUCHER Save response missing SuccessEntitys");
        }
        JsonNode successEntity = successEntities.get(0);
        String fid = optionalText(successEntity, "Id");
        String number = optionalText(successEntity, "Number");
        if (StrUtil.isBlank(fid) || StrUtil.isBlank(number)) {
            throw exception(KINGDEE_VOUCHER_RESPONSE_INVALID,
                    "GL_VOUCHER Save response missing Id or Number");
        }
        return ErpKingdeeVoucherSaveResult.builder()
                .erpFid(fid)
                .erpNumber(number)
                .saved(true)
                .build();
    }

    private JsonNode parseQueryRows(JsonNode response) {
        if (!response.isArray()) {
            JsonNode status = response.path("Result").path("ResponseStatus");
            if (status.isObject() && !status.path("IsSuccess").asBoolean(false)) {
                throw exception(KINGDEE_VOUCHER_REQUEST_REJECTED,
                        "GL_VOUCHER ExecuteBillQuery failed: " + responseErrors(status));
            }
            throw exception(KINGDEE_VOUCHER_RESPONSE_INVALID,
                    "GL_VOUCHER ExecuteBillQuery response is not an array");
        }
        JsonNode embeddedStatus = response.path(0).path(0).path("Result").path("ResponseStatus");
        if (embeddedStatus.isObject()) {
            if (!embeddedStatus.path("IsSuccess").asBoolean(false)) {
                throw exception(KINGDEE_VOUCHER_REQUEST_REJECTED,
                        "GL_VOUCHER ExecuteBillQuery failed: " + responseErrors(embeddedStatus));
            }
            throw exception(KINGDEE_VOUCHER_RESPONSE_INVALID,
                    "GL_VOUCHER ExecuteBillQuery returned a status envelope instead of rows");
        }
        return response.deepCopy();
    }

    private JsonNode postJsonData(ErpKingdeeProperties properties,
                                  String cookieHeader,
                                  String serviceName,
                                  String payloadJson,
                                  String label) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("data", payloadJson);
        ResponseEntity<String> response = restTemplate.postForEntity(
                buildServiceUrl(properties.getBaseUrl(), serviceName),
                new HttpEntity<>(body, buildFormHeaders(cookieHeader)),
                String.class);
        return parseJson(response.getBody(), label);
    }

    private JsonNode postDynamicFormData(ErpKingdeeProperties properties,
                                         String cookieHeader,
                                         String serviceName,
                                         String payloadJson,
                                         String label) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("formid", FORM_ID);
        body.add("data", payloadJson);
        ResponseEntity<String> response = restTemplate.postForEntity(
                buildServiceUrl(properties.getBaseUrl(), serviceName),
                new HttpEntity<>(body, buildFormHeaders(cookieHeader)),
                String.class);
        return parseJson(response.getBody(), label);
    }

    private JsonNode responseStatus(JsonNode response, String label) {
        JsonNode status = response.path("Result").path("ResponseStatus");
        if (!status.isObject()) {
            throw exception(KINGDEE_VOUCHER_RESPONSE_INVALID,
                    label + " missing ResponseStatus");
        }
        return status;
    }

    private String responseErrors(JsonNode status) {
        JsonNode errors = status.path("Errors");
        if (errors.isArray() && !errors.isEmpty()) {
            List<String> messages = new ArrayList<>();
            for (JsonNode error : errors) {
                String message = optionalText(error, "Message");
                if (StrUtil.isNotBlank(message)) {
                    messages.add(message);
                }
            }
            if (!messages.isEmpty()) {
                return String.join("; ", messages);
            }
        }
        return status.toString();
    }

    private JsonNode parseJson(String body, String label) {
        if (StrUtil.isBlank(body)) {
            throw exception(KINGDEE_VOUCHER_RESPONSE_INVALID, label + " is blank");
        }
        try {
            return JsonUtils.parseTree(body);
        } catch (RuntimeException ex) {
            throw exception(KINGDEE_VOUCHER_RESPONSE_INVALID, label + " is not valid JSON");
        }
    }

    private boolean isLoginSuccess(JsonNode responseJson) {
        return responseJson.path("LoginResultType").asInt() == 1
                || responseJson.path("IsSuccessByAPI").asBoolean(false);
    }

    private HttpHeaders buildFormHeaders(String cookieHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/x-www-form-urlencoded;charset=UTF-8"));
        if (StrUtil.isNotBlank(cookieHeader)) {
            headers.set(HttpHeaders.COOKIE, cookieHeader);
        }
        return headers;
    }

    private String buildServiceUrl(String baseUrl, String serviceName) {
        String normalizedBaseUrl = StrUtil.removeSuffix(baseUrl.trim(), "/");
        if (!StrUtil.endWithIgnoreCase(normalizedBaseUrl, "/K3Cloud")) {
            normalizedBaseUrl += "/K3Cloud";
        }
        return normalizedBaseUrl + "/" + serviceName;
    }

    private String toFormUrlEncodedBody(Map<String, String> form) {
        return form.entrySet().stream()
                .map(entry -> encodeFormItem(entry.getKey()) + "=" + encodeFormItem(entry.getValue()))
                .collect(Collectors.joining("&"));
    }

    private String encodeFormItem(String value) {
        return URLEncoder.encode(StrUtil.nullToEmpty(value), StandardCharsets.UTF_8);
    }

    private String optionalText(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        return value == null || value.isNull() ? "" : StrUtil.trim(value.asText());
    }

}
