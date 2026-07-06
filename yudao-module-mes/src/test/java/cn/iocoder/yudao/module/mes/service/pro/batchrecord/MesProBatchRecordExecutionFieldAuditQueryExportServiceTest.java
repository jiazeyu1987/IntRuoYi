package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditDetailReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditDetailRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditExportReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditExportRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditItemRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditVerifyReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditVerifyRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionFieldAuditBatchDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionFieldAuditItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionSignatureDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionFieldAuditBatchMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionFieldAuditItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionSignatureMapper;
import jakarta.annotation.Resource;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_CHAIN_INVALID;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_EXPORT_FAILED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;

@Import(MesProBatchRecordExecutionFieldAuditServiceImpl.class)
class MesProBatchRecordExecutionFieldAuditQueryExportServiceTest extends BaseDbUnitTest {

    private static final Long TENANT_ID = 122L;
    private static final String FIELD_PATH = "sheet[0].rows[1].cells[2].temperature";
    private static final String GENESIS = MesProBatchRecordExecutionFieldAuditHasher.GENESIS_HEAD_HASH;
    private static final LocalDateTime CHANGED_AT = LocalDateTime.of(2026, 5, 26, 13, 0);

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
    @MockitoBean
    private MesProBatchRecordExecutionAttachmentService attachmentService;
    @MockitoBean
    private MesProEdhrWorkTaskService workTaskService;
    @MockitoBean
    private MesProEdhrOperationAuditService operationAuditService;
    @MockitoBean
    private MesProEdhrPermissionGateService permissionGateService;

    @BeforeEach
    void setUpTenant() {
        TenantContextHolder.setTenantId(TENANT_ID);
        lenient().when(attachmentService.verifyAttachmentChain(anyLong()))
                .thenReturn(MesProBatchRecordExecutionAttachmentChainVerifyResult.builder()
                        .valid(true)
                        .checkedEventCount(0)
                        .headHash(null)
                        .build());
    }

    @AfterEach
    void clearTenant() {
        TenantContextHolder.clear();
    }

    @Test
    void pageDetailVerifyAndExport_returnFieldPathOldNewReasonActorSignatureAndValidHash() throws Exception {
        SeedData seed = insertValidAuditChain();

        MesProBatchRecordExecutionFieldAuditPageReqVO pageReqVO = new MesProBatchRecordExecutionFieldAuditPageReqVO()
                .setExecutionId(seed.executionId())
                .setFieldPath(FIELD_PATH);
        pageReqVO.setPageNo(1);
        pageReqVO.setPageSize(10);
        PageResult<MesProBatchRecordExecutionFieldAuditItemRespVO> page = fieldAuditService.getPage(pageReqVO);

        assertEquals(1L, page.getTotal());
        MesProBatchRecordExecutionFieldAuditItemRespVO row = page.getList().get(0);
        assertEquals(FIELD_PATH, row.getFieldPath());
        assertEquals("36.6", row.getOldValueJson());
        assertEquals("37.5", row.getNewValueJson());
        assertEquals("operator correction", row.getReasonText());
        assertEquals(99L, row.getActorId());
        assertEquals(501L, row.getSignatureId());
        assertEquals(seed.auditHash(), row.getAuditHash());
        assertEquals(GENESIS, row.getPreviousHash());
        assertEquals("VALID", row.getHashVerification().getStatus());

        MesProBatchRecordExecutionFieldAuditDetailRespVO detail = fieldAuditService.getDetail(
                new MesProBatchRecordExecutionFieldAuditDetailReqVO()
                        .setExecutionId(seed.executionId())
                        .setAuditBatchId(seed.batchId()));
        assertEquals(seed.batchId(), detail.getAuditBatch().getId());
        assertEquals(FIELD_PATH, detail.getItems().get(0).getFieldPath());
        assertEquals(501L, detail.getSignature().getSignatureId());
        assertEquals("FIELD_CHANGE", detail.getSignature().getActionType());
        assertEquals("VALID", detail.getHashVerification().getStatus());
        assertEquals(seed.itemId(), detail.getItems().get(0).getId());
        assertEquals("36.6", detail.getItems().get(0).getOldValueJson());
        assertEquals("37.5", detail.getItems().get(0).getNewValueJson());

        MesProBatchRecordExecutionFieldAuditDetailRespVO itemDetail = fieldAuditService.getDetail(
                new MesProBatchRecordExecutionFieldAuditDetailReqVO()
                        .setExecutionId(seed.executionId())
                        .setAuditItemId(seed.itemId()));
        assertEquals(seed.batchId(), itemDetail.getAuditBatch().getId());
        assertEquals(seed.itemId(), itemDetail.getItems().get(0).getId());

        assertServiceException(() -> fieldAuditService.getDetail(
                        new MesProBatchRecordExecutionFieldAuditDetailReqVO()
                                .setExecutionId(seed.executionId())
                                .setAuditBatchId(7999L)
                                .setAuditItemId(seed.itemId())),
                PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_CHAIN_INVALID);

        MesProBatchRecordExecutionFieldAuditVerifyRespVO verify = fieldAuditService.verifyChain(
                new MesProBatchRecordExecutionFieldAuditVerifyReqVO().setExecutionId(seed.executionId()));
        assertEquals(seed.auditHash(), verify.getFieldAuditHeadHash());
        assertEquals(1L, verify.getVerifiedCount());
        assertEquals("VALID", verify.getHashVerification().getStatus());

        MesProBatchRecordExecutionFieldAuditExportReqVO jsonReqVO = new MesProBatchRecordExecutionFieldAuditExportReqVO()
                .setFormat("JSON");
        jsonReqVO.setExecutionId(seed.executionId());
        assertServiceException(() -> fieldAuditService.export(jsonReqVO),
                PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_EXPORT_FAILED);

        MesProBatchRecordExecutionFieldAuditExportReqVO exportReqVO = new MesProBatchRecordExecutionFieldAuditExportReqVO()
                .setFormat("PDF");
        exportReqVO.setExecutionId(seed.executionId());
        MesProBatchRecordExecutionFieldAuditExportRespVO export = fieldAuditService.export(exportReqVO);
        assertEquals("application/pdf", export.getContentType());
        assertEquals(1L, export.getRecordCount());
        assertEquals(seed.auditHash(), export.getFieldAuditHeadHash());
        assertEquals("VALID", export.getHashVerification().getStatus());
        assertNotNull(export.getSha256());
        assertTrue(new String(export.getContent(), 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF-"));
        String body;
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(export.getContent()))) {
            body = new PDFTextStripper().getText(document);
        }
        assertTrue(body.contains("本系统认证并可校验"));
        assertTrue(body.contains(FIELD_PATH));
        assertTrue(body.contains("签名 ID: 501"));
        assertTrue(body.contains("签名挑战哈希: 8888888888888888888888888888888888888888888888888888888888888888"));
        assertTrue(body.contains("校验状态: VALID"));
    }

