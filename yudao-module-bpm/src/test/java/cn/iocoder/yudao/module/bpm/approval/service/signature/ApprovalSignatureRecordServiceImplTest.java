package cn.iocoder.yudao.module.bpm.approval.service.signature;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalModuleCode;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskReviewResult;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskReviewContext;
import cn.iocoder.yudao.module.bpm.dal.dataobject.signature.BpmApprovalSignatureRecordDO;
import cn.iocoder.yudao.module.bpm.dal.mysql.signature.BpmApprovalSignatureRecordMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ApprovalSignatureRecordServiceImplTest {

    @Mock
    private BpmApprovalSignatureRecordMapper signatureRecordMapper;

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void recordReviewSignaturePersistsNativeBpmReviewSignature() {
        TenantContextHolder.setTenantId(122L);
        ApprovalSignatureRecordServiceImpl service = new ApprovalSignatureRecordServiceImpl(signatureRecordMapper);

        service.recordReviewSignature(ApprovalTaskReviewContext.of(100L, ApprovalModuleCode.BPM,
                "BPM_TASK_TODO", "task-100", "pi-100", "pi-100",
                ApprovalTaskReviewResult.APPROVE, null, "secret", false));

        BpmApprovalSignatureRecordDO record = captureInsertedRecord();
        assertEquals(122L, record.getTenantId());
        assertEquals("BPM", record.getModuleCode());
        assertEquals("BPM_TASK_TODO", record.getSourceTaskType());
        assertEquals("task-100", record.getSourceTaskId());
        assertEquals("pi-100", record.getBusinessKey());
        assertEquals("pi-100", record.getProcessInstanceId());
        assertEquals(100L, record.getSignerUserId());
        assertEquals("APPROVE", record.getReviewResult());
        assertTrue(record.getPasswordVerified());
        assertNotNull(record.getSignedAt());
    }

    @Test
    void recordReviewSignaturePersistsMesFeedbackReviewSignature() {
        TenantContextHolder.setTenantId(122L);
        ApprovalSignatureRecordServiceImpl service = new ApprovalSignatureRecordServiceImpl(signatureRecordMapper);

        service.recordReviewSignature(ApprovalTaskReviewContext.of(101L, ApprovalModuleCode.MES_FEEDBACK,
                "MES_PRO_FEEDBACK", "9001", "9001", null,
                ApprovalTaskReviewResult.REJECT, "quality data missing", "secret", false));

        BpmApprovalSignatureRecordDO record = captureInsertedRecord();
        assertEquals(122L, record.getTenantId());
        assertEquals("MES_FEEDBACK", record.getModuleCode());
        assertEquals("MES_PRO_FEEDBACK", record.getSourceTaskType());
        assertEquals("9001", record.getSourceTaskId());
        assertEquals("9001", record.getBusinessKey());
        assertEquals(101L, record.getSignerUserId());
        assertEquals("REJECT", record.getReviewResult());
        assertEquals("quality data missing", record.getReason());
        assertTrue(record.getPasswordVerified());
        assertNotNull(record.getSignedAt());
    }

    private BpmApprovalSignatureRecordDO captureInsertedRecord() {
        ArgumentCaptor<BpmApprovalSignatureRecordDO> captor =
                ArgumentCaptor.forClass(BpmApprovalSignatureRecordDO.class);
        verify(signatureRecordMapper).insert(captor.capture());
        return captor.getValue();
    }
}
