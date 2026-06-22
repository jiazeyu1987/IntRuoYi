package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.dal.dataobject.definition.BpmProcessDefinitionInfoDO;
import cn.iocoder.yudao.module.bpm.service.definition.BpmProcessDefinitionService;
import cn.iocoder.yudao.module.dcc.service.file.DccElectronicSignatureAuthorizationService;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrPermissionScopeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrPermissionScopeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseProcessBatchRecordMapper;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.MenuDO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleMenuDO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.UserRoleDO;
import cn.iocoder.yudao.module.system.dal.mysql.permission.MenuMapper;
import cn.iocoder.yudao.module.system.dal.mysql.permission.RoleMenuMapper;
import cn.iocoder.yudao.module.system.dal.mysql.permission.UserRoleMapper;
import jakarta.annotation.Resource;
import org.flowable.engine.repository.ProcessDefinition;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Import(MesProEdhrRehearsalReadinessServiceImpl.class)
class MesProEdhrRehearsalReadinessServiceTest extends BaseDbUnitTest {

    private static final Long ROUTE_ID = 922045L;
    private static final Long EXECUTOR_ID = 611L;
    private static final Long APPROVER_ID = 916L;
    private static final Long ARCHIVER_ID = 1161L;
    private static final String BPM_PROCESS_KEY = "mes-edhr-approval-v1";

    @Resource
    private MesProEdhrRehearsalReadinessService readinessService;
    @Resource
    private MenuMapper menuMapper;
    @Resource
    private UserRoleMapper userRoleMapper;
    @Resource
    private RoleMenuMapper roleMenuMapper;
    @Resource
    private MesProRouteUseProcessBatchRecordMapper routeUseProcessBatchRecordMapper;
    @Resource
    private MesProEdhrPermissionScopeMapper permissionScopeMapper;

    @MockitoBean
    private DccElectronicSignatureAuthorizationService signatureAuthorizationService;
    @MockitoBean
    private BpmProcessDefinitionService bpmProcessDefinitionService;

    @Test
    void preflight_passesWhenAllRehearsalPrerequisitesArePresent() {
        seedMenu(EXECUTOR_ID, 7001L, 900220L, "eDHR批记录", null);
        seedMenu(EXECUTOR_ID, 7001L, 900230L, "eDHR工作任务", "mes:pro-edhr-work-task:query");
        seedMenu(APPROVER_ID, 7002L, 900220L, "eDHR批记录", null);
        seedMenu(APPROVER_ID, 7002L, 900240L, "eDHR审批", "mes:pro-batch-record-execution:approve");
        seedMenu(ARCHIVER_ID, 7003L, 900220L, "eDHR批记录", null);
        seedMenu(ARCHIVER_ID, 7003L, 900250L, "eDHR归档", "mes:pro-batch-record-execution-archive:create");
        insertRouteRecord(8001L, 1001L);
        insertPermissionScope(1001L);
        when(signatureAuthorizationService.getAuthorizationMap(List.of(EXECUTOR_ID, APPROVER_ID, ARCHIVER_ID)))
                .thenReturn(Map.of(EXECUTOR_ID, true, APPROVER_ID, true, ARCHIVER_ID, true));
        ProcessDefinition definition = Mockito.mock(ProcessDefinition.class);
        when(definition.getId()).thenReturn("mes-edhr-approval-v1:1:definition");
        when(bpmProcessDefinitionService.getActiveProcessDefinition(BPM_PROCESS_KEY)).thenReturn(definition);
        BpmProcessDefinitionInfoDO definitionInfo = new BpmProcessDefinitionInfoDO()
                .setProcessDefinitionId("mes-edhr-approval-v1:1:definition")
                .setStartUserIds(List.of(EXECUTOR_ID));
        when(bpmProcessDefinitionService.getProcessDefinitionInfo("mes-edhr-approval-v1:1:definition"))
                .thenReturn(definitionInfo);
        when(bpmProcessDefinitionService.canUserStartProcessDefinition(definitionInfo, EXECUTOR_ID)).thenReturn(true);

        MesProEdhrRehearsalReadinessResult result = readinessService.check(new MesProEdhrRehearsalReadinessCommand()
                .setRouteId(ROUTE_ID)
                .setExecutorUserId(EXECUTOR_ID)
                .setApproverUserId(APPROVER_ID)
                .setArchiverUserId(ARCHIVER_ID));

        assertEquals(MesProEdhrRehearsalReadinessResult.STATUS_PASS, result.getOverallStatus());
        assertTrue(result.getItems().stream().noneMatch(item ->
                MesProEdhrRehearsalReadinessResult.ITEM_STATUS_BLOCKER.equals(item.getStatus())));
    }

