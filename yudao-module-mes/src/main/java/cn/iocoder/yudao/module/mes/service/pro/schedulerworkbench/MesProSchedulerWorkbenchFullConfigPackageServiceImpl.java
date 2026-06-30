package cn.iocoder.yudao.module.mes.service.pro.schedulerworkbench;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo.MesProSchedulerWorkbenchFullConfigImportRespVO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.dept.PostConfigPackageService;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.permission.RoleConfigPackageService;
import cn.iocoder.yudao.module.system.service.permission.RoleService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;

@Service
public class MesProSchedulerWorkbenchFullConfigPackageServiceImpl
        implements MesProSchedulerWorkbenchFullConfigPackageService {

    private static final String PACKAGE_VERSION = "scheduler-workbench-full-config.v1";

    @Resource
    private PostConfigPackageService postConfigPackageService;
    @Resource
    private RoleConfigPackageService roleConfigPackageService;
    @Resource
    private MesProSchedulerWorkbenchRouteConfigPackageService routeConfigPackageService;
    @Resource
    private PermissionService permissionService;
    @Resource
    private RoleService roleService;
    @Resource
    private AdminUserService adminUserService;

    @Override
    public byte[] exportPackage() {
        byte[] postBytes = postConfigPackageService.exportPackage();
        byte[] roleBytes = roleConfigPackageService.exportPackage();
        byte[] routeBytes = routeConfigPackageService.exportPackage();
        FullConfigPackage payload = new FullConfigPackage();
        payload.setPackageVersion(PACKAGE_VERSION);
        payload.setPostConfigPackageBase64(encode(postBytes));
        payload.setRoleConfigPackageBase64(encode(roleBytes));
        payload.setRouteConfigPackageBase64(encode(routeBytes));
        payload.setPostConfigPackage(JsonUtils.parseObject(postBytes, Object.class));
        payload.setRoleConfigPackage(JsonUtils.parseObject(roleBytes, Object.class));
        payload.setRouteConfigPackage(JsonUtils.parseObject(routeBytes, Object.class));
        payload.setUserRoleBindings(buildUserRoleBindings());
        return JsonUtils.toJsonByte(payload);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProSchedulerWorkbenchFullConfigImportRespVO importPackage(byte[] content) {
        FullConfigPackage payload = JsonUtils.parseObject(content, FullConfigPackage.class);
        validatePayload(payload);
        postConfigPackageService.importPackage(decode(payload.getPostConfigPackageBase64(), payload.getPostConfigPackage()));
        roleConfigPackageService.importPackage(decode(payload.getRoleConfigPackageBase64(), payload.getRoleConfigPackage()));
        routeConfigPackageService.importPackage(decode(payload.getRouteConfigPackageBase64(), payload.getRouteConfigPackage()));
        return replayUserRoles(payload.getUserRoleBindings());
    }

    private List<UserRoleBindingItem> buildUserRoleBindings() {
        List<RoleDO> roles = roleService.getRoleList();
        if (CollUtil.isEmpty(roles)) {
            return List.of();
        }
        Map<Long, RoleDO> roleMap = convertMap(roles, RoleDO::getId);
        Set<Long> userIds = permissionService.getUserRoleIdListByRoleId(roleMap.keySet());
        List<AdminUserDO> users = adminUserService.getUserList(userIds);
        return users.stream()
                .sorted(Comparator.comparing(AdminUserDO::getUsername))
                .map(user -> toBindingItem(user, roleMap))
                .filter(item -> CollUtil.isNotEmpty(item.getRoleCodes()))
                .toList();
    }

    private UserRoleBindingItem toBindingItem(AdminUserDO user, Map<Long, RoleDO> roleMap) {
        UserRoleBindingItem item = new UserRoleBindingItem();
        item.setUsername(user.getUsername());
        item.setNickname(user.getNickname());
        item.setRoleCodes(permissionService.getUserRoleIdListByUserId(user.getId()).stream()
                .map(roleMap::get)
                .filter(role -> role != null && StringUtils.hasText(role.getCode()))
                .sorted(Comparator.comparing(RoleDO::getCode))
                .map(RoleDO::getCode)
                .toList());
        return item;
    }

    private MesProSchedulerWorkbenchFullConfigImportRespVO replayUserRoles(List<UserRoleBindingItem> bindings) {
        Map<String, RoleDO> roleCodeMap = new HashMap<>();
        for (RoleDO role : roleService.getRoleList()) {
            if (StringUtils.hasText(role.getCode())) {
                roleCodeMap.put(role.getCode(), role);
            }
        }
        int assignedRoleCount = 0;
        for (UserRoleBindingItem item : bindings) {
            validateBinding(item);
            AdminUserDO user = adminUserService.getUserByUsername(item.getUsername());
            if (user == null) {
                throw new IllegalArgumentException("Full config package user not found: " + item.getUsername());
            }
            Set<Long> roleIds = new HashSet<>();
            for (String roleCode : item.getRoleCodes()) {
                RoleDO role = roleCodeMap.get(roleCode);
                if (role == null) {
                    throw new IllegalArgumentException("Full config package role code not found after import: " + roleCode);
                }
                roleIds.add(role.getId());
            }
            permissionService.assignUserRole(user.getId(), roleIds);
            assignedRoleCount += roleIds.size();
        }
        MesProSchedulerWorkbenchFullConfigImportRespVO respVO = new MesProSchedulerWorkbenchFullConfigImportRespVO();
        respVO.setUserRoleBindingCount(bindings.size());
        respVO.setAssignedRoleCount(assignedRoleCount);
        return respVO;
    }

    private void validatePayload(FullConfigPackage payload) {
        if (payload == null) {
            throw new IllegalArgumentException("Invalid full config package JSON");
        }
        if (!PACKAGE_VERSION.equals(payload.getPackageVersion())) {
            throw new IllegalArgumentException("Unsupported full config package version: " + payload.getPackageVersion());
        }
        if (!StringUtils.hasText(payload.getPostConfigPackageBase64()) && payload.getPostConfigPackage() == null) {
            throw new IllegalArgumentException("Full config package postConfigPackage cannot be empty");
        }
        if (!StringUtils.hasText(payload.getRoleConfigPackageBase64()) && payload.getRoleConfigPackage() == null) {
            throw new IllegalArgumentException("Full config package roleConfigPackage cannot be empty");
        }
        if (!StringUtils.hasText(payload.getRouteConfigPackageBase64()) && payload.getRouteConfigPackage() == null) {
            throw new IllegalArgumentException("Full config package routeConfigPackage cannot be empty");
        }
        if (payload.getUserRoleBindings() == null) {
            throw new IllegalArgumentException("Full config package userRoleBindings cannot be null");
        }
    }

    private void validateBinding(UserRoleBindingItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Full config package contains null userRoleBinding");
        }
        if (!StringUtils.hasText(item.getUsername())) {
            throw new IllegalArgumentException("Full config package missing username in userRoleBinding");
        }
        if (item.getRoleCodes() == null) {
            throw new IllegalArgumentException("Full config package missing roleCodes for username=" + item.getUsername());
        }
    }

    private String encode(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    private byte[] decode(String base64, Object fallbackObject) {
        if (StringUtils.hasText(base64)) {
            return Base64.getDecoder().decode(base64);
        }
        return JsonUtils.toJsonByte(fallbackObject);
    }

    @Data
    public static class FullConfigPackage {
        private String packageVersion;
        private String postConfigPackageBase64;
        private String roleConfigPackageBase64;
        private String routeConfigPackageBase64;
        private Object postConfigPackage;
        private Object roleConfigPackage;
        private Object routeConfigPackage;
        private List<UserRoleBindingItem> userRoleBindings;
    }

    @Data
    public static class UserRoleBindingItem {
        private String username;
        private String nickname;
        private List<String> roleCodes = new ArrayList<>();
    }
}
