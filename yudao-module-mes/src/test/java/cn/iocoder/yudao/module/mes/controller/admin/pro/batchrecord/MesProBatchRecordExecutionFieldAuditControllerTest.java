package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.databind.TimestampLocalDateTimeDeserializer;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditDetailReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditDetailRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditExportReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditExportRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditHashVerificationRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditItemRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditSaveChangesReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditSaveRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditVerifyReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionFieldAuditVerifyRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSignatureTimeReqVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionFieldAuditHashVerification;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionFieldAuditSaveResult;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionFieldAuditService;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProBatchRecordExecutionFieldAuditControllerTest {

    @Mock
    private MesProBatchRecordExecutionFieldAuditService fieldAuditService;

    @InjectMocks
    private MesProBatchRecordExecutionFieldAuditController controller;

    @Test
    void saveChanges_delegatesUnifiedRequestAndReturnsValidHashVerification() {
        MesProBatchRecordExecutionFieldAuditSaveResult serviceResult = new MesProBatchRecordExecutionFieldAuditSaveResult()
                .setFieldAuditRevision(7L)
                .setFieldAuditHeadHash("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb")
                .setCellValuesHash("cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc")
                .setAuditBatchId(1001L)
                .setSignatureId(2002L)
                .setChangedAt(LocalDateTime.of(2026, 5, 26, 12, 0))
                .setHashVerification(MesProBatchRecordExecutionFieldAuditHashVerification.valid(
                        "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                        "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                        1L, 2L));
        when(fieldAuditService.saveChanges(any())).thenReturn(serviceResult);

        MesProBatchRecordExecutionFieldAuditSaveChangesReqVO reqVO =
                new MesProBatchRecordExecutionFieldAuditSaveChangesReqVO()
                        .setExecutionId(10L)
                        .setIdempotencyKey("idem-20260526")
                        .setBaseCellValuesHash("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
                        .setBaseFieldAuditRevision(6L)
                        .setBaseFieldAuditHeadHash("dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd")
                        .setReasonCategory("CORRECTION")
                        .setReasonText("operator correction")
                        .setSignature(new MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.Signature()
                                .setPassword("secret"))
                        .setChanges(List.of(new MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.Change()
                                .setFieldPath("sheet[0].rows[1].cells[2].temperature")
                                .setFieldKey("temperature")
                                .setRowIndex(1)
                                .setColumnIndex(2)
                                .setValueType("NUMBER")
                                .setNewValueJson(37.5)
                                .setNewValueDisplay("37.5")
                                .setExpectedOldValueJson(36.6)
                                .setExpectedOldValueHash("eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee")));

        CommonResult<MesProBatchRecordExecutionFieldAuditSaveRespVO> response = controller.saveChanges(reqVO);

        assertEquals(7L, response.getData().getFieldAuditRevision());
        assertEquals(1001L, response.getData().getAuditBatchId());
        assertEquals(2002L, response.getData().getSignatureId());
        assertEquals("VALID", response.getData().getHashVerification().getStatus());
        ArgumentCaptor<cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionFieldAuditSaveChangesCommand> captor =
                ArgumentCaptor.forClass(cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionFieldAuditSaveChangesCommand.class);
        verify(fieldAuditService).saveChanges(captor.capture());
        assertEquals("sheet[0].rows[1].cells[2].temperature",
                captor.getValue().getChanges().get(0).getFieldPath());
        assertEquals("secret", captor.getValue().getSignature().getPassword());
    }

    @Test
    void saveChanges_delegatesAttachmentChangesWithoutOrdinaryFieldChanges() {
        when(fieldAuditService.saveChanges(any())).thenReturn(new MesProBatchRecordExecutionFieldAuditSaveResult()
                .setFieldAuditRevision(6L)
                .setFieldAuditHeadHash("dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd")
                .setCellValuesHash("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
                .setAuditBatchId(1002L)
                .setSignatureId(2003L)
                .setChangedAt(LocalDateTime.of(2026, 5, 26, 12, 30))
                .setHashVerification(MesProBatchRecordExecutionFieldAuditHashVerification.valid(
                        "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd",
                        "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd",
                        1L, 0L)));
        MesProBatchRecordExecutionFieldAuditSaveChangesReqVO reqVO = saveRequest("STRING", "same", "same")
                .setChanges(List.of())
                .setAttachmentChanges(List.of(new MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.AttachmentChange()
                        .setWorkTaskId(31L)
                        .setFieldPath("sheet[0].rows[1].cells[2].visualEvidence")
                        .setFieldKey("visualEvidence")
                        .setFieldLabel("现场图片")
                        .setRowIndex(1)
                        .setColumnIndex(2)
                        .setAttachmentType("IMAGE")
                        .setAttachmentAction("ADD")
                        .setAttachmentGroupKey("R1C2-IMG-1")
                        .setFileId(901L)
                        .setStorageConfigId(28L)
                        .setStoragePath("edhr/501/evidence.png")
                        .setFileUrl("http://127.0.0.1:9000/yudao/edhr/501/evidence.png")
                        .setFileName("evidence.png")
                        .setContentType("image/png")
                        .setFileSize(2048L)
                        .setSha256("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef")
                        .setStorageRetentionJson("{\"fileId\":901,\"retention\":\"batch-record\"}")));

        CommonResult<MesProBatchRecordExecutionFieldAuditSaveRespVO> response = controller.saveChanges(reqVO);

        assertEquals(1002L, response.getData().getAuditBatchId());
        ArgumentCaptor<cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionFieldAuditSaveChangesCommand> captor =
                ArgumentCaptor.forClass(cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionFieldAuditSaveChangesCommand.class);
        verify(fieldAuditService).saveChanges(captor.capture());
        assertEquals(0, captor.getValue().getChanges().size());
        assertEquals(1, captor.getValue().getAttachmentChanges().size());
        assertEquals("visualEvidence", captor.getValue().getAttachmentChanges().get(0).getFieldKey());
        assertEquals("ADD", captor.getValue().getAttachmentChanges().get(0).getAttachmentAction());
    }

    @Test
    void saveChangesValidation_allowsNullNewValueOnlyForNullValueType() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        assertEquals(0, validator.validate(saveRequest("NULL", null, "null")).size());
        assertEquals(1, validator.validate(saveRequest("STRING", null, "null")).size());
        assertEquals(1, validator.validate(saveRequest("NUMBER", null, "null")).size());
    }

    @Test
    void saveChangesValidation_allowsEmptyDisplayButRequiresPresence() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        assertEquals(0, validator.validate(saveRequest("STRING", "", "")).size());
        assertEquals(1, validator.validate(saveRequest("STRING", "", null)).size());
    }

    @Test
    void signatureTimeRequest_usesExplicitIsoLocalDateTimeJsonFormat() throws Exception {
        JsonFormat format = MesProBatchRecordExecutionSignatureTimeReqVO.class
                .getDeclaredField("selectedSignedAt")
                .getAnnotation(JsonFormat.class);

        assertNotNull(format);
        assertEquals("yyyy-MM-dd'T'HH:mm:ss", format.pattern());
    }

    @Test
    void signatureTimeRequest_deserializesIsoStringBeforeGlobalEpochDeserializer() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addDeserializer(LocalDateTime.class, TimestampLocalDateTimeDeserializer.INSTANCE);
        objectMapper.registerModule(module);

        MesProBatchRecordExecutionFieldAuditSaveChangesReqVO reqVO = objectMapper.readValue("""
                {
                  "executionId": 10,
                  "idempotencyKey": "idem-selected-time",
                  "baseCellValuesHash": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                  "baseFieldAuditRevision": 0,
                  "baseFieldAuditHeadHash": "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                  "reasonCategory": "CORRECTION",
                  "reasonText": "operator correction",
                  "signature": {
                    "password": "secret",
                    "signatureTime": {
                      "selectedSignedAt": "2026-06-15T09:30:00",
                      "selectedTimeZone": "Asia/Shanghai",
                      "selectedTimeReason": "manual signature time evidence"
                    }
                  },
                  "changes": [{
                    "fieldPath": "sheet[0].rows[1].cells[2].quantity",
                    "fieldKey": "quantity",
                    "rowIndex": 1,
                    "columnIndex": 2,
                    "valueType": "NUMBER",
                    "newValueJson": 999993,
                    "newValueDisplay": "999993"
                  }]
                }
                """, MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class);

        assertEquals(LocalDateTime.of(2026, 6, 15, 9, 30),
                reqVO.getSignature().getSignatureTime().getSelectedSignedAt());
    }

    @Test
    void queryDetailVerifyAndExport_delegateToServiceContracts() {
        PageResult<MesProBatchRecordExecutionFieldAuditItemRespVO> page = new PageResult<>(
                List.of(new MesProBatchRecordExecutionFieldAuditItemRespVO()
                        .setId(1L)
                        .setExecutionId(10L)
                        .setAuditBatchId(1001L)
                        .setFieldPath("sheet[0].rows[1].cells[2].temperature")
                        .setOldValueDisplay("36.6")
                        .setNewValueDisplay("37.5")
                        .setSignatureId(2002L)
                        .setAuditHash("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb")
                        .setPreviousHash("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
                        .setHashVerification(new MesProBatchRecordExecutionFieldAuditHashVerificationRespVO()
                                .setStatus("VALID"))), 1L);
        when(fieldAuditService.getPage(any())).thenReturn(page);
        when(fieldAuditService.getDetail(any())).thenReturn(new MesProBatchRecordExecutionFieldAuditDetailRespVO()
                .setExecutionId(10L)
                .setHashVerification(new MesProBatchRecordExecutionFieldAuditHashVerificationRespVO().setStatus("VALID")));
        when(fieldAuditService.verifyChain(any(MesProBatchRecordExecutionFieldAuditVerifyReqVO.class)))
                .thenReturn(new MesProBatchRecordExecutionFieldAuditVerifyRespVO()
                .setExecutionId(10L)
                .setHashVerification(new MesProBatchRecordExecutionFieldAuditHashVerificationRespVO().setStatus("VALID")));
        MesProBatchRecordExecutionFieldAuditExportRespVO export = new MesProBatchRecordExecutionFieldAuditExportRespVO()
                .setFileName("field-audit-10.json")
                .setContentType("application/json")
                .setRecordCount(1L)
                .setHashVerification(new MesProBatchRecordExecutionFieldAuditHashVerificationRespVO().setStatus("VALID"));
        when(fieldAuditService.export(any())).thenReturn(export);

        assertEquals(1L, controller.getPage(new MesProBatchRecordExecutionFieldAuditPageReqVO()).getData().getTotal());
        assertEquals("VALID", controller.getDetail(new MesProBatchRecordExecutionFieldAuditDetailReqVO()
                .setExecutionId(10L).setAuditBatchId(1001L)).getData().getHashVerification().getStatus());
        assertEquals("VALID", controller.verifyChain(new MesProBatchRecordExecutionFieldAuditVerifyReqVO()
                .setExecutionId(10L)).getData().getHashVerification().getStatus());
        MesProBatchRecordExecutionFieldAuditExportReqVO exportReqVO =
                new MesProBatchRecordExecutionFieldAuditExportReqVO().setFormat("JSON");
        exportReqVO.setExecutionId(10L);
        assertSame(export, controller.export(exportReqVO).getData());
    }

    @Test
    void mappingsAndPermissions_matchFrozenFieldAuditContract() throws Exception {
        assertMethod(MesProBatchRecordExecutionFieldAuditController.class, "saveChanges",
                new Class[]{MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class},
                PutMapping.class, "/save-changes",
                "mes:pro-batch-record-execution:field-audit-update");
        assertMethod(MesProBatchRecordExecutionFieldAuditController.class, "getPage",
                new Class[]{MesProBatchRecordExecutionFieldAuditPageReqVO.class},
                GetMapping.class, "/page",
                "mes:pro-batch-record-execution:field-audit-query");
        assertMethod(MesProBatchRecordExecutionFieldAuditController.class, "getDetail",
                new Class[]{MesProBatchRecordExecutionFieldAuditDetailReqVO.class},
                GetMapping.class, "/detail",
                "mes:pro-batch-record-execution:field-audit-query");
        assertMethod(MesProBatchRecordExecutionFieldAuditController.class, "verifyChain",
                new Class[]{MesProBatchRecordExecutionFieldAuditVerifyReqVO.class},
                PostMapping.class, "/verify-chain",
                "mes:pro-batch-record-execution:field-audit-verify");
        assertMethod(MesProBatchRecordExecutionFieldAuditController.class, "export",
                new Class[]{MesProBatchRecordExecutionFieldAuditExportReqVO.class},
                GetMapping.class, "/export",
                "mes:pro-batch-record-execution:field-audit-export");

        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class, "getExecutionId");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class, "getIdempotencyKey");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class, "getBaseCellValuesHash");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class, "getBaseFieldAuditRevision");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class, "getBaseFieldAuditHeadHash");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class, "getChanges");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class, "getAttachmentChanges");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.class, "getSignature");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.Change.class, "getFieldPath");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.Change.class, "getNewValueJson");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.Change.class, "getNewValueDisplay");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveRespVO.class, "getChangedAt");
        requireGetter(MesProBatchRecordExecutionFieldAuditSaveRespVO.class, "getHashVerification");
        requireGetter(MesProBatchRecordExecutionFieldAuditItemRespVO.class, "getFieldPath");
        requireGetter(MesProBatchRecordExecutionFieldAuditItemRespVO.class, "getOldValueJson");
        requireGetter(MesProBatchRecordExecutionFieldAuditItemRespVO.class, "getNewValueJson");
        requireGetter(MesProBatchRecordExecutionFieldAuditItemRespVO.class, "getSignatureId");
        requireGetter(MesProBatchRecordExecutionFieldAuditItemRespVO.class, "getAuditHash");
        requireGetter(MesProBatchRecordExecutionFieldAuditItemRespVO.class, "getPreviousHash");
        requireGetter(MesProBatchRecordExecutionFieldAuditExportRespVO.class, "getSha256");
        requireGetter(MesProBatchRecordExecutionFieldAuditHashVerificationRespVO.class, "getStatus");
    }

    private void assertMethod(Class<?> controllerClass, String methodName, Class<?>[] parameterTypes,
                              Class<?> mappingClass, String mappingPath, String permission) throws Exception {
        Method method = controllerClass.getDeclaredMethod(methodName, parameterTypes);
        if (mappingClass == PutMapping.class) {
            assertArrayEquals(new String[]{mappingPath}, method.getAnnotation(PutMapping.class).value());
        } else if (mappingClass == GetMapping.class) {
            assertArrayEquals(new String[]{mappingPath}, method.getAnnotation(GetMapping.class).value());
        } else if (mappingClass == PostMapping.class) {
            assertArrayEquals(new String[]{mappingPath}, method.getAnnotation(PostMapping.class).value());
        } else {
            fail("Unsupported mapping annotation: " + mappingClass);
        }
        assertEquals("@ss.hasPermission('" + permission + "')",
                method.getAnnotation(PreAuthorize.class).value());
    }

    private void requireGetter(Class<?> type, String getterName) {
        try {
            assertNotNull(type.getMethod(getterName));
        } catch (NoSuchMethodException ex) {
            fail("Expected getter to exist: " + type.getName() + "#" + getterName, ex);
        }
    }

    private MesProBatchRecordExecutionFieldAuditSaveChangesReqVO saveRequest(String valueType,
                                                                             Object newValueJson,
                                                                             String newValueDisplay) {
        return new MesProBatchRecordExecutionFieldAuditSaveChangesReqVO()
                .setExecutionId(10L)
                .setIdempotencyKey("idem-typed-null")
                .setBaseCellValuesHash("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
                .setBaseFieldAuditRevision(6L)
                .setBaseFieldAuditHeadHash("dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd")
                .setReasonCategory("CORRECTION")
                .setReasonText("operator correction")
                .setSignature(new MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.Signature()
                        .setPassword("secret"))
                .setChanges(List.of(new MesProBatchRecordExecutionFieldAuditSaveChangesReqVO.Change()
                        .setFieldPath("sheet[0].rows[1].cells[2].temperature")
                        .setFieldKey("temperature")
                        .setRowIndex(1)
                        .setColumnIndex(2)
                        .setValueType(valueType)
                        .setNewValueJson(newValueJson)
                        .setNewValueDisplay(newValueDisplay)));
    }
}
