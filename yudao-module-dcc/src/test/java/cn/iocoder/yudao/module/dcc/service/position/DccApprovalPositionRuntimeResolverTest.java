package cn.iocoder.yudao.module.dcc.service.position;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccApprovalPositionDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccApprovalPositionMapper;
import cn.iocoder.yudao.module.dcc.service.category.DccIntAuthProperties;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.APPROVAL_POSITION_UPLOADER_MAPPING_INVALID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DccApprovalPositionRuntimeResolverTest extends BaseMockitoUnitTest {

    @Mock
    private DccApprovalPositionMapper positionMapper;
    @Mock
    private AdminUserService adminUserService;

    private Path dbPath;
    private DccApprovalPositionRuntimeResolver resolver;

    @BeforeEach
    void setUpResolver() throws Exception {
        dbPath = Files.createTempFile("dcc-intauth-org", ".db");
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE users (
                        user_id TEXT PRIMARY KEY,
                        username TEXT UNIQUE NOT NULL,
                        password_hash TEXT NOT NULL,
                        email TEXT,
                        manager_user_id TEXT,
                        role TEXT NOT NULL DEFAULT 'viewer',
                        group_id INTEGER,
                        company_id INTEGER,
                        department_id INTEGER,
                        max_login_sessions INTEGER NOT NULL DEFAULT 3,
                        idle_timeout_minutes INTEGER NOT NULL DEFAULT 120,
                        status TEXT NOT NULL DEFAULT 'active',
                        can_change_password INTEGER NOT NULL DEFAULT 1,
                        disable_login_enabled INTEGER NOT NULL DEFAULT 0,
                        disable_login_until_ms INTEGER,
                        electronic_signature_enabled INTEGER NOT NULL DEFAULT 1,
                        password_changed_at_ms INTEGER,
                        credential_fail_count INTEGER NOT NULL DEFAULT 0,
                        credential_fail_window_started_at_ms INTEGER,
                        credential_locked_until_ms INTEGER,
                        created_at_ms INTEGER NOT NULL,
                        last_login_at_ms INTEGER,
                        created_by TEXT,
                        full_name TEXT,
                        is_quality_sub_admin INTEGER NOT NULL DEFAULT 0,
                        employee_user_id TEXT,
                        managed_kb_root_node_id TEXT
                    )
                    """);
            statement.execute("""
                    CREATE TABLE org_employees (
                        employee_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        employee_user_id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        email TEXT,
                        employee_no TEXT,
                        department_manager_name TEXT,
                        is_department_manager INTEGER NOT NULL DEFAULT 0,
                        company_id INTEGER,
                        department_id INTEGER,
                        source_key TEXT NOT NULL,
                        sort_order INTEGER NOT NULL DEFAULT 0,
                        created_at_ms INTEGER NOT NULL,
                        updated_at_ms INTEGER NOT NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE quality_system_positions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        in_signoff INTEGER NOT NULL DEFAULT 0,
                        in_compiler INTEGER NOT NULL DEFAULT 0,
                        in_approver INTEGER NOT NULL DEFAULT 0,
                        seeded_from_json INTEGER NOT NULL DEFAULT 0,
                        created_at_ms INTEGER NOT NULL,
                        updated_at_ms INTEGER NOT NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE quality_system_position_assignments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        position_id INTEGER NOT NULL,
                        user_id TEXT,
                        employee_user_id TEXT,
                        created_at_ms INTEGER NOT NULL,
                        updated_at_ms INTEGER NOT NULL
                    )
                    """);
        }
        DccIntAuthProperties properties = new DccIntAuthProperties();
        properties.setDbPath(dbPath.toString());
        resolver = new DccApprovalPositionRuntimeResolver(positionMapper, properties, adminUserService);
    }

    @AfterEach
    void cleanupResolver() throws Exception {
        Files.deleteIfExists(dbPath);
    }

    @Test
    void resolveUserIds_directManagerPosition_mapsIntAuthManagerBackToLocalUser() throws Exception {
        insertIntAuthUser("uploader-auth", "uploader", "manager-auth", null, 10L);
        insertIntAuthUser("manager-auth", "manager", null, null, 10L);
        when(positionMapper.selectById(900302L)).thenReturn(position(900302L, "编制人直接主管"));
        when(adminUserService.getUser(99L)).thenReturn(localUser(99L, "uploader"));
        when(adminUserService.getUserByUsername("manager")).thenReturn(localUser(101L, "manager"));

        List<Long> result = resolver.resolveUserIds(900302L, 99L, false);

        assertEquals(List.of(101L), result);
    }

    @Test
    void resolveUserIds_directManagerPosition_withoutManager_returnsPreciseBlocker() throws Exception {
        insertIntAuthUser("uploader-auth", "uploader", null, null, 10L);
        when(positionMapper.selectById(900302L)).thenReturn(position(900302L, "编制人直接主管"));
        when(adminUserService.getUser(99L)).thenReturn(localUser(99L, "uploader"));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> resolver.resolveUserIds(900302L, 99L, false));

        assertEquals(APPROVAL_POSITION_UPLOADER_MAPPING_INVALID.getCode(), exception.getCode());
        assertEquals(
                "Approval position runtime mapping failed: 编制人直接主管 requires the submitter to have a direct manager in IntAuth",
                exception.getMessage());
    }

    @Test
    void resolveUserIds_departmentScopedPosition_mapsDepartmentManagersBackToLocalUsers() throws Exception {
        insertIntAuthUser("uploader-auth", "uploader", "manager-auth", null, 10L);
        insertIntAuthUser("dept-manager-auth", "deptmanager", null, "emp-10-1", 10L);
        insertDepartmentManagerEmployee("emp-10-1", 10L, 1);
        when(positionMapper.selectById(900333L)).thenReturn(position(900333L, "部门负责人"));
        when(adminUserService.getUser(99L)).thenReturn(localUser(99L, "uploader"));
        when(adminUserService.getUserByUsername("deptmanager")).thenReturn(localUser(102L, "deptmanager"));

        List<Long> result = resolver.resolveUserIds(900333L, 99L, false);

        assertEquals(List.of(102L), result);
    }

    @Test
    void resolveUserIds_deferredPreviewWithoutSubmitterContext_returnsEmpty() {
        when(positionMapper.selectById(900334L)).thenReturn(position(900334L, "部门授权代表"));

        List<Long> result = resolver.resolveUserIds(900334L, null, true);

        assertEquals(List.of(), result);
        verifyNoInteractions(adminUserService);
    }

    @Test
    void resolveUserIds_authorizedRepresentativeWithSubmitterContext_failFast() {
        when(positionMapper.selectById(900334L)).thenReturn(position(900334L, "部门授权代表"));

        assertServiceException(() -> resolver.resolveUserIds(900334L, 99L, false),
                APPROVAL_POSITION_UPLOADER_MAPPING_INVALID,
                "部门授权代表 requires an assigned IntAuth quality system approver");
    }

    @Test
    void resolveUserIds_authorizedRepresentative_mapsQualitySystemApproverAssignmentToLocalUser() throws Exception {
        insertQualitySystemPositionAssignment("编制部门负责人或授权代表", "authorized-auth", null);
        insertIntAuthUser("authorized-auth", "authorized", null, null, 10L);
        when(positionMapper.selectById(900334L)).thenReturn(position(900334L, "部门授权代表"));
        when(adminUserService.getUserByUsername("authorized")).thenReturn(localUser(103L, "authorized"));

        List<Long> result = resolver.resolveUserIds(900334L, 99L, false);

        assertEquals(List.of(103L), result);
    }

    @Test
    void resolveUserIds_authorizedRepresentative_mapsOrgEmployeeAssignmentToLocalUser() throws Exception {
        insertQualitySystemPositionAssignment("编制部门负责人或授权代表", null, "emp-authorized");
        insertIntAuthUser("authorized-auth", "authorized", null, "emp-authorized", 10L);
        when(positionMapper.selectById(900334L)).thenReturn(position(900334L, "授权代表"));
        when(adminUserService.getUserByUsername("authorized")).thenReturn(localUser(103L, "authorized"));

        List<Long> result = resolver.resolveUserIds(900334L, 99L, false);

        assertEquals(List.of(103L), result);
    }

    private void insertIntAuthUser(String userId, String username, String managerUserId,
                                   String employeeUserId, Long departmentId) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {
            statement.execute(String.format("""
                    INSERT INTO users (
                        user_id, username, password_hash, email, manager_user_id, role, group_id, company_id,
                        department_id, max_login_sessions, idle_timeout_minutes, status, can_change_password,
                        disable_login_enabled, electronic_signature_enabled, credential_fail_count, created_at_ms,
                        full_name, is_quality_sub_admin, employee_user_id
                    ) VALUES (
                        '%s', '%s', 'hash', NULL, %s, 'viewer', NULL, 1,
                        %s, 3, 120, 'active', 1,
                        0, 1, 0, 1,
                        '%s', 0, %s
                    )
                    """,
                    userId,
                    username,
                    managerUserId == null ? "NULL" : "'" + managerUserId + "'",
                    departmentId == null ? "NULL" : String.valueOf(departmentId),
                    username,
                    employeeUserId == null ? "NULL" : "'" + employeeUserId + "'"
                    ));
        }
    }

    private void insertQualitySystemPositionAssignment(String positionName, String userId,
                                                       String employeeUserId) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {
            statement.execute(String.format("""
                    INSERT INTO quality_system_positions (
                        name, in_signoff, in_compiler, in_approver, seeded_from_json, created_at_ms, updated_at_ms
                    ) VALUES (
                        '%s', 0, 0, 1, 1, 1, 1
                    )
                    """, positionName));
            long positionId;
            try (var resultSet = statement.executeQuery("SELECT last_insert_rowid()")) {
                resultSet.next();
                positionId = resultSet.getLong(1);
            }
            statement.execute(String.format("""
                    INSERT INTO quality_system_position_assignments (
                        position_id, user_id, employee_user_id, created_at_ms, updated_at_ms
                    ) VALUES (
                        %d, %s, %s, 1, 1
                    )
                    """,
                    positionId,
                    userId == null ? "NULL" : "'" + userId + "'",
                    employeeUserId == null ? "NULL" : "'" + employeeUserId + "'"));
        }
    }

    private void insertDepartmentManagerEmployee(String employeeUserId, Long departmentId, int sortOrder) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {
            statement.execute(String.format("""
                    INSERT INTO org_employees (
                        employee_user_id, name, email, employee_no, department_manager_name,
                        is_department_manager, company_id, department_id, source_key, sort_order,
                        created_at_ms, updated_at_ms
                    ) VALUES (
                        '%s', 'Dept Manager', NULL, NULL, 'Dept Manager',
                        1, 1, %d, 'seed', %d,
                        1, 1
                    )
                    """, employeeUserId, departmentId, sortOrder));
        }
    }

    private static DccApprovalPositionDO position(Long id, String name) {
        return DccApprovalPositionDO.builder()
                .id(id)
                .code("POS-" + id)
                .name(name)
                .active(Boolean.TRUE)
                .source("LOCAL")
                .remark("seed")
                .build();
    }

    private static AdminUserDO localUser(Long id, String username) {
        return AdminUserDO.builder()
                .id(id)
                .username(username)
                .nickname(username)
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
    }

}
