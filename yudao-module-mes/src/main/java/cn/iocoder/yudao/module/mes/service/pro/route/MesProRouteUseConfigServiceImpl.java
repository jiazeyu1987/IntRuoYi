package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseBatchRecordRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseBatchRecordSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseProcessConfigMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteUseTypeEnum;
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
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_ROUTE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_BATCH_REPORT_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_BATCH_REPORT_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_BATCH_REPORT_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_CONDITION_CONFIG_MISSING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_EXECUTION_MODE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_FORM_SLOT_OWNER_ROLE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_FORM_SLOT_PERMISSION_SCOPE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_FORM_SLOT_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_FORM_SLOT_TYPE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_MAIN_FORM_SLOT_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_RECORD_CATEGORY_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_RECORD_CATEGORY_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_REQUIRED_POLICY_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_ROUTE_DISABLED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_PRODUCTION_QUANTITY_FACTOR_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_VALIDATION_PROFILE_MISMATCH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_TYPE_INVALID;

@Service
@Validated
public class MesProRouteUseConfigServiceImpl implements MesProRouteUseConfigService {

    public static final String EXECUTION_MODE_SEQUENTIAL = "SEQUENTIAL";
    public static final String EXECUTION_MODE_PARALLEL = "PARALLEL";
    public static final String RECORD_CATEGORY_BATCH = "BATCH_RECORD";
    public static final String RECORD_CATEGORY_INTERNAL = "INTERNAL_RECORD";
    public static final String VALIDATION_PROFILE_BATCH = "CONTROLLED_BATCH";
    public static final String VALIDATION_PROFILE_INTERNAL = "INTERNAL_TRACE";
    public static final String SLOT_TYPE_MAIN = "MAIN";
    public static final String REQUIRED_POLICY_REQUIRED = "REQUIRED";
    public static final String REQUIRED_POLICY_CONDITIONAL_REQUIRED = "CONDITIONAL_REQUIRED";
    public static final String REQUIRED_POLICY_OPTIONAL = "OPTIONAL";
    public static final String REQUIRED_POLICY_SKIPPABLE_CONTROLLED = "SKIPPABLE_CONTROLLED";
    public static final String ARCHIVE_VISIBILITY_FINAL_DHR = "FINAL_DHR";
    public static final String ARCHIVE_VISIBILITY_INTERNAL_REVIEW = "INTERNAL_REVIEW";
    public static final String ARCHIVE_VISIBILITY_AUDIT_ONLY = "AUDIT_ONLY";
    public static final String ARCHIVE_VISIBILITY_ATTACHMENT_REFERENCE = "ATTACHMENT_REFERENCE";
    private static final BigDecimal DEFAULT_PRODUCTION_QUANTITY_FACTOR = new BigDecimal("1.000000");

    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesProRouteUseConfigMapper routeUseConfigMapper;
    @Resource
    private MesProRouteUseProcessConfigMapper routeUseProcessConfigMapper;
    @Resource
    private MesProRouteUseProcessBatchRecordMapper routeUseProcessBatchRecordMapper;
    @Resource
    private MesProBatchRecordReportMapper batchRecordReportMapper;
    @Resource
    private MesProEdhrOperationAuditService operationAuditService;
    @Resource
    private MesProEdhrPermissionGateService permissionGateService;