    @Test
    void preflight_reportsBlockersWithoutRepairingMissingPrerequisites() {
        seedMenu(EXECUTOR_ID, 7001L, 900230L, "eDHR工作任务", "mes:pro-edhr-work-task:query");
        insertRouteRecord(8001L, null);
        when(signatureAuthorizationService.getAuthorizationMap(List.of(EXECUTOR_ID, APPROVER_ID, ARCHIVER_ID)))
                .thenReturn(Map.of(EXECUTOR_ID, true, APPROVER_ID, false, ARCHIVER_ID, false));
        ProcessDefinition definition = Mockito.mock(ProcessDefinition.class);
        when(definition.getId()).thenReturn("mes-edhr-approval-v1:1:definition");
        when(bpmProcessDefinitionService.getActiveProcessDefinition(BPM_PROCESS_KEY)).thenReturn(definition);
        BpmProcessDefinitionInfoDO definitionInfo = new BpmProcessDefinitionInfoDO()
                .setProcessDefinitionId("mes-edhr-approval-v1:1:definition")
                .setStartUserIds(List.of(999L));
        when(bpmProcessDefinitionService.getProcessDefinitionInfo("mes-edhr-approval-v1:1:definition"))
                .thenReturn(definitionInfo);
        when(bpmProcessDefinitionService.canUserStartProcessDefinition(definitionInfo, EXECUTOR_ID)).thenReturn(false);

        MesProEdhrRehearsalReadinessResult result = readinessService.check(new MesProEdhrRehearsalReadinessCommand()
                .setRouteId(ROUTE_ID)
                .setExecutorUserId(EXECUTOR_ID)
                .setApproverUserId(APPROVER_ID)
                .setArchiverUserId(ARCHIVER_ID));

        assertEquals(MesProEdhrRehearsalReadinessResult.STATUS_BLOCKED, result.getOverallStatus());
        assertHasBlocker(result, "MENU_PARENT_MISSING", "executor");
        assertHasBlocker(result, "MENU_MISSING", "approver");
        assertHasBlocker(result, "MENU_MISSING", "archiver");
        assertHasBlocker(result, "SIGNATURE_AUTH_MISSING", "approver");
        assertHasBlocker(result, "SIGNATURE_AUTH_MISSING", "archiver");
        assertHasBlocker(result, "BPM_START_USER_DENIED", "executor");
        assertHasBlocker(result, "PERMISSION_SCOPE_MISSING", "route");
        assertEquals(0L, permissionScopeMapper.selectCount());
        verify(signatureAuthorizationService, never()).updateAuthorization(APPROVER_ID, true);
    }

    private void assertHasBlocker(MesProEdhrRehearsalReadinessResult result, String code, String roleKey) {
        assertTrue(result.getItems().stream().anyMatch(item ->
                        code.equals(item.getCode())
                                && roleKey.equals(item.getRoleKey())
                                && MesProEdhrRehearsalReadinessResult.ITEM_STATUS_BLOCKER.equals(item.getStatus())),
                "Missing blocker " + code + " for " + roleKey);
    }

    private void seedMenu(Long userId, Long roleId, Long menuId, String menuName, String permission) {
        if (userRoleMapper.selectListByUserId(userId).stream().noneMatch(row -> roleId.equals(row.getRoleId()))) {
            userRoleMapper.insert(new UserRoleDO().setUserId(userId).setRoleId(roleId));
        }
        if (menuMapper.selectById(menuId) == null) {
            menuMapper.insert(new MenuDO()
                    .setId(menuId)
                    .setName(menuName)
                    .setParentId(0L)
                    .setPermission(permission)
                    .setStatus(0));
        }
        roleMenuMapper.insert(new RoleMenuDO().setRoleId(roleId).setMenuId(menuId));
    }

    private void insertRouteRecord(Long id, Long permissionScopeId) {
        routeUseProcessBatchRecordMapper.insert(new MesProRouteUseProcessBatchRecordDO()
                .setId(id)
                .setRouteUseProcessConfigId(7001L)
                .setRouteId(ROUTE_ID)
                .setRouteProcessId(9001L)
                .setUseType("BATCH")
                .setBatchRecordReportId("RPT-1")
                .setReportSort(1)
                .setPermissionScopeId(permissionScopeId));
    }

    private void insertPermissionScope(Long id) {
        permissionScopeMapper.insert(new MesProEdhrPermissionScopeDO()
                .setId(id)
                .setScopeName("record-table-RPT-1")
                .setObjectType("RECORD_TABLE")
                .setObjectId("RPT-1")
                .setStatus("ENABLED")
                .setVersion(1));
    }
}
