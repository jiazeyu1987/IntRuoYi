package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrOperationAuditRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrProcessFormPermissionRuleRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrProcessFormPermissionRuleSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrProcessFormPermissionRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrPermissionRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrPermissionScopeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrProcessFormPermissionRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrPermissionRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrPermissionScopeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.dept.dto.DeptRespDTO;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import javax.sql.DataSource;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_CANDIDATE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_ROUTE_BINDING_MISSING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@Import({MesProEdhrProcessFormPermissionRuleServiceImpl.class, MesProEdhrPermissionScopeServiceImpl.class})
class MesProEdhrProcessFormPermissionRuleServiceImplTest extends BaseDbUnitTest {

    @Resource
    private MesProEdhrProcessFormPermissionRuleService processFormPermissionRuleService;
    @Resource
    private MesProEdhrProcessFormPermissionRuleMapper processFormPermissionRuleMapper;
    @Resource
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Resource
    private MesProRouteFlowConfigMapper routeFlowConfigMapper;
    @Resource
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Resource
    private MesProEdhrPermissionScopeMapper permissionScopeMapper;
    @Resource
    private MesProEdhrPermissionRuleMapper permissionRuleMapper;
    @Resource
    private DataSource dataSource;

    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private PermissionApi permissionApi;
    @MockitoBean
    private DeptApi deptApi;
    @MockitoBean
    private MesProEdhrOperationAuditService operationAuditService;
    @MockitoBean
    private MesProRouteProcessService routeProcessService;

    @BeforeEach
    void setTenant() {
        TenantContextHolder.setTenantId(122L);
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute(
                "ALTER TABLE mes_pro_route_flow_process_batch_record ADD COLUMN IF NOT EXISTS form_slot_type VARCHAR(32)");
        jdbcTemplate.execute(
                "ALTER TABLE mes_pro_route_flow_process_batch_record ADD COLUMN IF NOT EXISTS required_policy VARCHAR(32)");
        jdbcTemplate.execute(
                "ALTER TABLE mes_pro_route_flow_process_batch_record ADD COLUMN IF NOT EXISTS required_condition_json CLOB");
        jdbcTemplate.execute(
                "ALTER TABLE mes_pro_route_flow_process_batch_record ADD COLUMN IF NOT EXISTS owner_role_key VARCHAR(64)");
        jdbcTemplate.execute(
                "ALTER TABLE mes_pro_route_flow_process_batch_record ADD COLUMN IF NOT EXISTS archive_visibility VARCHAR(32)");
        jdbcTemplate.execute(
                "ALTER TABLE mes_pro_route_flow_process_batch_record ADD COLUMN IF NOT EXISTS slot_config_snapshot_hash VARCHAR(128)");
        when(operationAuditService.record(any(MesProEdhrOperationAuditCommand.class)))
                .thenReturn(new MesProEdhrOperationAuditRespVO().setId(9001L));
    }

