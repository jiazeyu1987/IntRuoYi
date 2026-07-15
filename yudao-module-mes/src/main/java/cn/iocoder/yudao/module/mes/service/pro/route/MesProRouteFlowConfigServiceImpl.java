package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowBatchRecordRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowBatchRecordSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowProcessConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteFlowConfigTypeEnum;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrOperationAuditCommand;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrOperationAuditService;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrPermissionGateCommand;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrPermissionGateService;
import cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordFormSlotType;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_ROUTE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_CONDITION_CONFIG_MISSING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_FORM_SLOT_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_RECORD_CATEGORY_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_REQUIRED_POLICY_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_ROUTE_DISABLED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_PRODUCTION_QUANTITY_FACTOR_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_VALIDATION_PROFILE_MISMATCH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_STALE;

@Service
@Validated
public class MesProRouteFlowConfigServiceImpl implements MesProRouteFlowConfigService {

    public static final String RECORD_CATEGORY_BATCH = "BATCH_RECORD";
    public static final String RECORD_CATEGORY_INTERNAL = "INTERNAL_RECORD";
    public static final String VALIDATION_PROFILE_BATCH = "CONTROLLED_BATCH";
    public static final String VALIDATION_PROFILE_INTERNAL = "INTERNAL_TRACE";
    public static final String SLOT_TYPE_MAIN = "MAIN";
    public static final String SLOT_TYPE_LOSS_REPORT = "LOSS_REPORT";
    public static final String SLOT_TYPE_PROCESS_INSPECTION = "PROCESS_INSPECTION";
    public static final String SLOT_TYPE_PARAMETER_RECORD = "PARAMETER_RECORD";
    public static final String REQUIRED_POLICY_REQUIRED = "REQUIRED";
    public static final String REQUIRED_POLICY_CONDITIONAL_REQUIRED = "CONDITIONAL_REQUIRED";
    public static final String REQUIRED_POLICY_OPTIONAL = "OPTIONAL";
    public static final String REQUIRED_POLICY_SKIPPABLE_CONTROLLED = "SKIPPABLE_CONTROLLED";
    public static final String ARCHIVE_VISIBILITY_FINAL_DHR = "FINAL_DHR";
    public static final String ARCHIVE_VISIBILITY_INTERNAL_REVIEW = "INTERNAL_REVIEW";
    public static final String ARCHIVE_VISIBILITY_AUDIT_ONLY = "AUDIT_ONLY";
    public static final String ARCHIVE_VISIBILITY_ATTACHMENT_REFERENCE = "ATTACHMENT_REFERENCE";
    public static final String OWNER_ROLE_PRODUCTION = "PRODUCTION";
    public static final String OWNER_ROLE_QUALITY = "QUALITY";
    public static final String OWNER_ROLE_EQUIPMENT = "EQUIPMENT";
    private static final BigDecimal DEFAULT_PRODUCTION_QUANTITY_FACTOR = new BigDecimal("1.000000");

    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProRouteVersionMapper routeVersionMapper;
    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesProRouteFlowConfigMapper routeFlowConfigMapper;
    @Resource
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Resource
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Resource
    private MesProBatchRecordReportMapper batchRecordReportMapper;
    @Resource
    private MesProEdhrOperationAuditService operationAuditService;
    @Resource
    private MesProEdhrPermissionGateService permissionGateService;
    @Resource
    private MesProRouteCandidateConfigService routeCandidateConfigService;

