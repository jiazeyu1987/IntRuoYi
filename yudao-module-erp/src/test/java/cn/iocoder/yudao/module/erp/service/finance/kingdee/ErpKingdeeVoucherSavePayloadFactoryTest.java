package cn.iocoder.yudao.module.erp.service.finance.kingdee;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ErpKingdeeVoucherSavePayloadFactoryTest {

    @Test
    void build_usesOfficialGlVoucherSaveContract() {
        Map<String, Object> payload = ErpKingdeeVoucherSavePayloadFactory.build(validDraft());

        assertThat(payload)
                .containsEntry("IsDeleteEntry", true)
                .containsEntry("IsVerifyBaseDataField", false)
                .containsEntry("IsEntryBatchFill", true)
                .containsEntry("ValidateFlag", true)
                .containsEntry("NumberSearch", true)
                .containsEntry("IsAutoAdjustField", false)
                .containsEntry("IsControlPrecision", false)
                .containsEntry("ValidateRepeatJson", false);

        Map<String, Object> model = asMap(payload.get("Model"));
        assertThat(asMap(model.get("FAccountBookID"))).containsEntry("FNumber", "011");
        assertThat(model)
                .containsEntry("FID", 0)
                .containsEntry("FDate", "2026-01-23")
                .containsEntry("FBUSDATE", "2026-01-23")
                .containsEntry("FYEAR", 2026)
                .containsEntry("FPERIOD", 1)
                .containsEntry("FVOUCHERGROUPNO", "")
                .containsEntry("FDocumentStatus", "Z");
        assertThat(asMap(model.get("FVOUCHERGROUPID"))).containsEntry("FNumber", "PZZ8");

        List<Map<String, Object>> entries = asMapList(model.get("FEntity"));
        assertThat(entries).hasSize(2);
        assertThat(asMap(entries.get(0).get("FACCOUNTID"))).containsEntry("FNumber", "6601.07");
        assertThat(asMap(entries.get(0).get("FCURRENCYID"))).containsEntry("FNumber", "PRE001");
        assertThat(asMap(entries.get(0).get("FEXCHANGERATETYPE"))).containsEntry("FNumber", "HLTX01_SYS");
        assertThat(entries.get(0))
                .containsEntry("FEntryID", 0)
                .containsEntry("FEXCHANGERATE", new BigDecimal("1.000000"))
                .containsEntry("FAMOUNTFOR", new BigDecimal("1.00"))
                .containsEntry("FDEBIT", new BigDecimal("1.00"))
                .containsEntry("FCREDIT", BigDecimal.ZERO)
                .containsEntry("FDC", "1");

        Map<String, Object> detail = asMap(entries.get(0).get("FDetailID"));
        assertThat(detail).containsOnlyKeys(
                "FDETAILID__FF100002", "FDETAILID__FF100003",
                "FDETAILID__FF100004", "FDETAILID__FF100005",
                "FDETAILID__FF100008", "FDETAILID__FF100009",
                "FDETAILID__FF100010", "FDETAILID__FF100011",
                "FDETAILID__FF100012", "FDETAILID__FF100013",
                "FDETAILID__FF100016", "FDETAILID__FF100017",
                "FDETAILID__FFLEX10", "FDETAILID__FFLEX11",
                "FDETAILID__FFLEX12", "FDETAILID__FFLEX13",
                "FDETAILID__FFLEX4", "FDETAILID__FFLEX5",
                "FDETAILID__FFLEX6", "FDETAILID__FFLEX7",
                "FDETAILID__FFLEX8", "FDETAILID__FFLEX9");
        assertThat(asMap(detail.get("FDETAILID__FFLEX5")))
                .containsEntry("FNumber", "BM000330");
        assertThat(asMap(detail.get("FDETAILID__FFLEX9"))).containsEntry("FNumber", "");
        Map<String, Object> creditDetail = asMap(entries.get(1).get("FDetailID"));
        assertThat(entries.get(1)).containsEntry("FDC", "-1");
        assertThat(asMap(creditDetail.get("FDETAILID__FF100009")))
                .containsEntry("FNumber", "31050179420000002440");
    }

    @Test
    void buildWithTemplate_resetsTemplateIdentifiersAndUsesSaveEntityKey() {
        Map<String, Object> payload = ErpKingdeeVoucherSavePayloadFactory.build(
                validDraft(),
                templateModel());

        Map<String, Object> model = asMap(payload.get("Model"));
        assertThat(model)
                .containsEntry("FID", 0)
                .containsEntry("BillNo", "")
                .containsEntry("FDate", "2026-01-23")
                .containsEntry("FBUSDATE", "2026-01-23")
                .containsEntry("FYEAR", 2026)
                .containsEntry("FPERIOD", 1)
                .containsEntry("FVOUCHERGROUPNO", "")
                .containsEntry("FDocumentStatus", "Z");
        assertThat(asMap(model.get("FAccountBookID"))).containsEntry("FNumber", "011");
        assertThat(asMap(model.get("FVOUCHERGROUPID"))).containsEntry("FNumber", "PZZ8");
        assertThat(asMap(model.get("FSourceBillKey"))).containsEntry("FNumber", "template-source");
        assertThat(model)
                .doesNotContainKey("Id")
                .doesNotContainKey("AccountBookID")
                .doesNotContainKey("VOUCHERGROUPID")
                .doesNotContainKey("GL_VOUCHERENTRY");
        List<Map<String, Object>> entries = asMapList(model.get("FEntity"));
        assertThat(entries).hasSize(2);
        assertThat(entries.get(0))
                .containsEntry("FEntryID", 0)
                .containsEntry("FEXPLANATION", "FENBEITONG-MOCK-001")
                .containsEntry("FAMOUNTFOR", new BigDecimal("1.00"))
                .containsEntry("FDEBIT", new BigDecimal("1.00"))
                .containsEntry("FCREDIT", BigDecimal.ZERO)
                .containsEntry("FDC", "1")
                .containsEntry("FSETTLENO", "template-settle-no")
                .containsEntry("FBUSNO", "template-bus-no")
                .containsEntry("FEXPORTENTRYID", 9L);
        assertThat(asMap(entries.get(0).get("FACCOUNTID"))).containsEntry("FNumber", "6601.07");
        assertThat(asMap(entries.get(0).get("FCURRENCYID"))).containsEntry("FNumber", "PRE001");
        assertThat(asMap(entries.get(0).get("FEXCHANGERATETYPE"))).containsEntry("FNumber", "HLTX01_SYS");
        assertThat(entries.get(0))
                .doesNotContainKey("Id")
                .doesNotContainKey("DetailID")
                .doesNotContainKey("EXCHANGERATETYPE");
    }

    @Test
    void build_rejectsUnbalancedVoucher() {
        ErpKingdeeVoucherSavePayloadFactory.VoucherDraft draft = validDraft();
        List<ErpKingdeeVoucherSavePayloadFactory.VoucherLine> lines = List.of(
                draft.lines().get(0),
                new ErpKingdeeVoucherSavePayloadFactory.VoucherLine(
                        "FENBEITONG-MOCK-001",
                        "1002.01",
                        Map.of(),
                        "PRE001",
                        "HLTX01_SYS",
                        new BigDecimal("1.000000"),
                        new BigDecimal("0.99"),
                        BigDecimal.ZERO,
                        new BigDecimal("0.99")));

        assertThatThrownBy(() -> ErpKingdeeVoucherSavePayloadFactory.build(
                new ErpKingdeeVoucherSavePayloadFactory.VoucherDraft(
                        draft.accountBookNumber(), draft.date(), draft.year(), draft.period(),
                        draft.voucherGroupNumber(), draft.voucherGroupNo(),
                        draft.documentStatus(), lines)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("debit total")
                .hasMessageContaining("credit total");
    }

    @Test
    void build_rejectsLineWithBothDebitAndCredit() {
        ErpKingdeeVoucherSavePayloadFactory.VoucherLine invalidLine =
                new ErpKingdeeVoucherSavePayloadFactory.VoucherLine(
                        "FENBEITONG-MOCK-001",
                        "6601.07",
                        Map.of("FDETAILID__FFLEX4", "BM000330"),
                        "PRE001",
                        "HLTX01_SYS",
                        new BigDecimal("1.000000"),
                        new BigDecimal("1.00"),
                        new BigDecimal("1.00"),
                        new BigDecimal("1.00"));

        assertThatThrownBy(() -> ErpKingdeeVoucherSavePayloadFactory.build(
                new ErpKingdeeVoucherSavePayloadFactory.VoucherDraft(
                        "011", LocalDate.of(2026, 1, 23), 2026, 1,
                        "PZZ8", "", "Z", List.of(
                                invalidLine,
                                new ErpKingdeeVoucherSavePayloadFactory.VoucherLine(
                                        "FENBEITONG-MOCK-001",
                                        "1002.01",
                                        Map.of(),
                                        "PRE001",
                                        "HLTX01_SYS",
                                        new BigDecimal("1.000000"),
                                        new BigDecimal("1.00"),
                                        BigDecimal.ZERO,
                                        new BigDecimal("1.00"))))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exactly one of debit or credit");
    }

    private static ErpKingdeeVoucherSavePayloadFactory.VoucherDraft validDraft() {
        Map<String, String> debitDetails = new LinkedHashMap<>();
        debitDetails.put("FDETAILID__FFLEX5", "BM000330");
        Map<String, String> creditDetails = new LinkedHashMap<>();
        creditDetails.put("FDETAILID__FF100009", "31050179420000002440");
        return new ErpKingdeeVoucherSavePayloadFactory.VoucherDraft(
                "011",
                LocalDate.of(2026, 1, 23),
                2026,
                1,
                "PZZ8",
                "",
                "Z",
                List.of(
                        new ErpKingdeeVoucherSavePayloadFactory.VoucherLine(
                                "FENBEITONG-MOCK-001",
                                "6601.07",
                                debitDetails,
                                "PRE001",
                                "HLTX01_SYS",
                                new BigDecimal("1.000000"),
                                new BigDecimal("1.00"),
                                new BigDecimal("1.00"),
                                BigDecimal.ZERO),
                        new ErpKingdeeVoucherSavePayloadFactory.VoucherLine(
                                "FENBEITONG-MOCK-001",
                                "1002.01",
                                creditDetails,
                                "PRE001",
                                "HLTX01_SYS",
                                new BigDecimal("1.000000"),
                                new BigDecimal("1.00"),
                                BigDecimal.ZERO,
                                new BigDecimal("1.00"))));
    }

    private static com.fasterxml.jackson.databind.JsonNode templateModel() {
        return cn.iocoder.yudao.framework.common.util.json.JsonUtils.parseTree("""
                {"Id":779869,"BillNo":"627082","AccountBookID":{"Number":"011"},"Date":"2026-06-25",
                 "VOUCHERGROUPID":{"Number":"PZZ8"},"VOUCHERGROUPNO":"8",
                 "YEAR":2026,"PERIOD":6,"DocumentStatus":"A",
                 "FSourceBillKey":{"FNumber":"template-source"},"IMPORTVERSION":"template-import",
                 "GL_VOUCHERENTRY":[{"Id":1,"FEXPLANATION":"模板",
                 "FACCOUNTID":{"Number":"6601.07"},"DetailID":{"Flex5":{"Number":"BM000330"}},
                 "FCURRENCYID":{"Number":"PRE001"},"EXCHANGERATETYPE":{"Number":"HLTX01_SYS"},
                 "EXCHANGERATE":1,"AMOUNTFOR":1,"DEBIT":1,"FCREDIT":0,"DC":"1",
                 "SettleTypeID":{"Number":"JSFS04_SYS"},"FSETTLENO":"template-settle-no",
                 "BUSNO":"template-bus-no","EXPORTENTRYID":9}]}
                """);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> asMapList(Object value) {
        return (List<Map<String, Object>>) value;
    }

}
