package cn.iocoder.yudao.module.dcc.service.directory;

import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryAccessRuleSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectorySaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccDirectoryAccessRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.enums.DccAccessTypeEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_DIRECTORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_DIRECTORY_PARENT_NOT_EXISTS;

@Service
@Validated
public class DccDirectoryAdminServiceImpl implements DccDirectoryAdminService {

    @Resource
    private DccFileDirectoryMapper directoryMapper;
    @Resource
    private DccDirectoryAccessRuleMapper accessRuleMapper;
    @Resource
    private DccDirectoryAccessPermissionService accessPermissionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDirectory(DccDirectorySaveReqVO reqVO) {
        validateParentExists(reqVO.getParentId());
        DccFileDirectoryDO directory = BeanUtils.toBean(reqVO, DccFileDirectoryDO.class);
        directoryMapper.insert(directory);
        return directory.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDirectory(DccDirectorySaveReqVO reqVO) {
        validateDirectoryExists(reqVO.getId());
        validateParentExists(reqVO.getParentId());
        directoryMapper.updateById(BeanUtils.toBean(reqVO, DccFileDirectoryDO.class));
    }

    @Override
    public List<DccFileDirectoryDO> getDirectoryTree(Long userId) {
        List<DccFileDirectoryDO> directories = directoryMapper.selectEnabledList();
        if (accessPermissionService.hasDirectoryManagementPermission(userId)) {
            return directories;
        }
        Set<Long> visibleIds = accessPermissionService.getAuthorizedDirectoryIds(userId, DccAccessTypeEnum.QUERY);
        if (visibleIds.isEmpty()) {
            return List.of();
        }
        Set<Long> keepIds = collectVisibleAndAncestorIds(directories, visibleIds);
        return directories.stream().filter(item -> keepIds.contains(item.getId())).toList();
    }

    @Override
    public DccFileDirectoryDO getDirectory(Long id) {
        return validateDirectoryExists(id);
    }

    @Override
    public List<DccDirectoryAccessRuleDO> getAccessRules(Long directoryId) {
        validateDirectoryExists(directoryId);
        return accessRuleMapper.selectList(DccDirectoryAccessRuleDO::getDirectoryId, directoryId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceAccessRules(Long directoryId, List<DccDirectoryAccessRuleSaveReqVO> rules) {
        validateDirectoryExists(directoryId);
        accessRuleMapper.delete(DccDirectoryAccessRuleDO::getDirectoryId, directoryId);
        List<DccDirectoryAccessRuleDO> entities = convertList(rules, rule -> {
            DccDirectoryAccessRuleDO entity = BeanUtils.toBean(rule, DccDirectoryAccessRuleDO.class);
            entity.setDirectoryId(directoryId);
            return entity;
        });
        entities.forEach(accessRuleMapper::insert);
    }

    private void validateParentExists(Long parentId) {
        if (parentId != null && directoryMapper.selectById(parentId) == null) {
            throw exception(FILE_DIRECTORY_PARENT_NOT_EXISTS);
        }
    }

    private DccFileDirectoryDO validateDirectoryExists(Long id) {
        DccFileDirectoryDO directory = directoryMapper.selectById(id);
        if (directory == null) {
            throw exception(FILE_DIRECTORY_NOT_EXISTS);
        }
        return directory;
    }

    private Set<Long> collectVisibleAndAncestorIds(List<DccFileDirectoryDO> directories, Set<Long> visibleIds) {
        Map<Long, DccFileDirectoryDO> directoryMap = directories.stream()
                .collect(Collectors.toMap(DccFileDirectoryDO::getId, Function.identity()));
        Set<Long> keepIds = new HashSet<>(visibleIds);
        for (Long visibleId : visibleIds) {
            DccFileDirectoryDO current = directoryMap.get(visibleId);
            while (current != null && current.getParentId() != null) {
                keepIds.add(current.getParentId());
                current = directoryMap.get(current.getParentId());
            }
        }
        return keepIds;
    }
}
