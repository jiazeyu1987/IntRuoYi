package cn.iocoder.yudao.module.dcc.service.category;

import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryDirectoryBindingSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccFileCategorySaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_DIRECTORY_NOT_EXISTS;

@Service
@Validated
public class DccFileCategoryAdminServiceImpl implements DccFileCategoryAdminService {

    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccCategoryDirectoryBindingMapper bindingMapper;
    @Resource
    private DccFileDirectoryMapper directoryMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCategory(DccFileCategorySaveReqVO reqVO) {
        DccFileCategoryDO category = BeanUtils.toBean(reqVO, DccFileCategoryDO.class);
        categoryMapper.insert(category);
        return category.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCategory(DccFileCategorySaveReqVO reqVO) {
        validateCategoryExists(reqVO.getId());
        categoryMapper.updateById(BeanUtils.toBean(reqVO, DccFileCategoryDO.class));
    }

    @Override
    public DccFileCategoryDO getCategory(Long id) {
        return validateCategoryExists(id);
    }

    @Override
    public List<DccFileCategoryDO> getCategoryList() {
        return categoryMapper.selectList();
    }

    @Override
    public Map<Long, Long> getCategoryDirectoryBindingMap() {
        return convertMap(bindingMapper.selectList(), DccCategoryDirectoryBindingDO::getCategoryId, DccCategoryDirectoryBindingDO::getDirectoryId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DccCategoryDirectoryBindingDO bindDirectory(Long categoryId, DccCategoryDirectoryBindingSaveReqVO reqVO) {
        validateCategoryExists(categoryId);
        if (directoryMapper.selectById(reqVO.getDirectoryId()) == null) {
            throw exception(FILE_DIRECTORY_NOT_EXISTS);
        }
        bindingMapper.delete(DccCategoryDirectoryBindingDO::getCategoryId, categoryId);
        DccCategoryDirectoryBindingDO binding = new DccCategoryDirectoryBindingDO();
        binding.setCategoryId(categoryId);
        binding.setDirectoryId(reqVO.getDirectoryId());
        binding.setActive(reqVO.getActive());
        bindingMapper.insert(binding);
        return binding;
    }

    private DccFileCategoryDO validateCategoryExists(Long id) {
        DccFileCategoryDO category = categoryMapper.selectById(id);
        if (category == null) {
            throw exception(FILE_CATEGORY_NOT_EXISTS);
        }
        return category;
    }
}
