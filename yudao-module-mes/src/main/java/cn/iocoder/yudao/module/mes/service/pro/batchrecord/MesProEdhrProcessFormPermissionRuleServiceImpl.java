package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrProcessFormPermissionRuleRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrProcessFormPermissionRuleSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrProcessFormPermissionRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrProcessFormPermissionRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteFlowConfigTypeEnum;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.dept.dto.DeptRespDTO;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserNickname;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_CANDIDATE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_COMPLETION_POLICY_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_ROUTE_BINDING_MISSING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_SOURCE_INVALID;

@Service
public class MesProEdhrProcessFormPermissionRuleServiceImpl implements MesProEdhrProcessFormPermissionRuleService {

    private static final String RULE_TYPE_FILL = "FILL";
    private static final String RULE_TYPE_EQUIPMENT_FILL = "EQUIPMENT_FILL";
    private static final String RULE_TYPE_QUALITY_FILL = "QUALITY_FILL";
    private static final String SOURCE_TYPE_USER = "USER";
    private static final String SOURCE_TYPE_USERS = "USERS";
    private static final String SOURCE_TYPE_ROLE = "ROLE";
    private static final String SOURCE_TYPE_DEPT = "DEPT";
    private static final String SOURCE_TYPE_DEPT_LEADER = "DEPT_LEADER";
    private static final Set<String> SUPPORTED_SOURCE_TYPES = Set.of(
            SOURCE_TYPE_USER, SOURCE_TYPE_USERS, SOURCE_TYPE_ROLE, SOURCE_TYPE_DEPT, SOURCE_TYPE_DEPT_LEADER);
    private static final Set<String> SUPPORTED_COMPLETION_POLICIES = Set.of("ANY_ONE", "ALL");
    private static final String STATUS_NOT_CONFIGURED = "NOT_CONFIGURED";
    private static final String STATUS_CONFIGURED = "CONFIGURED";
    private static final String OBJECT_TYPE_ROUTE_PROCESS_BATCH_RECORD = "ROUTE_PROCESS_BATCH_RECORD";
    private static final String DECISION_ALLOW = "ALLOW";
    private static final String STATUS_ENABLED = "ENABLED";
    private static final int UNLIMITED_DUE_MINUTES = Integer.MAX_VALUE;

    @Resource
    private MesProEdhrProcessFormPermissionRuleMapper processFormPermissionRuleMapper;
    @Resource
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Resource
    private MesProRouteFlowConfigMapper routeFlowConfigMapper;
    @Resource
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesProEdhrPermissionScopeService permissionScopeService;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private PermissionApi permissionApi;
    @Resource
    private DeptApi deptApi;

