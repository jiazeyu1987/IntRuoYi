package cn.iocoder.yudao.module.system.controller.admin.auth;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.system.controller.admin.auth.vo.AuthPermissionInfoRespVO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.MenuDO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.enums.permission.MenuTypeEnum;
import cn.iocoder.yudao.module.system.enums.permission.RoleCodeEnum;
import cn.iocoder.yudao.module.system.service.auth.AdminAuthService;
import cn.iocoder.yudao.module.system.service.permission.MenuService;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.permission.RoleService;
import cn.iocoder.yudao.module.system.service.social.SocialClientService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import java.util.Set;

import static cn.hutool.core.collection.ListUtil.toList;
import static cn.iocoder.yudao.framework.common.util.collection.SetUtils.asSet;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class AuthControllerTest extends BaseMockitoUnitTest {

    @InjectMocks
    private AuthController authController;

    @Mock
    private AdminAuthService authService;
    @Mock
    private AdminUserService userService;
    @Mock
    private RoleService roleService;
    @Mock
    private MenuService menuService;
    @Mock
    private PermissionService permissionService;
    @Mock
    private SocialClientService socialClientService;

    @Test
    void getPermissionInfoHidesSrmMenusAndPermissionsWhenUserLacksSrmAdminRole() {
        Long loginUserId = 100L;
        AdminUserDO user = randomPojo(AdminUserDO.class).setId(loginUserId).setUsername("admin");
        RoleDO superAdminRole = randomPojo(RoleDO.class)
                .setId(1L)
                .setCode(RoleCodeEnum.SUPER_ADMIN.getCode())
                .setStatus(CommonStatusEnum.ENABLE.getStatus());
        MenuDO systemMenu = menu(900L, 0L, "系统管理", "/system", null, MenuTypeEnum.DIR.getType());
        MenuDO systemPermission = menu(901L, 900L, "用户查询", "user", "system:user:query", MenuTypeEnum.BUTTON.getType());
        MenuDO srmRoot = menu(991000L, 0L, "SRM", "/srm", null, MenuTypeEnum.DIR.getType());
        MenuDO srmPage = menu(991001L, 991000L, "供应商门户审核", "supplier-portal-review",
                "srm:supplier-portal:review", MenuTypeEnum.MENU.getType());

        when(userService.getUser(eq(loginUserId))).thenReturn(user);
        when(permissionService.getUserRoleIdListByUserId(eq(loginUserId))).thenReturn(Set.of(1L));
        when(roleService.getRoleList(eq(Set.of(1L)))).thenReturn(toList(superAdminRole));
        when(permissionService.getRoleMenuListByRoleId(eq(Set.of(1L)))).thenReturn(asSet(900L, 901L, 991000L, 991001L));
        when(menuService.getMenuList(anyCollection()))
                .thenReturn(toList(systemMenu, systemPermission, srmRoot, srmPage));
        when(menuService.filterDisableMenus(anyList()))
                .thenReturn(toList(systemMenu, systemPermission, srmRoot, srmPage));

        try (MockedStatic<SecurityFrameworkUtils> mockedSecurity = mockStatic(SecurityFrameworkUtils.class)) {
            mockedSecurity.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(loginUserId);

            AuthPermissionInfoRespVO respVO = authController.getPermissionInfo().getData();

            assertEquals(Set.of(RoleCodeEnum.SUPER_ADMIN.getCode()), respVO.getRoles());
            assertTrue(respVO.getPermissions().contains("system:user:query"));
            assertFalse(respVO.getPermissions().contains("srm:supplier-portal:review"));
            assertEquals(1, respVO.getMenus().size());
            assertEquals("/system", respVO.getMenus().get(0).getPath());
        }
    }

    @Test
    void getPermissionInfoKeepsSrmMenusAndPermissionsWhenUserHasSrmAdminRole() {
        Long loginUserId = 100L;
        AdminUserDO user = randomPojo(AdminUserDO.class).setId(loginUserId).setUsername("admin");
        RoleDO superAdminRole = randomPojo(RoleDO.class)
                .setId(1L)
                .setCode(RoleCodeEnum.SUPER_ADMIN.getCode())
                .setStatus(CommonStatusEnum.ENABLE.getStatus());
        RoleDO srmAdminRole = randomPojo(RoleDO.class)
                .setId(2L)
                .setCode(RoleCodeEnum.SRM_ADMIN.getCode())
                .setStatus(CommonStatusEnum.ENABLE.getStatus());
        MenuDO systemMenu = menu(900L, 0L, "系统管理", "/system", null, MenuTypeEnum.DIR.getType());
        MenuDO srmRoot = menu(991000L, 0L, "SRM", "/srm", null, MenuTypeEnum.DIR.getType());
        MenuDO srmPage = menu(991001L, 991000L, "供应商门户审核", "supplier-portal-review",
                "srm:supplier-portal:review", MenuTypeEnum.MENU.getType());

        when(userService.getUser(eq(loginUserId))).thenReturn(user);
        when(permissionService.getUserRoleIdListByUserId(eq(loginUserId))).thenReturn(asSet(1L, 2L));
        when(roleService.getRoleList(eq(asSet(1L, 2L)))).thenReturn(toList(superAdminRole, srmAdminRole));
        when(permissionService.getRoleMenuListByRoleId(eq(asSet(1L, 2L)))).thenReturn(asSet(900L, 991000L, 991001L));
        when(menuService.getMenuList(anyCollection()))
                .thenReturn(toList(systemMenu, srmRoot, srmPage));
        when(menuService.filterDisableMenus(anyList()))
                .thenReturn(toList(systemMenu, srmRoot, srmPage));

        try (MockedStatic<SecurityFrameworkUtils> mockedSecurity = mockStatic(SecurityFrameworkUtils.class)) {
            mockedSecurity.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(loginUserId);

            AuthPermissionInfoRespVO respVO = authController.getPermissionInfo().getData();

            assertTrue(respVO.getPermissions().contains("srm:supplier-portal:review"));
            assertEquals(2, respVO.getMenus().size());
            assertTrue(respVO.getMenus().stream().anyMatch(item -> "/srm".equals(item.getPath())));
        }
    }

    @Test
    void getPermissionInfoKeepsPermissionWhenOnlyApprovalCenterMinimalMenusAreAssigned() {
        Long loginUserId = 100L;
        AdminUserDO user = randomPojo(AdminUserDO.class).setId(loginUserId).setUsername("zhaojie");
        RoleDO approvalEntryRole = randomPojo(RoleDO.class)
                .setId(910295L)
                .setCode("approval_center_entry")
                .setStatus(CommonStatusEnum.ENABLE.getStatus());
        MenuDO approvalCenterMenu = menu(1200L, 1185L, "审批中心", "task", null, MenuTypeEnum.MENU.getType());
        MenuDO taskQueryPermission = menu(1221L, 1207L, "流程任务的查询", "", "bpm:task:query", MenuTypeEnum.BUTTON.getType());

        when(userService.getUser(eq(loginUserId))).thenReturn(user);
        when(permissionService.getUserRoleIdListByUserId(eq(loginUserId))).thenReturn(Set.of(910295L));
        when(roleService.getRoleList(eq(Set.of(910295L)))).thenReturn(toList(approvalEntryRole));
        when(permissionService.getRoleMenuListByRoleId(eq(Set.of(910295L)))).thenReturn(asSet(1200L, 1221L));
        when(menuService.getMenuList(anyCollection()))
                .thenReturn(toList(approvalCenterMenu, taskQueryPermission));
        when(menuService.filterDisableMenus(anyList()))
                .thenReturn(toList());

        try (MockedStatic<SecurityFrameworkUtils> mockedSecurity = mockStatic(SecurityFrameworkUtils.class)) {
            mockedSecurity.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(loginUserId);

            AuthPermissionInfoRespVO respVO = authController.getPermissionInfo().getData();

            assertTrue(respVO.getPermissions().contains("bpm:task:query"));
            assertTrue(respVO.getMenus().isEmpty());
        }
    }

    private static MenuDO menu(Long id, Long parentId, String name, String path, String permission, Integer type) {
        return new MenuDO()
                .setId(id)
                .setParentId(parentId)
                .setName(name)
                .setPath(path)
                .setPermission(permission)
                .setType(type)
                .setStatus(CommonStatusEnum.ENABLE.getStatus())
                .setSort(id.intValue())
                .setVisible(true)
                .setKeepAlive(true)
                .setAlwaysShow(false);
    }
}
