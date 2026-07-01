package cn.iocoder.yudao.module.system.service.permission;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.dal.mysql.permission.RoleMapper;
import cn.iocoder.yudao.module.system.enums.permission.DataScopeEnum;
import cn.iocoder.yudao.module.system.enums.permission.RoleTypeEnum;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@Slf4j
public class RoleConfigPackageServiceImpl implements RoleConfigPackageService {

    private static final String PACKAGE_VERSION = "1";

    @Resource
    private RoleMapper roleMapper;

    @Resource
    private PermissionService permissionService;

    @Override
    public byte[] exportPackage() {
        RoleConfigPackage payload = new RoleConfigPackage();
        payload.setPackageVersion(PACKAGE_VERSION);
        payload.setRoles(roleMapper.selectList().stream()
                .sorted(Comparator.comparing(RoleDO::getSort).thenComparing(RoleDO::getId))
                .map(this::toItem)
                .toList());
        return JsonUtils.toJsonByte(payload);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void importPackage(byte[] content) {
        RoleConfigPackage payload = JsonUtils.parseObject(content, RoleConfigPackage.class);
        validatePayload(payload);
        for (RoleConfigItem item : payload.getRoles()) {
            validateItem(item);
            RoleDO existing = roleMapper.selectByCode(item.getCode());
            if (existing == null) {
                RoleDO role = new RoleDO();
                role.setName(item.getName());
                role.setCode(item.getCode());
                role.setSort(item.getSort());
                role.setStatus(item.getStatus());
                role.setType(defaultRoleType(item.getType()));
                role.setRemark(item.getRemark());
                role.setDataScope(defaultDataScope(item.getDataScope()));
                role.setDataScopeDeptIds(item.getDataScopeDeptIds());
                roleMapper.insert(role);
                permissionService.assignRoleMenu(role.getId(), item.getMenuIds());
                if (!Objects.equals(role.getType(), RoleTypeEnum.SYSTEM.getType())) {
                    permissionService.assignRoleDataScope(role.getId(), role.getDataScope(), role.getDataScopeDeptIds());
                }
                continue;
            }
            existing.setName(item.getName());
            existing.setSort(item.getSort());
            existing.setStatus(item.getStatus());
            existing.setRemark(item.getRemark());
            existing.setDataScope(defaultDataScope(item.getDataScope()));
            existing.setDataScopeDeptIds(item.getDataScopeDeptIds());
            roleMapper.updateById(existing);
            permissionService.assignRoleMenu(existing.getId(), item.getMenuIds());
            if (!Objects.equals(existing.getType(), RoleTypeEnum.SYSTEM.getType())) {
                permissionService.assignRoleDataScope(existing.getId(), existing.getDataScope(), existing.getDataScopeDeptIds());
            }
        }
    }

    private RoleConfigItem toItem(RoleDO role) {
        RoleConfigItem item = new RoleConfigItem();
        item.setCode(role.getCode());
        item.setName(role.getName());
        item.setSort(role.getSort());
        item.setStatus(role.getStatus());
        item.setType(role.getType());
        item.setRemark(role.getRemark());
        item.setDataScope(role.getDataScope());
        item.setDataScopeDeptIds(role.getDataScopeDeptIds());
        item.setMenuIds(permissionService.getRoleMenuListByRoleId(role.getId()));
        return item;
    }

    private void validatePayload(RoleConfigPackage payload) {
        if (payload == null) {
            throw new IllegalArgumentException("Invalid role config package JSON");
        }
        if (!PACKAGE_VERSION.equals(payload.getPackageVersion())) {
            throw new IllegalArgumentException("Unsupported role config package version: " + payload.getPackageVersion());
        }
        if (payload.getRoles() == null || payload.getRoles().isEmpty()) {
            throw new IllegalArgumentException("Role config package roles cannot be empty");
        }
    }

    private void validateItem(RoleConfigItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Role config package contains null role");
        }
        if (!StringUtils.hasText(item.getCode())) {
            throw new IllegalArgumentException("Role config package missing role code");
        }
        if (!StringUtils.hasText(item.getName())) {
            throw new IllegalArgumentException("Role config package missing role name for code=" + item.getCode());
        }
        if (item.getSort() == null) {
            throw new IllegalArgumentException("Role config package missing role sort for code=" + item.getCode());
        }
        if (item.getStatus() == null) {
            throw new IllegalArgumentException("Role config package missing role status for code=" + item.getCode());
        }
        if (item.getMenuIds() == null) {
            throw new IllegalArgumentException("Role config package missing menuIds for code=" + item.getCode());
        }
    }

    private Integer defaultRoleType(Integer type) {
        if (Objects.equals(type, RoleTypeEnum.SYSTEM.getType())) {
            return RoleTypeEnum.SYSTEM.getType();
        }
        return RoleTypeEnum.CUSTOM.getType();
    }

    private Integer defaultDataScope(Integer dataScope) {
        return dataScope != null ? dataScope : DataScopeEnum.ALL.getScope();
    }

    @Data
    public static class RoleConfigPackage {
        private String packageVersion;
        private List<RoleConfigItem> roles = new ArrayList<>();
    }

    @Data
    public static class RoleConfigItem {
        private String code;
        private String name;
        private Integer sort;
        private Integer status = CommonStatusEnum.ENABLE.getStatus();
        private Integer type = RoleTypeEnum.CUSTOM.getType();
        private String remark;
        private Integer dataScope = DataScopeEnum.ALL.getScope();
        private Set<Long> dataScopeDeptIds;
        private Set<Long> menuIds = new HashSet<>();
    }
}
