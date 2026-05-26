package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionFieldAuditBatchDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionFieldAuditItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionSignatureDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionFieldAuditBatchMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionFieldAuditItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionSignatureMapper;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_CHAIN_CONFLICT;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_FIELD_NOT_DECLARED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_OLD_VALUE_MISMATCH;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_VALUE_TYPE_UNSUPPORTED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Import(MesProBatchRecordExecutionFieldAuditServiceImpl.class)
class MesProBatchRecordExecutionFieldAuditServiceTest extends BaseDbUnitTest {

    private static final Long TENANT_ID = 122L;
    private static final String FIELD_PATH = "sheet[0].rows[1].cells[2].temperature";

    @Resource
    private MesProBatchRecordExecutionFieldAuditService fieldAuditService;
    @Resource
    private MesProBatchRecordExecutionMapper executionMapper;
    @Resource
    private MesProBatchRecordExecutionFieldAuditBatchMapper batchMapper;
    @Resource
    private MesProBatchRecordExecutionFieldAuditItemMapper itemMapper;
    @Resource
    private MesProBatchRecordExecutionSignatureMapper signatureMapper;

    @MockitoBean
    private MesProBatchRecordExecutionSignatureService signatureService;

    @BeforeEach
    void setUpTenant() {
        TenantContextHolder.setTenantId(TENANT_ID);
    }

    @AfterEach
    void clearTenant() {
        TenantContextHolder.clear();
    }

    @Test
    void saveChanges_writesAuditBeforeUpdatingCellProjection() {
        String beforeJson = JsonUtils.toJsonString(List.of(Map.of(
                "rowIndex", 1,
                "columnIndex", 2,
                "value", "36.6"
        )));
        MesProBatchRecordExecutionDO execution = insertDraftExecution(beforeJson);
        String beforeHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues(beforeJson);
        mockFieldChangeSignature();

        MesProBatchRecordExecutionFieldAuditSaveResult result = fieldAuditService.saveChanges(
                saveCommand(execution, beforeHash, "idem-001",
                        new BigDecimal("36.6"), MesProBatchRecordExecutionFieldAuditHasher.hashTypedValue(
                                MesProBatchRecordExecutionFieldAuditValueType.NUMBER, new BigDecimal("36.6"))));

        assertNotNull(result.getAuditBatchId());
        assertEquals(501L, result.getSignatureId());
        assertEquals(1L, result.getFieldAuditRevision());
        assertEquals("VALID", result.getHashVerification().getStatus().name());
        assertEquals(1, result.getChangedFieldCount());

        MesProBatchRecordExecutionDO updated = executionMapper.selectById(execution.getId());
        assertEquals(result.getCellValuesHash(), updated.getCellValuesHash());
        assertEquals(result.getFieldAuditHeadHash(), updated.getFieldAuditHeadHash());
        assertEquals(result.getAuditBatchId(), updated.getFieldAuditLastBatchId());
        assertEquals(1L, updated.getFieldAuditRevision());
        assertNotEquals(beforeHash, updated.getCellValuesHash());

        MesProBatchRecordExecutionFieldAuditBatchDO batch = batchMapper.selectById(result.getAuditBatchId());
        assertEquals("FIELD_CHANGE", batch.getActionType());
        assertEquals("CORRECTION", batch.getReasonCategory());
        assertEquals(beforeHash, batch.getBeforeCellValuesHash());
        assertEquals(result.getCellValuesHash(), batch.getAfterCellValuesHash());
        assertEquals(MesProBatchRecordExecutionFieldAuditHasher.GENESIS_HEAD_HASH, batch.getPreviousHeadHash());
        assertEquals(result.getFieldAuditHeadHash(), batch.getNewHeadHash());

        List<MesProBatchRecordExecutionFieldAuditItemDO> items = itemMapper.selectListByBatchId(result.getAuditBatchId());
        assertEquals(1, items.size());
        MesProBatchRecordExecutionFieldAuditItemDO item = items.get(0);
        assertEquals(FIELD_PATH, item.getFieldPath());
        assertEquals("temperature", item.getFieldKey());
        assertEquals("36.6", item.getOldValueJson());
        assertEquals("37.5", item.getNewValueJson());
        assertEquals("36.6", item.getOldValueDisplay());
        assertEquals("37.5", item.getNewValueDisplay());
        assertEquals("CORRECTION", item.getReasonCategory());
        assertEquals("operator correction", item.getReasonText());
        assertEquals(99L, item.getActorId());
        assertEquals("QA", item.getActorName());
        assertEquals(MesProBatchRecordExecutionFieldAuditHasher.GENESIS_HEAD_HASH, item.getPreviousHash());
        assertEquals(result.getFieldAuditHeadHash(), item.getAuditHash());

        verify(signatureService).attachFieldChangeSignature(any());
    }

