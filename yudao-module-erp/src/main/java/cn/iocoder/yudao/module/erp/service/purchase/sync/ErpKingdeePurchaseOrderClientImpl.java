package cn.iocoder.yudao.module.erp.service.purchase.sync;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;

@Component
@RequiredArgsConstructor
public class ErpKingdeePurchaseOrderClientImpl implements ErpKingdeePurchaseOrderClient {

    private static final String AUTH_SERVICE =
            "Kingdee.BOS.WebApi.ServicesStub.AuthService.ValidateUser.common.kdsvc";
    private static final String QUERY_SERVICE =
            "Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.ExecuteBillQuery.common.kdsvc";
    private static final String FIELD_KEYS = String.join(",",
            "FID",
            "FBillNo",
            "FDate",
            "FDocumentStatus",
            "FPurchaseOrgId.FNumber",
            "FSupplierId.FNumber",
            "FSupplierId.FName",
            "FMaterialId.FNumber",
            "FMaterialId.FName",
            "FQty",
            "FPrice",
            "FEntryTaxRate",
            "FEntryNote");

    private static final int INDEX_FID = 0;
    private static final int INDEX_BILL_NO = 1;
    private static final int INDEX_BILL_DATE = 2;
    private static final int INDEX_DOCUMENT_STATUS = 3;
    private static final int INDEX_SUPPLIER_NUMBER = 5;
    private static final int INDEX_SUPPLIER_NAME = 6;
    private static final int INDEX_MATERIAL_NUMBER = 7;
    private static final int INDEX_MATERIAL_NAME = 8;
    private static final int INDEX_QTY = 9;
    private static final int INDEX_PRICE = 10;
    private static final int INDEX_TAX_RATE = 11;
    private static final int INDEX_LINE_REMARK = 12;
    private static final int FIELD_COUNT = 13;

    private final RestTemplate restTemplate;

