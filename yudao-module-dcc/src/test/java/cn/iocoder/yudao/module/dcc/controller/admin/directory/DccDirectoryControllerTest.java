package cn.iocoder.yudao.module.dcc.controller.admin.directory;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryAccessRuleRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryDeleteSubtreeReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryDeleteSubtreeRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.service.directory.DccDirectoryDeleteSubtreeResult;
import cn.iocoder.yudao.module.dcc.service.directory.DccDirectoryAdminService;
import cn.iocoder.yudao.module.dcc.service.directory.DccVisibleDirectoryNode;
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
    void getChildren_returnsOnlyDirectVisibleChildrenWithHasChildrenFlag() {
        when(directoryAdminService.listVisibleChildDirectories(null, null)).thenReturn(List.of(
                new DccVisibleDirectoryNode(directory(10L, null, "体系文件"), true, "体系文件"),
                new DccVisibleDirectoryNode(directory(11L, null, "DMR"), false, "DMR")));

        CommonResult<List<DccDirectoryRespVO>> result = directoryController.getDirectoryChildren(null);

        assertEquals(2, result.getData().size());
        assertEquals(10L, result.getData().get(0).getId());
        assertEquals(Boolean.TRUE, result.getData().get(0).getHasChildren());
        assertEquals("体系文件", result.getData().get(0).getDirectoryPath());
        assertEquals(Boolean.FALSE, result.getData().get(1).getHasChildren());
    }

    @Test
    void search_returnsVisibleFlatDirectoriesWithPath() {
        when(directoryAdminService.searchVisibleDirectories(null, "图纸", 50)).thenReturn(List.of(
                new DccVisibleDirectoryNode(directory(21L, 20L, "图纸"), false, "DMR/图纸")));

        CommonResult<List<DccDirectoryRespVO>> result = directoryController.searchDirectories(" 图纸 ", 50);

        assertEquals(1, result.getData().size());
        assertEquals(21L, result.getData().get(0).getId());
        assertEquals("DMR/图纸", result.getData().get(0).getDirectoryPath());
    }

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

    @Test
    void deleteSubtree_trimsConfirmTextAndReturnsSummary() {
        DccDirectoryDeleteSubtreeReqVO reqVO = new DccDirectoryDeleteSubtreeReqVO();
        reqVO.setConfirmText(" PROD ");
        when(directoryAdminService.deleteDirectorySubtree(9001L, " PROD "))
                .thenReturn(new DccDirectoryDeleteSubtreeResult(2, 3, 1, 6));

        CommonResult<DccDirectoryDeleteSubtreeRespVO> result = directoryController.deleteSubtree(9001L, reqVO);

        assertEquals(2, result.getData().getDirectoryCount());
        assertEquals(3, result.getData().getControlledFileCount());
        assertEquals(1, result.getData().getMasterCount());
        assertEquals(6, result.getData().getInfraFileCount());
    }

    private cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO directory(Long id,
                                                                                              Long parentId,
                                                                                              String name) {
        return cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO.builder()
                .id(id)
                .parentId(parentId)
                .code("DIR-" + id)
                .name(name)
                .active(Boolean.TRUE)
                .sort(1)
                .build();
    }

}
