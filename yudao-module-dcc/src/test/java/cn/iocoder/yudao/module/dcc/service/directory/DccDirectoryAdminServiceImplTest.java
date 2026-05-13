package cn.iocoder.yudao.module.dcc.service.directory;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryAccessRuleSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectorySaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccDirectoryAccessRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.enums.DccAccessSubjectTypeEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertPojoEquals;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Import(DccDirectoryAdminServiceImpl.class)
class DccDirectoryAdminServiceImplTest extends BaseDbUnitTest {

    @Resource
    private DccDirectoryAdminServiceImpl directoryAdminService;
    @Resource
    private DccFileDirectoryMapper directoryMapper;
    @Resource
    private DccDirectoryAccessRuleMapper accessRuleMapper;

    @Test
    void testCreateDirectoryAndGetTree_success() {
        DccDirectorySaveReqVO rootReqVO = new DccDirectorySaveReqVO();
        rootReqVO.setCode("QUALITY_ROOT");
        rootReqVO.setName("质量体系");
        rootReqVO.setParentId(null);
        rootReqVO.setActive(Boolean.TRUE);
        rootReqVO.setSort(1);
        rootReqVO.setRemark("root");

        Long rootId = directoryAdminService.createDirectory(rootReqVO);
        assertNotNull(rootId);

        DccDirectorySaveReqVO childReqVO = new DccDirectorySaveReqVO();
        childReqVO.setCode("SOP_LIBRARY");
        childReqVO.setName("SOP库");
        childReqVO.setParentId(rootId);
        childReqVO.setActive(Boolean.TRUE);
        childReqVO.setSort(10);
        childReqVO.setRemark("child");
        directoryAdminService.createDirectory(childReqVO);

        List<DccFileDirectoryDO> roots = directoryAdminService.getDirectoryTree();

        assertEquals(1, roots.size());
        DccFileDirectoryDO dbRoot = directoryMapper.selectById(rootId);
        assertPojoEquals(BeanUtils.toBean(rootReqVO, DccFileDirectoryDO.class), dbRoot,
                "id", "createTime", "updateTime", "creator", "updater", "deleted");
        assertEquals("QUALITY_ROOT", roots.get(0).getCode());
    }

    @Test
    void testReplaceAccessRules_success() {
        DccFileDirectoryDO directory = DccFileDirectoryDO.builder()
                .id(randomLongId())
                .code("FORM_LIBRARY")
                .name("表单库")
                .parentId(null)
                .active(Boolean.TRUE)
                .sort(1)
                .remark("dir")
                .build();
        directoryMapper.insert(directory);

        DccDirectoryAccessRuleSaveReqVO saveReqVO = new DccDirectoryAccessRuleSaveReqVO();
        saveReqVO.setDirectoryId(directory.getId());
        saveReqVO.setSubjectType(DccAccessSubjectTypeEnum.USER.getType());
        saveReqVO.setSubjectId(100L);
        saveReqVO.setCanQuery(Boolean.TRUE);
        saveReqVO.setCanPreview(Boolean.TRUE);
        saveReqVO.setCanDownload(Boolean.FALSE);
        saveReqVO.setActive(Boolean.TRUE);
        saveReqVO.setChangeReason("seed");

        directoryAdminService.replaceAccessRules(directory.getId(), List.of(saveReqVO));

        List<DccDirectoryAccessRuleDO> rules = accessRuleMapper.selectList(DccDirectoryAccessRuleDO::getDirectoryId, directory.getId());
        assertEquals(1, rules.size());
        assertEquals(Boolean.TRUE, rules.get(0).getCanPreview());
        assertEquals(Boolean.FALSE, rules.get(0).getCanDownload());
    }
}
