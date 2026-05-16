package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccElectronicSignatureAuthorizationDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccElectronicSignatureAuthorizationMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccElectronicSignatureAuthorizationServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccElectronicSignatureAuthorizationMapper authorizationMapper;

    @InjectMocks
    private DccElectronicSignatureAuthorizationServiceImpl service;

    @Test
    void isElectronicSignatureEnabled_defaultsTrueWhenMissingConfig() {
        when(authorizationMapper.selectByUserId(99L)).thenReturn(null);

        assertTrue(service.isElectronicSignatureEnabled(99L));
    }

    @Test
    void updateAuthorization_insertsDisabledRecordForFirstConfig() {
        when(authorizationMapper.selectByUserId(99L)).thenReturn(null);
        when(authorizationMapper.insert(any(DccElectronicSignatureAuthorizationDO.class))).thenReturn(1);

        service.updateAuthorization(99L, false);

        ArgumentCaptor<DccElectronicSignatureAuthorizationDO> captor =
                ArgumentCaptor.forClass(DccElectronicSignatureAuthorizationDO.class);
        verify(authorizationMapper).insert(captor.capture());
        assertTrue(captor.getValue().getUserId().equals(99L));
        assertFalse(Boolean.TRUE.equals(captor.getValue().getElectronicSignatureEnabled()));
    }
}