    @Test
    void saveChanges_writesTypedNullWithoutMixingEmptyString() throws Exception {
        String beforeJson = JsonUtils.toJsonString(List.of(Map.of(
                "rowIndex", 1,
                "columnIndex", 2,
                "value", ""
        )));
        MesProBatchRecordExecutionDO execution = insertDraftExecution(beforeJson);
        String beforeHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues(beforeJson);
        mockFieldChangeSignature();
        MesProBatchRecordExecutionFieldAuditSaveChangesCommand command =
                saveCommand(execution, beforeHash, "idem-null-001",
                        "", MesProBatchRecordExecutionFieldAuditHasher.hashCanonicalTypedValue("\"\""));
        command.getChanges().get(0)
                .setValueType(MesProBatchRecordExecutionFieldAuditValueType.NULL)
                .setNewValueJson(null)
                .setNewValueDisplay("null");

        MesProBatchRecordExecutionFieldAuditSaveResult result = fieldAuditService.saveChanges(command);

        List<MesProBatchRecordExecutionFieldAuditItemDO> items = itemMapper.selectListByBatchId(result.getAuditBatchId());
        assertEquals(1, items.size());
        MesProBatchRecordExecutionFieldAuditItemDO item = items.get(0);
        assertEquals(MesProBatchRecordExecutionFieldAuditValueType.NULL.name(), item.getValueType());
        assertEquals("\"\"", item.getOldValueJson());
        assertEquals("null", item.getNewValueJson());
        assertEquals(MesProBatchRecordExecutionFieldAuditHasher.hashCanonicalTypedValue("\"\""),
                item.getOldValueHash());
        assertEquals(MesProBatchRecordExecutionFieldAuditHasher.hashCanonicalTypedValue("null"),
                item.getNewValueHash());
        JsonNode savedValue = JsonUtils.getObjectMapper()
                .readTree(executionMapper.selectById(execution.getId()).getCellValuesJson())
                .get(0).get("value");
        assertTrue(savedValue.isNull());
    }

    @Test
    void saveChanges_usesSnapshotDefaultWhenCellValueIsMissing() {
        MesProBatchRecordExecutionDO execution = insertDraftExecutionWithSnapshotDefault("[]", "");
        String beforeHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues("[]");
        mockFieldChangeSignature();
        MesProBatchRecordExecutionFieldAuditSaveChangesCommand command =
                saveCommand(execution, beforeHash, "idem-default-empty-string",
                        "", MesProBatchRecordExecutionFieldAuditHasher.hashCanonicalTypedValue("\"\""));
        command.getChanges().get(0)
                .setValueType(MesProBatchRecordExecutionFieldAuditValueType.STRING)
                .setNewValueJson("A-001")
                .setNewValueDisplay("A-001");

        MesProBatchRecordExecutionFieldAuditSaveResult result = fieldAuditService.saveChanges(command);

        List<MesProBatchRecordExecutionFieldAuditItemDO> items = itemMapper.selectListByBatchId(result.getAuditBatchId());
        assertEquals(1, items.size());
        MesProBatchRecordExecutionFieldAuditItemDO item = items.get(0);
        assertEquals(MesProBatchRecordExecutionFieldAuditValueType.STRING.name(), item.getValueType());
        assertEquals("\"\"", item.getOldValueJson());
        assertEquals("", item.getOldValueDisplay());
        assertEquals("\"A-001\"", item.getNewValueJson());
        assertEquals("A-001", item.getNewValueDisplay());
    }

    @Test
    void saveChanges_rejectsMissingNonNullTypedValueWithoutJsonUpdate() {
        assertRejectsMissingNewValue(MesProBatchRecordExecutionFieldAuditValueType.STRING,
                "before", "idem-string-null");
        assertRejectsMissingNewValue(MesProBatchRecordExecutionFieldAuditValueType.NUMBER,
                "36.6", "idem-number-null");
        verify(signatureService, never()).recordFieldChangeSignature(any());
    }

    @Test
    void saveChanges_expectedOldValueOnlyDetectsConflict() {
        String beforeJson = JsonUtils.toJsonString(List.of(Map.of(
                "rowIndex", 1,
                "columnIndex", 2,
                "value", "36.6"
        )));
        MesProBatchRecordExecutionDO execution = insertDraftExecution(beforeJson);
        String beforeHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues(beforeJson);

        assertServiceException(() -> fieldAuditService.saveChanges(
                        saveCommand(execution, beforeHash, "idem-002", new BigDecimal("35.0"), null)),
                PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_OLD_VALUE_MISMATCH);

        MesProBatchRecordExecutionDO unchanged = executionMapper.selectById(execution.getId());
        assertEquals(beforeJson, unchanged.getCellValuesJson());
        assertEquals(beforeHash, unchanged.getCellValuesHash());
        assertEquals(0L, unchanged.getFieldAuditRevision());
        assertEquals(MesProBatchRecordExecutionFieldAuditHasher.GENESIS_HEAD_HASH, unchanged.getFieldAuditHeadHash());
        verify(signatureService, never()).recordFieldChangeSignature(any());
    }

