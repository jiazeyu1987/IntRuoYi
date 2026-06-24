package cn.iocoder.yudao.module.dcc.signature.portal;

import cn.iocoder.yudao.module.bpm.service.task.BpmTaskService;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileSignatureMapper;
import cn.iocoder.yudao.module.dcc.signature.service.portal.DccSignatureGovernancePortalAdapter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class DccSignatureGovernancePortalAdapterTest {

    @Test
    void secondaryRouteUsesUnifiedApprovalCenterSignaturePendingView() {
        DccSignatureGovernancePortalAdapter adapter = new DccSignatureGovernancePortalAdapter(
                mock(BpmTaskService.class),
                mock(DccControlledFileSignatureMapper.class));

        assertEquals("签名待处理", adapter.getSecondaryRouteLabel());
        assertEquals("/approval-center?moduleCode=DCC&viewType=SIGNATURE_PENDING", adapter.getSecondaryRoute());
    }
}
