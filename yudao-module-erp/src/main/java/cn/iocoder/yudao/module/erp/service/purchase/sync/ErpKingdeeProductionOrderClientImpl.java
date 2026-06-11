package cn.iocoder.yudao.module.erp.service.purchase.sync;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_PURCHASE_ORDER_REQUEST_FAIL;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID;

@Component
@RequiredArgsConstructor
public class ErpKingdeeProductionOrderClientImpl implements ErpKingdeeProductionOrderClient {

    private static final String AUTH_SERVICE =
            "Kingdee.BOS.WebApi.ServicesStub.AuthService.ValidateUser.common.kdsvc";
    private static final String QUERY_SERVICE =
            "Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.ExecuteBillQuery.common.kdsvc";
    private static final String FIELD_KEYS = String.join(",",
            "FID",
            "FBillNo",
            "FDocumentStatus",
            "FDate",
            "FMaterialId.FNumber",
            "FMaterialId.FName",
            "FMaterialId.FSpecification",
            "FQty",
            "FPlanStartDate",
            "FPlanFinishDate",
            "FSrcBillNo",
            "FStatus",
            "FUnitId.FNumber",
            "FUnitId.FName");
    private static final String KINGDEE_FINISHED_STATUS = "5";
    private static final int PAGE_LIMIT = 1000;

    private final RestTemplate restTemplate;

    @Override
    public List<ErpKingdeeProductionOrder> fetchProductionOrders(ErpKingdeeProperties properties) {
        return fetchProductionOrders(properties, null, null, false);
    }

