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
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_DIRECTORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS;

@Service
@Validated
public class DccFileCategoryAdminServiceImpl implements DccFileCategoryAdminService {

    private static final String INTAUTH_SOURCE_PREFIX = "INTAUTH:";
    private static final String INTAUTH_CODE_PREFIX = "INTAUTH-";

    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccCategoryDirectoryBindingMapper bindingMapper;
    @Resource
    private DccFileDirectoryMapper directoryMapper;
    @Resource
    private DccIntAuthFileCategoryClient intAuthFileCategoryClient;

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
    @Transactional(rollbackFor = Exception.class)
    public List<DccFileCategoryDO> getCategoryList() {
        syncCategoriesFromIntAuth(intAuthFileCategoryClient.listFileCategories());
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

    private void syncCategoriesFromIntAuth(List<DccIntAuthFileCategoryClient.IntAuthFileCategory> intAuthCategories) {
        List<DccFileCategoryDO> localCategories = categoryMapper.selectList();
        Map<Long, DccFileCategoryDO> mappedCategories = buildMappedCategories(localCategories);
        Map<String, List<DccFileCategoryDO>> unmappedCategoriesByName = localCategories.stream()
                .filter(item -> parseIntAuthSourceId(item.getSource()) == null)
                .collect(Collectors.groupingBy(item -> normalizeName(item.getName())));
        int nextSort = localCategories.stream()
                .map(DccFileCategoryDO::getSort)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);
        Set<Long> activeSourceIds = intAuthCategories.stream()
                .map(DccIntAuthFileCategoryClient.IntAuthFileCategory::id)
                .collect(Collectors.toSet());

        for (DccIntAuthFileCategoryClient.IntAuthFileCategory intAuthCategory : intAuthCategories) {
            DccFileCategoryDO mappedCategory = mappedCategories.get(intAuthCategory.id());
            if (mappedCategory != null) {
                updateSyncedCategory(mappedCategory, intAuthCategory);
                continue;
            }

            List<DccFileCategoryDO> sameNameCategories = unmappedCategoriesByName
                    .getOrDefault(normalizeName(intAuthCategory.name()), List.of());
            if (sameNameCategories.size() > 1) {
                throw exception(INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS, intAuthCategory.name());
            }
            if (sameNameCategories.size() == 1) {
                adoptExistingLocalCategory(sameNameCategories.get(0), intAuthCategory);
                continue;
            }

            nextSort += 1;
            createSyncedCategory(intAuthCategory, nextSort);
        }

        localCategories.stream()
                .filter(item -> {
                    Long sourceId = parseIntAuthSourceId(item.getSource());
                    return sourceId != null && !activeSourceIds.contains(sourceId) && Boolean.TRUE.equals(item.getActive());
                })
                .forEach(item -> categoryMapper.updateById(DccFileCategoryDO.builder()
                        .id(item.getId())
                        .active(Boolean.FALSE)
                        .build()));
    }

    private Map<Long, DccFileCategoryDO> buildMappedCategories(List<DccFileCategoryDO> localCategories) {
        Map<Long, List<DccFileCategoryDO>> groupedBySourceId = localCategories.stream()
                .filter(item -> parseIntAuthSourceId(item.getSource()) != null)
                .collect(Collectors.groupingBy(item -> parseIntAuthSourceId(item.getSource())));
        groupedBySourceId.forEach((sourceId, categories) -> {
            if (categories.size() > 1) {
                throw exception(INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS, String.valueOf(sourceId));
            }
        });
        return groupedBySourceId.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().get(0)));
    }

    private void updateSyncedCategory(DccFileCategoryDO existingCategory,
                                      DccIntAuthFileCategoryClient.IntAuthFileCategory intAuthCategory) {
        categoryMapper.updateById(DccFileCategoryDO.builder()
                .id(existingCategory.getId())
                .name(intAuthCategory.name())
                .active(intAuthCategory.active())
                .source(buildIntAuthSource(intAuthCategory.id()))
                .build());
    }

    private void adoptExistingLocalCategory(DccFileCategoryDO existingCategory,
                                            DccIntAuthFileCategoryClient.IntAuthFileCategory intAuthCategory) {
        categoryMapper.updateById(DccFileCategoryDO.builder()
                .id(existingCategory.getId())
                .name(intAuthCategory.name())
                .active(intAuthCategory.active())
                .source(buildIntAuthSource(intAuthCategory.id()))
                .build());
    }

    private void createSyncedCategory(DccIntAuthFileCategoryClient.IntAuthFileCategory intAuthCategory, int sort) {
        DccFileCategoryDO category = DccFileCategoryDO.builder()
                .code(INTAUTH_CODE_PREFIX + intAuthCategory.id())
                .name(intAuthCategory.name())
                .parentId(null)
                .active(intAuthCategory.active())
                .sort(sort)
                .source(buildIntAuthSource(intAuthCategory.id()))
                .remark("Synchronized from IntAuth")
                .description(null)
                .distributionRequired(Boolean.FALSE)
                .trainingRequired(Boolean.FALSE)
                .build();
        categoryMapper.insert(category);
    }

    private Long parseIntAuthSourceId(String source) {
        if (source == null || !source.startsWith(INTAUTH_SOURCE_PREFIX)) {
            return null;
        }
        try {
            return Long.parseLong(source.substring(INTAUTH_SOURCE_PREFIX.length()));
        } catch (NumberFormatException ex) {
            throw exception(INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS, source);
        }
    }

    private String buildIntAuthSource(Long sourceId) {
        return INTAUTH_SOURCE_PREFIX + sourceId;
    }

    private String normalizeName(String name) {
        return name == null ? "" : name.trim();
    }
}