    @Test
    void saveRule_ignoresSubmittedSignatureRulesForOrdinaryProcessForm() {
        insertRouteBatchRecord(8801L, 5101L, "REPORT-001", null);
        when(adminUserApi.getUserList(List.of(101L, 102L))).thenReturn(List.of(
                adminUser(101L, "张三", CommonStatusEnum.ENABLE.getStatus()),
                adminUser(102L, "李四", CommonStatusEnum.ENABLE.getStatus())));
        when(permissionApi.getUserRoleIdListByRoleIds(List.of(7001L))).thenReturn(Set.of(201L, 202L));
        when(adminUserApi.getUserList(Set.of(201L, 202L))).thenReturn(List.of(
                adminUser(201L, "审批甲", CommonStatusEnum.ENABLE.getStatus()),
                adminUser(202L, "审批乙", CommonStatusEnum.DISABLE.getStatus())));
        DeptRespDTO dept = new DeptRespDTO();
        dept.setId(8001L);
        dept.setLeaderUserId(301L);
        dept.setStatus(CommonStatusEnum.ENABLE.getStatus());
        when(deptApi.getDeptList(List.of(8001L))).thenReturn(List.of(dept));
        when(adminUserApi.getUserList(List.of(301L))).thenReturn(List.of(
                adminUser(301L, "部门负责人", CommonStatusEnum.ENABLE.getStatus())));

        MesProEdhrProcessFormPermissionRuleRespVO saved;
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(113L);
            security.when(SecurityFrameworkUtils::getLoginUserNickname).thenReturn("aoteman");
            saved = processFormPermissionRuleService.saveRule(new MesProEdhrProcessFormPermissionRuleSaveReqVO()
                    .setRouteProcessId(5101L)
                    .setBatchRecordReportId("REPORT-001")
                    .setFillRule(candidateRule("USERS", List.of(101L, 102L), "ANY_ONE", 120, true, "填写候选"))
                    .setSignatureRules(List.of(
                            signatureRule("R1C1", "APPROVAL", candidateRule("ROLE", List.of(7001L), "ANY_ONE", 60, true, "审批位")),
                            signatureRule("R2C1", "APPROVE", candidateRule("DEPT_LEADER", List.of(8001L), "ALL", 90, true, "批准位")))));
        }

        assertEquals("CONFIGURED", saved.getFillRuleStatus());
        assertEquals("NOT_CONFIGURED", saved.getSignatureRuleStatus());
        assertTrue(saved.getSignatureRules().isEmpty());
        List<MesProEdhrProcessFormPermissionRuleDO> persisted =
                processFormPermissionRuleMapper.selectListByRouteProcessAndReport(5101L, "REPORT-001");
        assertEquals(1, persisted.size());
        assertTrue(persisted.stream().anyMatch(rule -> "FILL".equals(rule.getRuleType())));
        assertFalse(persisted.stream().anyMatch(rule -> "SIGNATURE".equals(rule.getRuleType())));

        MesProEdhrProcessFormPermissionRuleRespVO queried =
                processFormPermissionRuleService.getRule(5101L, "REPORT-001");