    @Override
    public List<ErpKingdeeProductionOrder> fetchUnfinishedProductionOrders(ErpKingdeeProperties properties,
                                                                           LocalDate fromDate,
                                                                           LocalDate toDate) {
        if (fromDate == null || toDate == null || fromDate.isAfter(toDate)) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, "PRD_MO sync date range is invalid");
        }
        return fetchProductionOrders(properties, fromDate, toDate, true);
    }

    private List<ErpKingdeeProductionOrder> fetchProductionOrders(ErpKingdeeProperties properties,
                                                                  LocalDate fromDate,
                                                                  LocalDate toDate,
                                                                  boolean unfinishedOnly) {
        properties.validateProductionOrderSyncConfig();
        String cookieHeader = login(properties);
        int startRow = 0;
        int remaining = properties.getProductionOrder().getQueryLimit();
        List<ErpKingdeeProductionOrder> orders = new ArrayList<>();
        while (remaining > 0) {
            int pageLimit = Math.min(PAGE_LIMIT, remaining);
            JsonNode rows = executeBillQuery(properties, cookieHeader, startRow, pageLimit,
                    fromDate, toDate, unfinishedOnly);
            if (!rows.isArray()) {
                throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, "PRD_MO response is not an array");
            }
            if (rows.isEmpty()) {
                break;
            }
            for (JsonNode row : rows) {
                orders.add(buildOrder(row));
            }
            if (rows.size() < PAGE_LIMIT) {
                break;
            }
            startRow += PAGE_LIMIT;
            remaining -= rows.size();
        }
        return orders;
    }

    private String login(ErpKingdeeProperties properties) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("acctID", properties.getAcctId());
        form.put("username", properties.getUsername());
        form.put("password", properties.getPassword());
        form.put("lcid", String.valueOf(properties.getLcid()));
        ResponseEntity<String> response = restTemplate.postForEntity(
                buildServiceUrl(properties.getBaseUrl(), AUTH_SERVICE),
                new HttpEntity<>(toFormUrlEncodedBody(form), buildFormHeaders(null)),
                String.class);
        JsonNode responseJson = parseJson(response.getBody(), "ValidateUser response");
        if (!isLoginSuccess(responseJson)) {
            throw exception(KINGDEE_PURCHASE_ORDER_REQUEST_FAIL, responseJson.toString());
        }
        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        if (cookies == null || cookies.isEmpty()) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, "ValidateUser response missing Set-Cookie");
        }
        return cookies.stream()
                .map(cookie -> StrUtil.subBefore(cookie, ";", false))
                .collect(Collectors.joining("; "));
    }

    private JsonNode executeBillQuery(ErpKingdeeProperties properties,
                                      String cookieHeader,
                                      int startRow,
                                      int limit,
                                      LocalDate fromDate,
                                      LocalDate toDate,
                                      boolean unfinishedOnly) {
        String filterString = buildFilterString(fromDate, toDate, unfinishedOnly);
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("FormId", ErpKingdeeProductionOrder.FORM_ID);
        query.put("FieldKeys", FIELD_KEYS);
        query.put("FilterString", filterString);
        query.put("OrderString", "FID DESC");
        query.put("StartRow", startRow);
        query.put("Limit", limit);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("data", JsonUtils.toJsonString(query));
        ResponseEntity<String> response = restTemplate.postForEntity(
                buildServiceUrl(properties.getBaseUrl(), QUERY_SERVICE),
                new HttpEntity<>(body, buildFormHeaders(cookieHeader)),
                String.class);
        JsonNode responseJson = parseJson(response.getBody(), "PRD_MO ExecuteBillQuery response");
        if (responseJson.isObject()) {
            throw exception(KINGDEE_PURCHASE_ORDER_REQUEST_FAIL, responseJson.toString());
        }
        return responseJson;
    }

    private String buildFilterString(LocalDate fromDate, LocalDate toDate, boolean unfinishedOnly) {
        List<String> filters = new ArrayList<>();
        filters.add("(FBillNo <> '')");
        filters.add("(FMaterialId.FNumber <> '')");
        filters.add("(FDocumentStatus <> 'Z')");
        if (fromDate != null) {
            filters.add("(FDate >= '" + fromDate + "')");
        }
        if (toDate != null) {
            filters.add("(FDate <= '" + toDate + "')");
        }
        if (unfinishedOnly) {
            filters.add("(FStatus <> '" + KINGDEE_FINISHED_STATUS + "')");
        }
        return String.join(" and ", filters);
    }

    private ErpKingdeeProductionOrder buildOrder(JsonNode row) {
        if (!row.isArray() || row.size() < 14) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, "PRD_MO row field count mismatch");
        }
        ErpKingdeeProductionOrder order = new ErpKingdeeProductionOrder();
        order.setFid(requiredText(row, 0, "FID"));
        order.setBillNo(requiredText(row, 1, "FBillNo"));
        order.setDocumentStatus(requiredText(row, 2, "FDocumentStatus"));
        order.setBillDate(parseDateTime(requiredText(row, 3, "FDate"), "FDate"));
        order.setMaterialNumber(requiredText(row, 4, "FMaterialId.FNumber"));
        order.setMaterialName(requiredText(row, 5, "FMaterialId.FName"));
        order.setMaterialSpecification(optionalText(row, 6));
        order.setQuantity(parseDecimal(requiredText(row, 7, "FQty"), "FQty"));
        order.setPlannedStartDate(parseDateTime(optionalText(row, 8), "FPlanStartDate"));
        order.setPlannedEndDate(parseDateTime(optionalText(row, 9), "FPlanFinishDate"));
        order.setSourceBillNo(optionalText(row, 10));
        order.setStatus(requiredText(row, 11, "FStatus"));
        order.setUnitCode(optionalText(row, 12));
        order.setUnitName(optionalText(row, 13));
        return order;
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

    private JsonNode parseJson(String body, String label) {
        try {
            return JsonUtils.parseTree(body);
        } catch (RuntimeException ex) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, label + " is not valid JSON");
        }
    }

    private boolean isLoginSuccess(JsonNode responseJson) {
        return responseJson.path("LoginResultType").asInt() == 1
                || responseJson.path("IsSuccessByAPI").asBoolean(false);
    }

    private String toFormUrlEncodedBody(Map<String, String> form) {
        return form.entrySet().stream()
                .map(entry -> encodeFormItem(entry.getKey()) + "=" + encodeFormItem(entry.getValue()))
                .collect(Collectors.joining("&"));
    }

    private String encodeFormItem(String value) {
        return URLEncoder.encode(StrUtil.nullToEmpty(value), StandardCharsets.UTF_8);
    }

    private String requiredText(JsonNode row, int index, String fieldName) {
        String value = optionalText(row, index);
        if (StrUtil.isBlank(value)) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, fieldName + " is blank");
        }
        return value;
    }

    private String optionalText(JsonNode row, int index) {
        JsonNode value = row.get(index);
        return value == null || value.isNull() ? "" : value.asText();
    }

    private BigDecimal parseDecimal(String text, String fieldName) {
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException ex) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, fieldName + " is not a decimal");
        }
    }

    private LocalDateTime parseDateTime(String text, String fieldName) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        try {
            if (text.length() == 10) {
                return LocalDate.parse(text).atStartOfDay();
            }
            if (text.contains("T")) {
                return LocalDateTime.parse(text);
            }
            return LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (RuntimeException ex) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, fieldName + " is not a datetime");
        }
    }

}
