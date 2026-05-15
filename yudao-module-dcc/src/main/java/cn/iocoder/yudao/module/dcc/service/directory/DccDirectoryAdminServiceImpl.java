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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_DIRECTORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_DIRECTORY_PARENT_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.INTAUTH_DIRECTORY_IMPORT_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.INTAUTH_DIRECTORY_IMPORT_SOURCE_INVALID;

@Service
@Validated
public class DccDirectoryAdminServiceImpl implements DccDirectoryAdminService {

    private static final String INTAUTH_IMPORTED_REMARK = "Imported from IntAuth baseline directory snapshot";
    private static final String INTAUTH_CODE_PREFIX = "INTAUTH-";

    @Resource
    private DccFileDirectoryMapper directoryMapper;
    @Resource
    private DccDirectoryAccessRuleMapper accessRuleMapper;
    @Resource
    private DccDirectoryAccessPermissionService accessPermissionService;
    @Resource
    private DccIntAuthDirectoryClient intAuthDirectoryClient;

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
    @Transactional(rollbackFor = Exception.class)
    public DccDirectoryImportResult importDirectoriesFromIntAuth() {
        if (directoryMapper.selectCount() > 0) {
            throw exception(INTAUTH_DIRECTORY_IMPORT_NOT_ALLOWED);
        }

        List<DccIntAuthDirectoryClient.IntAuthDirectoryNode> sourceNodes = intAuthDirectoryClient.listBaselineDirectories();
        if (sourceNodes.isEmpty()) {
            throw exception(INTAUTH_DIRECTORY_IMPORT_SOURCE_INVALID, "baseline_directory_nodes");
        }

        Map<String, List<DccIntAuthDirectoryClient.IntAuthDirectoryNode>> childrenByParentNodeId = new LinkedHashMap<>();
        for (DccIntAuthDirectoryClient.IntAuthDirectoryNode node : sourceNodes) {
            childrenByParentNodeId.computeIfAbsent(node.parentNodeId(), key -> new ArrayList<>()).add(node);
        }
        List<DccIntAuthDirectoryClient.IntAuthDirectoryNode> roots = childrenByParentNodeId.getOrDefault(null, List.of());
        if (roots.isEmpty()) {
            throw exception(INTAUTH_DIRECTORY_IMPORT_SOURCE_INVALID, "baseline_directory_root");
        }

        int importedCount = 0;
        for (int index = 0; index < roots.size(); index++) {
            importedCount += importSubtree(roots.get(index), null, index + 1, childrenByParentNodeId);
        }
        return new DccDirectoryImportResult(importedCount, roots.size());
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

    private int importSubtree(DccIntAuthDirectoryClient.IntAuthDirectoryNode currentNode,
                              Long localParentId,
                              int sort,
                              Map<String, List<DccIntAuthDirectoryClient.IntAuthDirectoryNode>> childrenByParentNodeId) {
        DccFileDirectoryDO directory = DccFileDirectoryDO.builder()
                .parentId(localParentId)
                .code(buildIntAuthCode(currentNode.nodeId()))
                .name(currentNode.name())
                .active(Boolean.TRUE)
                .sort(sort)
                .remark(INTAUTH_IMPORTED_REMARK)
                .build();
        directoryMapper.insert(directory);

        int importedCount = 1;
        List<DccIntAuthDirectoryClient.IntAuthDirectoryNode> children = childrenByParentNodeId
                .getOrDefault(currentNode.nodeId(), List.of());
        for (int index = 0; index < children.size(); index++) {
            importedCount += importSubtree(children.get(index), directory.getId(), index + 1, childrenByParentNodeId);
        }
        return importedCount;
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

    private String buildIntAuthCode(String sourceNodeId) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] encoded = digest.digest(sourceNodeId.getBytes(StandardCharsets.UTF_8));
            return INTAUTH_CODE_PREFIX + HexFormat.of().formatHex(encoded).toUpperCase();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-1 algorithm unavailable", ex);
        }
    }
}
