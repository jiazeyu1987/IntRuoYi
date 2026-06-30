package cn.iocoder.yudao.module.mes.service.pro.schedulerworkbench;

import cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo.MesProSchedulerWorkbenchFullConfigImportRespVO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.dept.PostConfigPackageService;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.permission.RoleConfigPackageService;
import cn.iocoder.yudao.module.system.service.permission.RoleService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProSchedulerWorkbenchFullConfigPackageServiceTest {

    @InjectMocks
    private MesProSchedulerWorkbenchFullConfigPackageServiceImpl service;

    @Mock
    private PostConfigPackageService postConfigPackageService;
    @Mock
    private RoleConfigPackageService roleConfigPackageService;
    @Mock
    private MesProSchedulerWorkbenchRouteConfigPackageService routeConfigPackageService;
    @Mock
    private PermissionService permissionService;
    @Mock
    private RoleService roleService;
    @Mock
    private AdminUserService adminUserService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void exportPackage_shouldContainAllSubPackagesAndUserRoleBindings() throws Exception {
        when(postConfigPackageService.exportPackage()).thenReturn("{\"packageVersion\":\"1\",\"posts\":[]}"
                .getBytes(StandardCharsets.UTF_8));
        when(roleConfigPackageService.exportPackage()).thenReturn("{\"packageVersion\":\"1\",\"roles\":[]}"
                .getBytes(StandardCharsets.UTF_8));
        when(routeConfigPackageService.exportPackage()).thenReturn("{\"packageVersion\":\"scheduler-route-config.v1\",\"routes\":[]}"
                .getBytes(StandardCharsets.UTF_8));
        when(permissionService.getUserRoleIdListByRoleId(Set.of(11L, 12L))).thenReturn(Set.of(101L));
        when(roleService.getRoleList()).thenReturn(List.of(
                role(11L, "super_admin", "超级管理员"),
                role(12L, "mes_scheduler", "排产员")
        ));
        when(adminUserService.getUserList(Set.of(101L))).thenReturn(List.of(
                AdminUserDO.builder().id(101L).username("smokeplan1").nickname("排产冒烟员").build()
        ));
        when(permissionService.getUserRoleIdListByUserId(101L)).thenReturn(Set.of(11L, 12L));

        byte[] exported = service.exportPackage();
        JsonNode root = objectMapper.readTree(new String(exported, StandardCharsets.UTF_8));

        assertEquals("scheduler-workbench-full-config.v1", root.path("packageVersion").asText());
        assertEquals("1", root.path("postConfigPackage").path("packageVersion").asText());
        assertEquals("1", root.path("roleConfigPackage").path("packageVersion").asText());
        assertEquals("scheduler-route-config.v1", root.path("routeConfigPackage").path("packageVersion").asText());
        assertEquals(1, root.path("userRoleBindings").size());
        assertEquals("smokeplan1", root.path("userRoleBindings").get(0).path("username").asText());
        assertEquals(2, root.path("userRoleBindings").get(0).path("roleCodes").size());
    }

    @Test
    void importPackage_shouldFailFastWhenUserRoleBindingsMissing() {
        byte[] invalid = """
                {
                  "packageVersion":"scheduler-workbench-full-config.v1",
                  "postConfigPackage":{"packageVersion":"1","posts":[]},
                  "roleConfigPackage":{"packageVersion":"1","roles":[]},
                  "routeConfigPackage":{"packageVersion":"scheduler-route-config.v1","routes":[]}
                }
                """.getBytes(StandardCharsets.UTF_8);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.importPackage(invalid));

        assertEquals("Full config package userRoleBindings cannot be null", ex.getMessage());
    }

    @Test
    void importPackage_shouldReplaySubPackagesAndAssignUserRolesByUsername() throws Exception {
        when(adminUserService.getUserByUsername("smokeplan1"))
                .thenReturn(AdminUserDO.builder().id(101L).username("smokeplan1").build());
        when(roleService.getRoleList()).thenReturn(List.of(
                role(11L, "super_admin", "超级管理员"),
                role(12L, "mes_scheduler", "排产员")
        ));

        byte[] payload = """
                {
                  "packageVersion":"scheduler-workbench-full-config.v1",
                  "postConfigPackage":{"packageVersion":"1","posts":[]},
                  "roleConfigPackage":{"packageVersion":"1","roles":[]},
                  "routeConfigPackage":{"packageVersion":"scheduler-route-config.v1","routes":[]},
                  "userRoleBindings":[
                    {
                      "username":"smokeplan1",
                      "roleCodes":["super_admin","mes_scheduler"]
                    }
                  ]
                }
                """.getBytes(StandardCharsets.UTF_8);

        MesProSchedulerWorkbenchFullConfigImportRespVO result = service.importPackage(payload);

        verify(postConfigPackageService).importPackage(anyBytesCaptor().capture());
        verify(roleConfigPackageService).importPackage(anyBytesCaptor().capture());
        verify(routeConfigPackageService).importPackage(anyBytesCaptor().capture());
        ArgumentCaptor<Set<Long>> roleIdsCaptor = ArgumentCaptor.forClass(Set.class);
        verify(permissionService).assignUserRole(org.mockito.ArgumentMatchers.eq(101L), roleIdsCaptor.capture());
        assertEquals(Set.of(11L, 12L), roleIdsCaptor.getValue());
        assertEquals(1, result.getUserRoleBindingCount());
        assertEquals(2, result.getAssignedRoleCount());
    }

    private static ArgumentCaptor<byte[]> anyBytesCaptor() {
        return ArgumentCaptor.forClass(byte[].class);
    }

    private static RoleDO role(Long id, String code, String name) {
        RoleDO role = new RoleDO();
        role.setId(id);
        role.setCode(code);
        role.setName(name);
        return role;
    }
}