    @Override
    public List<MesProRouteUseProcessConfigRespVO> getRouteUseProcessConfigList(Long routeId, String useType) {
        MesProRouteUseTypeEnum routeUseType = validateUseType(useType);
        validateRouteExists(routeId);
        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(routeId);
        Map<Long, MesProProcessDO> processMap = convertMap(
                processMapper.selectBatchIds(convertSet(routeProcesses, MesProRouteProcessDO::getProcessId)),
                MesProProcessDO::getId);
        Map<Long, MesProRouteUseProcessConfigDO> useProcessConfigMap = convertMap(
                routeUseProcessConfigMapper.selectListByRouteIdAndUseType(routeId, routeUseType.getType()),
                MesProRouteUseProcessConfigDO::getRouteProcessId);
        List<MesProRouteUseProcessBatchRecordDO> batchRecords =
                routeUseType == MesProRouteUseTypeEnum.BATCH
                        ? routeUseProcessBatchRecordMapper.selectListByRouteIdAndUseType(routeId, routeUseType.getType())
                        : Collections.emptyList();
        Map<Long, List<MesProRouteUseProcessBatchRecordDO>> batchRecordMap = batchRecords.stream()
                .collect(Collectors.groupingBy(MesProRouteUseProcessBatchRecordDO::getRouteProcessId,
                        LinkedHashMap::new, Collectors.toList()));
        Map<String, MesProBatchRecordReportDO> reportMap = loadReportMap(batchRecords.stream()
                .map(MesProRouteUseProcessBatchRecordDO::getBatchRecordReportId)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        List<MesProRouteUseProcessConfigRespVO> result = new ArrayList<>(routeProcesses.size());
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            MesProRouteUseProcessConfigRespVO vo = new MesProRouteUseProcessConfigRespVO();
            vo.setRouteProcessId(routeProcess.getId());
            vo.setSort(routeProcess.getSort());
            vo.setUseType(routeUseType.getType());
            vo.setBaseBatchRecordReportId(routeProcess.getBatchRecordReportId());
            MesProProcessDO process = processMap.get(routeProcess.getProcessId());
            if (process != null) {
                vo.setProcessCode(process.getCode());
                vo.setProcessName(process.getName());
            }
            MesProRouteUseProcessConfigDO config = useProcessConfigMap.get(routeProcess.getId());
            if (config == null) {
                vo.setEnabled(Boolean.FALSE);
                vo.setExecutionMode(routeUseType == MesProRouteUseTypeEnum.BATCH ? EXECUTION_MODE_SEQUENTIAL : null);
                vo.setProductionQuantityFactor(DEFAULT_PRODUCTION_QUANTITY_FACTOR);
                vo.setBatchRecordReports(Collections.emptyList());
                result.add(vo);
                continue;
            }
            vo.setEnabled(config.getEnabled());
            vo.setExecutionMode(routeUseType == MesProRouteUseTypeEnum.BATCH
                    ? StrUtil.blankToDefault(config.getExecutionMode(), EXECUTION_MODE_SEQUENTIAL)
                    : config.getExecutionMode());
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
    public void saveRouteUseConfig(MesProRouteUseConfigSaveReqVO saveReqVO) {
        saveRouteUseConfigInternal(saveReqVO, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRouteUseConfigForConfigPackageImport(MesProRouteUseConfigSaveReqVO saveReqVO) {
        saveRouteUseConfigInternal(saveReqVO, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRouteUseEnabled(Long routeId, String useType, Boolean enabled) {
        MesProRouteUseTypeEnum routeUseType = validateUseType(useType);
        MesProRouteDO route = validateRouteExists(routeId);
        if (Boolean.TRUE.equals(enabled) && !CommonStatusEnum.ENABLE.getStatus().equals(route.getStatus())) {
            throw exception(PRO_ROUTE_USE_CONFIG_ROUTE_DISABLED);
        }
        permissionGateService.requireAbility(new MesProEdhrPermissionGateCommand()
                .setObjectType("ROUTE")
                .setObjectId(String.valueOf(route.getId()))
                .setAbility("ROUTE_EDIT")
                .setRouteId(route.getId())
                .setPermissionCode(resolveRouteUsePermissionCode(routeUseType))
                .setActionName("更新路线用途启用状态"));

        MesProRouteUseConfigDO useConfig =
                routeUseConfigMapper.selectByRouteIdAndUseType(route.getId(), routeUseType.getType());
        if (useConfig == null) {
            routeUseConfigMapper.insert(MesProRouteUseConfigDO.builder()
                    .routeId(route.getId())
                    .useType(routeUseType.getType())
                    .enabled(Boolean.TRUE.equals(enabled))
                    .build());
        } else {
            routeUseConfigMapper.updateById(MesProRouteUseConfigDO.builder()
                    .id(useConfig.getId())
                    .enabled(Boolean.TRUE.equals(enabled))
                    .build());
        }
        operationAuditService.record(new MesProEdhrOperationAuditCommand()
                .setRequestId("EDHR-AUD-" + java.util.UUID.randomUUID())
                .setObjectType("ROUTE_USE_CONFIG")
                .setObjectId(route.getId() + ":" + routeUseType.getType())
                .setRouteId(route.getId())
                .setOperationType("UPDATE_STATUS")
                .setActionName("更新路线用途启用状态")
                .setActorUserId(currentUserId())
                .setActorUsername(SecurityFrameworkUtils.getLoginUserNickname())
                .setPermissionCode(resolveRouteUsePermissionCode(routeUseType))
                .setPermissionDecision("ALLOW")
                .setResultStatus("SUCCESS")
                .setMetadataJson("{\"enabled\":" + Boolean.TRUE.equals(enabled) + "}"));
    }

    private void saveRouteUseConfigInternal(MesProRouteUseConfigSaveReqVO saveReqVO, boolean requireRouteEditPermission) {
        MesProRouteUseTypeEnum routeUseType = validateUseType(saveReqVO.getUseType());
        MesProRouteDO route = validateRouteExists(saveReqVO.getRouteId());
        if (requireRouteEditPermission) {
            permissionGateService.requireAbility(new MesProEdhrPermissionGateCommand()
                    .setObjectType("ROUTE")
                    .setObjectId(String.valueOf(route.getId()))
                    .setAbility("ROUTE_EDIT")
                    .setRouteId(route.getId())
                    .setPermissionCode(resolveRouteUsePermissionCode(routeUseType))
                    .setActionName("保存路线工序使用配置"));
        }
        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(saveReqVO.getRouteId());
        Map<Long, MesProRouteProcessDO> routeProcessMap =
                convertMap(routeProcesses, MesProRouteProcessDO::getId);
        for (MesProRouteUseProcessConfigSaveReqVO processConfig : saveReqVO.getProcessConfigs()) {
            if (!routeProcessMap.containsKey(processConfig.getRouteProcessId())) {
                throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
            }
        }

        MesProRouteUseConfigDO useConfig =
                routeUseConfigMapper.selectByRouteIdAndUseType(saveReqVO.getRouteId(), routeUseType.getType());
        if (useConfig == null) {
            useConfig = MesProRouteUseConfigDO.builder()
                    .routeId(route.getId())
                    .useType(routeUseType.getType())
                    .enabled(Boolean.FALSE)
                    .configVersion(saveReqVO.getConfigVersion())
                    .remark(saveReqVO.getRemark())
                    .build();
            routeUseConfigMapper.insert(useConfig);
        } else {
            routeUseConfigMapper.updateById(MesProRouteUseConfigDO.builder()
                    .id(useConfig.getId())
                    .configVersion(saveReqVO.getConfigVersion())
                    .remark(saveReqVO.getRemark())
                    .build());
        }

        Map<Long, MesProRouteUseProcessConfigSaveReqVO> saveMap = new LinkedHashMap<>();
        for (MesProRouteUseProcessConfigSaveReqVO processConfig : saveReqVO.getProcessConfigs()) {
            saveMap.put(processConfig.getRouteProcessId(), processConfig);
        }
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            MesProRouteUseProcessConfigSaveReqVO saveConfig = saveMap.get(routeProcess.getId());
            if (saveConfig == null) {
                continue;
            }
            validateBatchProcessConfig(routeUseType, saveConfig);
            BigDecimal productionQuantityFactor = resolveProductionQuantityFactor(
                    saveConfig.getRouteProcessId(), saveConfig.getProductionQuantityFactor());
            MesProRouteUseProcessConfigDO existingConfig =
                    routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(routeProcess.getId(), routeUseType.getType());
            if (existingConfig == null) {
                MesProRouteUseProcessConfigDO newConfig = MesProRouteUseProcessConfigDO.builder()
                        .routeUseConfigId(useConfig.getId())
                        .routeId(route.getId())
                        .routeProcessId(routeProcess.getId())
                        .useType(routeUseType.getType())
                        .enabled(saveConfig.getEnabled())
                        .executionMode(resolveExecutionMode(routeUseType, saveConfig.getExecutionMode()))
                        .productionQuantityFactor(productionQuantityFactor)
                        .batchRecordReportId(null)
                        .remark(saveConfig.getRemark())
                        .build();
                routeUseProcessConfigMapper.insert(newConfig);
                replaceBatchRecordReports(route, routeUseType, newConfig, saveConfig);
            } else {
                routeUseProcessConfigMapper.updateById(MesProRouteUseProcessConfigDO.builder()
                        .id(existingConfig.getId())
                        .enabled(saveConfig.getEnabled())
                        .executionMode(resolveExecutionMode(routeUseType, saveConfig.getExecutionMode()))
                        .productionQuantityFactor(productionQuantityFactor)
                        .batchRecordReportId(null)
                        .remark(saveConfig.getRemark())
                        .build());
                existingConfig.setRouteId(route.getId());
                existingConfig.setExecutionMode(resolveExecutionMode(routeUseType, saveConfig.getExecutionMode()));
                existingConfig.setProductionQuantityFactor(productionQuantityFactor);
                replaceBatchRecordReports(route, routeUseType, existingConfig, saveConfig);
            }
        }
        operationAuditService.record(new MesProEdhrOperationAuditCommand()
                .setRequestId("EDHR-AUD-" + java.util.UUID.randomUUID())
                .setObjectType("ROUTE_USE_CONFIG")
                .setObjectId(route.getId() + ":" + routeUseType.getType())
                .setRouteId(route.getId())
                .setOperationType("SAVE_RULE")
                .setActionName("保存路线工序使用配置")
                .setActorUserId(currentUserId())
                .setActorUsername(SecurityFrameworkUtils.getLoginUserNickname())
                .setPermissionCode(resolveRouteUsePermissionCode(routeUseType))
                .setPermissionDecision("ALLOW")
                .setResultStatus("SUCCESS")
                .setMetadataJson("{\"processConfigCount\":" + saveReqVO.getProcessConfigs().size() + "}"));
    }

    private Long currentUserId() {
        return SecurityFrameworkUtils.getLoginUserId();
    }

    private void validateBatchProcessConfig(MesProRouteUseTypeEnum routeUseType,
                                            MesProRouteUseProcessConfigSaveReqVO saveConfig) {
        if (saveConfig.getProductionQuantityFactor() != null
                && saveConfig.getProductionQuantityFactor().compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PRO_ROUTE_USE_CONFIG_PRODUCTION_QUANTITY_FACTOR_INVALID, saveConfig.getRouteProcessId());
        }
        if (routeUseType != MesProRouteUseTypeEnum.BATCH) {
            return;
        }
        resolveExecutionMode(routeUseType, saveConfig.getExecutionMode());
        if (!Boolean.TRUE.equals(saveConfig.getEnabled())) {
            return;
        }
        List<MesProRouteUseBatchRecordSaveReqVO> reports = normalizeBatchRecordReports(saveConfig);
        Set<String> reportIds = new LinkedHashSet<>();
        int mainSlotCount = 0;
        for (MesProRouteUseBatchRecordSaveReqVO report : reports) {
            String reportId = StrUtil.trim(report.getBatchRecordReportId());
            if (StrUtil.isBlank(reportId) || report.getReportSort() == null || report.getReportSort() <= 0) {
                throw exception(PRO_ROUTE_USE_CONFIG_BATCH_REPORT_REQUIRED);
            }
            String formSlotType = resolveConfiguredFormSlotType(report);
            if (SLOT_TYPE_MAIN.equals(formSlotType)) {
                mainSlotCount++;
            }
            validateSlotPolicy(report, formSlotType);
            validateRecordCategory(report.getRecordCategory());
            validateValidationProfile(report.getRecordCategory(), report.getValidationProfile());
            if (!reportIds.add(reportId)) {
                throw exception(PRO_ROUTE_USE_CONFIG_BATCH_REPORT_DUPLICATE);
            }
        }
        if (mainSlotCount == 0) {
            throw exception(PRO_ROUTE_USE_CONFIG_MAIN_FORM_SLOT_REQUIRED);
        }
        if (mainSlotCount > 1) {
            throw exception(PRO_ROUTE_USE_CONFIG_BATCH_REPORT_DUPLICATE);
        }
        if (loadReportMap(reportIds).size() != reportIds.size()) {
            throw exception(PRO_ROUTE_USE_CONFIG_BATCH_REPORT_NOT_EXISTS);
        }
    }

    private String resolveExecutionMode(MesProRouteUseTypeEnum routeUseType, String executionMode) {
        if (routeUseType != MesProRouteUseTypeEnum.BATCH) {
            return null;
        }
        String resolved = StrUtil.blankToDefault(StrUtil.trim(executionMode), EXECUTION_MODE_SEQUENTIAL);
        if (!EXECUTION_MODE_SEQUENTIAL.equals(resolved) && !EXECUTION_MODE_PARALLEL.equals(resolved)) {
            throw exception(PRO_ROUTE_USE_CONFIG_EXECUTION_MODE_INVALID);
        }
        return resolved;
    }

    private BigDecimal resolveProductionQuantityFactor(Long routeProcessId, BigDecimal factor) {
        if (factor == null) {
            return DEFAULT_PRODUCTION_QUANTITY_FACTOR;
        }
        if (factor.compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PRO_ROUTE_USE_CONFIG_PRODUCTION_QUANTITY_FACTOR_INVALID, routeProcessId);
        }
        return factor.setScale(6, RoundingMode.HALF_UP);
    }

    private String resolveRouteUsePermissionCode(MesProRouteUseTypeEnum routeUseType) {
        if (routeUseType == MesProRouteUseTypeEnum.SCHEDULE) {
            return "mes:pro-schedule-route:update";
        }
        if (routeUseType == MesProRouteUseTypeEnum.BATCH) {
            return "mes:pro-batch-record-route:update";
        }
        throw exception(PRO_ROUTE_USE_TYPE_INVALID);
    }

    private void replaceBatchRecordReports(MesProRouteDO route, MesProRouteUseTypeEnum routeUseType,
                                           MesProRouteUseProcessConfigDO processConfig,
                                           MesProRouteUseProcessConfigSaveReqVO saveConfig) {
        Map<String, Long> existingPermissionScopeIds = loadExistingPermissionScopeIds(
                processConfig.getRouteProcessId(), routeUseType);
        routeUseProcessBatchRecordMapper.deleteByRouteProcessIdAndUseType(
                processConfig.getRouteProcessId(), routeUseType.getType());
        if (routeUseType != MesProRouteUseTypeEnum.BATCH || !Boolean.TRUE.equals(saveConfig.getEnabled())) {
            return;
        }
        List<MesProRouteUseBatchRecordSaveReqVO> reports = normalizeBatchRecordReports(saveConfig);
        Map<String, MesProBatchRecordReportDO> reportMap = loadReportMap(reports.stream()
                .map(MesProRouteUseBatchRecordSaveReqVO::getBatchRecordReportId)
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        for (MesProRouteUseBatchRecordSaveReqVO report : reports) {
            Long permissionScopeId = resolvePermissionScopeId(report, existingPermissionScopeIds);
            String batchRecordReportId = StrUtil.trim(report.getBatchRecordReportId());
            MesProBatchRecordReportDO metadata = reportMap.get(batchRecordReportId);
            String formSlotType = resolveConfiguredFormSlotType(report);
            String requiredPolicy = resolveRequiredPolicy(report.getRequiredPolicy());
            String archiveVisibility = resolveArchiveVisibility(report.getArchiveVisibility());
            String slotConfigSnapshotHash = buildSlotConfigSnapshotHash(route.getId(), processConfig.getRouteProcessId(),
                    report, permissionScopeId, formSlotType, requiredPolicy, archiveVisibility);
            routeUseProcessBatchRecordMapper.insert(MesProRouteUseProcessBatchRecordDO.builder()
                    .routeUseProcessConfigId(processConfig.getId())
                    .routeId(route.getId())
                    .routeProcessId(processConfig.getRouteProcessId())
                    .useType(routeUseType.getType())
                    .batchRecordReportId(batchRecordReportId)
                    .formSlotType(formSlotType)
                    .recordCategory(resolveRecordCategory(report.getRecordCategory()))
                    .validationProfile(resolveValidationProfile(report.getRecordCategory(), report.getValidationProfile()))
                    .permissionScopeId(permissionScopeId)
                    .recordCategorySnapshotHash(buildRecordCategorySnapshotHash(route.getId(),
                            processConfig.getRouteProcessId(), report, permissionScopeId))
                    .requiredPolicy(requiredPolicy)
                    .requiredConditionJson(StrUtil.blankToDefault(StrUtil.trim(report.getRequiredConditionJson()), null))
                    .ownerRoleKey(StrUtil.blankToDefault(StrUtil.trim(report.getOwnerRoleKey()), null))
                    .archiveVisibility(archiveVisibility)
                    .slotConfigSnapshotHash(slotConfigSnapshotHash)
                    .reportSort(report.getReportSort())
                    .remark(report.getRemark())
                    .build());
        }
    }

    private Map<String, Long> loadExistingPermissionScopeIds(Long routeProcessId, MesProRouteUseTypeEnum routeUseType) {
        if (routeUseType != MesProRouteUseTypeEnum.BATCH || routeProcessId == null) {
            return Collections.emptyMap();
        }
        return routeUseProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(
                        List.of(routeProcessId), routeUseType.getType())
                .stream()
                .filter(record -> StrUtil.isNotBlank(record.getBatchRecordReportId())
                        && record.getPermissionScopeId() != null)
                .collect(Collectors.toMap(record -> StrUtil.trim(record.getBatchRecordReportId()),
                        MesProRouteUseProcessBatchRecordDO::getPermissionScopeId, (left, right) -> left,
                        LinkedHashMap::new));
    }

    private Long resolvePermissionScopeId(MesProRouteUseBatchRecordSaveReqVO report,
                                          Map<String, Long> existingPermissionScopeIds) {
        if (report.getPermissionScopeId() != null) {
            return report.getPermissionScopeId();
        }
        return existingPermissionScopeIds.get(StrUtil.trim(report.getBatchRecordReportId()));
    }

    private List<MesProRouteUseBatchRecordSaveReqVO> normalizeBatchRecordReports(
            MesProRouteUseProcessConfigSaveReqVO saveConfig) {
        if (CollUtil.isEmpty(saveConfig.getBatchRecordReports())) {
            return Collections.emptyList();
        }
        return saveConfig.getBatchRecordReports().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(MesProRouteUseBatchRecordSaveReqVO::getReportSort,
                        Comparator.nullsLast(Integer::compareTo)))
                .toList();
    }

    private Map<String, MesProBatchRecordReportDO> loadReportMap(Set<String> reportIds) {
        if (CollUtil.isEmpty(reportIds)) {
            return Collections.emptyMap();
        }
        return convertMap(batchRecordReportMapper.selectListByReportIds(reportIds), MesProBatchRecordReportDO::getReportId);
    }

    private List<MesProRouteUseBatchRecordRespVO> toBatchRecordRespList(
            List<MesProRouteUseProcessBatchRecordDO> records,
            Map<String, MesProBatchRecordReportDO> reportMap) {
        if (CollUtil.isEmpty(records)) {
            return Collections.emptyList();
        }
        return records.stream()
                .sorted(Comparator.comparing(MesProRouteUseProcessBatchRecordDO::getReportSort,
                        Comparator.nullsLast(Integer::compareTo)))
                .map(record -> {
                    MesProBatchRecordReportDO report = reportMap.get(record.getBatchRecordReportId());
                    MesProRouteUseBatchRecordRespVO vo = new MesProRouteUseBatchRecordRespVO();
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

    private MesProRouteUseTypeEnum validateUseType(String useType) {
        MesProRouteUseTypeEnum routeUseType = MesProRouteUseTypeEnum.valueOfType(useType);
        if (routeUseType == null) {
            throw exception(PRO_ROUTE_USE_TYPE_INVALID);
        }
        return routeUseType;
    }

    private void validateRecordCategory(String recordCategory) {
        String category = StrUtil.trim(recordCategory);
        if (StrUtil.isBlank(category)) {
            throw exception(PRO_ROUTE_USE_CONFIG_RECORD_CATEGORY_REQUIRED);
        }
        if (!RECORD_CATEGORY_BATCH.equals(category) && !RECORD_CATEGORY_INTERNAL.equals(category)) {
            throw exception(PRO_ROUTE_USE_CONFIG_RECORD_CATEGORY_INVALID);
        }
    }

    private String resolveRecordCategory(String recordCategory) {
        validateRecordCategory(recordCategory);
        return StrUtil.trim(recordCategory);
    }

    private void validateValidationProfile(String recordCategory, String validationProfile) {
        String category = resolveRecordCategory(recordCategory);
        String profile = StrUtil.trim(validationProfile);
        if (StrUtil.isBlank(profile)) {
            throw exception(PRO_ROUTE_USE_CONFIG_RECORD_CATEGORY_REQUIRED);
        }
        String expectedProfile = RECORD_CATEGORY_INTERNAL.equals(category)
                ? VALIDATION_PROFILE_INTERNAL : VALIDATION_PROFILE_BATCH;
        if (!expectedProfile.equals(profile)) {
            throw exception(PRO_ROUTE_USE_CONFIG_VALIDATION_PROFILE_MISMATCH);
        }
    }

    private String resolveValidationProfile(String recordCategory, String validationProfile) {
        validateValidationProfile(recordCategory, validationProfile);
        return StrUtil.trim(validationProfile);
    }

    private String resolveExistingRecordCategory(MesProRouteUseProcessBatchRecordDO record) {
        validateRecordCategory(record.getRecordCategory());
        return StrUtil.trim(record.getRecordCategory());
    }

    private String resolveExistingValidationProfile(MesProRouteUseProcessBatchRecordDO record) {
        validateValidationProfile(record.getRecordCategory(), record.getValidationProfile());
        return StrUtil.trim(record.getValidationProfile());
    }

    private String resolveFormSlotType(MesProBatchRecordReportDO report) {
        return MesProBatchRecordFormSlotType.normalize(report == null ? null : report.getFormSlotType());
    }

    private String resolveFormSlotType(MesProRouteUseProcessBatchRecordDO record, MesProBatchRecordReportDO report) {
        String normalized = MesProBatchRecordFormSlotType.normalize(report == null ? null : report.getFormSlotType());
        if (StrUtil.isNotBlank(normalized)) {
            return normalized;
        }
        return MesProBatchRecordFormSlotType.normalize(record == null ? null : record.getFormSlotType());
    }

    private String resolveConfiguredFormSlotType(MesProRouteUseBatchRecordSaveReqVO report) {
        String raw = StrUtil.trim(report.getFormSlotType());
        if (StrUtil.isBlank(raw)) {
            throw exception(PRO_ROUTE_USE_CONFIG_FORM_SLOT_TYPE_REQUIRED);
        }
        String normalized = MesProBatchRecordFormSlotType.normalize(raw);
        if (StrUtil.isBlank(normalized)) {
            throw exception(PRO_ROUTE_USE_CONFIG_FORM_SLOT_TYPE_INVALID);
        }
        return normalized;
    }

    private void validateSlotPolicy(MesProRouteUseBatchRecordSaveReqVO report, String formSlotType) {
        String requiredPolicy = resolveRequiredPolicy(report.getRequiredPolicy());
        if (REQUIRED_POLICY_CONDITIONAL_REQUIRED.equals(requiredPolicy)
                && StrUtil.isBlank(report.getRequiredConditionJson())) {
            throw exception(PRO_ROUTE_USE_CONFIG_CONDITION_CONFIG_MISSING);
        }
        if (!SLOT_TYPE_MAIN.equals(formSlotType)) {
            if (report.getPermissionScopeId() == null) {
                throw exception(PRO_ROUTE_USE_CONFIG_FORM_SLOT_PERMISSION_SCOPE_REQUIRED);
            }
            if (StrUtil.isBlank(report.getOwnerRoleKey())) {
                throw exception(PRO_ROUTE_USE_CONFIG_FORM_SLOT_OWNER_ROLE_REQUIRED);
            }
        }
        resolveArchiveVisibility(report.getArchiveVisibility());
    }

    private String resolveRequiredPolicy(String requiredPolicy) {
        String policy = StrUtil.blankToDefault(StrUtil.trim(requiredPolicy), REQUIRED_POLICY_REQUIRED);
        if (!REQUIRED_POLICY_REQUIRED.equals(policy)
                && !REQUIRED_POLICY_CONDITIONAL_REQUIRED.equals(policy)
                && !REQUIRED_POLICY_OPTIONAL.equals(policy)
                && !REQUIRED_POLICY_SKIPPABLE_CONTROLLED.equals(policy)) {
            throw exception(PRO_ROUTE_USE_CONFIG_REQUIRED_POLICY_INVALID);
        }
        return policy;
    }

    private String resolveExistingRequiredPolicy(MesProRouteUseProcessBatchRecordDO record) {
        return resolveRequiredPolicy(record.getRequiredPolicy());
    }

    private String resolveArchiveVisibility(String archiveVisibility) {
        String visibility = StrUtil.blankToDefault(StrUtil.trim(archiveVisibility), ARCHIVE_VISIBILITY_FINAL_DHR);
        if (!ARCHIVE_VISIBILITY_FINAL_DHR.equals(visibility)
                && !ARCHIVE_VISIBILITY_INTERNAL_REVIEW.equals(visibility)
                && !ARCHIVE_VISIBILITY_AUDIT_ONLY.equals(visibility)
                && !ARCHIVE_VISIBILITY_ATTACHMENT_REFERENCE.equals(visibility)) {
            throw exception(PRO_ROUTE_USE_CONFIG_REQUIRED_POLICY_INVALID);
        }
        return visibility;
    }

    private String resolveExistingArchiveVisibility(MesProRouteUseProcessBatchRecordDO record) {
        return resolveArchiveVisibility(record.getArchiveVisibility());
    }

    private String buildRecordCategorySnapshotHash(Long routeId, Long routeProcessId,
                                                   MesProRouteUseBatchRecordSaveReqVO report,
                                                   Long permissionScopeId) {
        return DigestUtil.sha256Hex(String.join("|",
                nullToEmpty(routeId),
                nullToEmpty(routeProcessId),
                StrUtil.nullToEmpty(report.getBatchRecordReportId()),
                StrUtil.nullToEmpty(report.getRecordCategory()),
                StrUtil.nullToEmpty(report.getValidationProfile()),
                nullToEmpty(permissionScopeId),
                nullToEmpty(report.getReportSort())));
    }

    private String buildSlotConfigSnapshotHash(Long routeId, Long routeProcessId,
                                               MesProRouteUseBatchRecordSaveReqVO report,
                                               Long permissionScopeId, String formSlotType,
                                               String requiredPolicy, String archiveVisibility) {
        return DigestUtil.sha256Hex(String.join("|",
                nullToEmpty(routeId),
                nullToEmpty(routeProcessId),
                StrUtil.nullToEmpty(report.getBatchRecordReportId()),
                StrUtil.nullToEmpty(formSlotType),
                StrUtil.nullToEmpty(report.getRecordCategory()),
                StrUtil.nullToEmpty(report.getValidationProfile()),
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
            throw exception(PRO_ROUTE_USE_CONFIG_ROUTE_REQUIRED);
        }
        return route;
    }

}
