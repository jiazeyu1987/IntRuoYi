package cn.iocoder.yudao.module.dcc.service.position;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccApprovalPositionDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccApprovalPositionMapper;
import cn.iocoder.yudao.module.dcc.service.category.DccIntAuthProperties;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.APPROVAL_POSITION_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.APPROVAL_POSITION_UPLOADER_CONTEXT_REQUIRED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.APPROVAL_POSITION_UPLOADER_MAPPING_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.INTAUTH_ORG_SOURCE_INVALID;

@Component
@RequiredArgsConstructor
public class DccApprovalPositionRuntimeResolver {

    private final DccApprovalPositionMapper positionMapper;
    private final DccIntAuthProperties properties;
    private final AdminUserService adminUserService;

    public boolean isUploaderDerivedPosition(Long positionId) {
        DccApprovalPositionDO position = positionMapper.selectById(positionId);
        return DccUploaderDerivedPositionSupport.isUploaderDerivedPosition(position);
    }

    public List<Long> resolveUserIds(Long positionId, Long submitterUserId, boolean allowDeferredContext) {
        DccApprovalPositionDO position = positionMapper.selectById(positionId);
        if (position == null) {
            throw exception(APPROVAL_POSITION_NOT_EXISTS);
        }
        if (!DccUploaderDerivedPositionSupport.isUploaderDerivedPosition(position)) {
            return List.of();
        }
        if (submitterUserId == null) {
            if (allowDeferredContext) {
                return List.of();
            }
            throw exception(APPROVAL_POSITION_UPLOADER_CONTEXT_REQUIRED, position.getName());
        }
        if (DccUploaderDerivedPositionSupport.isDirectManagerPositionName(position.getName())) {
            return resolveDirectManagerUserIds(position.getName(), submitterUserId);
        }
        if (DccUploaderDerivedPositionSupport.isAuthorizedRepresentativePositionName(position.getName())) {
            return resolveAuthorizedRepresentativeUserIds(position.getName());
        }
        if (DccUploaderDerivedPositionSupport.isDepartmentScopedPositionName(position.getName())) {
            return resolveDepartmentScopedUserIds(position.getName(), submitterUserId);
        }
        return List.of();
    }

    private List<Long> resolveDirectManagerUserIds(String positionName, Long submitterUserId) {
        AdminUserDO localSubmitter = requireLocalEnabledUserById(submitterUserId, positionName,
                "local_submitter_missing");
        IntAuthUser submitter = requireIntAuthUserByUsername(localSubmitter.getUsername(), positionName,
                "intauth_submitter_missing");
        String managerUserId = StrUtil.trimToNull(submitter.managerUserId());
        if (managerUserId == null) {
            throw mappingInvalid(positionName, "direct_manager_missing");
        }
        IntAuthUser manager = requireIntAuthUserByUserId(managerUserId, positionName, "intauth_manager_missing");
        AdminUserDO localManager = requireLocalEnabledUserByUsername(manager.username(), positionName,
                "local_manager_missing");
        return List.of(localManager.getId());
    }

    private List<Long> resolveDepartmentScopedUserIds(String positionName, Long submitterUserId) {
        AdminUserDO localSubmitter = requireLocalEnabledUserById(submitterUserId, positionName,
                "local_submitter_missing");
        IntAuthUser submitter = requireIntAuthUserByUsername(localSubmitter.getUsername(), positionName,
                "intauth_submitter_missing");
        Long departmentId = submitter.departmentId();
        if (departmentId == null || departmentId <= 0) {
            throw mappingInvalid(positionName, "department_missing");
        }
        List<String> managerEmployeeUserIds = loadDepartmentManagerEmployeeUserIds(positionName, departmentId);
        if (managerEmployeeUserIds.isEmpty()) {
            throw mappingInvalid(positionName, "department_manager_missing");
        }
        Set<Long> resolvedUserIds = new LinkedHashSet<>();
        for (String employeeUserId : managerEmployeeUserIds) {
            IntAuthUser manager = requireIntAuthUserByEmployeeUserId(employeeUserId, positionName,
                    "intauth_department_manager_missing");
            AdminUserDO localManager = requireLocalEnabledUserByUsername(manager.username(), positionName,
                    "local_department_manager_missing");
            resolvedUserIds.add(localManager.getId());
        }
        return new ArrayList<>(resolvedUserIds);
    }

