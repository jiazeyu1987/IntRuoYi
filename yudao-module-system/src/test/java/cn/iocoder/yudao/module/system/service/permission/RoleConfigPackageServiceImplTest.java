package cn.iocoder.yudao.module.system.service.permission;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.dal.mysql.permission.RoleMapper;
import cn.iocoder.yudao.module.system.enums.permission.DataScopeEnum;
import cn.iocoder.yudao.module.system.enums.permission.RoleTypeEnum;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import jakarta.annotation.Resource;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@Import(RoleConfigPackageServiceImpl.class)
class RoleConfigPackageServiceImplTest extends BaseDbUnitTest {

    @Resource
    private RoleConfigPackageServiceImpl roleConfigPackageService;

    @Resource
    private RoleMapper roleMapper;

    @MockitoBean
    private PermissionService permissionService;

    @Test
    void importPackage_shouldAllowSystemRoleRoundTripWithoutDataScopeMutation() {
        RoleDO existing = new RoleDO();
        existing.setName("租户管理员");
        existing.setCode("tenant_admin");
        existing.setSort(0);
        existing.setStatus(CommonStatusEnum.ENABLE.getStatus());
        existing.setType(RoleTypeEnum.SYSTEM.getType());
        existing.setRemark("系统自动生成");
        existing.setDataScope(DataScopeEnum.ALL.getScope());
        existing.setDataScopeDeptIds(null);
        roleMapper.insert(existing);

        RoleConfigPackageServiceImpl.RoleConfigItem item = new RoleConfigPackageServiceImpl.RoleConfigItem();
        item.setCode("tenant_admin");
        item.setName("租户管理员-导入");
        item.setSort(7);
        item.setStatus(CommonStatusEnum.DISABLE.getStatus());
        item.setType(RoleTypeEnum.SYSTEM.getType());
        item.setRemark("导入回放");
        item.setDataScope(DataScopeEnum.DEPT_CUSTOM.getScope());
        item.setDataScopeDeptIds(Set.of(100L, 200L));
        item.setMenuIds(Set.of(10L, 20L));

        RoleConfigPackageServiceImpl.RoleConfigPackage payload = new RoleConfigPackageServiceImpl.RoleConfigPackage();
        payload.setPackageVersion("1");
        payload.setRoles(List.of(item));

        roleConfigPackageService.importPackage(JsonUtils.toJsonByte(payload));

        RoleDO dbRole = roleMapper.selectById(existing.getId());
        assertEquals("租户管理员-导入", dbRole.getName());
        assertEquals(7, dbRole.getSort());
        assertEquals(CommonStatusEnum.DISABLE.getStatus(), dbRole.getStatus());
        assertEquals("导入回放", dbRole.getRemark());
        assertEquals(DataScopeEnum.DEPT_CUSTOM.getScope(), dbRole.getDataScope());
        assertEquals(Set.of(100L, 200L), dbRole.getDataScopeDeptIds());
        verify(permissionService).assignRoleMenu(existing.getId(), Set.of(10L, 20L));
        verify(permissionService, never()).assignRoleDataScope(existing.getId(), dbRole.getDataScope(), dbRole.getDataScopeDeptIds());
    }

    @Test
    void importPackage_shouldCreateMissingSystemRoleWithoutCallingDataScopeMutation() {
        RoleConfigPackageServiceImpl.RoleConfigItem item = new RoleConfigPackageServiceImpl.RoleConfigItem();
        item.setCode("tenant_admin");
        item.setName("租户管理员");
        item.setSort(9);
        item.setStatus(CommonStatusEnum.ENABLE.getStatus());
        item.setType(RoleTypeEnum.SYSTEM.getType());
        item.setRemark("跨环境导入");
        item.setDataScope(DataScopeEnum.DEPT_CUSTOM.getScope());
        item.setDataScopeDeptIds(Set.of(300L, 400L));
        item.setMenuIds(Set.of(30L, 40L));

        RoleConfigPackageServiceImpl.RoleConfigPackage payload = new RoleConfigPackageServiceImpl.RoleConfigPackage();
        payload.setPackageVersion("1");
        payload.setRoles(List.of(item));

        roleConfigPackageService.importPackage(JsonUtils.toJsonByte(payload));

        RoleDO dbRole = roleMapper.selectByCode("tenant_admin");
        assertEquals("租户管理员", dbRole.getName());
        assertEquals(9, dbRole.getSort());
        assertEquals(CommonStatusEnum.ENABLE.getStatus(), dbRole.getStatus());
        assertEquals(RoleTypeEnum.SYSTEM.getType(), dbRole.getType());
        assertEquals("跨环境导入", dbRole.getRemark());
        assertEquals(DataScopeEnum.DEPT_CUSTOM.getScope(), dbRole.getDataScope());
        assertEquals(Set.of(300L, 400L), dbRole.getDataScopeDeptIds());
        verify(permissionService).assignRoleMenu(dbRole.getId(), Set.of(30L, 40L));
        verify(permissionService, never()).assignRoleDataScope(dbRole.getId(), dbRole.getDataScope(), dbRole.getDataScopeDeptIds());
    }
}