    @Override
    public MesProEdhrProcessFormPermissionRuleRespVO getRule(Long routeProcessId, String batchRecordReportId) {
        MesProRouteFlowProcessBatchRecordDO routeBatchRecord = findRouteBatchRecord(routeProcessId, batchRecordReportId);
        List<MesProEdhrProcessFormPermissionRuleDO> rules =
                processFormPermissionRuleMapper.selectListByRouteProcessAndReport(routeProcessId, batchRecordReportId);
        if (rules.isEmpty() && routeBatchRecord != null
                && !Objects.equals(routeProcessId, routeBatchRecord.getRouteProcessId())) {
            rules = processFormPermissionRuleMapper.selectListByRouteProcessAndReport(
                    routeBatchRecord.getRouteProcessId(), batchRecordReportId);
        }
        Map<String, MesProEdhrProcessFormPermissionRuleRespVO.CandidateRule> ruleMap = rules.stream()
                .collect(Collectors.toMap(MesProEdhrProcessFormPermissionRuleDO::getRuleType,
                        this::toCandidateResp, (first, ignored) -> first));
        MesProEdhrProcessFormPermissionRuleRespVO.CandidateRule fillRule = ruleMap.get(RULE_TYPE_FILL);
        MesProEdhrProcessFormPermissionRuleRespVO.CandidateRule equipmentFillRule =
                ruleMap.get(RULE_TYPE_EQUIPMENT_FILL);
        MesProEdhrProcessFormPermissionRuleRespVO.CandidateRule qualityFillRule =
                ruleMap.get(RULE_TYPE_QUALITY_FILL);
        return new MesProEdhrProcessFormPermissionRuleRespVO()
                .setRouteProcessId(routeProcessId)
                .setBatchRecordReportId(batchRecordReportId)
                .setFillRuleStatus(fillRule == null ? STATUS_NOT_CONFIGURED : STATUS_CONFIGURED)
                .setEquipmentFillRuleStatus(equipmentFillRule == null ? STATUS_NOT_CONFIGURED : STATUS_CONFIGURED)
                .setQualityFillRuleStatus(qualityFillRule == null ? STATUS_NOT_CONFIGURED : STATUS_CONFIGURED)
                .setSignatureRuleStatus(STATUS_NOT_CONFIGURED)
                .setPermissionScopeId(routeBatchRecord == null ? null : routeBatchRecord.getPermissionScopeId())
                .setFillRule(fillRule)
                .setEquipmentFillRule(equipmentFillRule)
                .setQualityFillRule(qualityFillRule)
                .setSignatureRules(List.of());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProEdhrProcessFormPermissionRuleRespVO saveRule(MesProEdhrProcessFormPermissionRuleSaveReqVO reqVO) {
        normalizeCandidateRuleDueMinutes(reqVO.getFillRule());
        normalizeCandidateRuleDueMinutes(reqVO.getEquipmentFillRule());
        normalizeCandidateRuleDueMinutes(reqVO.getQualityFillRule());
        validateCandidateRule(reqVO.getFillRule());
        validateOptionalCandidateRule(reqVO.getEquipmentFillRule());
        validateOptionalCandidateRule(reqVO.getQualityFillRule());
        processFormPermissionRuleMapper.physicalDeleteByRouteProcessAndReport(
                reqVO.getRouteProcessId(), reqVO.getBatchRecordReportId());
        processFormPermissionRuleMapper.insert(toDO(reqVO, RULE_TYPE_FILL, "", null, reqVO.getFillRule()));
        if (reqVO.getEquipmentFillRule() != null) {
            processFormPermissionRuleMapper.insert(toDO(reqVO, RULE_TYPE_EQUIPMENT_FILL, "", null,
                    reqVO.getEquipmentFillRule()));
        }
        if (reqVO.getQualityFillRule() != null) {
            processFormPermissionRuleMapper.insert(toDO(reqVO, RULE_TYPE_QUALITY_FILL, "", null,
                    reqVO.getQualityFillRule()));
        }
        bindPermissionScope(reqVO);
        return getRule(reqVO.getRouteProcessId(), reqVO.getBatchRecordReportId());
    }

    private void normalizeCandidateRuleDueMinutes(MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule rule) {
        if (rule != null) {
            rule.setDueMinutes(UNLIMITED_DUE_MINUTES);
        }
    }

    private MesProEdhrProcessFormPermissionRuleRespVO.CandidateRule toResp(
            MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule rule) {
        return new MesProEdhrProcessFormPermissionRuleRespVO.CandidateRule()
                .setCandidateSourceType(rule.getCandidateSourceType())
                .setCandidateSourceIds(rule.getCandidateSourceIds())
                .setCompletionPolicy(rule.getCompletionPolicy())
                .setDueMinutes(rule.getDueMinutes())
                .setEnabled(rule.getEnabled())
                .setRemark(rule.getRemark())
                .setCandidateUsers(List.of());
    }

    private void bindPermissionScope(MesProEdhrProcessFormPermissionRuleSaveReqVO reqVO) {
        MesProRouteFlowProcessBatchRecordDO routeBatchRecord =
                findRouteBatchRecord(reqVO.getRouteProcessId(), reqVO.getBatchRecordReportId());
        if (routeBatchRecord == null || routeBatchRecord.getId() == null) {
            throw exception(PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_ROUTE_BINDING_MISSING,
                    reqVO.getRouteProcessId(), reqVO.getBatchRecordReportId());
        }
        MesProEdhrPermissionScopeDetailResult scope = permissionScopeService.saveRules(
                new MesProEdhrPermissionScopeSaveCommand()
                        .setScopeId(routeBatchRecord.getPermissionScopeId())
                        .setScopeName("route-process-batch-record-" + reqVO.getRouteProcessId()
                                + "-" + reqVO.getBatchRecordReportId())
                        .setObjectType(OBJECT_TYPE_ROUTE_PROCESS_BATCH_RECORD)
                        .setObjectId(buildScopeObjectId(reqVO.getRouteProcessId(), reqVO.getBatchRecordReportId()))
                        .setActorUserId(getLoginUserId())
                        .setActorUsername(getLoginUserNickname())
                        .setRules(buildPermissionRules(reqVO)));
        if (!Objects.equals(routeBatchRecord.getPermissionScopeId(), scope.getScopeId())) {
            routeFlowProcessBatchRecordMapper.updateById(MesProRouteFlowProcessBatchRecordDO.builder()
                    .id(routeBatchRecord.getId())
                    .permissionScopeId(scope.getScopeId())
                    .build());
        }
    }

    private MesProRouteFlowProcessBatchRecordDO findRouteBatchRecord(Long routeProcessId, String batchRecordReportId) {
        String batchUseType = MesProRouteFlowConfigTypeEnum.BATCH.getType();
        List<MesProRouteFlowProcessBatchRecordDO> directCandidates =
                routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(
                        List.of(routeProcessId), batchUseType);
        MesProRouteFlowProcessBatchRecordDO directCandidate = directCandidates.stream()
                .filter(record -> Objects.equals(routeProcessId, record.getRouteProcessId())
                        && Objects.equals(StrUtil.trim(batchRecordReportId),
                        StrUtil.trim(record.getBatchRecordReportId())))
                .findFirst()
                .orElse(null);
        if (directCandidate != null) {
            return isEnabledBatchFlowRecord(directCandidate, batchUseType) ? directCandidate : null;
        }
        MesProRouteProcessDO currentRouteProcess =
                routeProcessService.resolveCurrentRouteProcess(routeProcessId, null, null);
        for (MesProRouteFlowProcessConfigDO config :
                routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(
                        currentRouteProcess.getRouteId(), batchUseType)) {
            if (!Boolean.TRUE.equals(config.getEnabled()) || config.getRouteProcessId() == null) {
                continue;
            }
            MesProRouteProcessDO resolved = routeProcessService.resolveCurrentRouteProcess(
                    config.getRouteProcessId(), currentRouteProcess.getRouteId(), null);
            if (!Objects.equals(resolved.getId(), currentRouteProcess.getId())) {
                continue;
            }
            MesProRouteFlowProcessBatchRecordDO historical = routeFlowProcessBatchRecordMapper
                    .selectListByRouteProcessIdsAndUseType(List.of(config.getRouteProcessId()), batchUseType)
                    .stream()
                    .filter(record -> Objects.equals(config.getRouteProcessId(), record.getRouteProcessId())
                            && Objects.equals(StrUtil.trim(batchRecordReportId),
                            StrUtil.trim(record.getBatchRecordReportId())))
                    .filter(record -> isEnabledBatchFlowRecord(record, batchUseType))
                    .findFirst()
                    .orElse(null);
            if (historical != null) {
                return historical;
            }
        }
        return null;
    }

    private boolean isEnabledBatchFlowRecord(MesProRouteFlowProcessBatchRecordDO record, String batchUseType) {
        MesProRouteFlowConfigDO flowConfig =
                routeFlowConfigMapper.selectByRouteIdAndUseType(record.getRouteId(), batchUseType);
        if (flowConfig == null || !Boolean.TRUE.equals(flowConfig.getEnabled())) {
            return false;
        }
        List<MesProRouteFlowProcessConfigDO> processConfigs =
                routeFlowProcessConfigMapper.selectListByRouteProcessIdsAndUseType(
                        List.of(record.getRouteProcessId()), batchUseType);
        return processConfigs.stream().anyMatch(config ->
                Objects.equals(config.getId(), record.getRouteFlowProcessConfigId())
                        && Objects.equals(config.getRouteId(), record.getRouteId())
                        && Objects.equals(config.getRouteProcessId(), record.getRouteProcessId())
                        && Boolean.TRUE.equals(config.getEnabled()));
    }

    private String buildScopeObjectId(Long routeProcessId, String batchRecordReportId) {
        return routeProcessId + "|" + StrUtil.trim(batchRecordReportId);
    }

    private List<MesProEdhrPermissionRuleCommand> buildPermissionRules(
            MesProEdhrProcessFormPermissionRuleSaveReqVO reqVO) {
        List<MesProEdhrPermissionRuleCommand> rules = new ArrayList<>();
        addRuleCommands(rules, reqVO.getFillRule(), List.of("VIEW", "FILL"), 10);
        addRuleCommands(rules, reqVO.getEquipmentFillRule(), List.of("VIEW", "FILL", "EQUIPMENT_FILL"), 20);
        addRuleCommands(rules, reqVO.getQualityFillRule(), List.of("VIEW", "FILL", "QUALITY_FILL"), 30);
        return rules;
    }

    private void addRuleCommands(List<MesProEdhrPermissionRuleCommand> target,
                                 MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule candidateRule,
                                 List<String> abilities,
                                 int priority) {
        if (candidateRule == null) {
            return;
        }
        for (Map.Entry<String, List<Long>> subjectEntry : resolvePermissionSubjects(candidateRule).entrySet()) {
            for (Long subjectId : subjectEntry.getValue()) {
                for (String ability : abilities) {
                    target.add(new MesProEdhrPermissionRuleCommand()
                            .setSubjectType(subjectEntry.getKey())
                            .setSubjectId(subjectId)
                            .setAbility(ability)
                            .setDecision(DECISION_ALLOW)
                            .setPriority(priority)
                            .setStatus(STATUS_ENABLED));
                }
            }
        }
    }

    private Map<String, List<Long>> resolvePermissionSubjects(
            MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule candidateRule) {
        List<Long> sourceIds = normalizeIds(candidateRule.getCandidateSourceIds());
        if (SOURCE_TYPE_USER.equals(candidateRule.getCandidateSourceType())
                || SOURCE_TYPE_USERS.equals(candidateRule.getCandidateSourceType())) {
            return Map.of("USER", sourceIds);
        }
        if (SOURCE_TYPE_ROLE.equals(candidateRule.getCandidateSourceType())) {
            return Map.of("ROLE", sourceIds);
        }
        if (SOURCE_TYPE_DEPT.equals(candidateRule.getCandidateSourceType())) {
            return Map.of("DEPT", sourceIds);
        }
        if (SOURCE_TYPE_DEPT_LEADER.equals(candidateRule.getCandidateSourceType())) {
            return Map.of("USER", resolveEnabledUsers(SOURCE_TYPE_DEPT_LEADER, sourceIds).stream()
                    .map(AdminUserRespDTO::getId)
                    .toList());
        }
        throw exception(PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_SOURCE_INVALID,
                candidateRule.getCandidateSourceType());
    }

    private MesProEdhrProcessFormPermissionRuleDO toDO(MesProEdhrProcessFormPermissionRuleSaveReqVO reqVO,
                                                       String ruleType,
                                                       String signatureCellKey,
                                                       String signatureRole,
                                                       MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule rule) {
        return new MesProEdhrProcessFormPermissionRuleDO()
                .setRouteProcessId(reqVO.getRouteProcessId())
                .setBatchRecordReportId(reqVO.getBatchRecordReportId())
                .setRuleType(ruleType)
                .setSignatureCellKey(StrUtil.blankToDefault(signatureCellKey, ""))
                .setSignatureRole(signatureRole)
                .setCandidateSourceType(rule.getCandidateSourceType())
                .setCandidateSourceIds(joinIds(rule.getCandidateSourceIds()))
                .setCompletionPolicy(rule.getCompletionPolicy())
                .setDueMinutes(rule.getDueMinutes())
                .setEnabled(Boolean.TRUE.equals(rule.getEnabled()))
                .setRemark(rule.getRemark());
    }

    private MesProEdhrProcessFormPermissionRuleRespVO.CandidateRule toCandidateResp(
            MesProEdhrProcessFormPermissionRuleDO rule) {
        List<Long> sourceIds = parseIds(rule.getCandidateSourceIds());
        return new MesProEdhrProcessFormPermissionRuleRespVO.CandidateRule()
                .setCandidateSourceType(rule.getCandidateSourceType())
                .setCandidateSourceIds(sourceIds)
                .setCompletionPolicy(rule.getCompletionPolicy())
                .setDueMinutes(rule.getDueMinutes())
                .setEnabled(rule.getEnabled())
                .setRemark(rule.getRemark())
                .setCandidateUsers(toCandidateUsers(resolveEnabledUsers(rule.getCandidateSourceType(), sourceIds)));
    }

    private void validateCandidateRule(MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule rule) {
        if (!SUPPORTED_SOURCE_TYPES.contains(rule.getCandidateSourceType())) {
            throw exception(PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_SOURCE_INVALID, rule.getCandidateSourceType());
        }
        if (!SUPPORTED_COMPLETION_POLICIES.contains(rule.getCompletionPolicy())) {
            throw exception(PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_COMPLETION_POLICY_INVALID, rule.getCompletionPolicy());
        }
        List<Long> sourceIds = normalizeIds(rule.getCandidateSourceIds());
        if (sourceIds.isEmpty() || resolveEnabledUsers(rule.getCandidateSourceType(), sourceIds).isEmpty()) {
            throw exception(PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_CANDIDATE_EMPTY);
        }
    }

    private void validateOptionalCandidateRule(MesProEdhrProcessFormPermissionRuleSaveReqVO.CandidateRule rule) {
        if (rule != null) {
            validateCandidateRule(rule);
        }
    }

    private List<AdminUserRespDTO> resolveEnabledUsers(String sourceType, List<Long> sourceIds) {
        List<AdminUserRespDTO> users;
        if (SOURCE_TYPE_USER.equals(sourceType) || SOURCE_TYPE_USERS.equals(sourceType)) {
            users = adminUserApi.getUserList(sourceIds);
        } else if (SOURCE_TYPE_ROLE.equals(sourceType)) {
            Set<Long> userIds = permissionApi.getUserRoleIdListByRoleIds(sourceIds);
            users = CollUtil.isEmpty(userIds) ? List.of() : adminUserApi.getUserList(userIds);
        } else if (SOURCE_TYPE_DEPT.equals(sourceType)) {
            users = adminUserApi.getUserListByDeptIds(sourceIds);
        } else if (SOURCE_TYPE_DEPT_LEADER.equals(sourceType)) {
            List<Long> leaderUserIds = deptApi.getDeptList(sourceIds).stream()
                    .filter(dept -> CommonStatusEnum.ENABLE.getStatus().equals(dept.getStatus()))
                    .map(DeptRespDTO::getLeaderUserId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
            users = leaderUserIds.isEmpty() ? List.of() : adminUserApi.getUserList(leaderUserIds);
        } else {
            throw exception(PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_SOURCE_INVALID, sourceType);
        }
        return distinctEnabledUsers(users);
    }

    private List<AdminUserRespDTO> distinctEnabledUsers(Collection<AdminUserRespDTO> users) {
        if (CollUtil.isEmpty(users)) {
            return List.of();
        }
        Set<Long> seen = new LinkedHashSet<>();
        List<AdminUserRespDTO> enabledUsers = new ArrayList<>();
        for (AdminUserRespDTO user : users) {
            if (user == null || user.getId() == null
                    || !CommonStatusEnum.ENABLE.getStatus().equals(user.getStatus())
                    || !seen.add(user.getId())) {
                continue;
            }
            enabledUsers.add(user);
        }
        return enabledUsers;
    }

    private List<MesProEdhrProcessFormPermissionRuleRespVO.CandidateUser> toCandidateUsers(
            List<AdminUserRespDTO> users) {
        return users.stream()
                .map(user -> new MesProEdhrProcessFormPermissionRuleRespVO.CandidateUser()
                        .setUserId(user.getId())
                        .setDisplayName(StrUtil.blankToDefault(user.getNickname(), String.valueOf(user.getId()))))
                .toList();
    }

    private List<Long> normalizeIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return List.of();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private String joinIds(List<Long> ids) {
        return normalizeIds(ids).stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private List<Long> parseIds(String rawIds) {
        if (StrUtil.isBlank(rawIds)) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (String item : rawIds.split(",")) {
            if (StrUtil.isBlank(item)) {
                continue;
            }
            ids.add(Long.parseLong(item.trim()));
        }
        return ids;
    }
}
