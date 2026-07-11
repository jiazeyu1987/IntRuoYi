package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFenbeitongVoucherProcessDO;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFenbeitongVoucherProcessMapper;
import cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.erp.service.config.ErpKingdeeConfigService;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherClient;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSaveResult;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherViewResult;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FenbeitongVoucherIntegrationServiceImplTest {

    @Test
    void previewFixedJson_buildsBalancedTaxSplitVoucherWithoutErpAccess() throws IOException {
        ErpKingdeeVoucherClient voucherClient = mock(ErpKingdeeVoucherClient.class);
        ErpKingdeeConfigService configService = mock(ErpKingdeeConfigService.class);
        ErpFenbeitongVoucherProcessMapper processMapper =
                mock(ErpFenbeitongVoucherProcessMapper.class);
        FenbeitongVoucherIntegrationService service =
                new FenbeitongVoucherIntegrationServiceImpl(voucherClient, configService, processMapper);

        FenbeitongVoucherPreview preview = service.previewFixedJson(validCommand());

        assertThat(preview.sourceId()).isEqualTo("REIMB-20260710-001");
        assertThat(preview.sourceCode()).isEqualTo("BX20260710001");
        assertThat(preview.marker()).startsWith("FBT-BX20260710001-");
        assertThat(preview.idempotencyKey())
                .isEqualTo("FENBEITONG:REIMBURSEMENT:REIMB-20260710-001");
        assertThat(preview.contentHash()).hasSize(64);
        assertThat(preview.totalAmount()).isEqualByComparingTo("228.00");
        assertThat(preview.deductibleTaxAmount()).isEqualByComparingTo("6.11");

        Map<String, Object> model = asMap(preview.payload().get("Model"));
        List<Map<String, Object>> entries = asMapList(model.get("FEntity"));
        assertThat(entries).hasSize(4);
        assertLine(entries.get(0), "6601.09", "101.89", "0", preview.marker());
        assertThat(asMap(asMap(entries.get(0).get("FDetailID"))
                .get("FDETAILID__FFLEX5"))).containsEntry("FNumber", "BM000330");
        assertThat(asMap(asMap(entries.get(0).get("FDetailID"))
                .get("FDETAILID__FFLEX7"))).containsEntry("FNumber", "PL0189");
        assertLine(entries.get(1), "2221.01.01.05", "6.11", "0", preview.marker());
        assertLine(entries.get(2), "6601.15", "120.00", "0", preview.marker());
        assertLine(entries.get(3), "1002.01", "0", "228.00", preview.marker());
        assertThat(asMap(asMap(entries.get(3).get("FDetailID"))
                .get("FDETAILID__FF100009")))
                .containsEntry("FNumber", "31050179420000002440");
        verifyNoInteractions(voucherClient, configService, processMapper);
    }

    @Test
    void previewFixedJson_rejectsMissingCategoryMappingBeforeErpAccess() throws IOException {
        ErpKingdeeVoucherClient voucherClient = mock(ErpKingdeeVoucherClient.class);
        ErpKingdeeConfigService configService = mock(ErpKingdeeConfigService.class);
        ErpFenbeitongVoucherProcessMapper processMapper =
                mock(ErpFenbeitongVoucherProcessMapper.class);
        FenbeitongVoucherIntegrationService service =
                new FenbeitongVoucherIntegrationServiceImpl(voucherClient, configService, processMapper);
        FenbeitongVoucherProcessCommand command = validCommand()
                .withCategoryAccountNumbers(Map.of("TRAVEL", "6601.09"));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> service.previewFixedJson(command));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.KINGDEE_VOUCHER_MAPPING_INVALID.getCode());
        assertThat(exception.getMessage()).contains("OFFICE");
        verifyNoInteractions(voucherClient, configService, processMapper);
    }

    @Test
    void saveFixedJson_checksGateQueriesDuplicateThenSavesOnce() throws IOException {
        ErpKingdeeVoucherClient voucherClient = mock(ErpKingdeeVoucherClient.class);
        ErpKingdeeConfigService configService = mock(ErpKingdeeConfigService.class);
        ErpFenbeitongVoucherProcessMapper processMapper =
                mock(ErpFenbeitongVoucherProcessMapper.class);
        FenbeitongVoucherIntegrationService service =
                new FenbeitongVoucherIntegrationServiceImpl(voucherClient, configService, processMapper);
        ErpKingdeeProperties properties = new ErpKingdeeProperties();
        prepareFreshInsert(processMapper);
        when(configService.getEffectiveProperties()).thenReturn(properties);
        when(voucherClient.queryVouchers(same(properties), any()))
                .thenReturn(JsonUtils.parseTree("[]"));
        when(voucherClient.viewVoucher(same(properties), eq("779869")))
                .thenReturn(ErpKingdeeVoucherViewResult.builder()
                        .erpFid("779869")
                        .model(JsonUtils.parseTree("""
                                {"BillNo":"627082",
                                "FSourceBillKey":{"FNumber":"template-source"},
                                "GL_VOUCHERENTRY":[{"SettleTypeID":{"Number":"JSFS04_SYS"},
                                "FSETTLENO":"template-settle-no","BUSNO":"template-bus-no",
                                "EXPORTENTRYID":9}]}
                                """))
                        .build());
        when(voucherClient.saveVoucher(same(properties), any()))
                .thenReturn(ErpKingdeeVoucherSaveResult.builder()
                        .erpFid("88001").erpNumber("8").saved(true).build());

        ErpKingdeeVoucherSaveResult result = service.saveFixedJson(validCommand());

        assertThat(result.getErpFid()).isEqualTo("88001");
        ArgumentCaptor<Map<String, Object>> queryCaptor = ArgumentCaptor.forClass(Map.class);
        ArgumentCaptor<Map<String, Object>> saveCaptor = ArgumentCaptor.forClass(Map.class);
        InOrder order = inOrder(configService, processMapper, voucherClient);
        order.verify(processMapper).selectByIdempotencyKey(
                "FENBEITONG:REIMBURSEMENT:REIMB-20260710-001");
        order.verify(configService).assertExternalWriteEnabled();
        order.verify(configService).getEffectiveProperties();
        order.verify(processMapper).insert(any(ErpFenbeitongVoucherProcessDO.class));
        order.verify(voucherClient).queryVouchers(same(properties), queryCaptor.capture());
        order.verify(voucherClient).viewVoucher(same(properties), eq("779869"));
        order.verify(voucherClient).saveVoucher(same(properties), saveCaptor.capture());
        order.verify(processMapper).updateById(any(ErpFenbeitongVoucherProcessDO.class));
        assertThat(queryCaptor.getValue()).containsEntry("FieldKeys",
                "FVOUCHERID,FVOUCHERGROUPNO,FDocumentStatus");
        assertThat(queryCaptor.getValue().get("FilterString").toString())
                .contains("FBT-BX20260710001-");
        assertThat(queryCaptor.getValue()).containsEntry("OrderString", "FVOUCHERID DESC");
        Map<String, Object> saveModel = asMap(saveCaptor.getValue().get("Model"));
        assertThat(asMap(saveModel.get("FSourceBillKey")))
                .containsEntry("FNumber", "template-source");
        List<Map<String, Object>> saveEntries = asMapList(saveModel.get("FEntity"));
        assertThat(saveEntries.get(0).get("FEXPLANATION").toString())
                .startsWith("FBT-BX20260710001-");
        assertThat(saveEntries.get(0))
                .containsEntry("FSETTLENO", "template-settle-no")
                .containsEntry("FBUSNO", "template-bus-no");
        assertThat(saveEntries.get(0).get("FEXPORTENTRYID"))
                .isEqualTo(9L);
    }

    @Test
    void saveFixedJson_rejectsExistingMarkerWithoutSave() throws IOException {
        ErpKingdeeVoucherClient voucherClient = mock(ErpKingdeeVoucherClient.class);
        ErpKingdeeConfigService configService = mock(ErpKingdeeConfigService.class);
        ErpFenbeitongVoucherProcessMapper processMapper =
                mock(ErpFenbeitongVoucherProcessMapper.class);
        FenbeitongVoucherIntegrationService service =
                new FenbeitongVoucherIntegrationServiceImpl(voucherClient, configService, processMapper);
        ErpKingdeeProperties properties = new ErpKingdeeProperties();
        prepareFreshInsert(processMapper);
        when(configService.getEffectiveProperties()).thenReturn(properties);
        when(voucherClient.queryVouchers(same(properties), any()))
                .thenReturn(JsonUtils.parseTree("[[779869,\"627082\",\"Z\"]]"));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> service.saveFixedJson(validCommand()));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.KINGDEE_VOUCHER_DUPLICATE.getCode());
        verify(voucherClient, never()).saveVoucher(any(), any());
        verify(processMapper).updateById(any(ErpFenbeitongVoucherProcessDO.class));
    }

    @Test
    void saveFixedJson_returnsPersistedSuccessWithoutErpAccess() throws IOException {
        ErpKingdeeVoucherClient voucherClient = mock(ErpKingdeeVoucherClient.class);
        ErpKingdeeConfigService configService = mock(ErpKingdeeConfigService.class);
        ErpFenbeitongVoucherProcessMapper processMapper =
                mock(ErpFenbeitongVoucherProcessMapper.class);
        FenbeitongVoucherIntegrationService service =
                new FenbeitongVoucherIntegrationServiceImpl(voucherClient, configService, processMapper);
        FenbeitongVoucherProcessCommand command = validCommand();
        FenbeitongVoucherPreview preview = service.previewFixedJson(command);
        ErpFenbeitongVoucherProcessDO existing = savedRecord(preview);
        when(processMapper.selectByIdempotencyKey(preview.idempotencyKey()))
                .thenReturn(existing);

        ErpKingdeeVoucherSaveResult result = service.saveFixedJson(command);

        assertThat(result.getErpFid()).isEqualTo("88001");
        assertThat(result.getErpNumber()).isEqualTo("8");
        verify(processMapper, never()).insert(any(ErpFenbeitongVoucherProcessDO.class));
        verifyNoInteractions(voucherClient, configService);
    }

    @Test
    void saveFixedJson_rejectsChangedContentBeforeErpAccess() throws IOException {
        ErpKingdeeVoucherClient voucherClient = mock(ErpKingdeeVoucherClient.class);
        ErpKingdeeConfigService configService = mock(ErpKingdeeConfigService.class);
        ErpFenbeitongVoucherProcessMapper processMapper =
                mock(ErpFenbeitongVoucherProcessMapper.class);
        FenbeitongVoucherIntegrationService service =
                new FenbeitongVoucherIntegrationServiceImpl(voucherClient, configService, processMapper);
        FenbeitongVoucherPreview preview = service.previewFixedJson(validCommand());
        ErpFenbeitongVoucherProcessDO existing = savedRecord(preview);
        existing.setContentHash("different-content-hash");
        when(processMapper.selectByIdempotencyKey(preview.idempotencyKey()))
                .thenReturn(existing);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> service.saveFixedJson(validCommand()));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.KINGDEE_VOUCHER_IDEMPOTENCY_CONFLICT.getCode());
        verifyNoInteractions(voucherClient, configService);
    }

    @Test
    void saveFixedJson_blocksUnknownResultWithoutAutomaticRetry() throws IOException {
        ErpKingdeeVoucherClient voucherClient = mock(ErpKingdeeVoucherClient.class);
        ErpKingdeeConfigService configService = mock(ErpKingdeeConfigService.class);
        ErpFenbeitongVoucherProcessMapper processMapper =
                mock(ErpFenbeitongVoucherProcessMapper.class);
        FenbeitongVoucherIntegrationService service =
                new FenbeitongVoucherIntegrationServiceImpl(voucherClient, configService, processMapper);
        FenbeitongVoucherPreview preview = service.previewFixedJson(validCommand());
        ErpFenbeitongVoucherProcessDO existing = savedRecord(preview);
        existing.setProcessStatus(ErpFenbeitongVoucherProcessDO.STATUS_RESULT_UNKNOWN);
        existing.setErpFid(null);
        existing.setErpNumber(null);
        when(processMapper.selectByIdempotencyKey(preview.idempotencyKey()))
                .thenReturn(existing);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> service.saveFixedJson(validCommand()));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.KINGDEE_VOUCHER_PROCESS_BLOCKED.getCode());
        verifyNoInteractions(voucherClient, configService);
    }

    @Test
    void getProcessBySourceId_returnsTraceWithoutErpAccess() {
        ErpKingdeeVoucherClient voucherClient = mock(ErpKingdeeVoucherClient.class);
        ErpKingdeeConfigService configService = mock(ErpKingdeeConfigService.class);
        ErpFenbeitongVoucherProcessMapper processMapper =
                mock(ErpFenbeitongVoucherProcessMapper.class);
        FenbeitongVoucherIntegrationService service =
                new FenbeitongVoucherIntegrationServiceImpl(voucherClient, configService, processMapper);
        ErpFenbeitongVoucherProcessDO record = new ErpFenbeitongVoucherProcessDO();
        record.setSourceSystem("FENBEITONG");
        record.setSourceType("REIMBURSEMENT");
        record.setSourceId("REIMB-001");
        record.setSourceCode("BX001");
        record.setIdempotencyKey("idem-001");
        record.setContentHash("hash-001");
        record.setProcessStatus(ErpFenbeitongVoucherProcessDO.STATUS_SAVED);
        record.setProcessStage("COMPLETED");
        record.setMarker("FBT-BX001-123");
        record.setErpFid("88001");
        record.setErpNumber("8");
        record.setErpDocumentStatus("Z");
        record.setVoucherPayload("{\"secretBusinessPayload\":true}");
        when(processMapper.selectBySourceId("REIMB-001")).thenReturn(record);

        FenbeitongVoucherProcessRecord result = service.getProcessBySourceId("REIMB-001");

        assertThat(result.sourceId()).isEqualTo("REIMB-001");
        assertThat(result.idempotencyKey()).isEqualTo("idem-001");
        assertThat(result.erpFid()).isEqualTo("88001");
        assertThat(result.erpNumber()).isEqualTo("8");
        verifyNoInteractions(voucherClient, configService);
    }

    @Test
    void queryErpVoucherBusinessInfo_usesReadOnlyClientWithoutWriteGate() {
        ErpKingdeeVoucherClient voucherClient = mock(ErpKingdeeVoucherClient.class);
        ErpKingdeeConfigService configService = mock(ErpKingdeeConfigService.class);
        ErpFenbeitongVoucherProcessMapper processMapper =
                mock(ErpFenbeitongVoucherProcessMapper.class);
        FenbeitongVoucherIntegrationService service =
                new FenbeitongVoucherIntegrationServiceImpl(voucherClient, configService, processMapper);
        ErpKingdeeProperties properties = new ErpKingdeeProperties();
        when(configService.getEffectiveProperties()).thenReturn(properties);
        when(voucherClient.queryVoucherBusinessInfo(same(properties)))
                .thenReturn(JsonUtils.parseTree("""
                        {"Result":{"ResponseStatus":{"IsSuccess":true},
                        "BusinessInfo":{"FormId":"GL_VOUCHER"}}}
                        """));

        JsonNode result = service.queryErpVoucherBusinessInfo();

        assertThat(result.path("Result").path("BusinessInfo")
                .path("FormId").asText()).isEqualTo("GL_VOUCHER");
        verify(configService, never()).assertExternalWriteEnabled();
        verify(voucherClient).queryVoucherBusinessInfo(same(properties));
        verifyNoInteractions(processMapper);
    }

    private static FenbeitongVoucherProcessCommand validCommand() throws IOException {
        Map<String, String> categories = new LinkedHashMap<>();
        categories.put("TRAVEL", "6601.09");
        categories.put("OFFICE", "6601.15");
        return new FenbeitongVoucherProcessCommand(
                readFixture(),
                LocalDate.of(2026, 1, 23),
                2026,
                1,
                "011",
                "PZZ8",
                "",
                "779869",
                Map.of("CNY", "PRE001"),
                categories,
                "FDETAILID__FFLEX5",
                "FDETAILID__FFLEX7",
                "1002.01",
                Map.of("FDETAILID__FF100009", "31050179420000002440"),
                "HLTX01_SYS",
                new BigDecimal("1.000000"),
                true,
                "2221.01.01.05");
    }

    private static String readFixture() throws IOException {
        try (var input = FenbeitongVoucherIntegrationServiceImplTest.class.getResourceAsStream(
                "/fixtures/fenbeitong/reimbursement-detail-valid.json")) {
            if (input == null) {
                throw new IllegalStateException("reimbursement fixture is missing");
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void prepareFreshInsert(ErpFenbeitongVoucherProcessMapper processMapper) {
        doAnswer(invocation -> {
            ErpFenbeitongVoucherProcessDO record = invocation.getArgument(0);
            record.setId(501L);
            return 1;
        }).when(processMapper).insert(any(ErpFenbeitongVoucherProcessDO.class));
    }

    private static ErpFenbeitongVoucherProcessDO savedRecord(FenbeitongVoucherPreview preview) {
        ErpFenbeitongVoucherProcessDO record = new ErpFenbeitongVoucherProcessDO();
        record.setId(501L);
        record.setSourceSystem("FENBEITONG");
        record.setSourceType("REIMBURSEMENT");
        record.setSourceId(preview.sourceId());
        record.setSourceCode(preview.sourceCode());
        record.setIdempotencyKey(preview.idempotencyKey());
        record.setContentHash(preview.contentHash());
        record.setProcessStatus(ErpFenbeitongVoucherProcessDO.STATUS_SAVED);
        record.setProcessStage("COMPLETED");
        record.setErpFid("88001");
        record.setErpNumber("8");
        return record;
    }

    private static void assertLine(Map<String, Object> line, String account,
                                   String debit, String credit, String marker) {
        assertThat(asMap(line.get("FACCOUNTID"))).containsEntry("FNumber", account);
        assertThat((BigDecimal) line.get("FDEBIT")).isEqualByComparingTo(debit);
        assertThat((BigDecimal) line.get("FCREDIT")).isEqualByComparingTo(credit);
        assertThat(line).containsEntry("FDC", new BigDecimal(debit).signum() > 0 ? "1" : "-1");
        assertThat(line).containsEntry("FEXPLANATION", marker);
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