    @Test
    void saveChanges_rejectsStaleBaseBeforeSignature() {
        MesProBatchRecordExecutionDO execution = insertDraftExecution("[]");

        assertServiceException(() -> fieldAuditService.saveChanges(
                        saveCommand(execution, MesProBatchRecordExecutionFieldAuditHasher.sha256("stale"),
                                "idem-003", null, null)),
                PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_CHAIN_CONFLICT);

        verify(signatureService, never()).recordFieldChangeSignature(any());
    }

    @Test
    void saveChanges_rejectsUnknownFieldPathWithoutJsonUpdate() {
        MesProBatchRecordExecutionDO execution = insertDraftExecution("[]");
        String beforeHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues("[]");
        MesProBatchRecordExecutionFieldAuditSaveChangesCommand command =
                saveCommand(execution, beforeHash, "idem-004", null, null);
        command.getChanges().get(0).setFieldPath("sheet[0].rows[9].cells[9].missing");

        assertServiceException(() -> fieldAuditService.saveChanges(command),
                PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_FIELD_NOT_DECLARED);

        MesProBatchRecordExecutionDO unchanged = executionMapper.selectById(execution.getId());
        assertEquals("[]", unchanged.getCellValuesJson());
        assertEquals(beforeHash, unchanged.getCellValuesHash());
        verify(signatureService, never()).recordFieldChangeSignature(any());
    }

    @Test
    void saveChanges_requiresTenantContextInsteadOfFallingBackToZero() {
        MesProBatchRecordExecutionDO execution = insertDraftExecution("[]");
        String beforeHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues("[]");
        TenantContextHolder.clear();

        assertThrows(NullPointerException.class, () -> fieldAuditService.saveChanges(
                saveCommand(execution, beforeHash, "idem-tenant-required", null, null)));

        verify(signatureService, never()).recordFieldChangeSignature(any());
    }

    private MesProBatchRecordExecutionFieldAuditSaveChangesCommand saveCommand(
            MesProBatchRecordExecutionDO execution, String beforeHash, String idempotencyKey,
            Object expectedOldValueJson, String expectedOldValueHash) {
        return new MesProBatchRecordExecutionFieldAuditSaveChangesCommand()
                .setExecutionId(execution.getId())
                .setIdempotencyKey(idempotencyKey)
                .setBaseCellValuesHash(beforeHash)
                .setBaseFieldAuditRevision(0L)
                .setBaseFieldAuditHeadHash(MesProBatchRecordExecutionFieldAuditHasher.GENESIS_HEAD_HASH)
                .setReasonCategory("CORRECTION")
                .setReasonText("operator correction")
                .setSignature(new MesProBatchRecordExecutionFieldAuditSaveChangesCommand.Signature()
                        .setPassword("secret"))
                .setChanges(List.of(new MesProBatchRecordExecutionFieldAuditChange()
                        .setFieldPath(FIELD_PATH)
                        .setFieldKey("temperature")
                        .setRowIndex(1)
                        .setColumnIndex(2)
                        .setValueType(MesProBatchRecordExecutionFieldAuditValueType.NUMBER)
                        .setNewValueJson(new BigDecimal("37.5"))
                        .setNewValueDisplay("37.5")
                        .setExpectedOldValueJson(expectedOldValueJson)
                        .setExpectedOldValueHash(expectedOldValueHash)));
    }

    private void assertRejectsMissingNewValue(MesProBatchRecordExecutionFieldAuditValueType valueType,
                                              String oldValueDisplay,
                                              String idempotencyKey) {
        String beforeJson = JsonUtils.toJsonString(List.of(Map.of(
                "rowIndex", 1,
                "columnIndex", 2,
                "value", oldValueDisplay
        )));
        MesProBatchRecordExecutionDO execution = insertDraftExecution(beforeJson);
        String beforeHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues(beforeJson);
        MesProBatchRecordExecutionFieldAuditSaveChangesCommand command =
                saveCommand(execution, beforeHash, idempotencyKey, null, null);
        command.getChanges().get(0)
                .setValueType(valueType)
                .setNewValueJson(null)
                .setNewValueDisplay("null");

        assertServiceException(() -> fieldAuditService.saveChanges(command),
                PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_VALUE_TYPE_UNSUPPORTED);

        MesProBatchRecordExecutionDO unchanged = executionMapper.selectById(execution.getId());
        assertEquals(beforeJson, unchanged.getCellValuesJson());
        assertEquals(beforeHash, unchanged.getCellValuesHash());
    }

