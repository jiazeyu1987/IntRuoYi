package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.bpm.formcenter.model.BusinessActionContext;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccFileCategoryPermissionActionEnum;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Map;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_OBSOLETE_NOT_ALLOWED;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileObsoleteFormLifecycleAdapterTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private DccControlledFileCategoryPermissionSupport permissionSupport;
    @Mock
    private DccControlledFileFormActionPendingService pendingService;

    @InjectMocks
    private DccControlledFileObsoleteFormLifecycleAdapter adapter;

    @Test
    void supportsOnlyDccControlledFileObsolete() {
        assertTrue(adapter.supports(context("DCC", "CONTROLLED_FILE", "OBSOLETE")));
        assertFalse(adapter.supports(context("DCC", "CONTROLLED_FILE", "UPLOAD")));
        assertFalse(adapter.supports(context("MES", "CONTROLLED_FILE", "OBSOLETE")));
    }

    @Test
    void preflightActiveFileWithPermissionRequiresNoOpenPendingAction() {
        when(controlledFileMapper.selectById(900L)).thenReturn(DccControlledFileDO.builder()
                .id(900L)
                .categoryId(10L)
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.OBSOLETE))
                .thenReturn(true);

        adapter.preflight(context("DCC", "CONTROLLED_FILE", "OBSOLETE"), 99L, Map.of());

        verify(pendingService).requireNoOpenObsoleteAction(900L);
    }

    @Test
    void preflightNonActiveFileFailsBeforePendingCheck() {
        when(controlledFileMapper.selectById(900L)).thenReturn(DccControlledFileDO.builder()
                .id(900L)
                .categoryId(10L)
                .status(DccControlledFileStatusEnum.SUPERSEDED.getStatus())
                .build());

        assertServiceException(() -> adapter.preflight(context("DCC", "CONTROLLED_FILE", "OBSOLETE"), 99L, Map.of()),
                CONTROLLED_FILE_OBSOLETE_NOT_ALLOWED);
    }

    private BusinessActionContext context(String systemCode, String objectType, String actionCode) {
        return BusinessActionContext.builder()
                .tenantId(122L)
                .dataDomain(systemCode)
                .systemCode(systemCode)
                .objectType(objectType)
                .objectId("900")
                .objectVersion("V1.0")
                .actionCode(actionCode)
                .objectState("ACTIVE")
                .build();
    }
}
