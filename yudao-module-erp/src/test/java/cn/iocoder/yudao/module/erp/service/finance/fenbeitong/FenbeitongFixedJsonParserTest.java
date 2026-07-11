package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FenbeitongFixedJsonParserTest {

    private final FenbeitongFixedJsonParser parser = new FenbeitongFixedJsonParser();

    @Test
    void parseReimbursementDetail_normalizesValidContractJson() {
        FenbeitongReimbursementDocument document = parser.parseReimbursementDetail(readFixture());

        assertThat(document.getReimbursementId()).isEqualTo("REIMB-20260710-001");
        assertThat(document.getReimbursementCode()).isEqualTo("BX20260710001");
        assertThat(document.getThirdReimbursementId()).isEqualTo("THIRD-BX-001");
        assertThat(document.getCurrencyCode()).isEqualTo("CNY");
        assertThat(document.getTotalAmount()).isEqualByComparingTo("228.00");
        assertThat(document.getReason()).isEqualTo("6月差旅与办公费用报销");
        assertThat(document.getUser().getCode()).isEqualTo("PL0189");
        assertThat(document.getUser().getDepartmentCode()).isEqualTo("BM000330");
        assertThat(document.getExpenses()).hasSize(2);

        FenbeitongExpense firstExpense = document.getExpenses().get(0);
        assertThat(firstExpense.getId()).isEqualTo("EXP-001");
        assertThat(firstExpense.getCategoryCode()).isEqualTo("TRAVEL");
        assertThat(firstExpense.getCategoryName()).isEqualTo("差旅费");
        assertThat(firstExpense.getAmount()).isEqualByComparingTo("108.00");
        assertThat(firstExpense.getCostAttributions()).singleElement()
                .satisfies(attribution -> {
                    assertThat(attribution.getType()).isEqualTo(1);
                    assertThat(attribution.getCode()).isEqualTo("BM000330");
                    assertThat(attribution.getAmount()).isEqualByComparingTo("108.00");
                });
        assertThat(firstExpense.getInvoices()).singleElement()
                .satisfies(invoice -> {
                    assertThat(invoice.getId()).isEqualTo("INV-001");
                    assertThat(invoice.getTaxAmount()).isEqualByComparingTo("6.11");
                    assertThat(invoice.getDeductibleTaxAmount()).isEqualByComparingTo("6.11");
                });
    }

    @Test
    void parseReimbursementDetail_rejectsMalformedJson() {
        assertThatThrownBy(() -> parser.parseReimbursementDetail("{"))
                .isInstanceOf(FenbeitongFixedJsonException.class)
                .hasMessageContaining("invalid JSON");
    }

    @Test
    void parseReimbursementDetail_rejectsFenbeitongFailureResponse() {
        assertThatThrownBy(() -> parser.parseReimbursementDetail("""
                {"code":"-9999","msg":"access denied","request_id":"request-failed"}
                """))
                .isInstanceOf(FenbeitongFixedJsonException.class)
                .hasMessageContaining("code=-9999")
                .hasMessageContaining("access denied");
    }

    @Test
    void parseReimbursementDetail_rejectsMissingRequiredField() {
        String json = mutateFixture(root -> root.withObject("/data").remove("reimb_id"));

        assertThatThrownBy(() -> parser.parseReimbursementDetail(json))
                .isInstanceOf(FenbeitongFixedJsonException.class)
                .hasMessageContaining("data.reimb_id");
    }

    @Test
    void parseReimbursementDetail_rejectsNonPositiveAmount() {
        String json = mutateFixture(root -> root.withObject("/data").put("total_amount", "0"));

        assertThatThrownBy(() -> parser.parseReimbursementDetail(json))
                .isInstanceOf(FenbeitongFixedJsonException.class)
                .hasMessageContaining("data.total_amount")
                .hasMessageContaining("positive");
    }

    @Test
    void parseReimbursementDetail_rejectsNegativePaymentAmount() {
        String json = mutateFixture(root -> root.withObject("/data").put("payment_amount", "-0.01"));

        assertThatThrownBy(() -> parser.parseReimbursementDetail(json))
                .isInstanceOf(FenbeitongFixedJsonException.class)
                .hasMessageContaining("data.payment_amount")
                .hasMessageContaining("negative");
    }

    @Test
    void parseReimbursementDetail_rejectsFractionalExpenseNumber() {
        String json = mutateFixture(root -> root.withObject("/data").put("expense_number", 2.5));

        assertThatThrownBy(() -> parser.parseReimbursementDetail(json))
                .isInstanceOf(FenbeitongFixedJsonException.class)
                .hasMessageContaining("data.expense_number")
                .hasMessageContaining("integer");
    }

    @Test
    void parseReimbursementDetail_rejectsEmptyExpenses() {
        String json = mutateFixture(root -> root.withObject("/data").putArray("expenses"));

        assertThatThrownBy(() -> parser.parseReimbursementDetail(json))
                .isInstanceOf(FenbeitongFixedJsonException.class)
                .hasMessageContaining("data.expenses")
                .hasMessageContaining("empty");
    }

    @Test
    void parseReimbursementDetail_rejectsDocumentTotalMismatch() {
        String json = mutateFixture(root -> root.withObject("/data").put("total_amount", "229.00"));

        assertThatThrownBy(() -> parser.parseReimbursementDetail(json))
                .isInstanceOf(FenbeitongFixedJsonException.class)
                .hasMessageContaining("expense total")
                .hasMessageContaining("229.00")
                .hasMessageContaining("228.00");
    }

    @Test
    void parseReimbursementDetail_rejectsCostAttributionMismatch() {
        String json = mutateFixture(root -> {
            ObjectNode expense = (ObjectNode) root.withObject("/data")
                    .withArray("expenses").get(0);
            ObjectNode attributionGroup = (ObjectNode) expense
                    .withArray("cost_attributions").get(0);
            ObjectNode attributionDetail = (ObjectNode) attributionGroup
                    .withArray("details").get(0);
            attributionDetail.put("amount", "107.00");
        });

        assertThatThrownBy(() -> parser.parseReimbursementDetail(json))
                .isInstanceOf(FenbeitongFixedJsonException.class)
                .hasMessageContaining("EXP-001")
                .hasMessageContaining("attribution total")
                .hasMessageContaining("108.00")
                .hasMessageContaining("107.00");
    }

    private String mutateFixture(java.util.function.Consumer<ObjectNode> mutation) {
        ObjectNode root = (ObjectNode) JsonUtils.parseTree(readFixture());
        mutation.accept(root);
        return JsonUtils.toJsonString(root);
    }

    private String readFixture() {
        try (var input = getClass().getResourceAsStream(
                "/fixtures/fenbeitong/reimbursement-detail-valid.json")) {
            if (input == null) {
                throw new IllegalStateException("reimbursement fixture is missing");
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("failed to read reimbursement fixture", ex);
        }
    }

}