    @Override
    public List<MesProRouteFlowProcessConfigRespVO> getRouteFlowProcessConfigList(Long routeId, String useType) {
        MesProRouteFlowConfigTypeEnum flowConfigType = validateUseType(useType);
        validateRouteExists(routeId);
        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(routeId);
        Map<Long, MesProRouteProcessDO> routeProcessMap =
                convertMap(routeProcesses, MesProRouteProcessDO::getId);
        Map<Long, MesProProcessDO> processMap = convertMap(
                processMapper.selectBatchIds(convertSet(routeProcesses, MesProRouteProcessDO::getProcessId)),
                MesProProcessDO::getId);
        MesProRouteFlowConfigDO flowConfig =
                routeFlowConfigMapper.selectByRouteIdAndUseType(routeId, flowConfigType.getType());
        List<MesProRouteFlowProcessConfigDO> ownedProcessConfigs =
                routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(routeId, flowConfigType.getType()).stream()
                        .filter(config -> MesProRouteFlowContextMatcher.isProcessConfigOwnedBy(
                                flowConfig, config, routeId, flowConfigType.getType()))
                        .toList();
        Map<Long, MesProRouteFlowProcessConfigDO> configBySnapshotRouteProcessId =
                convertMap(ownedProcessConfigs, MesProRouteFlowProcessConfigDO::getRouteProcessId);
        Map<Long, MesProRouteFlowProcessConfigDO> flowProcessConfigMap = new LinkedHashMap<>();
        for (MesProRouteFlowProcessConfigDO config : ownedProcessConfigs) {
            Long currentRouteProcessId = routeProcessMap.containsKey(config.getRouteProcessId())
                    ? config.getRouteProcessId()
                    : routeProcessService.resolveCurrentRouteProcess(
                            config.getRouteProcessId(), routeId, null).getId();
            flowProcessConfigMap.putIfAbsent(currentRouteProcessId, config);
        }
        Boolean routeConfigEnabled = Boolean.TRUE;
        List<MesProRouteFlowProcessBatchRecordDO> batchRecords =
                flowConfigType == MesProRouteFlowConfigTypeEnum.BATCH
                        ? routeFlowProcessBatchRecordMapper.selectListByRouteIdAndUseType(routeId, flowConfigType.getType())
                        : Collections.emptyList();
        batchRecords = batchRecords.stream()
                .filter(record -> isOwnedByProcessConfig(
                        record, configBySnapshotRouteProcessId.get(record.getRouteProcessId()),
                        routeId, flowConfigType.getType()))
                .toList();
        Map<Long, List<MesProRouteFlowProcessBatchRecordDO>> batchRecordMap = batchRecords.stream()
                .collect(Collectors.groupingBy(record -> routeProcessMap.containsKey(record.getRouteProcessId())
                                ? record.getRouteProcessId()
                                : routeProcessService.resolveCurrentRouteProcess(
                                        record.getRouteProcessId(), routeId, null).getId(),
                        LinkedHashMap::new, Collectors.toList()));
        Map<String, MesProBatchRecordReportDO> reportMap = loadReportMap(batchRecords.stream()
                .map(MesProRouteFlowProcessBatchRecordDO::getBatchRecordReportId)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        List<MesProRouteFlowProcessConfigRespVO> result = new ArrayList<>(routeProcesses.size());
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            MesProRouteFlowProcessConfigRespVO vo = new MesProRouteFlowProcessConfigRespVO();
            vo.setRouteProcessId(routeProcess.getId());
            vo.setSort(routeProcess.getSort());
            vo.setUseType(flowConfigType.getType());
            vo.setRouteConfigEnabled(routeConfigEnabled);
            vo.setBaseBatchRecordReportId(routeProcess.getBatchRecordReportId());
            MesProProcessDO process = processMap.get(routeProcess.getProcessId());
            if (process != null) {
                vo.setProcessCode(process.getCode());
                vo.setProcessName(process.getName());
            }
            MesProRouteFlowProcessConfigDO config = flowProcessConfigMap.get(routeProcess.getId());
            if (config == null) {
                vo.setEnabled(Boolean.TRUE);
                vo.setExecutionMode(null);
                vo.setProductionQuantityFactor(DEFAULT_PRODUCTION_QUANTITY_FACTOR);
                vo.setBatchRecordReports(Collections.emptyList());
                result.add(vo);
                continue;
            }
            vo.setEnabled(Boolean.TRUE);
            vo.setExecutionMode(null);
            vo.setProductionQuantityFactor(resolveProductionQuantityFactor(
                    config.getRouteProcessId(), config.getProductionQuantityFactor()));
            vo.setBatchRecordReports(toBatchRecordRespList(
                    batchRecordMap.getOrDefault(routeProcess.getId(), Collections.emptyList()), reportMap));
            vo.setRemark(config.getRemark());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRouteFlowConfig(MesProRouteFlowConfigSaveReqVO saveReqVO) {
        saveRouteFlowConfigInternal(saveReqVO, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRouteFlowConfigForConfigPackageImport(MesProRouteFlowConfigSaveReqVO saveReqVO) {
        saveRouteFlowConfigInternal(saveReqVO, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRouteFlowConfigEnabled(Long routeId, String useType, Boolean enabled) {
        MesProRouteFlowConfigTypeEnum flowConfigType = validateUseType(useType);
        MesProRouteDO route = validateRouteExists(routeId);
        if (Boolean.TRUE.equals(enabled) && !CommonStatusEnum.ENABLE.getStatus().equals(route.getStatus())) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_ROUTE_DISABLED);
        }
        permissionGateService.requireAbility(new MesProEdhrPermissionGateCommand()
                .setObjectType("ROUTE")
                .setObjectId(String.valueOf(route.getId()))
                .setAbility("ROUTE_EDIT")
                .setRouteId(route.getId())
                .setPermissionCode(resolveRouteFlowPermissionCode(flowConfigType))
                .setActionName("更新流程配置启用状态"));

        MesProRouteFlowConfigDO flowConfig =
                routeFlowConfigMapper.selectByRouteIdAndUseType(route.getId(), flowConfigType.getType());
        if (flowConfig == null) {
            routeFlowConfigMapper.insert(MesProRouteFlowConfigDO.builder()
                    .routeId(route.getId())
                    .useType(flowConfigType.getType())
                    .enabled(Boolean.TRUE.equals(enabled))
                    .build());
        } else {
            routeFlowConfigMapper.updateById(MesProRouteFlowConfigDO.builder()
                    .id(flowConfig.getId())
                    .enabled(Boolean.TRUE.equals(enabled))
                    .build());
        }
        operationAuditService.record(new MesProEdhrOperationAuditCommand()
                .setRequestId("EDHR-AUD-" + java.util.UUID.randomUUID())
                .setObjectType("ROUTE_FLOW_CONFIG")
                .setObjectId(route.getId() + ":" + flowConfigType.getType())
                .setRouteId(route.getId())
                .setOperationType("UPDATE_STATUS")
                .setActionName("更新流程配置启用状态")
                .setActorUserId(currentUserId())
                .setActorUsername(SecurityFrameworkUtils.getLoginUserNickname())
                .setPermissionCode(resolveRouteFlowPermissionCode(flowConfigType))
                .setPermissionDecision("ALLOW")
                .setResultStatus("SUCCESS")
                .setMetadataJson("{\"enabled\":" + Boolean.TRUE.equals(enabled) + "}"));
    }

    private void saveRouteFlowConfigInternal(MesProRouteFlowConfigSaveReqVO saveReqVO, boolean requireRouteEditPermission) {
        MesProRouteFlowConfigTypeEnum flowConfigType = validateUseType(saveReqVO.getUseType());
        MesProRouteDO route = validateRouteExists(saveReqVO.getRouteId());
        if (requireRouteEditPermission) {
            permissionGateService.requireAbility(new MesProEdhrPermissionGateCommand()
                    .setObjectType("ROUTE")
                    .setObjectId(String.valueOf(route.getId()))
                    .setAbility("ROUTE_EDIT")
                    .setRouteId(route.getId())
                    .setPermissionCode(resolveRouteFlowPermissionCode(flowConfigType))
                    .setActionName("保存路线工序使用配置"));
        }
        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(saveReqVO.getRouteId());
        Map<Long, MesProRouteProcessDO> routeProcessMap =
                convertMap(routeProcesses, MesProRouteProcessDO::getId);
        for (MesProRouteFlowProcessConfigSaveReqVO processConfig : saveReqVO.getProcessConfigs()) {
            if (!routeProcessMap.containsKey(processConfig.getRouteProcessId())) {
                throw exception(PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED);
            }
        }
        MesProRouteVersionDO routeVersion = routeVersionMapper.selectById(saveReqVO.getRouteVersionId());
        Map<Long, MesProRouteFlowProcessConfigSaveReqVO> saveMap = new LinkedHashMap<>();
        for (MesProRouteFlowProcessConfigSaveReqVO processConfig : saveReqVO.getProcessConfigs()) {
            saveMap.put(processConfig.getRouteProcessId(), processConfig);
        }
        if (isDraftCandidate(routeVersion, route.getId())) {
            for (MesProRouteProcessDO routeProcess : routeProcesses) {
                MesProRouteFlowProcessConfigSaveReqVO saveConfig = saveMap.get(routeProcess.getId());
                if (saveConfig == null) {
                    continue;
                }
                validateBatchProcessConfig(flowConfigType, saveConfig);
            }
            routeCandidateConfigService.saveConfigSnapshot(routeVersion.getId(),
                    flowConfigType == MesProRouteFlowConfigTypeEnum.BATCH ? "batchUseConfigs" : "scheduleUseConfigs",
                    buildCandidateUseConfigSnapshot(saveReqVO, flowConfigType));
            return;
        }
        validateActiveRouteVersion(route.getId(), saveReqVO.getRouteVersionId());

        MesProRouteFlowConfigDO flowConfig =
                routeFlowConfigMapper.selectByRouteIdAndUseType(saveReqVO.getRouteId(), flowConfigType.getType());
        if (flowConfig == null) {
            flowConfig = MesProRouteFlowConfigDO.builder()
                    .routeId(route.getId())
                    .useType(flowConfigType.getType())
                    .enabled(Boolean.TRUE)
                    .configVersion(saveReqVO.getConfigVersion())
                    .remark(saveReqVO.getRemark())
                    .build();
            routeFlowConfigMapper.insert(flowConfig);
        } else {
            routeFlowConfigMapper.updateById(MesProRouteFlowConfigDO.builder()
                    .id(flowConfig.getId())
                    .enabled(Boolean.TRUE)
                    .configVersion(saveReqVO.getConfigVersion())
                    .remark(saveReqVO.getRemark())
                    .build());
        }

        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            MesProRouteFlowProcessConfigSaveReqVO saveConfig = saveMap.get(routeProcess.getId());
            if (saveConfig == null) {
                continue;
            }
            validateBatchProcessConfig(flowConfigType, saveConfig);
            BigDecimal productionQuantityFactor = resolveProductionQuantityFactor(
                    saveConfig.getRouteProcessId(), saveConfig.getProductionQuantityFactor());
            MesProRouteFlowProcessConfigDO existingConfig =
                    routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(routeProcess.getId(), flowConfigType.getType());
            if (existingConfig == null) {
                existingConfig = findHistoricalProcessConfig(
                        flowConfig, route.getId(), routeProcess.getId(), flowConfigType.getType());
            }
            if (existingConfig == null) {
                MesProRouteFlowProcessConfigDO newConfig = MesProRouteFlowProcessConfigDO.builder()
                        .routeFlowConfigId(flowConfig.getId())
                        .routeId(route.getId())
                        .routeProcessId(routeProcess.getId())
                        .useType(flowConfigType.getType())
                        .enabled(Boolean.TRUE)
                        .executionMode(resolveExecutionMode(flowConfigType, saveConfig.getExecutionMode()))
                        .productionQuantityFactor(productionQuantityFactor)
                        .batchRecordReportId(null)
                        .remark(saveConfig.getRemark())
                        .build();
                routeFlowProcessConfigMapper.insert(newConfig);
                replaceBatchRecordReports(route, flowConfigType, newConfig, saveConfig);
            } else {
                routeFlowProcessConfigMapper.updateById(MesProRouteFlowProcessConfigDO.builder()
                        .id(existingConfig.getId())
                        .routeFlowConfigId(flowConfig.getId())
                        .routeId(route.getId())
                        .routeProcessId(routeProcess.getId())
                        .useType(flowConfigType.getType())
                        .enabled(Boolean.TRUE)
                        .executionMode(resolveExecutionMode(flowConfigType, saveConfig.getExecutionMode()))
                        .productionQuantityFactor(productionQuantityFactor)
                        .batchRecordReportId(null)
                        .remark(saveConfig.getRemark())
                        .build());
                existingConfig.setRouteFlowConfigId(flowConfig.getId());
                existingConfig.setRouteId(route.getId());
                existingConfig.setRouteProcessId(routeProcess.getId());
                existingConfig.setUseType(flowConfigType.getType());
                existingConfig.setExecutionMode(resolveExecutionMode(flowConfigType, saveConfig.getExecutionMode()));
                existingConfig.setProductionQuantityFactor(productionQuantityFactor);
                replaceBatchRecordReports(route, flowConfigType, existingConfig, saveConfig);
            }
        }
        operationAuditService.record(new MesProEdhrOperationAuditCommand()
                .setRequestId("EDHR-AUD-" + java.util.UUID.randomUUID())
                .setObjectType("ROUTE_FLOW_CONFIG")
                .setObjectId(route.getId() + ":" + flowConfigType.getType())
                .setRouteId(route.getId())
                .setOperationType("SAVE_RULE")
                .setActionName("保存路线工序使用配置")
                .setActorUserId(currentUserId())
                .setActorUsername(SecurityFrameworkUtils.getLoginUserNickname())
                .setPermissionCode(resolveRouteFlowPermissionCode(flowConfigType))
                .setPermissionDecision("ALLOW")
                .setResultStatus("SUCCESS")
                .setMetadataJson("{\"processConfigCount\":" + saveReqVO.getProcessConfigs().size() + "}"));
    }

    private boolean isDraftCandidate(MesProRouteVersionDO routeVersion, Long routeId) {
        return routeVersion != null
                && Objects.equals(routeVersion.getRouteId(), routeId)
                && Boolean.FALSE.equals(routeVersion.getActive())
                && MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT.equals(routeVersion.getLifecycleStatus());
    }

    private Map<String, Object> buildCandidateUseConfigSnapshot(MesProRouteFlowConfigSaveReqVO saveReqVO,
                                                                MesProRouteFlowConfigTypeEnum flowConfigType) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("routeId", saveReqVO.getRouteId());
        snapshot.put("routeVersionId", saveReqVO.getRouteVersionId());
        snapshot.put("useType", flowConfigType.getType());
        snapshot.put("configVersion", saveReqVO.getConfigVersion());
        snapshot.put("remark", saveReqVO.getRemark());
        snapshot.put("processConfigs", saveReqVO.getProcessConfigs());
        return snapshot;
    }

    private void validateActiveRouteVersion(Long routeId, Long expectedRouteVersionId) {
        if (expectedRouteVersionId == null) {
            return;
        }
        MesProRouteVersionDO activeRouteVersion = routeVersionMapper.selectActiveByRouteId(routeId);
        Long activeRouteVersionId = activeRouteVersion == null ? null : activeRouteVersion.getId();
        if (!Objects.equals(activeRouteVersionId, expectedRouteVersionId)) {
            throw exception(PRO_ROUTE_VERSION_STALE, routeId, expectedRouteVersionId, activeRouteVersionId);
        }
    }

    private MesProRouteFlowProcessConfigDO findHistoricalProcessConfig(
            MesProRouteFlowConfigDO flowConfig, Long routeId, Long currentRouteProcessId, String useType) {
        return routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(routeId, useType).stream()
                .filter(config -> MesProRouteFlowContextMatcher.isProcessConfigOwnedBy(
                        flowConfig, config, routeId, useType))
                .filter(config -> config.getRouteProcessId() != null)
                .filter(config -> Objects.equals(currentRouteProcessId,
                        routeProcessService.resolveCurrentRouteProcess(
                                config.getRouteProcessId(), routeId, null).getId()))
                .findFirst()
                .orElse(null);
    }

    private Long currentUserId() {
        return SecurityFrameworkUtils.getLoginUserId();
    }

    private void validateBatchProcessConfig(MesProRouteFlowConfigTypeEnum flowConfigType,
                                            MesProRouteFlowProcessConfigSaveReqVO saveConfig) {
        if (saveConfig.getProductionQuantityFactor() != null
                && saveConfig.getProductionQuantityFactor().compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_PRODUCTION_QUANTITY_FACTOR_INVALID, saveConfig.getRouteProcessId());
        }
        if (flowConfigType != MesProRouteFlowConfigTypeEnum.BATCH) {
            return;
        }
        resolveExecutionMode(flowConfigType, saveConfig.getExecutionMode());
        List<MesProRouteFlowBatchRecordSaveReqVO> reports = normalizeBatchRecordReports(saveConfig);
        Set<String> reportIds = new LinkedHashSet<>();
        Set<String> formSlotTypes = new LinkedHashSet<>();
        for (MesProRouteFlowBatchRecordSaveReqVO report : reports) {
            String reportId = StrUtil.trim(report.getBatchRecordReportId());
            if (StrUtil.isBlank(reportId) || report.getReportSort() == null || report.getReportSort() <= 0) {
                throw exception(PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_REQUIRED);
            }
            String formSlotType = resolveConfiguredFormSlotType(report);
            validateSlotPolicy(report, formSlotType);
            String recordCategory = resolveRecordCategory(report.getRecordCategory(), formSlotType);
            validateValidationProfile(recordCategory, report.getValidationProfile());
            if (!reportIds.add(reportId)) {
                throw exception(PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_DUPLICATE);
            }
            if (!formSlotTypes.add(formSlotType)) {
                throw exception(PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_DUPLICATE);
            }
        }
        if (loadReportMap(reportIds).size() != reportIds.size()) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_BATCH_REPORT_NOT_EXISTS);
        }
    }

    private String resolveExecutionMode(MesProRouteFlowConfigTypeEnum flowConfigType, String executionMode) {
        return null;
    }

    private BigDecimal resolveProductionQuantityFactor(Long routeProcessId, BigDecimal factor) {
        if (factor == null) {
            return DEFAULT_PRODUCTION_QUANTITY_FACTOR;
        }
        if (factor.compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_PRODUCTION_QUANTITY_FACTOR_INVALID, routeProcessId);
        }
        return factor.setScale(6, RoundingMode.HALF_UP);
    }

    private String resolveRouteFlowPermissionCode(MesProRouteFlowConfigTypeEnum flowConfigType) {
        if (flowConfigType == MesProRouteFlowConfigTypeEnum.SCHEDULE) {
            return "mes:pro-route:schedule-config:update";
        }
        if (flowConfigType == MesProRouteFlowConfigTypeEnum.BATCH) {
            return "mes:pro-route:batch-record-config:update";
        }
        throw exception(PRO_ROUTE_FLOW_TYPE_INVALID);
    }

    private void replaceBatchRecordReports(MesProRouteDO route, MesProRouteFlowConfigTypeEnum flowConfigType,
                                           MesProRouteFlowProcessConfigDO processConfig,
                                           MesProRouteFlowProcessConfigSaveReqVO saveConfig) {
        Map<String, Long> existingPermissionScopeIds = loadExistingPermissionScopeIds(
                processConfig, flowConfigType);
        routeFlowProcessBatchRecordMapper.deleteByRouteProcessIdAndUseType(
                processConfig.getRouteProcessId(), flowConfigType.getType());
        if (flowConfigType != MesProRouteFlowConfigTypeEnum.BATCH) {
            return;
        }
        List<MesProRouteFlowBatchRecordSaveReqVO> reports = normalizeBatchRecordReports(saveConfig);
        Map<String, MesProBatchRecordReportDO> reportMap = loadReportMap(reports.stream()
                .map(MesProRouteFlowBatchRecordSaveReqVO::getBatchRecordReportId)
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        for (MesProRouteFlowBatchRecordSaveReqVO report : reports) {
            Long permissionScopeId = resolvePermissionScopeId(report, existingPermissionScopeIds);
            String batchRecordReportId = StrUtil.trim(report.getBatchRecordReportId());
            MesProBatchRecordReportDO metadata = reportMap.get(batchRecordReportId);
            String formSlotType = resolveConfiguredFormSlotType(report, metadata);
            String recordCategory = resolveRecordCategory(report.getRecordCategory(), formSlotType);
            String validationProfile = resolveValidationProfile(recordCategory, report.getValidationProfile());
            String requiredPolicy = resolveRequiredPolicy(report.getRequiredPolicy());
            String archiveVisibility = resolveArchiveVisibility(report.getArchiveVisibility());
            String ownerRoleKey = resolveOwnerRoleKey(report.getOwnerRoleKey(), formSlotType);
            String slotConfigSnapshotHash = buildSlotConfigSnapshotHash(route.getId(), processConfig.getRouteProcessId(),
                    report, permissionScopeId, formSlotType, requiredPolicy, archiveVisibility,
                    recordCategory, validationProfile);
            routeFlowProcessBatchRecordMapper.insert(MesProRouteFlowProcessBatchRecordDO.builder()
                    .routeFlowProcessConfigId(processConfig.getId())
                    .routeId(route.getId())
                    .routeProcessId(processConfig.getRouteProcessId())
                    .useType(flowConfigType.getType())
                    .batchRecordReportId(batchRecordReportId)
                    .formSlotType(formSlotType)
                    .recordCategory(recordCategory)
                    .validationProfile(validationProfile)
                    .permissionScopeId(permissionScopeId)
                    .recordCategorySnapshotHash(buildRecordCategorySnapshotHash(route.getId(),
                            processConfig.getRouteProcessId(), report, permissionScopeId,
                            recordCategory, validationProfile))
                    .requiredPolicy(requiredPolicy)
                    .requiredConditionJson(StrUtil.blankToDefault(StrUtil.trim(report.getRequiredConditionJson()), null))
                    .ownerRoleKey(ownerRoleKey)
                    .archiveVisibility(archiveVisibility)
                    .slotConfigSnapshotHash(slotConfigSnapshotHash)
                    .reportSort(report.getReportSort())
                    .remark(report.getRemark())
                    .build());
        }
    }

    private Map<String, Long> loadExistingPermissionScopeIds(
            MesProRouteFlowProcessConfigDO processConfig,
            MesProRouteFlowConfigTypeEnum flowConfigType) {
        if (flowConfigType != MesProRouteFlowConfigTypeEnum.BATCH || processConfig == null
                || processConfig.getRouteProcessId() == null) {
            return Collections.emptyMap();
        }
        return routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(
                        List.of(processConfig.getRouteProcessId()), flowConfigType.getType())
                .stream()
                .filter(record -> isOwnedByProcessConfig(record, processConfig,
                        processConfig.getRouteId(), flowConfigType.getType()))
                .filter(record -> StrUtil.isNotBlank(record.getBatchRecordReportId())
                        && record.getPermissionScopeId() != null)
                .collect(Collectors.toMap(record -> StrUtil.trim(record.getBatchRecordReportId()),
                        MesProRouteFlowProcessBatchRecordDO::getPermissionScopeId, (left, right) -> left,
                        LinkedHashMap::new));
    }

    private boolean isOwnedByProcessConfig(MesProRouteFlowProcessBatchRecordDO record,
                                           MesProRouteFlowProcessConfigDO processConfig,
                                           Long routeId,
                                           String useType) {
        return record != null && processConfig != null
                && Objects.equals(record.getRouteFlowProcessConfigId(), processConfig.getId())
                && Objects.equals(record.getRouteId(), routeId)
                && Objects.equals(processConfig.getRouteId(), routeId)
                && Objects.equals(record.getRouteProcessId(), processConfig.getRouteProcessId())
                && Objects.equals(record.getUseType(), useType)
                && Objects.equals(processConfig.getUseType(), useType);
    }

    private Long resolvePermissionScopeId(MesProRouteFlowBatchRecordSaveReqVO report,
                                          Map<String, Long> existingPermissionScopeIds) {
        if (report.getPermissionScopeId() != null) {
            return report.getPermissionScopeId();
        }
        return existingPermissionScopeIds.get(StrUtil.trim(report.getBatchRecordReportId()));
    }

    private List<MesProRouteFlowBatchRecordSaveReqVO> normalizeBatchRecordReports(
            MesProRouteFlowProcessConfigSaveReqVO saveConfig) {
        if (CollUtil.isEmpty(saveConfig.getBatchRecordReports())) {
            return Collections.emptyList();
        }
        return saveConfig.getBatchRecordReports().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(MesProRouteFlowBatchRecordSaveReqVO::getReportSort,
                        Comparator.nullsLast(Integer::compareTo)))
                .toList();
    }

    private Map<String, MesProBatchRecordReportDO> loadReportMap(Set<String> reportIds) {
        if (CollUtil.isEmpty(reportIds)) {
            return Collections.emptyMap();
        }
        return convertMap(batchRecordReportMapper.selectListByReportIds(reportIds), MesProBatchRecordReportDO::getReportId);
    }

    private List<MesProRouteFlowBatchRecordRespVO> toBatchRecordRespList(
            List<MesProRouteFlowProcessBatchRecordDO> records,
            Map<String, MesProBatchRecordReportDO> reportMap) {
        if (CollUtil.isEmpty(records)) {
            return Collections.emptyList();
        }
        return records.stream()
                .sorted(Comparator.comparing(MesProRouteFlowProcessBatchRecordDO::getReportSort,
                        Comparator.nullsLast(Integer::compareTo)))
                .map(record -> {
                    MesProBatchRecordReportDO report = reportMap.get(record.getBatchRecordReportId());
                    MesProRouteFlowBatchRecordRespVO vo = new MesProRouteFlowBatchRecordRespVO();
                    vo.setBatchRecordReportId(record.getBatchRecordReportId());
                    vo.setBatchRecordReportCode(report == null ? null : report.getReportCode());
                    vo.setBatchRecordReportName(report == null ? null : report.getReportName());
                    vo.setBatchRecordDefinitionId(record.getBatchRecordDefinitionId());
                    vo.setBatchRecordVersionId(record.getBatchRecordVersionId());
                    vo.setFormSlotType(resolveFormSlotType(record, report));
                    vo.setRecordCategory(resolveExistingRecordCategory(record));
                    vo.setValidationProfile(resolveExistingValidationProfile(record));
                    vo.setPermissionScopeId(record.getPermissionScopeId());
                    vo.setRequiredPolicy(resolveExistingRequiredPolicy(record));
                    vo.setRequiredConditionJson(record.getRequiredConditionJson());
                    vo.setOwnerRoleKey(record.getOwnerRoleKey());
                    vo.setArchiveVisibility(resolveExistingArchiveVisibility(record));
                    vo.setSlotConfigSnapshotHash(record.getSlotConfigSnapshotHash());
                    vo.setReportSort(record.getReportSort());
                    vo.setRemark(record.getRemark());
                    return vo;
                })
                .toList();
    }

    private MesProRouteFlowConfigTypeEnum validateUseType(String useType) {
        MesProRouteFlowConfigTypeEnum flowConfigType = MesProRouteFlowConfigTypeEnum.valueOfType(useType);
        if (flowConfigType == null) {
            throw exception(PRO_ROUTE_FLOW_TYPE_INVALID);
        }
        return flowConfigType;
    }

    private void validateRecordCategory(String recordCategory, String formSlotType) {
        String category = StrUtil.blankToDefault(StrUtil.trim(recordCategory), defaultRecordCategory(formSlotType));
        if (!RECORD_CATEGORY_BATCH.equals(category) && !RECORD_CATEGORY_INTERNAL.equals(category)) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_RECORD_CATEGORY_INVALID);
        }
    }

    private String resolveRecordCategory(String recordCategory, String formSlotType) {
        validateRecordCategory(recordCategory, formSlotType);
        return StrUtil.blankToDefault(StrUtil.trim(recordCategory), defaultRecordCategory(formSlotType));
    }

    private String defaultRecordCategory(String formSlotType) {
        return SLOT_TYPE_MAIN.equals(MesProBatchRecordFormSlotType.normalize(formSlotType))
                ? RECORD_CATEGORY_BATCH : RECORD_CATEGORY_INTERNAL;
    }

    private void validateValidationProfile(String recordCategory, String validationProfile) {
        String category = StrUtil.trim(recordCategory);
        String expectedProfile = RECORD_CATEGORY_INTERNAL.equals(category)
                ? VALIDATION_PROFILE_INTERNAL : VALIDATION_PROFILE_BATCH;
        String profile = StrUtil.blankToDefault(StrUtil.trim(validationProfile), expectedProfile);
        if (!expectedProfile.equals(profile)) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_VALIDATION_PROFILE_MISMATCH);
        }
    }

    private String resolveValidationProfile(String recordCategory, String validationProfile) {
        validateValidationProfile(recordCategory, validationProfile);
        String expectedProfile = RECORD_CATEGORY_INTERNAL.equals(StrUtil.trim(recordCategory))
                ? VALIDATION_PROFILE_INTERNAL : VALIDATION_PROFILE_BATCH;
        return StrUtil.blankToDefault(StrUtil.trim(validationProfile), expectedProfile);
    }

    private String resolveExistingRecordCategory(MesProRouteFlowProcessBatchRecordDO record) {
        String formSlotType = MesProBatchRecordFormSlotType.normalize(record.getFormSlotType());
        return resolveRecordCategory(record.getRecordCategory(), formSlotType);
    }

    private String resolveExistingValidationProfile(MesProRouteFlowProcessBatchRecordDO record) {
        String formSlotType = MesProBatchRecordFormSlotType.normalize(record.getFormSlotType());
        String recordCategory = resolveRecordCategory(record.getRecordCategory(), formSlotType);
        return resolveValidationProfile(recordCategory, record.getValidationProfile());
    }

    private String resolveFormSlotType(MesProBatchRecordReportDO report) {
        return MesProBatchRecordFormSlotType.normalize(report == null ? null : report.getFormSlotType());
    }

    private String resolveFormSlotType(MesProRouteFlowProcessBatchRecordDO record, MesProBatchRecordReportDO report) {
        String rawRecordFormSlotType = StrUtil.trim(record == null ? null : record.getFormSlotType());
        if (StrUtil.isNotBlank(rawRecordFormSlotType)) {
            String normalized = MesProBatchRecordFormSlotType.normalize(rawRecordFormSlotType);
            if (StrUtil.isNotBlank(normalized)) {
                return normalized;
            }
        }
        return MesProBatchRecordFormSlotType.normalize(report == null ? null : report.getFormSlotType());
    }

    private String resolveConfiguredFormSlotType(MesProRouteFlowBatchRecordSaveReqVO report) {
        return resolveConfiguredFormSlotType(report, null);
    }

    private String resolveConfiguredFormSlotType(MesProRouteFlowBatchRecordSaveReqVO report,
                                                 MesProBatchRecordReportDO metadata) {
        String raw = StrUtil.blankToDefault(StrUtil.trim(report.getFormSlotType()),
                metadata == null ? null : StrUtil.trim(metadata.getFormSlotType()));
        String normalized = MesProBatchRecordFormSlotType.normalize(raw);
        if (StrUtil.isBlank(normalized)) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_FORM_SLOT_TYPE_INVALID);
        }
        return normalized;
    }

    private void validateSlotPolicy(MesProRouteFlowBatchRecordSaveReqVO report, String formSlotType) {
        String requiredPolicy = resolveRequiredPolicy(report.getRequiredPolicy());
        if (REQUIRED_POLICY_CONDITIONAL_REQUIRED.equals(requiredPolicy)
                && StrUtil.isBlank(report.getRequiredConditionJson())) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_CONDITION_CONFIG_MISSING);
        }
        resolveArchiveVisibility(report.getArchiveVisibility());
    }

    private String resolveOwnerRoleKey(String ownerRoleKey, String formSlotType) {
        String configured = StrUtil.trim(ownerRoleKey);
        if (StrUtil.isNotBlank(configured)) {
            return configured;
        }
        String normalizedFormSlotType = MesProBatchRecordFormSlotType.normalize(formSlotType);
        if (SLOT_TYPE_PROCESS_INSPECTION.equals(normalizedFormSlotType)) {
            return OWNER_ROLE_QUALITY;
        }
        if (SLOT_TYPE_PARAMETER_RECORD.equals(normalizedFormSlotType)) {
            return OWNER_ROLE_EQUIPMENT;
        }
        return OWNER_ROLE_PRODUCTION;
    }

    private String resolveRequiredPolicy(String requiredPolicy) {
        String policy = StrUtil.blankToDefault(StrUtil.trim(requiredPolicy), REQUIRED_POLICY_REQUIRED);
        if (!REQUIRED_POLICY_REQUIRED.equals(policy)
                && !REQUIRED_POLICY_CONDITIONAL_REQUIRED.equals(policy)
                && !REQUIRED_POLICY_OPTIONAL.equals(policy)
                && !REQUIRED_POLICY_SKIPPABLE_CONTROLLED.equals(policy)) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_REQUIRED_POLICY_INVALID);
        }
        return policy;
    }

    private String resolveExistingRequiredPolicy(MesProRouteFlowProcessBatchRecordDO record) {
        return resolveRequiredPolicy(record.getRequiredPolicy());
    }

    private String resolveArchiveVisibility(String archiveVisibility) {
        String visibility = StrUtil.blankToDefault(StrUtil.trim(archiveVisibility), ARCHIVE_VISIBILITY_FINAL_DHR);
        if (!ARCHIVE_VISIBILITY_FINAL_DHR.equals(visibility)
                && !ARCHIVE_VISIBILITY_INTERNAL_REVIEW.equals(visibility)
                && !ARCHIVE_VISIBILITY_AUDIT_ONLY.equals(visibility)
                && !ARCHIVE_VISIBILITY_ATTACHMENT_REFERENCE.equals(visibility)) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_REQUIRED_POLICY_INVALID);
        }
        return visibility;
    }

    private String resolveExistingArchiveVisibility(MesProRouteFlowProcessBatchRecordDO record) {
        return resolveArchiveVisibility(record.getArchiveVisibility());
    }

    private String buildRecordCategorySnapshotHash(Long routeId, Long routeProcessId,
                                                   MesProRouteFlowBatchRecordSaveReqVO report,
                                                   Long permissionScopeId,
                                                   String recordCategory,
                                                   String validationProfile) {
        return DigestUtil.sha256Hex(String.join("|",
                nullToEmpty(routeId),
                nullToEmpty(routeProcessId),
                StrUtil.nullToEmpty(report.getBatchRecordReportId()),
                StrUtil.nullToEmpty(recordCategory),
                StrUtil.nullToEmpty(validationProfile),
                nullToEmpty(permissionScopeId),
                nullToEmpty(report.getReportSort())));
    }

    private String buildSlotConfigSnapshotHash(Long routeId, Long routeProcessId,
                                               MesProRouteFlowBatchRecordSaveReqVO report,
                                               Long permissionScopeId, String formSlotType,
                                               String requiredPolicy, String archiveVisibility,
                                               String recordCategory, String validationProfile) {
        return DigestUtil.sha256Hex(String.join("|",
                nullToEmpty(routeId),
                nullToEmpty(routeProcessId),
                StrUtil.nullToEmpty(report.getBatchRecordReportId()),
                StrUtil.nullToEmpty(formSlotType),
                StrUtil.nullToEmpty(recordCategory),
                StrUtil.nullToEmpty(validationProfile),
                nullToEmpty(permissionScopeId),
                StrUtil.nullToEmpty(requiredPolicy),
                StrUtil.nullToEmpty(report.getRequiredConditionJson()),
                StrUtil.nullToEmpty(report.getOwnerRoleKey()),
                StrUtil.nullToEmpty(archiveVisibility),
                nullToEmpty(report.getReportSort())));
    }

    private String nullToEmpty(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private MesProRouteDO validateRouteExists(Long routeId) {
        MesProRouteDO route = routeMapper.selectById(routeId);
        if (route == null) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_ROUTE_REQUIRED);
        }
        return route;
    }

}
