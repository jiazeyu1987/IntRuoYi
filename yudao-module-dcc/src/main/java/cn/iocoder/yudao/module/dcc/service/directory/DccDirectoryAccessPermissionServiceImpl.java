package cn.iocoder.yudao.module.dcc.service.directory;

import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccDirectoryAccessRuleMapper;
import cn.iocoder.yudao.module.dcc.enums.DccAccessSubjectTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccAccessTypeEnum;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DccDirectoryAccessPermissionServiceImpl implements DccDirectoryAccessPermissionService {

    private static final String DIRECTORY_MANAGE_PERMISSION = "dcc:controlled-file:directory:manage";
    private static final String ACCESS_RULE_MANAGE_PERMISSION = "dcc:controlled-file:access-rule:manage";

    @Resource
    private DccDirectoryAccessRuleMapper accessRuleMapper;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private PermissionApi permissionApi;
    @Resource
    private DeptApi deptApi;

    @Override
    public boolean hasDirectoryManagementPermission(Long userId) {
        return userId != null && permissionApi.hasAnyPermissions(userId,
                DIRECTORY_MANAGE_PERMISSION, ACCESS_RULE_MANAGE_PERMISSION);
    }

    @Override
    public Set<Long> getAuthorizedDirectoryIds(Long userId, DccAccessTypeEnum accessType) {
        if (userId == null) {
            return Collections.emptySet();
        }
        AdminUserRespDTO user = adminUserApi.getUser(userId);
        if (user == null) {
            return Collections.emptySet();
        }
        List<DccDirectoryAccessRuleDO> rules = accessRuleMapper.selectList(DccDirectoryAccessRuleDO::getActive, Boolean.TRUE);
        return rules.stream()
                .filter(rule -> matchesSubject(rule, userId, user))
                .filter(rule -> allows(rule, accessType))
                .map(DccDirectoryAccessRuleDO::getDirectoryId)
                .collect(Collectors.toSet());
    }

    private boolean matchesSubject(DccDirectoryAccessRuleDO rule, Long userId, AdminUserRespDTO user) {
        String subjectType = rule.getSubjectType();
        if (matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.USER) && userId.equals(rule.getSubjectId())) {
            return true;
        }
        if (matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.DEPT)
                && matchesDepartment(rule.getSubjectId(), user.getDeptId())) {
            return true;
        }
        if (matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.POSITION)
                && user.getPostIds() != null && user.getPostIds().contains(rule.getSubjectId())) {
            return true;
        }
        return matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.ROLE)
                && permissionApi.getUserRoleIdListByRoleIds(List.of(rule.getSubjectId())).contains(userId);
    }

    private boolean matchesSubjectType(String actual, DccAccessSubjectTypeEnum expected) {
        return String.valueOf(expected.getType()).equals(actual) || expected.name().equalsIgnoreCase(actual);
    }

    private boolean matchesDepartment(Long subjectDeptId, Long userDeptId) {
        if (subjectDeptId == null || userDeptId == null) {
            return false;
        }
        if (userDeptId.equals(subjectDeptId)) {
            return true;
        }
        return deptApi.getChildDeptList(subjectDeptId).stream()
                .anyMatch(dept -> userDeptId.equals(dept.getId()));
    }

    private boolean allows(DccDirectoryAccessRuleDO rule, DccAccessTypeEnum accessType) {
        boolean mergedReadAllowed = Boolean.TRUE.equals(rule.getCanQuery()) || Boolean.TRUE.equals(rule.getCanPreview());
        return switch (accessType) {
            case QUERY, PREVIEW -> mergedReadAllowed;
            case DOWNLOAD -> Boolean.TRUE.equals(rule.getCanDownload());
        };
    }
}
