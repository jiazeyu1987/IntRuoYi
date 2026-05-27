package cn.iocoder.yudao.module.dcc.controller.admin.directory;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryAccessRuleRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.service.directory.DccDirectoryAdminService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class DccDirectoryControllerTest extends BaseMockitoUnitTest {

    @InjectMocks
    private DccDirectoryController directoryController;

    @Mock
    private DccDirectoryAdminService directoryAdminService;

    @Test
    void getAccessRules_returnsStringSubjectTypeForRestoredNasRules() {
        DccDirectoryAccessRuleDO rule = DccDirectoryAccessRuleDO.builder()
                .id(7001L)
                .directoryId(9001L)
                .subjectType("USER")
                .subjectId(1101L)
                .canQuery(Boolean.TRUE)
                .canPreview(Boolean.TRUE)
                .canDownload(Boolean.FALSE)
                .active(Boolean.TRUE)
                .changeReason("restore from NAS ACL snapshot")
                .build();
        when(directoryAdminService.getAccessRules(9001L)).thenReturn(List.of(rule));

        CommonResult<List<DccDirectoryAccessRuleRespVO>> result = directoryController.getAccessRules(9001L);

        assertEquals("USER", result.getData().get(0).getSubjectType());
    }

}
