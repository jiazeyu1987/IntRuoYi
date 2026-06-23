package cn.iocoder.yudao.module.dcc.service.category;

import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryDirectoryBindingSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccFileCategorySaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryViewMatrixRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryPermissionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryTrainingRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMasterDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryViewMatrixRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryDistributionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryPermissionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryTrainingRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMasterMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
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
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_DELETE_CHILD_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_DELETE_REFERENCED;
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
    private DccFileCategoryPermissionRuleMapper permissionRuleMapper;
    @Resource
    private DccCategoryViewMatrixRuleMapper viewMatrixRuleMapper;
    @Resource
    private DccFileCategoryDistributionRuleMapper distributionRuleMapper;
    @Resource
    private DccFileCategoryTrainingRuleMapper trainingRuleMapper;
    @Resource
    private DccFileDirectoryMapper directoryMapper;
    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileMasterMapper controlledFileMasterMapper;
    @Resource
    private DccIntAuthFileCategoryClient intAuthFileCategoryClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCategory(DccFileCategorySaveReqVO reqVO) {
        DccFileCategoryDO category = BeanUtils.toBean(reqVO, DccFileCategoryDO.class);
        applyRequirementDefaults(category);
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
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long id) {
        validateCategoryExists(id);
        validateCategoryDeletable(id);
        bindingMapper.deleteAllByCategoryIdForce(id);
        permissionRuleMapper.delete(DccFileCategoryPermissionRuleDO::getCategoryId, id);
        viewMatrixRuleMapper.delete(DccCategoryViewMatrixRuleDO::getCategoryId, id);
        distributionRuleMapper.deleteByCategoryIdHard(id);
        trainingRuleMapper.delete(DccFileCategoryTrainingRuleDO::getCategoryId, id);
        List<Long> routeIds = routeMapper.selectList(DccCategoryApprovalRouteDO::getCategoryId, id).stream()
                .map(DccCategoryApprovalRouteDO::getId)
                .toList();
        routeNodeMapper.deleteBatch(DccCategoryApprovalRouteNodeDO::getRouteId, routeIds);
        routeMapper.delete(DccCategoryApprovalRouteDO::getCategoryId, id);
        categoryMapper.deleteById(id);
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
    @Transactional(rollbackFor = Exception.class)
    public DccFileCategoryImportResult importCategoriesFromIntAuth() {
        List<DccIntAuthFileCategoryClient.IntAuthFileCategory> intAuthCategories = intAuthFileCategoryClient.listFileCategories();
        List<DccFileCategoryDO> localCategories = categoryMapper.selectList();
        Map<Long, DccFileCategoryDO> mappedCategories = buildMappedCategories(localCategories);
        Map<String, List<DccFileCategoryDO>> unmappedCategoriesByName = localCategories.stream()
                .filter(item -> parseIntAuthSourceId(item.getSource()) == null)
                .collect(Collectors.groupingBy(item -> normalizeName(item.getName())));
        Set<String> localCodes = localCategories.stream()
                .map(DccFileCategoryDO::getCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        int nextSort = localCategories.stream()
                .map(DccFileCategoryDO::getSort)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);
        int createdCount = 0;
        int adoptedCount = 0;
        int updatedCount = 0;

        for (DccIntAuthFileCategoryClient.IntAuthFileCategory intAuthCategory : intAuthCategories) {
            DccFileCategoryDO mappedCategory = mappedCategories.get(intAuthCategory.id());
            if (mappedCategory != null) {
                updateImportedCategory(mappedCategory, intAuthCategory);
                updatedCount++;
                continue;
            }

            List<DccFileCategoryDO> sameNameCategories = unmappedCategoriesByName
                    .getOrDefault(normalizeName(intAuthCategory.name()), List.of());
            if (sameNameCategories.size() > 1) {
                throw exception(INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS, intAuthCategory.name());
            }
            if (sameNameCategories.size() == 1) {
                adoptExistingLocalCategory(sameNameCategories.get(0), intAuthCategory);
                adoptedCount++;
                continue;
            }

            String generatedCode = buildIntAuthCode(intAuthCategory.id());
            if (localCodes.contains(generatedCode)) {
                throw exception(INTAUTH_FILE_CATEGORY_SYNC_AMBIGUOUS, generatedCode);
            }
            createImportedCategory(intAuthCategory, ++nextSort, generatedCode);
            localCodes.add(generatedCode);
            createdCount++;
        }

        return new DccFileCategoryImportResult(intAuthCategories.size(), createdCount, adoptedCount, updatedCount);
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
        // This relation is single-binding configuration data; physical delete prevents
        // historical logic-deleted rows from continuing to occupy the unique pair.
        bindingMapper.deleteAllByCategoryIdForce(categoryId);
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

    private void validateCategoryDeletable(Long id) {
        if (categoryMapper.selectCount(DccFileCategoryDO::getParentId, id) > 0) {
            throw exception(FILE_CATEGORY_DELETE_CHILD_EXISTS);
        }
        if (controlledFileMapper.selectCount(DccControlledFileDO::getCategoryId, id) > 0
                || controlledFileMasterMapper.selectCount(DccControlledFileMasterDO::getCategoryId, id) > 0) {
            throw exception(FILE_CATEGORY_DELETE_REFERENCED);
        }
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

    private void updateImportedCategory(DccFileCategoryDO existingCategory,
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

    private void createImportedCategory(DccIntAuthFileCategoryClient.IntAuthFileCategory intAuthCategory,
                                        int sort, String code) {
        DccFileCategoryDO category = DccFileCategoryDO.builder()
                .code(code)
                .name(intAuthCategory.name())
                .parentId(null)
                .active(intAuthCategory.active())
                .sort(sort)
                .source(buildIntAuthSource(intAuthCategory.id()))
                .remark("Imported from IntAuth")
                .description(null)
                .distributionRequired(Boolean.TRUE)
                .trainingRequired(Boolean.TRUE)
                .build();
        categoryMapper.insert(category);
    }

    private void applyRequirementDefaults(DccFileCategoryDO category) {
        if (category.getDistributionRequired() == null) {
            category.setDistributionRequired(Boolean.TRUE);
        }
        if (category.getTrainingRequired() == null) {
            category.setTrainingRequired(Boolean.TRUE);
        }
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

    private String buildIntAuthCode(Long sourceId) {
        return INTAUTH_CODE_PREFIX + sourceId;
    }

    private String normalizeName(String name) {
        return name == null ? "" : name.trim();
    }
}
