package cn.iocoder.yudao.module.dcc.service.category;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryDirectoryBindingSaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.INTAUTH_FILE_CATEGORY_SYNC_CONFIG_MISSING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Import(DccFileCategoryAdminServiceImpl.class)
class DccFileCategoryAdminServiceImplTest extends BaseDbUnitTest {

    @Resource
    private DccFileCategoryAdminServiceImpl categoryAdminService;
    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccCategoryDirectoryBindingMapper bindingMapper;
    @Resource
    private DccFileDirectoryMapper directoryMapper;
    @Resource
    private DataSource dataSource;
    @MockitoBean
    private DccIntAuthFileCategoryClient intAuthFileCategoryClient;

    @Test
    void getCategoryList_readsLocalTableWithoutCallingIntAuth() {
        createCategory("LOCAL-SOP", "SOP", "LOCAL", true, 1);

        List<DccFileCategoryDO> categories = categoryAdminService.getCategoryList();

        assertEquals(1, categories.size());
        assertEquals("SOP", categories.get(0).getName());
        verifyNoInteractions(intAuthFileCategoryClient);
    }

    @Test
    void importCategoriesFromIntAuth_createsMissingLocalCategory() {
        when(intAuthFileCategoryClient.listFileCategories()).thenReturn(List.of(
                new DccIntAuthFileCategoryClient.IntAuthFileCategory(11L, "QA", true, true)
        ));

        DccFileCategoryImportResult result = categoryAdminService.importCategoriesFromIntAuth();

        assertEquals(1, result.getTotalCount());
        assertEquals(1, result.getCreatedCount());
        assertEquals(0, result.getAdoptedCount());
        assertEquals(0, result.getUpdatedCount());
        List<DccFileCategoryDO> categories = categoryMapper.selectList();
        assertEquals(1, categories.size());
        assertEquals("INTAUTH-11", categories.get(0).getCode());
        assertEquals("INTAUTH:11", categories.get(0).getSource());
        assertEquals("QA", categories.get(0).getName());
        assertTrue(Boolean.TRUE.equals(categories.get(0).getActive()));
    }

    @Test
    void importCategoriesFromIntAuth_reusesSameNameLocalCategoryAndPreservesBinding() {
        DccFileCategoryDO localCategory = createCategory("LOCAL-SOP", "SOP", "LOCAL", true, 5);
        bindingMapper.insert(DccCategoryDirectoryBindingDO.builder()
                .id(randomLongId())
                .categoryId(localCategory.getId())
                .directoryId(88L)
                .active(Boolean.TRUE)
                .build());

        when(intAuthFileCategoryClient.listFileCategories()).thenReturn(List.of(
                new DccIntAuthFileCategoryClient.IntAuthFileCategory(11L, "SOP", false, true)
        ));

        DccFileCategoryImportResult result = categoryAdminService.importCategoriesFromIntAuth();

        assertEquals(1, result.getAdoptedCount());
        DccFileCategoryDO category = categoryMapper.selectById(localCategory.getId());
        assertEquals("LOCAL-SOP", category.getCode());
        assertEquals("INTAUTH:11", category.getSource());
        assertEquals(1, bindingMapper.selectList(DccCategoryDirectoryBindingDO::getCategoryId, localCategory.getId()).size());
    }

    @Test
    void importCategoriesFromIntAuth_updatesMappedCategory() {
        DccFileCategoryDO importedCategory = createCategory("INTAUTH-11", "Old Name", "INTAUTH:11", false, 3);

        when(intAuthFileCategoryClient.listFileCategories()).thenReturn(List.of(
                new DccIntAuthFileCategoryClient.IntAuthFileCategory(11L, "New Name", true, true)
        ));

        DccFileCategoryImportResult result = categoryAdminService.importCategoriesFromIntAuth();

        assertEquals(1, result.getUpdatedCount());
        DccFileCategoryDO category = categoryMapper.selectById(importedCategory.getId());
        assertEquals("New Name", category.getName());
        assertTrue(Boolean.TRUE.equals(category.getActive()));
    }

    @Test
    void importCategoriesFromIntAuth_duplicateSameNameLocalCategory_failFast() {
        createCategory("LOCAL-SOP-1", "SOP", "LOCAL", true, 1);
        createCategory("LOCAL-SOP-2", "SOP", "LOCAL", true, 2);

        when(intAuthFileCategoryClient.listFileCategories()).thenReturn(List.of(
                new DccIntAuthFileCategoryClient.IntAuthFileCategory(11L, "SOP", true, true)
        ));

        assertServiceException(categoryAdminService::importCategoriesFromIntAuth, INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS);
    }

    @Test
    void importCategoriesFromIntAuth_missingIntAuthConfig_failFast() {
        when(intAuthFileCategoryClient.listFileCategories())
                .thenThrow(exception(INTAUTH_FILE_CATEGORY_SYNC_CONFIG_MISSING, "yudao.dcc.int-auth.internal-service-token"));

        assertServiceException(categoryAdminService::importCategoriesFromIntAuth, INTAUTH_FILE_CATEGORY_SYNC_CONFIG_MISSING);
    }

    @Test
    void bindDirectory_rebindingWithHistoricalDeletedBinding_doesNotHitDuplicateKey() {
        DccFileCategoryDO category = createCategory("LOCAL-SOP", "SOP", "LOCAL", true, 1);
        DccFileDirectoryDO directory = createDirectory("DIR-001", "Root Directory", null, 1);
        DccCategoryDirectoryBindingSaveReqVO reqVO = new DccCategoryDirectoryBindingSaveReqVO();
        reqVO.setDirectoryId(directory.getId());
        reqVO.setActive(Boolean.TRUE);

        insertHistoricalDeletedBinding(category.getId(), directory.getId());

        categoryAdminService.bindDirectory(category.getId(), reqVO);

        List<DccCategoryDirectoryBindingDO> bindings = bindingMapper.selectList(
                DccCategoryDirectoryBindingDO::getCategoryId, category.getId());
        assertEquals(1, bindings.size());
        assertEquals(directory.getId(), bindings.get(0).getDirectoryId());
        assertTrue(Boolean.TRUE.equals(bindings.get(0).getActive()));
    }

    private DccFileCategoryDO createCategory(String code, String name, String source, boolean active, int sort) {
        DccFileCategoryDO category = DccFileCategoryDO.builder()
                .id(randomLongId())
                .code(code)
                .name(name)
                .parentId(null)
                .active(active)
                .sort(sort)
                .source(source)
                .remark("seed")
                .description(code + "-DESC")
                .distributionRequired(Boolean.FALSE)
                .trainingRequired(Boolean.FALSE)
                .build();
        categoryMapper.insert(category);
        return category;
    }

    private DccFileDirectoryDO createDirectory(String code, String name, Long parentId, int sort) {
        DccFileDirectoryDO directory = DccFileDirectoryDO.builder()
                .id(randomLongId())
                .code(code)
                .name(name)
                .parentId(parentId)
                .active(Boolean.TRUE)
                .sort(sort)
                .remark("seed")
                .build();
        directoryMapper.insert(directory);
        return directory;
    }

    private void insertHistoricalDeletedBinding(Long categoryId, Long directoryId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO dcc_category_directory_binding
                         (id, category_id, directory_id, active, tenant_id, create_time, update_time, creator, updater, deleted)
                     VALUES
                         (?, ?, ?, ?, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', ?)
                     """)) {
            statement.setLong(1, randomLongId());
            statement.setLong(2, categoryId);
            statement.setLong(3, directoryId);
            statement.setBoolean(4, true);
            statement.setBoolean(5, true);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new RuntimeException(ex);
        }
    }

}
