package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.service.file.DccElectronicSignatureAuthorizationService;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionSignatureDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionSignatureMapper;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_SIGNATURE_NOT_AUTHORIZED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PASSWORD_INVALID;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MesProBatchRecordExecutionSignatureServiceTest extends BaseMockitoUnitTest {

    @Mock
    private AdminUserService adminUserService;
    @Mock
    private DccElectronicSignatureAuthorizationService authorizationService;
    @Mock
    private MesProBatchRecordExecutionSignatureMapper signatureMapper;

    @InjectMocks
    private MesProBatchRecordExecutionSignatureService signatureService;

    @Test
    void recordSubmitSignature_success() {
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            when(authorizationService.isElectronicSignatureEnabled(99L)).thenReturn(true);
            when(adminUserService.getUser(99L)).thenReturn(AdminUserDO.builder()
                    .id(99L)
                    .password("encoded-password")
                    .build());
            when(adminUserService.isPasswordMatch("secret", "encoded-password")).thenReturn(true);
            when(signatureMapper.insert(any(MesProBatchRecordExecutionSignatureDO.class))).thenReturn(1);

            signatureService.recordSubmitSignature(900L, "secret", "提交执行");

            ArgumentCaptor<MesProBatchRecordExecutionSignatureDO> captor =
                    ArgumentCaptor.forClass(MesProBatchRecordExecutionSignatureDO.class);
            verify(signatureMapper).insert(captor.capture());
            assertEquals(900L, captor.getValue().getExecutionId());
            assertEquals(99L, captor.getValue().getActorId());
            assertEquals("SUBMIT", captor.getValue().getActionType());
            assertEquals("PASSWORD", captor.getValue().getSignatureMode());
            assertEquals("提交执行", captor.getValue().getComment());
            assertTrue(Boolean.TRUE.equals(captor.getValue().getPasswordVerified()));
        }
    }

    @Test
    void recordSubmitSignature_rejectsWhenSignatureAuthorizationDisabled() {
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            when(authorizationService.isElectronicSignatureEnabled(99L)).thenReturn(false);

            assertServiceException(() -> signatureService.recordSubmitSignature(900L, "secret", "提交执行"),
                    PRO_BATCH_RECORD_EXECUTION_SIGNATURE_NOT_AUTHORIZED);
            verify(adminUserService, never()).getUser(99L);
            verify(signatureMapper, never()).insert(any(MesProBatchRecordExecutionSignatureDO.class));
        }
    }

    @Test
    void recordSubmitSignature_rejectsWhenPasswordDoesNotMatch() {
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            when(authorizationService.isElectronicSignatureEnabled(99L)).thenReturn(true);
            when(adminUserService.getUser(99L)).thenReturn(AdminUserDO.builder()
                    .id(99L)
                    .password("encoded-password")
                    .build());
            when(adminUserService.isPasswordMatch("wrong", "encoded-password")).thenReturn(false);

            assertServiceException(() -> signatureService.recordSubmitSignature(900L, "wrong", "提交执行"),
                    PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PASSWORD_INVALID);
            verify(signatureMapper, never()).insert(any(MesProBatchRecordExecutionSignatureDO.class));
        }
    }

    @Test
    void recordSubmitSignature_insertFailure_isExplicit() {
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            when(authorizationService.isElectronicSignatureEnabled(99L)).thenReturn(true);
            when(adminUserService.getUser(99L)).thenReturn(AdminUserDO.builder()
                    .id(99L)
                    .password("encoded-password")
                    .build());
            when(adminUserService.isPasswordMatch(eq("secret"), eq("encoded-password"))).thenReturn(true);
            when(signatureMapper.insert(any(MesProBatchRecordExecutionSignatureDO.class))).thenReturn(0);

            assertServiceException(() -> signatureService.recordSubmitSignature(900L, "secret", "提交执行"),
                    PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
    }

    @Test
    void attachSubmitSignatureProcessInstance_updatesPersistedSubmitSignature() {
        when(signatureMapper.selectById(501L)).thenReturn(MesProBatchRecordExecutionSignatureDO.builder()
                .id(501L)
                .executionId(900L)
                .actionType("SUBMIT")
                .build());
        when(signatureMapper.updateById(any(MesProBatchRecordExecutionSignatureDO.class))).thenReturn(1);

        signatureService.attachSubmitSignatureProcessInstance(501L, 900L, "process-submit");

        ArgumentCaptor<MesProBatchRecordExecutionSignatureDO> captor =
                ArgumentCaptor.forClass(MesProBatchRecordExecutionSignatureDO.class);
        verify(signatureMapper).updateById(captor.capture());
        assertEquals(501L, captor.getValue().getId());
        assertEquals("process-submit", captor.getValue().getProcessInstanceId());
    }

    @Test
    void attachSubmitSignatureProcessInstance_mismatchFailsFastWithoutUpdate() {
        when(signatureMapper.selectById(501L)).thenReturn(MesProBatchRecordExecutionSignatureDO.builder()
                .id(501L)
                .executionId(901L)
                .actionType("SUBMIT")
                .build());

        assertServiceException(() -> signatureService.attachSubmitSignatureProcessInstance(501L, 900L, "process-submit"),
                PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        verify(signatureMapper, never()).updateById(any(MesProBatchRecordExecutionSignatureDO.class));
    }
}
