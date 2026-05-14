package cn.iocoder.yudao.module.dcc.service.category;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.INTAUTH_FILE_CATEGORY_SYNC_CONFIG_MISSING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@Import(DccFileCategoryAdminServiceImpl.class)
class DccFileCategoryAdminServiceImplTest extends BaseDbUnitTest {

    @Resource
    private DccFileCategoryAdminServiceImpl categoryAdminService;
    @Resource
    private DccFileCategoryMapper categoryMapper;
    @MockitoBean
    private DccIntAuthFileCategoryClient intAuthFileCategoryClient;

    @Test
    void getCategoryList_syncsNewIntAuthCategoryIntoLocalTable() {
        when(intAuthFileCategoryClient.listFileCategories()).thenReturn(List.of(
                new DccIntAuthFileCategoryClient.IntAuthFileCategory(11L, "包装设计", true)
        ));

        List<DccFileCategoryDO> categories = categoryAdminService.getCategoryList();

        assertEquals(1, categories.size());
        DccFileCategoryDO category = categories.get(0);
        assertEquals("包装设计", category.getName());
        assertEquals("INTAUTH-11", category.getCode());
        assertEquals("INTAUTH:11", category.getSource());
        assertTrue(Boolean.TRUE.equals(category.getActive()));
        assertFalse(Boolean.TRUE.equals(category.getDistributionRequired()));
        assertFalse(Boolean.TRUE.equals(category.getTrainingRequired()));
    }

    @Test
    void getCategoryList_reusesSameNameLocalCategoryAndPreservesGovernanceFields() {
        DccFileCategoryDO localCategory = createCategory("PACK-001", "包装设计", "LOCAL");
        localCategory.setDescription("keep-desc");
        localCategory.setRemark("keep-remark");
        localCategory.setDistributionRequired(Boolean.TRUE);
        localCategory.setTrainingRequired(Boolean.TRUE);
        categoryMapper.updateById(localCategory);

        when(intAuthFileCategoryClient.listFileCategories()).thenReturn(List.of(
                new DccIntAuthFileCategoryClient.IntAuthFileCategory(11L, "包装设计", true)
        ));

        List<DccFileCategoryDO> categories = categoryAdminService.getCategoryList();

        assertEquals(1, categories.size());
        DccFileCategoryDO synced = categoryMapper.selectById(localCategory.getId());
        assertEquals(localCategory.getId(), synced.getId());
        assertEquals("PACK-001", synced.getCode());
        assertEquals("INTAUTH:11", synced.getSource());
        assertEquals("keep-desc", synced.getDescription());
        assertEquals("keep-remark", synced.getRemark());
        assertTrue(Boolean.TRUE.equals(synced.getDistributionRequired()));
        assertTrue(Boolean.TRUE.equals(synced.getTrainingRequired()));
    }

    @Test
    void getCategoryList_disablesMappedCategoryMissingFromIntAuth() {
        DccFileCategoryDO mappedCategory = createCategory("INTAUTH-11", "包装设计", "INTAUTH:11");
        mappedCategory.setActive(Boolean.TRUE);
        categoryMapper.updateById(mappedCategory);

        when(intAuthFileCategoryClient.listFileCategories()).thenReturn(List.of());

        List<DccFileCategoryDO> categories = categoryAdminService.getCategoryList();

        assertEquals(1, categories.size());
        DccFileCategoryDO disabled = categoryMapper.selectById(mappedCategory.getId());
        assertFalse(Boolean.TRUE.equals(disabled.getActive()));
    }

    @Test
    void getCategoryList_duplicateSameNameLocalCategories_failFast() {
        createCategory("PACK-001", "包装设计", "LOCAL");
        createCategory("PACK-002", "包装设计", "LOCAL");
        when(intAuthFileCategoryClient.listFileCategories()).thenReturn(List.of(
                new DccIntAuthFileCategoryClient.IntAuthFileCategory(11L, "包装设计", true)
        ));

        assertServiceException(categoryAdminService::getCategoryList, INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS);
    }

    @Test
    void getCategoryList_missingIntAuthConfig_failFast() {
        when(intAuthFileCategoryClient.listFileCategories())
                .thenThrow(cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil
                        .exception(INTAUTH_FILE_CATEGORY_SYNC_CONFIG_MISSING, "yudao.dcc.int-auth.internal-service-token"));

        assertServiceException(categoryAdminService::getCategoryList, INTAUTH_FILE_CATEGORY_SYNC_CONFIG_MISSING);
    }

    private DccFileCategoryDO createCategory(String code, String name, String source) {
        DccFileCategoryDO category = DccFileCategoryDO.builder()
                .id(randomLongId())
                .code(code)
                .name(name)
                .parentId(null)
                .active(Boolean.TRUE)
                .sort(1)
                .source(source)
                .remark("seed")
                .description("desc")
                .distributionRequired(Boolean.FALSE)
                .trainingRequired(Boolean.FALSE)
                .build();
        categoryMapper.insert(category);
        return category;
    }

}