    @Override
    public List<ErpKingdeePurchaseOrder> fetchPurchaseOrders(ErpKingdeeProperties properties) {
        properties.validatePurchaseOrderSyncConfig();
        String cookieHeader = login(properties);
        JsonNode queryResponse = executeBillQuery(properties, cookieHeader);
        if (!queryResponse.isArray()) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, "ExecuteBillQuery response is not an array");
        }
        return rowsToOrders(queryResponse);
    }

    private String login(ErpKingdeeProperties properties) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("acctID", properties.getAcctId());
        body.add("username", properties.getUsername());
        body.add("password", properties.getPassword());
        body.add("lcid", String.valueOf(properties.getLcid()));

        ResponseEntity<String> response = restTemplate.postForEntity(
                buildServiceUrl(properties.getBaseUrl(), AUTH_SERVICE),
                new HttpEntity<>(body, buildFormHeaders(null)),
                String.class);
        JsonNode responseJson = parseJson(response.getBody(), "ValidateUser response");
        if (!isLoginSuccess(responseJson)) {
            String message = firstNonBlank(responseJson.path("Message").asText(null),
                    responseJson.path("message").asText(null),
                    responseJson.toString());
            throw exception(KINGDEE_PURCHASE_ORDER_REQUEST_FAIL, message);
        }
        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        if (CollUtil.isEmpty(cookies)) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, "ValidateUser response missing Set-Cookie");
        }
        return CollUtil.join(CollUtil.map(cookies, cookie -> StrUtil.subBefore(cookie, ";", false), true), "; ");
    }

    private JsonNode executeBillQuery(ErpKingdeeProperties properties, String cookieHeader) {
        Map<String, Object> query = buildPurchaseOrderQuery(properties);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("data", JsonUtils.toJsonString(query));
        ResponseEntity<String> response = restTemplate.postForEntity(
                buildServiceUrl(properties.getBaseUrl(), QUERY_SERVICE),
                new HttpEntity<>(body, buildFormHeaders(cookieHeader)),
                String.class);
        JsonNode responseJson = parseJson(response.getBody(), "ExecuteBillQuery response");
        if (responseJson.isObject()) {
            JsonNode status = responseJson.path("Result").path("ResponseStatus");
            if (status.path("IsSuccess").asBoolean(true)) {
                throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, responseJson.toString());
            }
            JsonNode errors = status.path("Errors");
            throw exception(KINGDEE_PURCHASE_ORDER_REQUEST_FAIL,
                    errors.isMissingNode() || errors.isNull() ? status.toString() : errors.toString());
        }
        return responseJson;
    }

    private Map<String, Object> buildPurchaseOrderQuery(ErpKingdeeProperties properties) {
        ErpKingdeeProperties.PurchaseOrderProperties purchaseOrder = properties.getPurchaseOrder();
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(purchaseOrder.getQueryDays());
        LocalDate nextDay = today.plusDays(1);

        String filterString = "FPurchaseOrgId.FNumber = '" + purchaseOrder.getPurchaseOrgNumber() + "'"
                + " and ((FCreateDate >= '" + startDate + " 00:00:00' and FCreateDate < '" + nextDay + " 00:00:00')"
                + " or (FDate >= '" + startDate + "' and FDate < '" + nextDay + "'))";

        Map<String, Object> query = new LinkedHashMap<>();
        query.put("FormId", ErpKingdeePurchaseOrder.FORM_ID);
        query.put("FieldKeys", FIELD_KEYS);
        query.put("FilterString", filterString);
        query.put("OrderString", "FID DESC");
        query.put("StartRow", 0);
        query.put("Limit", purchaseOrder.getQueryLimit());
        return query;
    }

    private List<ErpKingdeePurchaseOrder> rowsToOrders(JsonNode rows) {
        Map<String, ErpKingdeePurchaseOrder> orderMap = new LinkedHashMap<>();
        for (JsonNode row : rows) {
            if (!row.isArray() || row.size() < FIELD_COUNT) {
                throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, "ExecuteBillQuery row field count mismatch");
            }
            String fid = requiredText(row, INDEX_FID, "FID");
            ErpKingdeePurchaseOrder order = orderMap.computeIfAbsent(fid, key -> buildOrder(row));
            order.getLines().add(buildLine(row));
        }
        return new ArrayList<>(orderMap.values());
    }

    private ErpKingdeePurchaseOrder buildOrder(JsonNode row) {
        ErpKingdeePurchaseOrder order = new ErpKingdeePurchaseOrder();
        order.setFid(requiredText(row, INDEX_FID, "FID"));
        order.setBillNo(requiredText(row, INDEX_BILL_NO, "FBillNo"));
        order.setBillDate(parseDateTime(requiredText(row, INDEX_BILL_DATE, "FDate"), "FDate"));
        order.setDocumentStatus(requiredText(row, INDEX_DOCUMENT_STATUS, "FDocumentStatus"));
        order.setSupplierNumber(requiredText(row, INDEX_SUPPLIER_NUMBER, "FSupplierId.FNumber"));
        order.setSupplierName(optionalText(row, INDEX_SUPPLIER_NAME));
        return order;
    }

    private ErpKingdeePurchaseOrder.Line buildLine(JsonNode row) {
        ErpKingdeePurchaseOrder.Line line = new ErpKingdeePurchaseOrder.Line();
        line.setMaterialNumber(requiredText(row, INDEX_MATERIAL_NUMBER, "FMaterialId.FNumber"));
        line.setMaterialName(optionalText(row, INDEX_MATERIAL_NAME));
        line.setQuantity(parseDecimal(requiredText(row, INDEX_QTY, "FQty"), "FQty"));
        line.setPrice(parseDecimal(requiredText(row, INDEX_PRICE, "FPrice"), "FPrice"));
        line.setTaxPercent(parseDecimal(requiredText(row, INDEX_TAX_RATE, "FEntryTaxRate"), "FEntryTaxRate"));
        line.setRemark(optionalText(row, INDEX_LINE_REMARK));
        return line;
    }

    private HttpHeaders buildFormHeaders(String cookieHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        if (StrUtil.isNotBlank(cookieHeader)) {
            headers.set(HttpHeaders.COOKIE, cookieHeader);
        }
        return headers;
    }

    private String buildServiceUrl(String baseUrl, String serviceName) {
        return StrUtil.removeSuffix(baseUrl.trim(), "/") + "/" + serviceName;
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

    private String requiredText(JsonNode row, int index, String fieldName) {
        String value = optionalText(row, index);
        if (StrUtil.isBlank(value)) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, fieldName + " is blank");
        }
        return value;
    }

    private String optionalText(JsonNode row, int index) {
        JsonNode value = row.get(index);
        if (value == null || value.isNull()) {
            return "";
        }
        return value.asText();
    }

    private BigDecimal parseDecimal(String text, String fieldName) {
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException ex) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, fieldName + " is not a decimal");
        }
    }

    private LocalDateTime parseDateTime(String text, String fieldName) {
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

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return "Kingdee K3Cloud request failed";
    }

}
