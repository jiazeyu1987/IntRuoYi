package cn.iocoder.yudao.module.dcc.service.category;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccFileTypeTaxonomySaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileTypeTaxonomyDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileTypeTaxonomyMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_TYPE_TAXONOMY_DELETE_CHILD_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_TYPE_TAXONOMY_DELETE_REFERENCED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_TYPE_TAXONOMY_DUPLICATE_SIBLING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_TYPE_TAXONOMY_INACTIVE;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_TYPE_TAXONOMY_LEVEL_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_TYPE_TAXONOMY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_TYPE_TAXONOMY_PARENT_CHANGE_FORBIDDEN;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_TYPE_TAXONOMY_PARENT_NOT_EXISTS;

@Service
@Validated
public class DccFileTypeTaxonomyAdminServiceImpl implements DccFileTypeTaxonomyAdminService {

    private static final Long ROOT_PARENT_ID = 0L;
    private static final int MAX_LEVEL_NO = 5;

    @Resource
    private DccFileTypeTaxonomyMapper taxonomyMapper;
    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccControlledFileMapper controlledFileMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTaxonomy(DccFileTypeTaxonomySaveReqVO reqVO) {
        DccFileTypeTaxonomyDO taxonomy = BeanUtils.toBean(reqVO, DccFileTypeTaxonomyDO.class);
        normalizeForCreate(taxonomy);
        validateDuplicateSibling(taxonomy);
        taxonomyMapper.insert(taxonomy);
        return taxonomy.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTaxonomy(DccFileTypeTaxonomySaveReqVO reqVO) {
        DccFileTypeTaxonomyDO existing = validateExists(reqVO.getId());
        Long normalizedParentId = normalizeParentId(reqVO.getParentId());
        if (!Objects.equals(existing.getParentId(), normalizedParentId)) {
            throw exception(FILE_TYPE_TAXONOMY_PARENT_CHANGE_FORBIDDEN);
        }
        DccFileTypeTaxonomyDO taxonomy = BeanUtils.toBean(reqVO, DccFileTypeTaxonomyDO.class);
        taxonomy.setParentId(existing.getParentId());
        taxonomy.setLevelNo(existing.getLevelNo());
        validateDuplicateSibling(taxonomy);
        taxonomyMapper.updateById(taxonomy);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTaxonomy(Long id) {
        validateExists(id);
        if (taxonomyMapper.selectCount(DccFileTypeTaxonomyDO::getParentId, id) > 0) {
            throw exception(FILE_TYPE_TAXONOMY_DELETE_CHILD_EXISTS);
        }
        if (categoryMapper.selectCount(DccFileCategoryDO::getFileTypeTaxonomyId, id) > 0
                || controlledFileMapper.selectCount(DccControlledFileDO::getFileTypeTaxonomyId, id) > 0) {
            throw exception(FILE_TYPE_TAXONOMY_DELETE_REFERENCED);
        }
        taxonomyMapper.deleteById(id);
    }

    @Override
    public List<DccFileTypeTaxonomyDO> getTaxonomyList() {
        return taxonomyMapper.selectList().stream()
                .sorted(Comparator
                        .comparing(DccFileTypeTaxonomyDO::getLevelNo, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccFileTypeTaxonomyDO::getSort, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccFileTypeTaxonomyDO::getId, Comparator.nullsLast(Long::compareTo)))
                .toList();
    }

    @Override
    public DccFileTypeTaxonomyPath resolveActivePath(Long id) {
        DccFileTypeTaxonomyDO current = validateExists(id);
        Map<Long, DccFileTypeTaxonomyDO> byId = new LinkedHashMap<>();
        taxonomyMapper.selectList().forEach(item -> byId.put(item.getId(), item));
        List<String> names = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        while (current != null && !ROOT_PARENT_ID.equals(current.getParentId())) {
            if (!visited.add(current.getId())) {
                throw exception(FILE_TYPE_TAXONOMY_LEVEL_INVALID);
            }
            if (!Boolean.TRUE.equals(current.getActive())) {
                throw exception(FILE_TYPE_TAXONOMY_INACTIVE);
            }
            names.add(0, current.getName());
            current = byId.get(current.getParentId());
            if (current == null) {
                throw exception(FILE_TYPE_TAXONOMY_PARENT_NOT_EXISTS);
            }
        }
        if (current != null) {
            if (!visited.add(current.getId())) {
                throw exception(FILE_TYPE_TAXONOMY_LEVEL_INVALID);
            }
            if (!Boolean.TRUE.equals(current.getActive())) {
                throw exception(FILE_TYPE_TAXONOMY_INACTIVE);
            }
            names.add(0, current.getName());
        }
        if (names.isEmpty() || names.size() > MAX_LEVEL_NO) {
            throw exception(FILE_TYPE_TAXONOMY_LEVEL_INVALID);
        }
        return new DccFileTypeTaxonomyPath(id, level(names, 0), level(names, 1), level(names, 2),
                level(names, 3), level(names, 4));
    }

    private void normalizeForCreate(DccFileTypeTaxonomyDO taxonomy) {
        Long parentId = normalizeParentId(taxonomy.getParentId());
        taxonomy.setParentId(parentId);
        if (ROOT_PARENT_ID.equals(parentId)) {
            taxonomy.setLevelNo(1);
            return;
        }
        DccFileTypeTaxonomyDO parent = taxonomyMapper.selectById(parentId);
        if (parent == null) {
            throw exception(FILE_TYPE_TAXONOMY_PARENT_NOT_EXISTS);
        }
        int levelNo = parent.getLevelNo() + 1;
        if (levelNo > MAX_LEVEL_NO) {
            throw exception(FILE_TYPE_TAXONOMY_LEVEL_INVALID);
        }
        taxonomy.setLevelNo(levelNo);
    }

    private DccFileTypeTaxonomyDO validateExists(Long id) {
        DccFileTypeTaxonomyDO taxonomy = id == null ? null : taxonomyMapper.selectById(id);
        if (taxonomy == null) {
            throw exception(FILE_TYPE_TAXONOMY_NOT_EXISTS);
        }
        return taxonomy;
    }

    private void validateDuplicateSibling(DccFileTypeTaxonomyDO taxonomy) {
        Long parentId = normalizeParentId(taxonomy.getParentId());
        String code = StrUtil.trim(taxonomy.getCode());
        String name = StrUtil.trim(taxonomy.getName());
        taxonomy.setCode(code);
        taxonomy.setName(name);
        taxonomy.setParentId(parentId);
        for (DccFileTypeTaxonomyDO existing : taxonomyMapper.selectList()) {
            if (Objects.equals(existing.getId(), taxonomy.getId())) {
                continue;
            }
            if (Objects.equals(existing.getParentId(), parentId) && Objects.equals(existing.getName(), name)) {
                throw exception(FILE_TYPE_TAXONOMY_DUPLICATE_SIBLING);
            }
            if (Objects.equals(existing.getCode(), code)) {
                throw exception(FILE_TYPE_TAXONOMY_DUPLICATE_SIBLING);
            }
        }
    }

    private Long normalizeParentId(Long parentId) {
        return parentId == null ? ROOT_PARENT_ID : parentId;
    }

    private String level(List<String> names, int index) {
        return names.size() > index ? names.get(index) : null;
    }
}