    @Test
    void detailAndExport_rejectBrokenChainInsteadOfReturningMockSuccess() {
        SeedData seed = insertValidAuditChain();
        itemMapper.updateById(new MesProBatchRecordExecutionFieldAuditItemDO()
                .setId(seed.itemId())
                .setReasonText("tampered"));

        assertServiceException(() -> fieldAuditService.getDetail(
                        new MesProBatchRecordExecutionFieldAuditDetailReqVO()
                                .setExecutionId(seed.executionId())
                                .setAuditBatchId(seed.batchId())),
                PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_CHAIN_INVALID);
        MesProBatchRecordExecutionFieldAuditExportReqVO exportReqVO = new MesProBatchRecordExecutionFieldAuditExportReqVO()
                .setFormat("PDF");
        exportReqVO.setExecutionId(seed.executionId());
        assertServiceException(() -> fieldAuditService.export(exportReqVO),
                PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_CHAIN_INVALID);
    }

    @Test
    void verifyChain_rejectsTamperedSignatureBindingAsSignatureMismatch() {
        SeedData seed = insertValidAuditChain();
        MesProBatchRecordExecutionFieldAuditHashVerification valid = fieldAuditService.verifyChain(seed.executionId());
        assertEquals(MesProBatchRecordExecutionFieldAuditHashVerificationStatus.VALID, valid.getStatus());

        signatureMapper.updateById(new MesProBatchRecordExecutionSignatureDO()
                .setId(501L)
                .setFieldAuditHeadHash("1111111111111111111111111111111111111111111111111111111111111111"));

        MesProBatchRecordExecutionFieldAuditHashVerification tampered = fieldAuditService.verifyChain(seed.executionId());
        assertEquals(MesProBatchRecordExecutionFieldAuditHashVerificationStatus.SIGNATURE_MISMATCH,
                tampered.getStatus());
        assertEquals(seed.batchId(), tampered.getBrokenBatchId());
    }