    private List<Long> resolveAuthorizedRepresentativeUserIds(String positionName) {
        Set<String> sourceNames = new LinkedHashSet<>();
        sourceNames.add(StrUtil.trimToEmpty(positionName));
        sourceNames.add("部门授权代表");
        sourceNames.add("授权代表");
        sourceNames.add("编制部门负责人或授权代表");
        sourceNames.removeIf(StrUtil::isBlank);
        String placeholders = sourceNames.stream().map(item -> "?").collect(Collectors.joining(", "));
        try (Connection connection = openIntAuthConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT a.user_id, a.employee_user_id
                     FROM quality_system_positions p
                     JOIN quality_system_position_assignments a ON a.position_id = p.id
                     WHERE p.in_approver = 1
                       AND p.name IN (%s)
                     ORDER BY p.id ASC, a.id ASC
                     """.formatted(placeholders))) {
            int index = 1;
            for (String sourceName : sourceNames) {
                statement.setString(index++, sourceName);
            }
            Set<Long> resolvedUserIds = new LinkedHashSet<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String userId = StrUtil.trimToNull(resultSet.getString("user_id"));
                    String employeeUserId = StrUtil.trimToNull(resultSet.getString("employee_user_id"));
                    if (userId == null && employeeUserId == null) {
                        throw mappingInvalid(positionName, "intauth_authorized_representative_missing");
                    }
                    IntAuthUser authUser = userId != null
                            ? requireIntAuthUserByUserId(userId, positionName,
                                    "intauth_authorized_representative_missing")
                            : requireIntAuthUserByEmployeeUserId(employeeUserId, positionName,
                                    "intauth_authorized_representative_missing");
                    AdminUserDO localUser = requireLocalEnabledUserByUsername(authUser.username(), positionName,
                            "local_authorized_representative_missing");
                    resolvedUserIds.add(localUser.getId());
                }
            }
            if (resolvedUserIds.isEmpty()) {
                throw mappingInvalid(positionName, "authorized_representative_assignment_missing");
            }
            return new ArrayList<>(resolvedUserIds);
        } catch (SQLException ex) {
            throw intAuthOrgSourceInvalid(positionName + ":" + ex.getMessage());
        }
    }

    private AdminUserDO requireLocalEnabledUserById(Long userId, String positionName, String reason) {
        AdminUserDO user = adminUserService.getUser(userId);
        if (user == null || StrUtil.isBlank(user.getUsername())
                || !Objects.equals(user.getStatus(), CommonStatusEnum.ENABLE.getStatus())) {
            throw mappingInvalid(positionName, reason);
        }
        return user;
    }

    private AdminUserDO requireLocalEnabledUserByUsername(String username, String positionName, String reason) {
        if (StrUtil.isBlank(username)) {
            throw mappingInvalid(positionName, reason);
        }
        AdminUserDO user = adminUserService.getUserByUsername(username.trim());
        if (user == null || !Objects.equals(user.getStatus(), CommonStatusEnum.ENABLE.getStatus())) {
            throw mappingInvalid(positionName, reason);
        }
        return user;
    }

    private IntAuthUser requireIntAuthUserByUsername(String username, String positionName, String reason) {
        if (StrUtil.isBlank(username)) {
            throw mappingInvalid(positionName, reason);
        }
        try (Connection connection = openIntAuthConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT user_id, username, status, manager_user_id, employee_user_id, department_id
                     FROM users
                     WHERE username = ?
                     """)) {
            statement.setString(1, username.trim());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw mappingInvalid(positionName, reason);
                }
                return toActiveIntAuthUser(positionName, reason, resultSet);
            }
        } catch (SQLException ex) {
            throw intAuthOrgSourceInvalid(ex.getMessage());
        }
    }

    private IntAuthUser requireIntAuthUserByUserId(String userId, String positionName, String reason) {
        try (Connection connection = openIntAuthConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT user_id, username, status, manager_user_id, employee_user_id, department_id
                     FROM users
                     WHERE user_id = ?
                     """)) {
            statement.setString(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw mappingInvalid(positionName, reason);
                }
                return toActiveIntAuthUser(positionName, reason, resultSet);
            }
        } catch (SQLException ex) {
            throw intAuthOrgSourceInvalid(ex.getMessage());
        }
    }

    private IntAuthUser requireIntAuthUserByEmployeeUserId(String employeeUserId, String positionName, String reason) {
        try (Connection connection = openIntAuthConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT user_id, username, status, manager_user_id, employee_user_id, department_id
                     FROM users
                     WHERE employee_user_id = ?
                     """)) {
            statement.setString(1, employeeUserId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw mappingInvalid(positionName, reason);
                }
                return toActiveIntAuthUser(positionName, reason, resultSet);
            }
        } catch (SQLException ex) {
            throw intAuthOrgSourceInvalid(ex.getMessage());
        }
    }

    private List<String> loadDepartmentManagerEmployeeUserIds(String positionName, Long departmentId) {
        try (Connection connection = openIntAuthConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT employee_user_id
                     FROM org_employees
                     WHERE department_id = ?
                       AND is_department_manager = 1
                     ORDER BY sort_order ASC, employee_id ASC
                     """)) {
            statement.setLong(1, departmentId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<String> employeeUserIds = new ArrayList<>();
                while (resultSet.next()) {
                    String employeeUserId = StrUtil.trimToNull(resultSet.getString("employee_user_id"));
                    if (employeeUserId != null) {
                        employeeUserIds.add(employeeUserId);
                    }
                }
                return employeeUserIds;
            }
        } catch (SQLException ex) {
            throw intAuthOrgSourceInvalid(positionName + ":" + ex.getMessage());
        }
    }

    private IntAuthUser toActiveIntAuthUser(String positionName, String reason, ResultSet resultSet) throws SQLException {
        String username = StrUtil.trimToNull(resultSet.getString("username"));
        String status = StrUtil.trimToEmpty(resultSet.getString("status"));
        if (username == null || !"active".equalsIgnoreCase(status)) {
            throw mappingInvalid(positionName, reason);
        }
        Long departmentId = null;
        long rawDepartmentId = resultSet.getLong("department_id");
        if (!resultSet.wasNull()) {
            departmentId = rawDepartmentId;
        }
        return new IntAuthUser(
                StrUtil.trimToEmpty(resultSet.getString("user_id")),
                username,
                status,
                StrUtil.trimToNull(resultSet.getString("manager_user_id")),
                StrUtil.trimToNull(resultSet.getString("employee_user_id")),
                departmentId
        );
    }

    private Connection openIntAuthConnection() throws SQLException {
        String dbPath = StrUtil.trimToNull(properties.getDbPath());
        if (dbPath == null) {
            throw exception(INTAUTH_ORG_SOURCE_INVALID, "yudao.dcc.int-auth.db-path");
        }
        Path path = Path.of(dbPath);
        if (!Files.isRegularFile(path)) {
            throw intAuthOrgSourceInvalid(dbPath);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + path);
    }

    private RuntimeException mappingInvalid(String positionName, String reason) {
        return exception(APPROVAL_POSITION_UPLOADER_MAPPING_INVALID, describeMappingInvalid(positionName, reason));
    }

    private RuntimeException intAuthOrgSourceInvalid(String detail) {
        return exception(INTAUTH_ORG_SOURCE_INVALID, detail);
    }

    private String describeMappingInvalid(String positionName, String reason) {
        return switch (reason) {
            case "authorized_representative_assignment_missing" ->
                    StrUtil.format("{} requires an assigned IntAuth quality system approver", positionName);
            case "direct_manager_missing" ->
                    StrUtil.format("{} requires the submitter to have a direct manager in IntAuth", positionName);
            case "department_missing" ->
                    StrUtil.format("{} requires the submitter to belong to an IntAuth department", positionName);
            case "department_manager_missing" ->
                    StrUtil.format("{} requires at least one department manager in IntAuth", positionName);
            case "local_submitter_missing" ->
                    StrUtil.format("{} cannot resolve because the submitter is missing or disabled in the local user directory",
                            positionName);
            case "intauth_submitter_missing" ->
                    StrUtil.format("{} cannot resolve because the submitter is missing or inactive in IntAuth", positionName);
            case "intauth_manager_missing" ->
                    StrUtil.format("{} cannot resolve because the submitter's direct manager is missing or inactive in IntAuth",
                            positionName);
            case "local_manager_missing" ->
                    StrUtil.format("{} cannot resolve because the submitter's direct manager is not mapped to an enabled local user",
                            positionName);
            case "intauth_department_manager_missing" ->
                    StrUtil.format("{} cannot resolve because a department manager is missing or inactive in IntAuth",
                            positionName);
            case "local_department_manager_missing" ->
                    StrUtil.format("{} cannot resolve because a department manager is not mapped to an enabled local user",
                            positionName);
            case "intauth_authorized_representative_missing" ->
                    StrUtil.format("{} cannot resolve because an assigned IntAuth quality system approver is missing or inactive",
                            positionName);
            case "local_authorized_representative_missing" ->
                    StrUtil.format("{} cannot resolve because an assigned IntAuth quality system approver is not mapped to an enabled local user",
                            positionName);
            default -> StrUtil.format("{} cannot resolve because {}", positionName, reason);
        };
    }

    private record IntAuthUser(String userId, String username, String status,
                               String managerUserId, String employeeUserId, Long departmentId) {
    }

}