        assertEquals("CONFIGURED", queried.getFillRuleStatus());
        assertNotNull(queried.getFillRule());
        assertEquals(List.of(101L, 102L), queried.getFillRule().getCandidateSourceIds());
        assertEquals(2, queried.getFillRule().getCandidateUsers().size());
        assertEquals("张三", queried.getFillRule().getCandidateUsers().get(0).getDisplayName());
        assertEquals("NOT_CONFIGURED", queried.getSignatureRuleStatus());
        assertTrue(queried.getSignatureRules().isEmpty());
        assertNotNull(queried.getPermissionScopeId());
    }

    @Test
    void saveRule_autoCreatesPermissionScopeAndBindsRouteBatchRecord() {
        insertRouteBatchRecord(8802L, 5201L, "REPORT-010", null);
        when(adminUserApi.getUserList(List.of(101L))).thenReturn(List.of(
                adminUser(101L, "填写人", CommonStatusEnum.ENABLE.getStatus())));
        when(permissionApi.getUserRoleIdListByRoleIds(List.of(7001L))).thenReturn(Set.of(201L));
        when(adminUserApi.getUserList(Set.of(201L))).thenReturn(List.of(
                adminUser(201L, "审批人", CommonStatusEnum.ENABLE.getStatus())));

        MesProEdhrProcessFormPermissionRuleRespVO saved;
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(113L);
            security.when(SecurityFrameworkUtils::getLoginUserNickname).thenReturn("aoteman");
            saved = processFormPermissionRuleService.saveRule(
                    new MesProEdhrProcessFormPermissionRuleSaveReqVO()
                            .setRouteProcessId(5201L)
                            .setBatchRecordReportId("REPORT-010")
                            .setFillRule(candidateRule("USER", List.of(101L), "ANY_ONE", 120, true, "填写"))
                            .setSignatureRules(List.of(signatureRule("R1C1", "APPROVAL",
                                    candidateRule("ROLE", List.of(7001L), "ANY_ONE", 60, true, "审批")))));
        }

        assertNotNull(saved.getPermissionScopeId());
        MesProRouteFlowProcessBatchRecordDO bound = routeFlowProcessBatchRecordMapper.selectById(8802L);
        assertEquals(saved.getPermissionScopeId(), bound.getPermissionScopeId());
        MesProEdhrPermissionScopeDO scope = permissionScopeMapper.selectById(saved.getPermissionScopeId());
        assertEquals("ROUTE_PROCESS_BATCH_RECORD", scope.getObjectType());
        assertEquals("5201|REPORT-010", scope.getObjectId());
        List<MesProEdhrPermissionRuleDO> rules = permissionRuleMapper.selectListByScopeId(saved.getPermissionScopeId());
        assertTrue(rules.stream().anyMatch(rule -> "USER".equals(rule.getSubjectType())
                && Long.valueOf(101L).equals(rule.getSubjectId()) && "FILL".equals(rule.getAbility())));
        assertFalse(rules.stream().anyMatch(rule -> "SIGN".equals(rule.getAbility())
                || "APPROVE".equals(rule.getAbility())));
    }

    @Test
    void saveRule_persistsProductionEquipmentAndQualityFillRules() {
        insertRouteBatchRecord(8803L, 5301L, "REPORT-020", null);
        when(adminUserApi.getUserList(List.of(101L))).thenReturn(List.of(
                adminUser(101L, "生产填写", CommonStatusEnum.ENABLE.getStatus())));
        when(adminUserApi.getUserList(List.of(102L))).thenReturn(List.of(
                adminUser(102L, "设备填写", CommonStatusEnum.ENABLE.getStatus())));
        when(adminUserApi.getUserList(List.of(103L))).thenReturn(List.of(
                adminUser(103L, "质量填写", CommonStatusEnum.ENABLE.getStatus())));

        MesProEdhrProcessFormPermissionRuleRespVO saved;
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(113L);
            security.when(SecurityFrameworkUtils::getLoginUserNickname).thenReturn("aoteman");
            saved = processFormPermissionRuleService.saveRule(
                    new MesProEdhrProcessFormPermissionRuleSaveReqVO()
                            .setRouteProcessId(5301L)
                            .setBatchRecordReportId("REPORT-020")
                            .setFillRule(candidateRule("USER", List.of(101L), "ANY_ONE", 120, true, "生产"))
                            .setEquipmentFillRule(candidateRule("USER", List.of(102L), "ANY_ONE", 90, true, "设备"))
                            .setQualityFillRule(candidateRule("USER", List.of(103L), "ANY_ONE", 60, true, "质量")));
        }

        assertEquals("CONFIGURED", saved.getFillRuleStatus());
        assertEquals("CONFIGURED", saved.getEquipmentFillRuleStatus());
        assertEquals("CONFIGURED", saved.getQualityFillRuleStatus());
        assertEquals(List.of(101L), saved.getFillRule().getCandidateSourceIds());
        assertEquals(List.of(102L), saved.getEquipmentFillRule().getCandidateSourceIds());
        assertEquals(List.of(103L), saved.getQualityFillRule().getCandidateSourceIds());

        List<MesProEdhrProcessFormPermissionRuleDO> persisted =
                processFormPermissionRuleMapper.selectListByRouteProcessAndReport(5301L, "REPORT-020");
        assertEquals(3, persisted.size());
        assertTrue(persisted.stream().anyMatch(rule -> "FILL".equals(rule.getRuleType())));
        assertTrue(persisted.stream().anyMatch(rule -> "EQUIPMENT_FILL".equals(rule.getRuleType())));
        assertTrue(persisted.stream().anyMatch(rule -> "QUALITY_FILL".equals(rule.getRuleType())));

        List<MesProEdhrPermissionRuleDO> permissionRules =
                permissionRuleMapper.selectListByScopeId(saved.getPermissionScopeId());
        assertTrue(permissionRules.stream().anyMatch(rule -> Long.valueOf(101L).equals(rule.getSubjectId())
                && "FILL".equals(rule.getAbility())));
        assertTrue(permissionRules.stream().anyMatch(rule -> Long.valueOf(102L).equals(rule.getSubjectId())
                && "EQUIPMENT_FILL".equals(rule.getAbility())));
        assertTrue(permissionRules.stream().anyMatch(rule -> Long.valueOf(103L).equals(rule.getSubjectId())
                && "QUALITY_FILL".equals(rule.getAbility())));

        MesProEdhrProcessFormPermissionRuleRespVO queried =
                processFormPermissionRuleService.getRule(5301L, "REPORT-020");
        assertEquals("设备填写", queried.getEquipmentFillRule().getCandidateUsers().get(0).getDisplayName());
        assertEquals("质量填写", queried.getQualityFillRule().getCandidateUsers().get(0).getDisplayName());
    }

    @Test
    void saveRule_replacesExistingRulesWithoutSoftDeleteUniqueConflict() {
        insertRouteBatchRecord(8805L, 5501L, "REPORT-040", null);
        when(adminUserApi.getUserList(List.of(101L))).thenReturn(List.of(
                adminUser(101L, "生产旧", CommonStatusEnum.ENABLE.getStatus())));
        when(adminUserApi.getUserList(List.of(102L))).thenReturn(List.of(
                adminUser(102L, "生产新", CommonStatusEnum.ENABLE.getStatus())));
        when(adminUserApi.getUserList(List.of(103L))).thenReturn(List.of(
                adminUser(103L, "设备新", CommonStatusEnum.ENABLE.getStatus())));
        when(adminUserApi.getUserList(List.of(104L))).thenReturn(List.of(
                adminUser(104L, "质量新", CommonStatusEnum.ENABLE.getStatus())));

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(113L);
            security.when(SecurityFrameworkUtils::getLoginUserNickname).thenReturn("aoteman");
            processFormPermissionRuleService.saveRule(
                    new MesProEdhrProcessFormPermissionRuleSaveReqVO()
                            .setRouteProcessId(5501L)
                            .setBatchRecordReportId("REPORT-040")
                            .setFillRule(candidateRule("USER", List.of(101L), "ANY_ONE", 120, true, "旧生产"))
                            .setEquipmentFillRule(candidateRule("USER", List.of(103L), "ANY_ONE", 90, true, "旧设备"))
                            .setQualityFillRule(candidateRule("USER", List.of(104L), "ANY_ONE", 60, true, "旧质量")));

            MesProEdhrProcessFormPermissionRuleRespVO saved = processFormPermissionRuleService.saveRule(
                    new MesProEdhrProcessFormPermissionRuleSaveReqVO()
                            .setRouteProcessId(5501L)
                            .setBatchRecordReportId("REPORT-040")
                            .setFillRule(candidateRule("USER", List.of(102L), "ANY_ONE", 120, true, "新生产"))
                            .setEquipmentFillRule(candidateRule("USER", List.of(103L), "ANY_ONE", 90, true, "新设备"))
                            .setQualityFillRule(candidateRule("USER", List.of(104L), "ANY_ONE", 60, true, "新质量")));

            assertEquals(List.of(102L), saved.getFillRule().getCandidateSourceIds());
        }

        List<MesProEdhrProcessFormPermissionRuleDO> persisted =
                processFormPermissionRuleMapper.selectListByRouteProcessAndReport(5501L, "REPORT-040");
        assertEquals(3, persisted.size());
        assertTrue(persisted.stream().allMatch(rule -> Boolean.TRUE.equals(rule.getEnabled())));
        assertTrue(persisted.stream().anyMatch(rule -> "FILL".equals(rule.getRuleType())
                && "102".equals(rule.getCandidateSourceIds())));
        assertEquals(3L, new JdbcTemplate(dataSource).queryForObject("""
                SELECT COUNT(*)
                FROM mes_pro_edhr_process_form_permission_rule
                WHERE route_process_id = 5501
                  AND batch_record_report_id = 'REPORT-040'
                """, Long.class));
    }

    @Test
    void saveRule_defaultsMissingDueMinutesToUnlimited() {
        insertRouteBatchRecord(8804L, 5401L, "REPORT-030", null);
        when(adminUserApi.getUserList(List.of(101L))).thenReturn(List.of(
                adminUser(101L, "生产填写", CommonStatusEnum.ENABLE.getStatus())));

        MesProEdhrProcessFormPermissionRuleRespVO saved;
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(113L);
            security.when(SecurityFrameworkUtils::getLoginUserNickname).thenReturn("aoteman");
            saved = processFormPermissionRuleService.saveRule(
                    new MesProEdhrProcessFormPermissionRuleSaveReqVO()
                            .setRouteProcessId(5401L)
                            .setBatchRecordReportId("REPORT-030")
                            .setFillRule(candidateRule("USER", List.of(101L), "ANY_ONE", null, true, "生产")));
        }

        assertEquals(Integer.MAX_VALUE, saved.getFillRule().getDueMinutes());
        List<MesProEdhrProcessFormPermissionRuleDO> persisted =
                processFormPermissionRuleMapper.selectListByRouteProcessAndReport(5401L, "REPORT-030");
        assertEquals(1, persisted.size());
        assertEquals(Integer.MAX_VALUE, persisted.get(0).getDueMinutes());
    }

    @Test
    void saveRule_failsFastWhenRoleCandidatePoolIsEmpty() {
        when(permissionApi.getUserRoleIdListByRoleIds(List.of(7002L))).thenReturn(Set.of());

        ServiceException exception = assertThrows(ServiceException.class,
                () -> processFormPermissionRuleService.saveRule(new MesProEdhrProcessFormPermissionRuleSaveReqVO()
                        .setRouteProcessId(5102L)
                        .setBatchRecordReportId("REPORT-002")
                        .setFillRule(candidateRule("ROLE", List.of(7002L), "ANY_ONE", 120, true, "空角色"))));

        assertEquals(PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_CANDIDATE_EMPTY.getCode(), exception.getCode());
        assertTrue(processFormPermissionRuleMapper.selectListByRouteProcessAndReport(5102L, "REPORT-002").isEmpty());
    }

    @Test
    void saveRule_rejectsRouteBatchRecordWhenBatchFlowConfigDisabled() {
        insertRouteBatchRecord(8806L, 5601L, "REPORT-050", null, false, true);
        when(adminUserApi.getUserList(List.of(101L))).thenReturn(List.of(
                adminUser(101L, "生产填写", CommonStatusEnum.ENABLE.getStatus())));

        ServiceException exception;
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(113L);
            security.when(SecurityFrameworkUtils::getLoginUserNickname).thenReturn("aoteman");
            exception = assertThrows(ServiceException.class,
                    () -> processFormPermissionRuleService.saveRule(
                            new MesProEdhrProcessFormPermissionRuleSaveReqVO()
                                    .setRouteProcessId(5601L)
                                    .setBatchRecordReportId("REPORT-050")
                                    .setFillRule(candidateRule("USER", List.of(101L), "ANY_ONE", 120,
                                            true, "生产"))));
        }

        assertEquals(PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_ROUTE_BINDING_MISSING.getCode(), exception.getCode());
        assertTrue(processFormPermissionRuleMapper.selectListByRouteProcessAndReport(5601L, "REPORT-050").isEmpty());
    }

    @Test
    void getRule_resolvesHistoricalRouteProcessBinding() {
        Long routeId = 8807L;
        Long historicalRouteProcessId = 5699L;
        Long currentRouteProcessId = 5701L;
        Long permissionScopeId = 9907L;
        insertRouteBatchRecord(routeId, historicalRouteProcessId, "REPORT-060", permissionScopeId);
        MesProRouteProcessDO currentRouteProcess = MesProRouteProcessDO.builder()
                .id(currentRouteProcessId)
                .routeId(routeId)
                .processId(6701L)
                .build();
        when(routeProcessService.resolveCurrentRouteProcess(currentRouteProcessId, null, null))
                .thenReturn(currentRouteProcess);
        when(routeProcessService.resolveCurrentRouteProcess(historicalRouteProcessId, routeId, null))
                .thenReturn(currentRouteProcess);

        MesProEdhrProcessFormPermissionRuleRespVO result =
                processFormPermissionRuleService.getRule(currentRouteProcessId, "REPORT-060");

        assertEquals(currentRouteProcessId, result.getRouteProcessId());
        assertEquals(permissionScopeId, result.getPermissionScopeId());
    }

    private MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule candidateRule(String sourceType,
                                                                                     List<Long> sourceIds,
                                                                                     String completionPolicy,
                                                                                     Integer dueMinutes,
                                                                                     Boolean enabled,
                                                                                     String remark) {
        return new MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule()
                .setCandidateSourceType(sourceType)
                .setCandidateSourceIds(sourceIds)
                .setCompletionPolicy(completionPolicy)
                .setDueMinutes(dueMinutes)
                .setEnabled(enabled)
                .setRemark(remark);
    }

    private MesProEdhrProcessFormPermissionRuleSaveReqVO.SignatureRule signatureRule(String cellKey,
                                                                                     String signatureRole,
                                                                                     MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule rule) {
        return new MesProEdhrProcessFormPermissionRuleSaveReqVO.SignatureRule()
                .setSignatureCellKey(cellKey)
                .setSignatureRole(signatureRole)
                .setRule(rule);
    }

    private AdminUserRespDTO adminUser(Long userId, String nickname, Integer status) {
        AdminUserRespDTO user = new AdminUserRespDTO();
        user.setId(userId);
        user.setNickname(nickname);
        user.setStatus(status);
        return user;
    }

    private void insertRouteBatchRecord(Long id, Long routeProcessId, String reportId, Long permissionScopeId) {
        insertRouteBatchRecord(id, routeProcessId, reportId, permissionScopeId, true, true);
    }

    private void insertRouteBatchRecord(Long id, Long routeProcessId, String reportId, Long permissionScopeId,
                                        boolean flowEnabled, boolean processEnabled) {
        MesProRouteFlowConfigDO flowConfig = MesProRouteFlowConfigDO.builder()
                .routeId(id)
                .useType("BATCH")
                .enabled(flowEnabled)
                .configVersion("TEST-BATCH-" + id)
                .build();
        routeFlowConfigMapper.insert(flowConfig);
        MesProRouteFlowProcessConfigDO processConfig = MesProRouteFlowProcessConfigDO.builder()
                .routeFlowConfigId(flowConfig.getId())
                .routeId(id)
                .routeProcessId(routeProcessId)
                .useType("BATCH")
                .enabled(processEnabled)
                .executionMode("SEQUENTIAL")
                .build();
        routeFlowProcessConfigMapper.insert(processConfig);
        routeFlowProcessBatchRecordMapper.insert(MesProRouteFlowProcessBatchRecordDO.builder()
                .id(id)
                .routeFlowProcessConfigId(processConfig.getId())
                .routeId(id)
                .routeProcessId(routeProcessId)
                .useType("BATCH")
                .batchRecordReportId(reportId)
                .recordCategory("BATCH_RECORD")
                .validationProfile("CONTROLLED_BATCH")
                .permissionScopeId(permissionScopeId)
                .recordCategorySnapshotHash("hash-" + id)
                .reportSort(1)
                .build());
    }
}