    private void mockFieldChangeSignature() {
        when(signatureService.recordFieldChangeSignature(any()))
                .thenAnswer(invocation -> {
                    MesProBatchRecordExecutionFieldAuditSignatureCommand command = invocation.getArgument(0);
                    signatureMapper.insert(MesProBatchRecordExecutionSignatureDO.builder()
                            .id(501L)
                            .executionId(command.getExecutionId())
                            .actorId(99L)
                            .actionType(MesProBatchRecordExecutionSignatureService.ACTION_FIELD_CHANGE)
                            .signatureMode(MesProBatchRecordExecutionSignatureService.SIGNATURE_MODE_PASSWORD)
                            .passwordVerified(Boolean.TRUE)
                            .comment(command.getReasonText())
                            .signedAt(LocalDateTime.of(2026, 5, 26, 10, 30))
                            .reason(command.getReasonText())
                            .actorName("QA")
                            .reasonCategory(command.getReasonCategory())
                            .signatureChallengeHash(command.getSignatureChallengeHash())
                            .build());
                    return new MesProBatchRecordExecutionFieldAuditSignatureResult()
                            .setSignatureId(501L)
                            .setActorId(99L)
                            .setActorName("QA")
                            .setSignedAt(LocalDateTime.of(2026, 5, 26, 10, 30));
                });
        doAnswer(invocation -> {
            MesProBatchRecordExecutionFieldAuditSignatureAttachCommand command = invocation.getArgument(0);
            int updated = signatureMapper.updateById(new MesProBatchRecordExecutionSignatureDO()
                    .setId(command.getSignatureId())
                    .setAuditBatchId(command.getAuditBatchId())
                    .setSignatureChallengeHash(command.getSignatureChallengeHash())
                    .setFieldAuditRevision(command.getFieldAuditRevision())
                    .setFieldAuditHeadHash(command.getFieldAuditHeadHash())
                    .setCellValuesHash(command.getCellValuesHash()));
            assertEquals(1, updated);
            return null;
        }).when(signatureService).attachFieldChangeSignature(any());
    }

    private MesProBatchRecordExecutionDO insertDraftExecution(String cellValuesJson) {
        String cellValuesHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues(cellValuesJson);
        MesProBatchRecordExecutionDO execution = MesProBatchRecordExecutionDO.builder()
                .executionCode("BRE-FIELD-AUDIT")
                .workOrderId(1001L)
                .workOrderCode("WO-FIELD-AUDIT")
                .batchCode("BATCH-FIELD-AUDIT")
                .status(0)
                .sheetLayoutJson("{}")
                .metaJson("{}")
                .executionSnapshotJson(JsonUtils.toJsonString(Map.of(
                        "fields", List.of(Map.of(
                                "fieldPath", FIELD_PATH,
                                "fieldKey", "temperature",
                                "label", "Temperature",
                                "rowIndex", 1,
                                "columnIndex", 2,
                                "component", "input-number"
                        ))
                )))
                .cellValuesJson(cellValuesJson)
                .cellValuesHash(cellValuesHash)
                .fieldAuditRevision(0L)
                .fieldAuditHeadHash(MesProBatchRecordExecutionFieldAuditHasher.GENESIS_HEAD_HASH)
                .build();
        executionMapper.insert(execution);
        return execution;
    }

    private MesProBatchRecordExecutionDO insertDraftExecutionWithSnapshotDefault(
            String cellValuesJson, String defaultValue) {
        String cellValuesHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues(cellValuesJson);
        MesProBatchRecordExecutionDO execution = MesProBatchRecordExecutionDO.builder()
                .executionCode("BRE-FIELD-AUDIT-DEFAULT")
                .workOrderId(1001L)
                .workOrderCode("WO-FIELD-AUDIT")
                .batchCode("BATCH-FIELD-AUDIT")
                .status(0)
                .sheetLayoutJson("{}")
                .metaJson("{}")
                .executionSnapshotJson(JsonUtils.toJsonString(Map.of(
                        "fields", List.of(Map.of(
                                "fieldPath", FIELD_PATH,
                                "fieldKey", "temperature",
                                "label", "Temperature",
                                "rowIndex", 1,
                                "columnIndex", 2,
                                "component", "input-text",
                                "defaultValue", defaultValue,
                                "value", defaultValue
                        ))
                )))
                .cellValuesJson(cellValuesJson)
                .cellValuesHash(cellValuesHash)
                .fieldAuditRevision(0L)
                .fieldAuditHeadHash(MesProBatchRecordExecutionFieldAuditHasher.GENESIS_HEAD_HASH)
                .build();
        executionMapper.insert(execution);
        return execution;
    }
}
