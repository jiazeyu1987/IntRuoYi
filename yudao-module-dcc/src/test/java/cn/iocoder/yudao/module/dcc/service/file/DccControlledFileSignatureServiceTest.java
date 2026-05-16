package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileSignatureDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileSignatureMapper;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SIGNATURE_NOT_AUTHORIZED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SIGNATURE_PERSIST_FAILED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_TASK_PASSWORD_INVALID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileSignatureServiceTest extends BaseMockitoUnitTest {

    @Mock
    private AdminUserService adminUserService;
    @Mock
    private DccControlledFileSignatureMapper signatureMapper;
    @Mock
    private DccElectronicSignatureAuthorizationService electronicSignatureAuthorizationService;

    @InjectMocks
    private DccSignatureVerificationServiceImpl signatureVerificationService;

    @Test
    void verifyPasswordAndCreateSignature_success() {
        when(electronicSignatureAuthorizationService.isElectronicSignatureEnabled(99L)).thenReturn(true);
        when(adminUserService.getUser(99L)).thenReturn(AdminUserDO.builder()
                .id(99L)
                .password("encoded-password")
                .build());
        when(adminUserService.isPasswordMatch("secret", "encoded-password")).thenReturn(true);
        when(signatureMapper.insert(org.mockito.ArgumentMatchers.any(DccControlledFileSignatureDO.class))).thenReturn(1);

        signatureVerificationService.verifyPasswordAndCreateSignature(99L, 900L, "task-1", "APPROVE", "secret", "looks good");

        ArgumentCaptor<DccControlledFileSignatureDO> signatureCaptor = ArgumentCaptor.forClass(DccControlledFileSignatureDO.class);
        verify(signatureMapper).insert(signatureCaptor.capture());
        assertEquals(900L, signatureCaptor.getValue().getControlledFileId());
        assertEquals("task-1", signatureCaptor.getValue().getTaskId());
        assertEquals(99L, signatureCaptor.getValue().getActorId());
        assertEquals("APPROVE", signatureCaptor.getValue().getActionType());
        assertEquals("looks good", signatureCaptor.getValue().getComment());
        assertTrue(Boolean.TRUE.equals(signatureCaptor.getValue().getPasswordVerified()));
    }

    @Test
    void verifyPasswordAndCreateSignature_wrongPassword_rejects() {
        when(electronicSignatureAuthorizationService.isElectronicSignatureEnabled(99L)).thenReturn(true);
        when(adminUserService.getUser(99L)).thenReturn(AdminUserDO.builder()
                .id(99L)
                .password("encoded-password")
                .build());
        when(adminUserService.isPasswordMatch("wrong", "encoded-password")).thenReturn(false);

        assertServiceException(() -> signatureVerificationService.verifyPasswordAndCreateSignature(
                99L, 900L, "task-1", "APPROVE", "wrong", "no"), CONTROLLED_FILE_TASK_PASSWORD_INVALID);
        verify(signatureMapper, never()).insert(org.mockito.ArgumentMatchers.any(DccControlledFileSignatureDO.class));
    }

    @Test
    void verifyPasswordAndCreateSignature_insertFailure_isExplicit() {
        when(electronicSignatureAuthorizationService.isElectronicSignatureEnabled(99L)).thenReturn(true);
        when(adminUserService.getUser(99L)).thenReturn(AdminUserDO.builder()
                .id(99L)
                .password("encoded-password")
                .build());
        when(adminUserService.isPasswordMatch(eq("secret"), eq("encoded-password"))).thenReturn(true);
        when(signatureMapper.insert(org.mockito.ArgumentMatchers.any(DccControlledFileSignatureDO.class))).thenReturn(0);

        assertServiceException(() -> signatureVerificationService.verifyPasswordAndCreateSignature(
                99L, 900L, "task-1", "REJECT", "secret", "fail"), CONTROLLED_FILE_SIGNATURE_PERSIST_FAILED);
    }

    @Test
    void verifyPasswordAndCreateSignature_signatureAuthorizationDisabled_rejects() {
        when(electronicSignatureAuthorizationService.isElectronicSignatureEnabled(99L)).thenReturn(false);

        assertServiceException(() -> signatureVerificationService.verifyPasswordAndCreateSignature(
                99L, 900L, "task-1", "APPROVE", "secret", "no auth"), CONTROLLED_FILE_SIGNATURE_NOT_AUTHORIZED);
        verify(adminUserService, never()).getUser(99L);
        verify(signatureMapper, never()).insert(org.mockito.ArgumentMatchers.any(DccControlledFileSignatureDO.class));
    }
}
