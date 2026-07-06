package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrProcessFormPermissionRuleRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrProcessFormPermissionRuleSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrProcessFormPermissionRuleDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrProcessFormPermissionRuleMapper;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.dept.dto.DeptRespDTO;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_CANDIDATE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_COMPLETION_POLICY_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_SIGNATURE_ROLE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_SOURCE_INVALID;

@Service
public class MesProEdhrProcessFormPermissionRuleServiceImpl implements MesProEdhrProcessFormPermissionRuleService {

    private static final String RULE_TYPE_FILL = "FILL";
    private static final String RULE_TYPE_SIGNATURE = "SIGNATURE";
    private static final String SOURCE_TYPE_USER = "USER";
    private static final String SOURCE_TYPE_USERS = "USERS";
    private static final String SOURCE_TYPE_ROLE = "ROLE";
    private static final String SOURCE_TYPE_DEPT = "DEPT";
    private static final String SOURCE_TYPE_DEPT_LEADER = "DEPT_LEADER";
    private static final Set<String> SUPPORTED_SOURCE_TYPES = Set.of(
            SOURCE_TYPE_USER, SOURCE_TYPE_USERS, SOURCE_TYPE_ROLE, SOURCE_TYPE_DEPT, SOURCE_TYPE_DEPT_LEADER);
    private static final Set<String> SUPPORTED_COMPLETION_POLICIES = Set.of("ANY_ONE", "ALL");
    private static final Set<String> SUPPORTED_SIGNATURE_ROLES = Set.of("APPROVAL", "APPROVE", "REVIEW");
    private static final String STATUS_NOT_CONFIGURED = "NOT_CONFIGURED";
    private static final String STATUS_CONFIGURED = "CONFIGURED";

    @Resource
    private MesProEdhrProcessFormPermissionRuleMapper processFormPermissionRuleMapper;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private PermissionApi permissionApi;
    @Resource
    private DeptApi deptApi;

    @Override
    public MesProEdhrProcessFormPermissionRuleRespVO getRule(Long routeProcessId, String batchRecordReportId) {
        List<MesProEdhrProcessFormPermissionRuleDO> rules =
                processFormPermissionRuleMapper.selectListByRouteProcessAndReport(routeProcessId, batchRecordReportId);
        MesProEdhrProcessFormPermissionRuleRespVO.CandidateRule fillRule = rules.stream()
                .filter(rule -> RULE_TYPE_FILL.equals(rule.getRuleType()))
                .findFirst()
                .map(this::toCandidateResp)
                .orElse(null);
        List<MesProEdhrProcessFormPermissionRuleRespVO.SignatureRule> signatureRules = rules.stream()
                .filter(rule -> RULE_TYPE_SIGNATURE.equals(rule.getRuleType()))
                .sorted(Comparator.comparing(MesProEdhrProcessFormPermissionRuleDO::getSignatureCellKey)
                        .thenComparing(MesProEdhrProcessFormPermissionRuleDO::getId))
                .map(this::toSignatureResp)
                .toList();
        return new MesProEdhrProcessFormPermissionRuleRespVO()
                .setRouteProcessId(routeProcessId)
                .setBatchRecordReportId(batchRecordReportId)
                .setFillRuleStatus(fillRule == null ? STATUS_NOT_CONFIGURED : STATUS_CONFIGURED)
                .setSignatureRuleStatus(signatureRules.isEmpty() ? STATUS_NOT_CONFIGURED : STATUS_CONFIGURED)
                .setFillRule(fillRule)
                .setSignatureRules(signatureRules);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProEdhrProcessFormPermissionRuleRespVO saveRule(MesProEdhrProcessFormPermissionRuleSaveReqVO reqVO) {
        validateCandidateRule(reqVO.getFillRule());
        if (CollUtil.isNotEmpty(reqVO.getSignatureRules())) {
            reqVO.getSignatureRules().forEach(rule -> {
                validateSignatureRole(rule.getSignatureRole());
                validateCandidateRule(rule.getRule());
            });
        }
        processFormPermissionRuleMapper.deleteByRouteProcessAndReport(
                reqVO.getRouteProcessId(), reqVO.getBatchRecordReportId());
        processFormPermissionRuleMapper.insert(toDO(reqVO, RULE_TYPE_FILL, "", null, reqVO.getFillRule()));
        if (CollUtil.isNotEmpty(reqVO.getSignatureRules())) {
            reqVO.getSignatureRules().forEach(rule -> processFormPermissionRuleMapper.insert(toDO(reqVO,
                    RULE_TYPE_SIGNATURE, rule.getSignatureCellKey(), rule.getSignatureRole(), rule.getRule())));
        }
        return getRule(reqVO.getRouteProcessId(), reqVO.getBatchRecordReportId());
    }

    private MesProEdhrProcessFormPermissionRuleRespVO.SignatureRule toResp(
            MesProEdhrProcessFormPermissionRuleSaveReqVO.SignatureRule rule) {
        return new MesProEdhrProcessFormPermissionRuleRespVO.SignatureRule()
                .setSignatureCellKey(rule.getSignatureCellKey())
                .setSignatureRole(rule.getSignatureRole())
                .setRule(toResp(rule.getRule()));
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

    private MesProEdhrProcessFormPermissionRuleRespVO.SignatureRule toSignatureResp(
            MesProEdhrProcessFormPermissionRuleDO rule) {
        return new MesProEdhrProcessFormPermissionRuleRespVO.SignatureRule()
                .setSignatureCellKey(rule.getSignatureCellKey())
                .setSignatureRole(rule.getSignatureRole())
                .setRule(toCandidateResp(rule));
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

    private void validateSignatureRole(String signatureRole) {
        if (!SUPPORTED_SIGNATURE_ROLES.contains(signatureRole)) {
            throw exception(PRO_EDHR_PROCESS_FORM_PERMISSION_RULE_SIGNATURE_ROLE_INVALID, signatureRole);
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