    private SeedData insertValidAuditChain() {
        Long executionId = 8001L;
        String beforeJson = "[{\"rowIndex\":1,\"columnIndex\":2,\"value\":\"36.6\"}]";
        String afterJson = "[{\"rowIndex\":1,\"columnIndex\":2,\"value\":\"37.5\"}]";
        String beforeHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues(beforeJson);
        String afterHash = MesProBatchRecordExecutionFieldAuditHasher.hashCellValues(afterJson);
        MesProBatchRecordExecutionFieldAuditItemHashInput hashInput =
                MesProBatchRecordExecutionFieldAuditItemHashInput.builder()
                        .fieldPath(FIELD_PATH)
                        .fieldKey("temperature")
                        .rowIndex(1)
                        .columnIndex(2)
                        .valueType(MesProBatchRecordExecutionFieldAuditValueType.NUMBER)
                        .oldValueJson("36.6")
                        .oldValueDisplay("36.6")
                        .oldValueHash(MesProBatchRecordExecutionFieldAuditHasher.hashCanonicalTypedValue("36.6"))
                        .newValueJson("37.5")
                        .newValueDisplay("37.5")
                        .newValueHash(MesProBatchRecordExecutionFieldAuditHasher.hashCanonicalTypedValue("37.5"))
                        .reasonCategory("CORRECTION")
                        .reasonText("operator correction")
                        .actorId(99L)
                        .actorName("QA")
                        .signatureProjectionHash("9999999999999999999999999999999999999999999999999999999999999999")
                        .previousHash(GENESIS)
                        .changedAt(CHANGED_AT)
                        .build();
        String auditHash = MesProBatchRecordExecutionFieldAuditHasher.hashItem(hashInput);
        MesProBatchRecordExecutionDO execution = MesProBatchRecordExecutionDO.builder()
                .id(executionId)
                .executionCode("BRE-FIELD-AUDIT-QUERY")
                .workOrderId(1001L)
                .workOrderCode("WO-FIELD-AUDIT")
                .batchCode("BATCH-FIELD-AUDIT")
                .status(0)
                .sheetLayoutJson("{}")
                .metaJson("{}")
                .executionSnapshotJson("{\"fields\":[]}")
                .cellValuesJson(afterJson)
                .cellValuesHash(afterHash)
                .fieldAuditRevision(1L)
                .fieldAuditHeadHash(auditHash)
                .fieldAuditLastBatchId(7001L)
                .build();
        executionMapper.insert(execution);
        signatureMapper.insert(MesProBatchRecordExecutionSignatureDO.builder()
                .id(501L)
                .executionId(executionId)
                .actorId(99L)
                .actorName("QA")
                .actionType("FIELD_CHANGE")
                .signatureMode("PASSWORD")
                .passwordVerified(Boolean.TRUE)
                .signedAt(CHANGED_AT)
                .reasonCategory("CORRECTION")
                .reason("operator correction")
                .auditBatchId(7001L)
                .signatureChallengeHash("8888888888888888888888888888888888888888888888888888888888888888")
                .fieldAuditRevision(1L)
                .fieldAuditHeadHash(auditHash)
                .cellValuesHash(afterHash)
                .build());
        batchMapper.insert(MesProBatchRecordExecutionFieldAuditBatchDO.builder()
                .id(7001L)
                .executionId(executionId)
                .idempotencyKey("idem-query")
                .requestHash("7777777777777777777777777777777777777777777777777777777777777777")
                .actionType("FIELD_CHANGE")
                .reasonCategory("CORRECTION")
                .reasonText("operator correction")
                .fieldCount(1)
                .actorId(99L)
                .actorName("QA")
                .signatureId(501L)
                .signatureChallengeHash("8888888888888888888888888888888888888888888888888888888888888888")
                .signatureProjectionHash("9999999999999999999999999999999999999999999999999999999999999999")
                .baseCellValuesHash(beforeHash)
                .beforeCellValuesHash(beforeHash)
                .afterCellValuesHash(afterHash)
                .baseFieldAuditRevision(0L)
                .beforeFieldAuditRevision(0L)
                .afterFieldAuditRevision(1L)
                .baseFieldAuditHeadHash(GENESIS)
                .previousHeadHash(GENESIS)
                .newHeadHash(auditHash)
                .hashVerificationJson("{\"status\":\"VALID\"}")
                .changedAt(CHANGED_AT)
                .tenantId(TENANT_ID)
                .build());
        MesProBatchRecordExecutionFieldAuditItemDO item = MesProBatchRecordExecutionFieldAuditItemDO.builder()
                .id(9001L)
                .auditBatchId(7001L)
                .executionId(executionId)
                .fieldAuditRevision(1L)
                .batchItemIndex(1)
                .fieldPath(FIELD_PATH)
                .fieldKey("temperature")
                .fieldLabel("Temperature")
                .rowIndex(1)
                .columnIndex(2)
                .component("input-number")
                .valueType("NUMBER")
                .oldValueJson("36.6")
                .oldValueDisplay("36.6")
                .oldValueHash(MesProBatchRecordExecutionFieldAuditHasher.hashCanonicalTypedValue("36.6"))
                .newValueJson("37.5")
                .newValueDisplay("37.5")
                .newValueHash(MesProBatchRecordExecutionFieldAuditHasher.hashCanonicalTypedValue("37.5"))
                .reasonCategory("CORRECTION")
                .reasonText("operator correction")
                .actorId(99L)
                .actorName("QA")
                .signatureId(501L)
                .signatureProjectionHash("9999999999999999999999999999999999999999999999999999999999999999")
                .previousHash(GENESIS)
                .auditHash(auditHash)
                .beforeCellValuesHash(beforeHash)
                .afterCellValuesHash(afterHash)
                .executionSnapshotHash(MesProBatchRecordExecutionFieldAuditHasher.hashExecutionSnapshot("{\"fields\":[]}"))
                .changedAt(CHANGED_AT)
                .tenantId(TENANT_ID)
                .build();
        itemMapper.insert(item);
        return new SeedData(executionId, 7001L, 9001L, auditHash);
    }

    private record SeedData(Long executionId, Long batchId, Long itemId, String auditHash) {
    }
}
