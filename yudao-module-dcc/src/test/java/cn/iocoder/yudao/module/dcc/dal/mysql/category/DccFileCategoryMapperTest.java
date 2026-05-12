package cn.iocoder.yudao.module.dcc.dal.mysql.category;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertPojoEquals;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class DccFileCategoryMapperTest extends BaseDbUnitTest {

    @Resource
    private DccFileCategoryMapper categoryMapper;

    @Test
    void testInsertAndSelectById() {
        DccFileCategoryDO category = new DccFileCategoryDO();
        category.setId(randomLongId());
        category.setCode("SOP");
        category.setName("作业指导书");
        category.setParentId(null);
        category.setActive(Boolean.TRUE);
        category.setSort(1);
        category.setSource("LOCAL");
        category.setRemark("seed");

        categoryMapper.insert(category);

        DccFileCategoryDO dbCategory = categoryMapper.selectById(category.getId());
        assertNotNull(dbCategory);
        assertPojoEquals(category, dbCategory, "createTime", "updateTime", "creator", "updater", "deleted");
    }

    @Test
    void testSelectById_notExists() {
        assertNull(categoryMapper.selectById(randomLongId()));
    }
}
