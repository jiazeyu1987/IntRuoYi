package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class FenbeitongFixedJsonParser {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public FenbeitongReimbursementDocument parseReimbursementDetail(String rawJson) {
        JsonNode root = parseRoot(rawJson);
        String code = requiredText(root, "code", "code");
        if (!"0".equals(code)) {
            throw new FenbeitongFixedJsonException("Fenbeitong response failed: code=" + code
                    + ", msg=" + optionalText(root, "msg"));
        }

        JsonNode data = requiredObject(root, "data", "data");
        BigDecimal totalAmount = requiredPositiveDecimal(data, "total_amount", "data.total_amount");
        List<FenbeitongExpense> expenses = parseExpenses(data);
        BigDecimal expenseTotal = expenses.stream()
                .map(FenbeitongExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        requireEqual("expense total", totalAmount, expenseTotal);

        Integer expenseNumber = optionalInteger(data, "expense_number", "data.expense_number");
        if (expenseNumber != null && expenseNumber != expenses.size()) {
            throw new FenbeitongFixedJsonException("data.expense_number mismatch: expected "
                    + expenseNumber + " but was " + expenses.size());
        }

        return FenbeitongReimbursementDocument.builder()
                .formType(optionalInteger(data, "type", "data.type"))
                .reimbursementId(requiredText(data, "reimb_id", "data.reimb_id"))
                .reimbursementCode(requiredText(data, "reimb_code", "data.reimb_code"))
                .thirdReimbursementId(optionalText(data, "reimb_third_id"))
                .user(parsePerson(data))
                .currencyCode(requiredText(data, "currency_code", "data.currency_code"))
                .totalAmount(totalAmount)
                .paymentAmount(optionalNonNegativeDecimal(data, "payment_amount", "data.payment_amount"))
                .expenseNumber(expenseNumber)
                .reason(requiredText(data, "apply_reason", "data.apply_reason"))
                .remark(optionalText(data, "apply_remark"))
                .createTime(requiredDateTime(data, "create_time", "data.create_time"))
                .expenses(List.copyOf(expenses))
                .build();
    }

    private JsonNode parseRoot(String rawJson) {
        if (StrUtil.isBlank(rawJson)) {
            throw new FenbeitongFixedJsonException("Fenbeitong fixed JSON is blank");
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(rawJson);
            if (root == null || !root.isObject()) {
                throw new FenbeitongFixedJsonException("Fenbeitong fixed JSON root must be an object");
            }
            return root;
        } catch (FenbeitongFixedJsonException ex) {
            throw ex;
        } catch (JsonProcessingException ex) {
            throw new FenbeitongFixedJsonException("Fenbeitong fixed JSON is invalid JSON", ex);
        }
    }

    private FenbeitongPerson parsePerson(JsonNode data) {
        JsonNode user = requiredObject(data, "user", "data.user");
        return FenbeitongPerson.builder()
                .id(requiredText(user, "id", "data.user.id"))
                .name(requiredText(user, "name", "data.user.name"))
                .code(requiredText(user, "code", "data.user.code"))
                .thirdId(optionalText(user, "third_id"))
                .departmentId(requiredText(user, "department_id", "data.user.department_id"))
                .departmentName(requiredText(user, "department_name", "data.user.department_name"))
                .departmentCode(requiredText(user, "department_code", "data.user.department_code"))
                .thirdDepartmentId(optionalText(user, "third_dept_id"))
                .build();
    }

    private List<FenbeitongExpense> parseExpenses(JsonNode data) {
        JsonNode expenseNodes = data.get("expenses");
        if (expenseNodes == null || !expenseNodes.isArray()) {
            throw new FenbeitongFixedJsonException("data.expenses must be an array");
        }
        if (expenseNodes.isEmpty()) {
            throw new FenbeitongFixedJsonException("data.expenses must not be empty");
        }
        List<FenbeitongExpense> expenses = new ArrayList<>(expenseNodes.size());
        for (int index = 0; index < expenseNodes.size(); index++) {
            expenses.add(parseExpense(expenseNodes.get(index), index));
        }
        return expenses;
    }

    private FenbeitongExpense parseExpense(JsonNode expenseNode, int index) {
        String path = "data.expenses[" + index + "]";
        if (!expenseNode.isObject()) {
            throw new FenbeitongFixedJsonException(path + " must be an object");
        }
        String expenseId = requiredText(expenseNode, "id", path + ".id");
        BigDecimal amount = requiredPositiveDecimal(expenseNode, "total_amount", path + ".total_amount");
        JsonNode category = requiredObject(expenseNode, "cost_category", path + ".cost_category");
        List<FenbeitongCostAttribution> attributions =
                parseCostAttributions(expenseNode, path, expenseId, amount);

        return FenbeitongExpense.builder()
                .id(expenseId)
                .paymentType(requiredInteger(expenseNode, "type", path + ".type"))
                .categoryId(requiredText(category, "id", path + ".cost_category.id"))
                .categoryCode(requiredText(category, "code", path + ".cost_category.code"))
                .categoryName(requiredText(category, "name", path + ".cost_category.name"))
                .amount(amount)
                .reason(requiredText(expenseNode, "reason", path + ".reason"))
                .costAttributions(List.copyOf(attributions))
                .invoices(List.copyOf(parseInvoices(expenseNode, path)))
                .build();
    }

    private List<FenbeitongCostAttribution> parseCostAttributions(JsonNode expenseNode, String path,
                                                                  String expenseId, BigDecimal expenseAmount) {
        JsonNode groups = expenseNode.get("cost_attributions");
        if (groups == null || groups.isNull()) {
            return List.of();
        }
        if (!groups.isArray()) {
            throw new FenbeitongFixedJsonException(path + ".cost_attributions must be an array");
        }

        List<FenbeitongCostAttribution> attributions = new ArrayList<>();
        for (int groupIndex = 0; groupIndex < groups.size(); groupIndex++) {
            JsonNode group = groups.get(groupIndex);
            String groupPath = path + ".cost_attributions[" + groupIndex + "]";
            Integer type = requiredInteger(group, "type", groupPath + ".type");
            JsonNode details = group.get("details");
            if (details == null || !details.isArray() || details.isEmpty()) {
                throw new FenbeitongFixedJsonException(groupPath + ".details must not be empty");
            }
            for (int detailIndex = 0; detailIndex < details.size(); detailIndex++) {
                JsonNode detail = details.get(detailIndex);
                String detailPath = groupPath + ".details[" + detailIndex + "]";
                attributions.add(FenbeitongCostAttribution.builder()
                        .type(type)
                        .id(requiredText(detail, "id", detailPath + ".id"))
                        .name(requiredText(detail, "name", detailPath + ".name"))
                        .code(requiredText(detail, "code", detailPath + ".code"))
                        .thirdId(optionalText(detail, "third_id"))
                        .amount(requiredPositiveDecimal(detail, "amount", detailPath + ".amount"))
                        .build());
            }
        }
        if (!attributions.isEmpty()) {
            BigDecimal attributionTotal = attributions.stream()
                    .map(FenbeitongCostAttribution::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (expenseAmount.compareTo(attributionTotal) != 0) {
                throw new FenbeitongFixedJsonException("expense " + expenseId
                        + " attribution total mismatch: expected "
                        + expenseAmount.toPlainString() + " but was " + attributionTotal.toPlainString());
            }
        }
        return attributions;
    }

    private List<FenbeitongInvoice> parseInvoices(JsonNode expenseNode, String path) {
        JsonNode invoices = expenseNode.get("invoices");
        if (invoices == null || invoices.isNull()) {
            return List.of();
        }
        if (!invoices.isArray()) {
            throw new FenbeitongFixedJsonException(path + ".invoices must be an array");
        }
        List<FenbeitongInvoice> result = new ArrayList<>(invoices.size());
        for (int index = 0; index < invoices.size(); index++) {
            JsonNode invoice = invoices.get(index);
            String invoicePath = path + ".invoices[" + index + "]";
            result.add(FenbeitongInvoice.builder()
                    .id(requiredText(invoice, "id", invoicePath + ".id"))
                    .totalAmount(optionalNonNegativeDecimal(invoice, "total_amount",
                            invoicePath + ".total_amount"))
                    .taxAmount(optionalNonNegativeDecimal(invoice, "tax_amount",
                            invoicePath + ".tax_amount"))
                    .deductibleTaxAmount(optionalNonNegativeDecimal(invoice, "deductible_tax_amount",
                            invoicePath + ".deductible_tax_amount"))
                    .build());
        }
        return result;
    }

    private JsonNode requiredObject(JsonNode parent, String fieldName, String path) {
        JsonNode value = parent.get(fieldName);
        if (value == null || !value.isObject()) {
            throw new FenbeitongFixedJsonException(path + " must be an object");
        }
        return value;
    }

    private String requiredText(JsonNode parent, String fieldName, String path) {
        String value = optionalText(parent, fieldName);
        if (StrUtil.isBlank(value)) {
            throw new FenbeitongFixedJsonException(path + " is required");
        }
        return value;
    }

    private String optionalText(JsonNode parent, String fieldName) {
        JsonNode value = parent.get(fieldName);
        return value == null || value.isNull() ? null : StrUtil.trim(value.asText());
    }

    private Integer requiredInteger(JsonNode parent, String fieldName, String path) {
        Integer value = optionalInteger(parent, fieldName, path);
        if (value == null) {
            throw new FenbeitongFixedJsonException(path + " is required");
        }
        return value;
    }

    private Integer optionalInteger(JsonNode parent, String fieldName, String path) {
        JsonNode value = parent.get(fieldName);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new FenbeitongFixedJsonException(path + " must be an integer");
        }
        return value.intValue();
    }

    private BigDecimal requiredPositiveDecimal(JsonNode parent, String fieldName, String path) {
        BigDecimal value = requiredDecimal(parent, fieldName, path);
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new FenbeitongFixedJsonException(path + " must be positive");
        }
        return value;
    }

    private BigDecimal requiredDecimal(JsonNode parent, String fieldName, String path) {
        BigDecimal value = optionalDecimal(parent, fieldName, path);
        if (value == null) {
            throw new FenbeitongFixedJsonException(path + " is required");
        }
        return value;
    }

    private BigDecimal optionalNonNegativeDecimal(JsonNode parent, String fieldName, String path) {
        BigDecimal value = optionalDecimal(parent, fieldName, path);
        if (value != null && value.compareTo(BigDecimal.ZERO) < 0) {
            throw new FenbeitongFixedJsonException(path + " must not be negative");
        }
        return value;
    }

    private BigDecimal optionalDecimal(JsonNode parent, String fieldName, String path) {
        JsonNode value = parent.get(fieldName);
        if (value == null || value.isNull() || StrUtil.isBlank(value.asText())) {
            return null;
        }
        try {
            return new BigDecimal(value.asText().trim());
        } catch (NumberFormatException ex) {
            throw new FenbeitongFixedJsonException(path + " must be a decimal", ex);
        }
    }

    private LocalDateTime requiredDateTime(JsonNode parent, String fieldName, String path) {
        String value = requiredText(parent, fieldName, path);
        try {
            return LocalDateTime.parse(value, DATE_TIME_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new FenbeitongFixedJsonException(path
                    + " must use yyyy-MM-dd HH:mm:ss", ex);
        }
    }

    private void requireEqual(String label, BigDecimal expected, BigDecimal actual) {
        if (expected.compareTo(actual) != 0) {
            throw new FenbeitongFixedJsonException(label + " mismatch: expected "
                    + expected.toPlainString() + " but was " + actual.toPlainString());
        }
    }

}
