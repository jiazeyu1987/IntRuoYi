package cn.iocoder.yudao.module.erp.service.finance.kingdee;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ErpKingdeeVoucherSavePayloadFactory {

    private static final List<String> DETAIL_FIELD_KEYS = List.of(
            "FDETAILID__FF100002",
            "FDETAILID__FF100003",
            "FDETAILID__FF100004",
            "FDETAILID__FF100005",
            "FDETAILID__FF100008",
            "FDETAILID__FF100009",
            "FDETAILID__FF100010",
            "FDETAILID__FF100011",
            "FDETAILID__FF100012",
            "FDETAILID__FF100013",
            "FDETAILID__FF100016",
            "FDETAILID__FF100017",
            "FDETAILID__FFLEX10",
            "FDETAILID__FFLEX11",
            "FDETAILID__FFLEX12",
            "FDETAILID__FFLEX13",
            "FDETAILID__FFLEX4",
            "FDETAILID__FFLEX5",
            "FDETAILID__FFLEX6",
            "FDETAILID__FFLEX7",
            "FDETAILID__FFLEX8",
            "FDETAILID__FFLEX9");
    private static final Set<String> DETAIL_FIELD_KEY_SET = Set.copyOf(DETAIL_FIELD_KEYS);

    private ErpKingdeeVoucherSavePayloadFactory() {
    }

    public static Map<String, Object> build(VoucherDraft draft) {
        return build(draft, null);
    }

    public static Map<String, Object> build(VoucherDraft draft, JsonNode templateModel) {
        validateDraft(draft);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("NeedUpDateFields", List.of());
        payload.put("NeedReturnFields", List.of());
        payload.put("IsDeleteEntry", true);
        payload.put("SubSystemId", "");
        payload.put("IsVerifyBaseDataField", false);
        payload.put("IsEntryBatchFill", true);
        payload.put("ValidateFlag", true);
        payload.put("NumberSearch", true);
        payload.put("IsAutoAdjustField", false);
        payload.put("InterationFlags", "");
        payload.put("IgnoreInterationFlag", "");
        payload.put("IsControlPrecision", false);
        payload.put("ValidateRepeatJson", false);
        if (templateModel != null && !templateModel.isObject()) {
            throw new IllegalArgumentException("voucher template model must be an object");
        }
        payload.put("Model", buildModel(draft, templateModel));
        return payload;
    }

    private static Map<String, Object> buildModel(VoucherDraft draft, JsonNode templateModel) {
        Map<String, Object> model = buildTemplateModel(templateModel);
        JsonNode templateEntry = firstTemplateEntry(templateModel);
        model.put("FID", 0);
        if (templateModel != null && templateModel.has("BillNo")) {
            model.put("BillNo", "");
        }
        model.put("FAccountBookID", numberReference(draft.accountBookNumber()));
        model.put("FDate", draft.date().toString());
        model.put("FBUSDATE", draft.date().toString());
        model.put("FYEAR", draft.year());
        model.put("FPERIOD", draft.period());
        model.put("FVOUCHERGROUPID", numberReference(draft.voucherGroupNumber()));
        model.put("FVOUCHERGROUPNO", draft.voucherGroupNo());
        model.put("FATTACHMENTS", 0);
        model.put("FISADJUSTVOUCHER", false);
        model.putIfAbsent("FSourceBillKey", numberReference(""));
        model.putIfAbsent("FIMPORTVERSION", "");
        model.put("FDocumentStatus", draft.documentStatus());
        model.put("FEntity", draft.lines().stream()
                .map(line -> buildLine(line, templateEntry))
                .toList());
        return model;
    }

    private static Map<String, Object> buildTemplateModel(JsonNode templateModel) {
        Map<String, Object> model = new LinkedHashMap<>();
        if (templateModel == null || templateModel.isMissingNode() || !templateModel.isObject()) {
            return model;
        }
        putReferenceIfPresent(model, "FSourceBillKey", templateModel.path("FSourceBillKey"));
        putValueIfPresent(model, "FIMPORTVERSION", templateModel.path("IMPORTVERSION"));
        return model;
    }

    private static JsonNode firstTemplateEntry(JsonNode templateModel) {
        if (templateModel == null || templateModel.isMissingNode() || !templateModel.isObject()) {
            return null;
        }
        JsonNode entries = templateModel.path("GL_VOUCHERENTRY");
        if (!entries.isArray() || entries.isEmpty() || !entries.get(0).isObject()) {
            return null;
        }
        return entries.get(0);
    }

    private static Map<String, Object> buildLine(VoucherLine line, JsonNode templateEntry) {
        Map<String, Object> entry = buildTemplateLine(templateEntry);
        entry.put("FEntryID", 0);
        entry.put("FEXPLANATION", line.explanation());
        entry.put("FACCOUNTID", numberReference(line.accountNumber()));
        entry.put("FDetailID", buildDetail(line.detailNumbers()));
        entry.put("FCURRENCYID", numberReference(line.currencyNumber()));
        entry.put("FEXCHANGERATETYPE", numberReference(line.exchangeRateTypeNumber()));
        entry.put("FEXCHANGERATE", line.exchangeRate());
        entry.put("FUnitId", numberReference(""));
        entry.put("FPrice", 0);
        entry.put("FQty", 0);
        entry.put("FAMOUNTFOR", line.amountFor());
        entry.put("FDEBIT", line.debit());
        entry.put("FCREDIT", line.credit());
        entry.put("FDC", line.debit().signum() > 0 ? "1" : "-1");
        entry.putIfAbsent("FUnitId", numberReference(""));
        entry.putIfAbsent("FPrice", 0);
        entry.putIfAbsent("FQty", 0);
        entry.putIfAbsent("FSettleTypeID", numberReference(""));
        entry.putIfAbsent("FSETTLENO", "");
        entry.putIfAbsent("FBUSNO", "");
        entry.putIfAbsent("FEXPORTENTRYID", 0);
        return entry;
    }

    private static Map<String, Object> buildTemplateLine(JsonNode templateEntry) {
        Map<String, Object> entry = new LinkedHashMap<>();
        if (templateEntry == null || templateEntry.isMissingNode() || !templateEntry.isObject()) {
            return entry;
        }
        putReferenceIfPresent(entry, "FSettleTypeID", templateEntry.path("SettleTypeID"));
        putReferenceIfPresent(entry, "FUnitId", templateEntry.path("UnitId"));
        putValueIfPresent(entry, "FPrice", templateEntry.path("Price"));
        putValueIfPresent(entry, "FQty", templateEntry.path("Qty"));
        putValueIfPresent(entry, "FSETTLENO", templateEntry.path("FSETTLENO"));
        putValueIfPresent(entry, "FBUSNO", templateEntry.path("BUSNO"));
        putValueIfPresent(entry, "FEXPORTENTRYID", templateEntry.path("EXPORTENTRYID"));
        return entry;
    }

    private static Map<String, Object> buildDetail(Map<String, String> detailNumbers) {
        Map<String, Object> detail = new LinkedHashMap<>();
        for (String fieldKey : DETAIL_FIELD_KEYS) {
            detail.put(fieldKey, numberReference(detailNumbers.getOrDefault(fieldKey, "")));
        }
        return detail;
    }

    private static Map<String, Object> numberReference(String number) {
        Map<String, Object> reference = new LinkedHashMap<>();
        reference.put("FNumber", number);
        return reference;
    }

    private static void putReferenceIfPresent(Map<String, Object> target,
                                              String targetKey,
                                              JsonNode source) {
        if (source == null || source.isMissingNode() || source.isNull()) {
            return;
        }
        String number = referenceNumber(source);
        if (number != null) {
            target.put(targetKey, numberReference(number));
        }
    }

    private static void putValueIfPresent(Map<String, Object> target,
                                          String targetKey,
                                          JsonNode source) {
        if (source == null || source.isMissingNode() || source.isNull()) {
            return;
        }
        target.put(targetKey, jsonValue(source));
    }

    private static String referenceNumber(JsonNode source) {
        String fNumber = textValue(source.path("FNumber"));
        if (fNumber != null) {
            return fNumber;
        }
        return textValue(source.path("Number"));
    }

    private static String textValue(JsonNode source) {
        if (source == null || source.isMissingNode() || source.isNull()) {
            return null;
        }
        return source.asText();
    }

    private static Object jsonValue(JsonNode source) {
        if (source.isTextual()) {
            return source.asText();
        }
        if (source.isBoolean()) {
            return source.asBoolean();
        }
        if (source.isIntegralNumber()) {
            return source.canConvertToInt() ? source.asInt() : source.asLong();
        }
        if (source.isNumber()) {
            return source.decimalValue();
        }
        if (source.isArray()) {
            List<Object> values = new ArrayList<>();
            source.forEach(item -> values.add(jsonValue(item)));
            return values;
        }
        if (source.isObject()) {
            Map<String, Object> values = new LinkedHashMap<>();
            source.fields().forEachRemaining(entry ->
                    values.put(entry.getKey(), jsonValue(entry.getValue())));
            return values;
        }
        return source.asText();
    }

    private static void validateDraft(VoucherDraft draft) {
        if (draft == null) {
            throw new IllegalArgumentException("voucher draft is required");
        }
        requireText(draft.accountBookNumber(), "account book number");
        if (draft.date() == null) {
            throw new IllegalArgumentException("voucher date is required");
        }
        if (draft.year() <= 0) {
            throw new IllegalArgumentException("voucher year must be positive");
        }
        if (draft.period() <= 0) {
            throw new IllegalArgumentException("voucher period must be positive");
        }
        requireText(draft.voucherGroupNumber(), "voucher group number");
        if (!"Z".equals(draft.documentStatus())) {
            throw new IllegalArgumentException("document status must be Z for a saved draft voucher");
        }
        if (draft.lines() == null || draft.lines().size() < 2) {
            throw new IllegalArgumentException("voucher requires at least two lines");
        }

        BigDecimal debitTotal = BigDecimal.ZERO;
        BigDecimal creditTotal = BigDecimal.ZERO;
        for (int index = 0; index < draft.lines().size(); index++) {
            VoucherLine line = draft.lines().get(index);
            validateLine(line, index);
            debitTotal = debitTotal.add(line.debit());
            creditTotal = creditTotal.add(line.credit());
        }
        if (debitTotal.signum() <= 0 || debitTotal.compareTo(creditTotal) != 0) {
            throw new IllegalArgumentException(
                    "debit total " + debitTotal.toPlainString()
                            + " must equal credit total " + creditTotal.toPlainString());
        }
    }

    private static void validateLine(VoucherLine line, int index) {
        if (line == null) {
            throw new IllegalArgumentException("voucher line " + index + " is required");
        }
        requireText(line.explanation(), "voucher line explanation");
        requireText(line.accountNumber(), "voucher line account number");
        requireText(line.currencyNumber(), "voucher line currency number");
        requireText(line.exchangeRateTypeNumber(), "voucher line exchange rate type number");
        requirePositive(line.exchangeRate(), "voucher line exchange rate");
        requirePositive(line.amountFor(), "voucher line foreign amount");
        requireNonNegative(line.debit(), "voucher line debit");
        requireNonNegative(line.credit(), "voucher line credit");

        boolean hasDebit = line.debit().signum() > 0;
        boolean hasCredit = line.credit().signum() > 0;
        if (hasDebit == hasCredit) {
            throw new IllegalArgumentException(
                    "voucher line must set exactly one of debit or credit");
        }
        if (line.detailNumbers() == null) {
            throw new IllegalArgumentException("voucher line detail numbers are required");
        }
        for (Map.Entry<String, String> detail : line.detailNumbers().entrySet()) {
            if (!DETAIL_FIELD_KEY_SET.contains(detail.getKey())) {
                throw new IllegalArgumentException(
                        "unsupported voucher detail field: " + detail.getKey());
            }
            requireText(detail.getValue(), "voucher detail number");
        }
    }

    private static void requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required");
        }
    }

    private static void requirePositive(BigDecimal value, String label) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException(label + " must be positive");
        }
    }

    private static void requireNonNegative(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(label + " must be non-negative");
        }
    }

    public record VoucherDraft(
            String accountBookNumber,
            LocalDate date,
            int year,
            int period,
            String voucherGroupNumber,
            String voucherGroupNo,
            String documentStatus,
            List<VoucherLine> lines) {
    }

    public record VoucherLine(
            String explanation,
            String accountNumber,
            Map<String, String> detailNumbers,
            String currencyNumber,
            String exchangeRateTypeNumber,
            BigDecimal exchangeRate,
            BigDecimal amountFor,
            BigDecimal debit,
            BigDecimal credit) {
    }

}
