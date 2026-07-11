package cn.iocoder.yudao.module.mes.service.pro.process;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.ObjUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.process.vo.MesProProcessMachineryRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.process.vo.MesProProcessPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.process.vo.MesProProcessRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.repair.MesDvRepairDO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.process.vo.MesProProcessSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrProcessFormPermissionRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.repair.MesDvRepairMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrProcessFormPermissionRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.enums.dv.MesDvRepairStatusEnum;
import cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordFormSlotType;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.dept.dto.DeptRespDTO;
import cn.iocoder.yudao.module.system.api.permission.RoleApi;
import cn.iocoder.yudao.module.system.api.permission.dto.RoleRespDTO;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Collections;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.*;

/**
 * MES 生产工序 Service 实现类
 *
 * @author 瑛泰源码
 */
@Service
@Validated
public class MesProProcessServiceImpl implements MesProProcessService {

    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesDvMachineryProcessMapper machineryProcessMapper;
    @Resource
    private MesDvMachineryMapper machineryMapper;
    @Resource
    private MesDvRepairMapper repairMapper;
    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Resource
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Resource
    private MesProBatchRecordReportMapper batchRecordReportMapper;
    @Resource
    private MesProEdhrProcessFormPermissionRuleMapper processFormPermissionRuleMapper;
    @Resource
    private RoleApi roleApi;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private DeptApi deptApi;

    @Resource
    private MesProProcessContentService processContentService;
    @Resource
    @Lazy
    private MesProRouteProcessService routeProcessService;

    private static final String CAPACITY_SOURCE_MACHINE = "MACHINE";
    private static final String CAPACITY_SOURCE_WORKER = "WORKER";
    private static final String CAPACITY_SOURCE_UNCONFIGURED = "UNCONFIGURED";
    private static final String AVAILABILITY_NORMAL = "NORMAL";
    private static final String AVAILABILITY_REPAIR = "REPAIR";
    private static final String ROUTE_FLOW_TYPE_BATCH = "BATCH";
    private static final String RULE_TYPE_PRODUCTION_FILL = "FILL";
    private static final String RULE_TYPE_QUALITY_FILL = "QUALITY_FILL";
    private static final String RULE_TYPE_EQUIPMENT_FILL = "EQUIPMENT_FILL";
    private static final String CANDIDATE_SOURCE_ROLE = "ROLE";
    private static final String CANDIDATE_SOURCE_USER = "USER";
    private static final String CANDIDATE_SOURCE_USERS = "USERS";
    private static final String CANDIDATE_SOURCE_DEPT = "DEPT";
    private static final String CANDIDATE_SOURCE_DEPT_LEADER = "DEPT_LEADER";

    @Override
    public Long createProcess(MesProProcessSaveReqVO createReqVO) {
        // 1. 校验编码、名称唯一
        validateProcessSaveData(createReqVO);

        // 2. 插入工序
        MesProProcessDO process = BeanUtils.toBean(createReqVO, MesProProcessDO.class);
        processMapper.insert(process);
        return process.getId();
    }

    @Override
    public void updateProcess(MesProProcessSaveReqVO updateReqVO) {
        // 1.1 校验存在
        validateProcessExists(updateReqVO.getId());
        // 1.2 校验编码、名称唯一
        validateProcessSaveData(updateReqVO);

        // 2. 更新工序
        MesProProcessDO updateObj = BeanUtils.toBean(updateReqVO, MesProProcessDO.class);
        processMapper.updateById(updateObj);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteProcess(Long id) {
        // 1.1 校验存在
        validateProcessExists(id);
        // 1.2 校验是否被工艺路线引用
        if (CollUtil.isNotEmpty(routeProcessService.getRouteProcessListByProcessId(id))) {
            throw exception(PRO_PROCESS_USED_BY_ROUTE);
        }

        // 2. 删除工序
        processMapper.deleteById(id);
        // 3. 级联删除工序内容
        processContentService.deleteProcessContentByProcessId(id);
    }

    @Override
    public void validateProcessExists(Long id) {
        if (processMapper.selectById(id) == null) {
            throw exception(PRO_PROCESS_NOT_EXISTS);
        }
    }

    @Override
    public void validateProcessExistsAndEnable(Long id) {
        MesProProcessDO process = processMapper.selectById(id);
        if (process == null) {
            throw exception(PRO_PROCESS_NOT_EXISTS);
        }
        if (ObjUtil.notEqual(CommonStatusEnum.ENABLE.getStatus(), process.getStatus())) {
            throw exception(PRO_PROCESS_IS_DISABLE);
        }
    }

    private void validateProcessCodeUnique(Long id, String code) {
        MesProProcessDO process = processMapper.selectByProductNameAndCode(null, code);
        if (process == null) {
            return;
        }
        if (id == null) {
            throw exception(PRO_PROCESS_CODE_EXISTS);
        }
        if (!process.getId().equals(id)) {
            throw exception(PRO_PROCESS_CODE_EXISTS);
        }
    }

    private void validateProcessNameUnique(Long id, String name) {
        MesProProcessDO process = processMapper.selectByProductNameAndName(null, name);
        if (process == null) {
            return;
        }
        if (id == null) {
            throw exception(PRO_PROCESS_NAME_EXISTS);
        }
        if (!process.getId().equals(id)) {
            throw exception(PRO_PROCESS_NAME_EXISTS);
        }
    }

    private void validateProcessSaveData(MesProProcessSaveReqVO saveReqVO) {
        // 1. 校验编码唯一
        validateProcessCodeUnique(saveReqVO.getId(), saveReqVO.getProductName(), saveReqVO.getCode());
    }

    private void validateProcessCodeUnique(Long id, String productName, String code) {
        MesProProcessDO process = processMapper.selectByProductNameAndCode(normalizeProductName(productName), code);
        if (process == null) {
            return;
        }
        if (id == null) {
            throw exception(PRO_PROCESS_CODE_EXISTS);
        }
        if (!process.getId().equals(id)) {
            throw exception(PRO_PROCESS_CODE_EXISTS);
        }
    }

    private void validateProcessNameUnique(Long id, String productName, String name) {
        MesProProcessDO process = processMapper.selectByProductNameAndName(normalizeProductName(productName), name);
        if (process == null) {
            return;
        }
        if (id == null) {
            throw exception(PRO_PROCESS_NAME_EXISTS);
        }
        if (!process.getId().equals(id)) {
            throw exception(PRO_PROCESS_NAME_EXISTS);
        }
    }

    private String normalizeProductName(String productName) {
        String normalized = StrUtil.trim(productName);
        return StrUtil.isBlank(normalized) ? null : normalized;
    }

    @Override
    public MesProProcessDO getProcess(Long id) {
        return processMapper.selectById(id);
    }

    @Override
    public MesProProcessRespVO getProcessWithCapacity(Long id, Long routeId) {
        MesProProcessDO process = processMapper.selectById(id);
        if (process == null) {
            return null;
        }
        MesProProcessRespVO respVO = BeanUtils.toBean(process, MesProProcessRespVO.class);
        enrichProcessRespList(List.of(respVO), routeId);
        return respVO;
    }

    @Override
    public List<MesProProcessDO> getProcessList(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return processMapper.selectByIds(ids);
    }

    @Override
    public PageResult<MesProProcessDO> getProcessPage(MesProProcessPageReqVO pageReqVO) {
        return processMapper.selectPage(pageReqVO);
    }

    @Override
    public PageResult<MesProProcessRespVO> getProcessPageWithCapacity(MesProProcessPageReqVO pageReqVO) {
        PageResult<MesProProcessDO> pageResult = processMapper.selectPage(pageReqVO);
        List<MesProProcessRespVO> respList = BeanUtils.toBean(pageResult.getList(), MesProProcessRespVO.class);
        if (CollUtil.isEmpty(respList)) {
            return new PageResult<>(respList, pageResult.getTotal());
        }
        enrichProcessRespList(respList, pageReqVO.getRouteId());
        return new PageResult<>(respList, pageResult.getTotal());
    }

    private void enrichProcessRespList(List<MesProProcessRespVO> respList, Long routeId) {
        Map<Long, MesProProcessRespVO> respMap = respList.stream()
                .collect(Collectors.toMap(MesProProcessRespVO::getId, item -> item, (a, b) -> a, LinkedHashMap::new));
        Map<Long, List<MesProProcessMachineryRespVO>> machineryMap = buildMachineryRespMap(respMap.keySet());
        Map<Long, List<MesProProcessRespVO.RouteSimpleRespVO>> routeMap = buildRouteRespMap(respMap.keySet());
        Map<Long, BatchRecordSummary> batchRecordSummaryMap =
                buildBatchRecordSummaryMap(respMap.keySet(), routeId);
        for (MesProProcessRespVO respVO : respList) {
            respVO.setRouteList(routeMap.getOrDefault(respVO.getId(), Collections.emptyList()));
            BatchRecordSummary batchRecordSummary = batchRecordSummaryMap.get(respVO.getId());
            if (batchRecordSummary != null) {
                respVO.setBatchRecordFormNames(batchRecordSummary.batchRecordFormNames());
                respVO.setBatchRecordForms(batchRecordSummary.batchRecordForms());
                respVO.setLossReportFormNames(batchRecordSummary.lossReportFormNames());
                respVO.setLossReportForms(batchRecordSummary.lossReportForms());
                respVO.setProcessInspectionFormNames(batchRecordSummary.processInspectionFormNames());
                respVO.setProcessInspectionForms(batchRecordSummary.processInspectionForms());
                respVO.setParameterRecordFormNames(batchRecordSummary.parameterRecordFormNames());
                respVO.setParameterRecordForms(batchRecordSummary.parameterRecordForms());
                respVO.setProductionFillerNames(batchRecordSummary.productionFillerNames());
                respVO.setProductionFillers(batchRecordSummary.productionFillers());
                respVO.setQualityFillerNames(batchRecordSummary.qualityFillerNames());
                respVO.setQualityFillers(batchRecordSummary.qualityFillers());
                respVO.setEquipmentFillerNames(batchRecordSummary.equipmentFillerNames());
                respVO.setEquipmentFillers(batchRecordSummary.equipmentFillers());
            }
            List<MesProProcessMachineryRespVO> machineryList = machineryMap.getOrDefault(respVO.getId(), Collections.emptyList());
            if (CollUtil.isNotEmpty(machineryList)) {
                respVO.setMachineryQuantityTotal(machineryList.size());
                respVO.setAvailableShiftCapacityTotal(sumAvailableShiftCapacity(machineryList));
                respVO.setCapacitySource(CAPACITY_SOURCE_MACHINE);
            } else if (respVO.getManualShiftCapacity() != null) {
                respVO.setMachineryQuantityTotal(null);
                respVO.setAvailableShiftCapacityTotal(respVO.getManualShiftCapacity());
                respVO.setCapacitySource(CAPACITY_SOURCE_WORKER);
            } else {
                respVO.setMachineryQuantityTotal(null);
                respVO.setAvailableShiftCapacityTotal(null);
                respVO.setCapacitySource(CAPACITY_SOURCE_UNCONFIGURED);
            }
        }
    }

    @Override
    public List<MesProProcessMachineryRespVO> getProcessMachineryList(Long processId) {
        validateProcessExists(processId);
        return buildMachineryRespMap(Set.of(processId)).getOrDefault(processId, Collections.emptyList());
    }

    @Override
    public List<MesProProcessDO> getProcessListByStatus(Integer status) {
        return processMapper.selectListByStatus(status);
    }

    private Map<Long, List<MesProProcessRespVO.RouteSimpleRespVO>> buildRouteRespMap(Collection<Long> processIds) {
        if (CollUtil.isEmpty(processIds)) {
            return Collections.emptyMap();
        }
        List<MesProRouteProcessDO> routeProcesses = routeProcessService.getRouteProcessListByProcessIds(processIds);
        if (CollUtil.isEmpty(routeProcesses)) {
            return Collections.emptyMap();
        }
        List<Long> routeIds = routeProcesses.stream()
                .map(MesProRouteProcessDO::getRouteId)
                .filter(ObjUtil::isNotNull)
                .distinct()
                .toList();
        Map<Long, MesProRouteDO> routeMap = CollUtil.isEmpty(routeIds) ? Collections.emptyMap()
                : routeMapper.selectBatchIds(routeIds).stream()
                .collect(Collectors.toMap(MesProRouteDO::getId, item -> item, (a, b) -> a, LinkedHashMap::new));
        Map<Long, List<MesProProcessRespVO.RouteSimpleRespVO>> result = new LinkedHashMap<>();
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            Long processId = routeProcess.getProcessId();
            MesProRouteDO route = routeMap.get(routeProcess.getRouteId());
            if (route == null) {
                throw new IllegalStateException("Missing route master: processId=" + processId
                        + ", routeId=" + routeProcess.getRouteId());
            }
            MesProProcessRespVO.RouteSimpleRespVO routeRespVO = new MesProProcessRespVO.RouteSimpleRespVO();
            routeRespVO.setId(route.getId());
            routeRespVO.setCode(route.getCode());
            routeRespVO.setName(route.getName());
            result.computeIfAbsent(processId, key -> new ArrayList<>()).add(routeRespVO);
        }
        return result;
    }

    private Map<Long, BatchRecordSummary> buildBatchRecordSummaryMap(Collection<Long> processIds, Long routeId) {
        if (CollUtil.isEmpty(processIds)) {
            return Collections.emptyMap();
        }
        List<MesProRouteProcessDO> routeProcesses = routeProcessService.getRouteProcessListByProcessIds(processIds);
        if (CollUtil.isEmpty(routeProcesses)) {
            return Collections.emptyMap();
        }
        if (routeId != null) {
            routeProcesses = routeProcesses.stream()
                    .filter(routeProcess -> routeId.equals(routeProcess.getRouteId()))
                    .toList();
            if (CollUtil.isEmpty(routeProcesses)) {
                return Collections.emptyMap();
            }
        }
        Map<Long, Long> processIdByRouteProcessId = routeProcesses.stream()
                .collect(Collectors.toMap(MesProRouteProcessDO::getId, MesProRouteProcessDO::getProcessId,
                        (a, b) -> a, LinkedHashMap::new));
        Map<Long, Long> routeIdByRouteProcessId = routeProcesses.stream()
                .collect(Collectors.toMap(MesProRouteProcessDO::getId, MesProRouteProcessDO::getRouteId,
                        (a, b) -> a, LinkedHashMap::new));
        Map<Long, MesProRouteDO> routeMap = buildRouteMap(routeProcesses);
        Set<Long> routeProcessIds = processIdByRouteProcessId.keySet();
        List<MesProRouteFlowProcessConfigDO> configs =
                routeFlowProcessConfigMapper.selectListByRouteProcessIdsAndUseType(routeProcessIds, ROUTE_FLOW_TYPE_BATCH);
        if (CollUtil.isEmpty(configs)) {
            return Collections.emptyMap();
        }
        Set<Long> enabledRouteProcessIds = configs.stream()
                .filter(item -> Boolean.TRUE.equals(item.getEnabled()))
                .filter(item -> processIdByRouteProcessId.containsKey(item.getRouteProcessId()))
                .filter(item -> routeId == null || routeId.equals(item.getRouteId()))
                .map(MesProRouteFlowProcessConfigDO::getRouteProcessId)
                .filter(ObjUtil::isNotNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (CollUtil.isEmpty(enabledRouteProcessIds)) {
            return Collections.emptyMap();
        }

        List<MesProRouteFlowProcessBatchRecordDO> batchRecords =
                routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(
                        enabledRouteProcessIds, ROUTE_FLOW_TYPE_BATCH);
        if (CollUtil.isEmpty(batchRecords)) {
            return Collections.emptyMap();
        }
        Set<String> reportIds = batchRecords.stream()
                .map(MesProRouteFlowProcessBatchRecordDO::getBatchRecordReportId)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, MesProBatchRecordReportDO> reportMap = CollUtil.isEmpty(reportIds) ? Collections.emptyMap()
                : batchRecordReportMapper.selectListByReportIds(reportIds).stream()
                .collect(Collectors.toMap(MesProBatchRecordReportDO::getReportId, item -> item,
                        (a, b) -> a, LinkedHashMap::new));

        Map<Long, MutableBatchRecordSummary> result = new LinkedHashMap<>();
        List<MesProRouteFlowProcessBatchRecordDO> sortedBatchRecords = batchRecords.stream()
                .sorted(Comparator
                        .comparingInt((MesProRouteFlowProcessBatchRecordDO batchRecord) ->
                                routeDisplayPriority(routeMap.get(routeIdByRouteProcessId.get(batchRecord.getRouteProcessId()))))
                        .thenComparing(batchRecord -> routeSortKey(routeIdByRouteProcessId.get(batchRecord.getRouteProcessId())))
                        .thenComparing(batchRecord -> reportSortKey(batchRecord.getReportSort()))
                        .thenComparing(batchRecord -> idSortKey(batchRecord.getId())))
                .toList();
        for (MesProRouteFlowProcessBatchRecordDO batchRecord : sortedBatchRecords) {
            Long processId = processIdByRouteProcessId.get(batchRecord.getRouteProcessId());
            if (processId == null) {
                continue;
            }
            String reportId = batchRecord.getBatchRecordReportId();
            if (StrUtil.isBlank(reportId)) {
                continue;
            }
            MesProBatchRecordReportDO report = reportMap.get(reportId);
            if (report == null) {
                throw new IllegalStateException("Missing batch record report: routeProcessId="
                        + batchRecord.getRouteProcessId() + ", reportId=" + reportId);
            }
            MutableBatchRecordSummary summary =
                    result.computeIfAbsent(processId, key -> new MutableBatchRecordSummary());
            String formSlotType = resolveFormSlotType(batchRecord, report);
            if (MesProBatchRecordFormSlotType.MAIN.getType().equals(formSlotType)) {
                if (summary.hasBatchRecordForm()) {
                    continue;
                }
                summary.batchRecordFormNames.add(report.getReportName());
                summary.batchRecordForms.add(new BatchRecordFormLink(report.getReportId(), report.getReportName()));
                List<MesProEdhrProcessFormPermissionRuleDO> rules =
                        processFormPermissionRuleMapper.selectEnabledFillRules(batchRecord.getRouteProcessId(), reportId);
                appendFillerNames(summary, rules);
            } else if (MesProBatchRecordFormSlotType.LOSS_REPORT.getType().equals(formSlotType)) {
                summary.lossReportFormNames.add(report.getReportName());
                summary.lossReportForms.add(new BatchRecordFormLink(report.getReportId(), report.getReportName()));
            } else if (MesProBatchRecordFormSlotType.PROCESS_INSPECTION.getType().equals(formSlotType)) {
                summary.processInspectionFormNames.add(report.getReportName());
                summary.processInspectionForms.add(new BatchRecordFormLink(report.getReportId(), report.getReportName()));
            } else if (MesProBatchRecordFormSlotType.PARAMETER_RECORD.getType().equals(formSlotType)) {
                summary.parameterRecordFormNames.add(report.getReportName());
                summary.parameterRecordForms.add(new BatchRecordFormLink(report.getReportId(), report.getReportName()));
            }
        }
        return result.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, item -> item.getValue().toSummary(),
                        (a, b) -> a, LinkedHashMap::new));
    }

    private Map<Long, MesProRouteDO> buildRouteMap(List<MesProRouteProcessDO> routeProcesses) {
        List<Long> routeIds = routeProcesses.stream()
                .map(MesProRouteProcessDO::getRouteId)
                .filter(ObjUtil::isNotNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(routeIds)) {
            return Collections.emptyMap();
        }
        return routeMapper.selectBatchIds(routeIds).stream()
                .collect(Collectors.toMap(MesProRouteDO::getId, item -> item, (a, b) -> a, LinkedHashMap::new));
    }

    private String resolveFormSlotType(MesProRouteFlowProcessBatchRecordDO batchRecord, MesProBatchRecordReportDO report) {
        String rawFormSlotType = StrUtil.trim(batchRecord.getFormSlotType());
        String formSlotType = StrUtil.isBlank(rawFormSlotType)
                ? MesProBatchRecordFormSlotType.normalize(report.getFormSlotType())
                : MesProBatchRecordFormSlotType.normalize(rawFormSlotType);
        if (formSlotType == null) {
            throw new IllegalStateException("Invalid batch record form slot type: routeProcessId="
                    + batchRecord.getRouteProcessId() + ", reportId=" + batchRecord.getBatchRecordReportId()
                    + ", formSlotType=" + StrUtil.blankToDefault(rawFormSlotType, report.getFormSlotType()));
        }
        return formSlotType;
    }

    private int routeDisplayPriority(MesProRouteDO route) {
        if (route == null) {
            return 1;
        }
        String routeName = StrUtil.trim(route.getName());
        if (StrUtil.startWith(routeName, "E2E-") || StrUtil.startWith(routeName, "ADMIN-")) {
            return 1;
        }
        return 0;
    }

    private Long routeSortKey(Long routeId) {
        return routeId == null ? Long.MAX_VALUE : routeId;
    }

    private Integer reportSortKey(Integer reportSort) {
        return reportSort == null ? Integer.MAX_VALUE : reportSort;
    }

    private Long idSortKey(Long id) {
        return id == null ? Long.MAX_VALUE : id;
    }

    private void appendFillerNames(MutableBatchRecordSummary summary,
                                   List<MesProEdhrProcessFormPermissionRuleDO> rules) {
        if (CollUtil.isEmpty(rules)) {
            return;
        }
        for (MesProEdhrProcessFormPermissionRuleDO rule : rules) {
            List<FillerLink> fillers = resolveCandidateSourceLinks(rule);
            if (CollUtil.isEmpty(fillers)) {
                continue;
            }
            if (RULE_TYPE_PRODUCTION_FILL.equals(rule.getRuleType())) {
                summary.productionFillers.addAll(fillers);
                summary.productionFillerNames.addAll(fillers.stream().map(FillerLink::sourceName).toList());
            } else if (RULE_TYPE_QUALITY_FILL.equals(rule.getRuleType())) {
                summary.qualityFillers.addAll(fillers);
                summary.qualityFillerNames.addAll(fillers.stream().map(FillerLink::sourceName).toList());
            } else if (RULE_TYPE_EQUIPMENT_FILL.equals(rule.getRuleType())) {
                summary.equipmentFillers.addAll(fillers);
                summary.equipmentFillerNames.addAll(fillers.stream().map(FillerLink::sourceName).toList());
            }
        }
    }

    private List<FillerLink> resolveCandidateSourceLinks(MesProEdhrProcessFormPermissionRuleDO rule) {
        List<Long> sourceIds = parseCandidateSourceIds(rule.getCandidateSourceIds());
        if (CollUtil.isEmpty(sourceIds)) {
            return Collections.emptyList();
        }
        String sourceType = rule.getCandidateSourceType();
        if (CANDIDATE_SOURCE_ROLE.equals(sourceType)) {
            Map<Long, RoleRespDTO> roleMap = roleApi.getRoleMap(sourceIds);
            return sourceIds.stream()
                    .map(sourceId -> toRoleFillerLink(rule, sourceId, roleMap.get(sourceId)))
                    .toList();
        }
        if (CANDIDATE_SOURCE_USER.equals(sourceType) || CANDIDATE_SOURCE_USERS.equals(sourceType)) {
            Map<Long, AdminUserRespDTO> userMap = adminUserApi.getUserMap(sourceIds);
            return sourceIds.stream()
                    .map(sourceId -> toUserFillerLink(rule, sourceId, userMap.get(sourceId)))
                    .toList();
        }
        if (CANDIDATE_SOURCE_DEPT.equals(sourceType) || CANDIDATE_SOURCE_DEPT_LEADER.equals(sourceType)) {
            Map<Long, DeptRespDTO> deptMap = deptApi.getDeptMap(sourceIds);
            return sourceIds.stream()
                    .map(sourceId -> toDeptFillerLink(rule, sourceId, deptMap.get(sourceId)))
                    .toList();
        }
        throw new IllegalStateException("Unsupported candidate source type: " + sourceType
                + ", ruleId=" + rule.getId());
    }

    private FillerLink toRoleFillerLink(MesProEdhrProcessFormPermissionRuleDO rule, Long sourceId, RoleRespDTO role) {
        if (role == null || StrUtil.isBlank(role.getName())) {
            throw new IllegalStateException("Missing role source for process form permission rule: ruleId="
                    + rule.getId() + ", sourceId=" + sourceId);
        }
        return new FillerLink(rule.getCandidateSourceType(), sourceId, role.getName());
    }

    private FillerLink toDeptFillerLink(MesProEdhrProcessFormPermissionRuleDO rule, Long sourceId, DeptRespDTO dept) {
        if (dept == null || StrUtil.isBlank(dept.getName())) {
            throw new IllegalStateException("Missing dept source for process form permission rule: ruleId="
                    + rule.getId() + ", sourceId=" + sourceId);
        }
        return new FillerLink(rule.getCandidateSourceType(), sourceId, dept.getName());
    }

    private FillerLink toUserFillerLink(MesProEdhrProcessFormPermissionRuleDO rule, Long sourceId,
                                        AdminUserRespDTO user) {
        if (user == null || StrUtil.isBlank(user.getNickname())) {
            throw new IllegalStateException("Missing user source for process form permission rule: ruleId="
                    + rule.getId() + ", sourceId=" + sourceId);
        }
        return new FillerLink(rule.getCandidateSourceType(), sourceId, user.getNickname());
    }

    private List<Long> parseCandidateSourceIds(String candidateSourceIds) {
        if (StrUtil.isBlank(candidateSourceIds)) {
            return Collections.emptyList();
        }
        return Arrays.stream(candidateSourceIds.split(","))
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .map(Long::valueOf)
                .distinct()
                .toList();
    }

    private Map<Long, List<MesProProcessMachineryRespVO>> buildMachineryRespMap(Collection<Long> processIds) {
        if (CollUtil.isEmpty(processIds)) {
            return Collections.emptyMap();
        }
        Map<Long, Long> identityMap = routeProcessService.getProcessIdentityMap(processIds);
        List<MesDvMachineryProcessDO> processRows =
                machineryProcessMapper.selectListByProcessIds(new ArrayList<>(identityMap.keySet()));
        if (CollUtil.isEmpty(processRows)) {
            return Collections.emptyMap();
        }
        processRows.forEach(row -> {
            Long currentProcessId = identityMap.get(row.getProcessId());
            if (currentProcessId != null) {
                row.setProcessId(currentProcessId);
            }
        });
        Set<Long> machineryIds = processRows.stream()
                .map(MesDvMachineryProcessDO::getMachineryId)
                .filter(ObjUtil::isNotNull)
                .collect(Collectors.toSet());
        Map<Long, MesDvMachineryDO> machineryMap = CollUtil.isEmpty(machineryIds) ? Collections.emptyMap()
                : machineryMapper.selectBatchIds(machineryIds).stream()
                .collect(Collectors.toMap(MesDvMachineryDO::getId, item -> item, (a, b) -> a));
        Map<Long, MesDvRepairDO> activeRepairMap = buildActiveRepairMap(machineryIds);

        Map<Long, List<MesProProcessMachineryRespVO>> result = new LinkedHashMap<>();
        for (MesDvMachineryProcessDO processRow : processRows) {
            Long processId = processRow.getProcessId();
            Long machineryId = processRow.getMachineryId();
            MesDvMachineryDO machinery = machineryMap.get(machineryId);
            if (machinery == null) {
                throw new IllegalStateException("Missing machinery master: processId=" + processId
                        + ", machineryId=" + machineryId);
            }
            MesProProcessMachineryRespVO respVO = buildMachineryRespVO(processRow, machinery,
                    activeRepairMap.get(machineryId));
            result.computeIfAbsent(processId, key -> new ArrayList<>()).add(respVO);
        }
        return result;
    }

    private Map<Long, MesDvRepairDO> buildActiveRepairMap(Collection<Long> machineryIds) {
        if (CollUtil.isEmpty(machineryIds)) {
            return Collections.emptyMap();
        }
        List<MesDvRepairDO> repairs = repairMapper.selectListByMachineryIdsAndStatuses(machineryIds, List.of(
                MesDvRepairStatusEnum.CONFIRMED.getStatus(),
                MesDvRepairStatusEnum.APPROVING.getStatus()));
        Map<Long, MesDvRepairDO> result = new LinkedHashMap<>();
        for (MesDvRepairDO repair : repairs) {
            result.putIfAbsent(repair.getMachineryId(), repair);
        }
        return result;
    }

    private MesProProcessMachineryRespVO buildMachineryRespVO(MesDvMachineryProcessDO processRow,
                                                               MesDvMachineryDO machinery,
                                                               MesDvRepairDO activeRepair) {
        MesProProcessMachineryRespVO respVO = new MesProProcessMachineryRespVO();
        respVO.setMachineryId(machinery.getId());
        respVO.setMachineryCode(machinery.getCode());
        respVO.setMachineryName(machinery.getName());
        respVO.setMachineryStatus(machinery.getStatus());
        respVO.setShiftCapacity(processRow.getTenHalfHourDailyCapacity());
        boolean underRepair = activeRepair != null;
        respVO.setUnderRepair(underRepair);
        respVO.setAvailableShiftCapacity(underRepair ? BigDecimal.ZERO : processRow.getTenHalfHourDailyCapacity());
        respVO.setAvailabilityStatus(underRepair ? AVAILABILITY_REPAIR : AVAILABILITY_NORMAL);
        respVO.setAvailabilityReason(underRepair ? buildRepairReason(activeRepair) : null);
        return respVO;
    }

    private String buildRepairReason(MesDvRepairDO repair) {
        String repairName = StrUtil.blankToDefault(repair.getName(), "维修工单");
        if (StrUtil.isNotBlank(repair.getCode())) {
            return repairName + "（" + repair.getCode() + "）";
        }
        return repairName;
    }

    private BigDecimal sumAvailableShiftCapacity(List<MesProProcessMachineryRespVO> machineryList) {
        return machineryList.stream()
                .map(MesProProcessMachineryRespVO::getAvailableShiftCapacity)
                .filter(ObjUtil::isNotNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private record BatchRecordSummary(String batchRecordFormNames,
                                      List<MesProProcessRespVO.BatchRecordFormLinkRespVO> batchRecordForms,
                                      String lossReportFormNames,
                                      List<MesProProcessRespVO.BatchRecordFormLinkRespVO> lossReportForms,
                                      String processInspectionFormNames,
                                      List<MesProProcessRespVO.BatchRecordFormLinkRespVO> processInspectionForms,
                                      String parameterRecordFormNames,
                                      List<MesProProcessRespVO.BatchRecordFormLinkRespVO> parameterRecordForms,
                                      String productionFillerNames,
                                      List<MesProProcessRespVO.FillerLinkRespVO> productionFillers,
                                      String qualityFillerNames,
                                      List<MesProProcessRespVO.FillerLinkRespVO> qualityFillers,
                                      String equipmentFillerNames,
                                      List<MesProProcessRespVO.FillerLinkRespVO> equipmentFillers) {
    }

    private record BatchRecordFormLink(String reportId, String reportName) {
    }

    private record FillerLink(String sourceType, Long sourceId, String sourceName) {
    }

    private static class MutableBatchRecordSummary {

        private final Set<String> batchRecordFormNames = new LinkedHashSet<>();
        private final Set<BatchRecordFormLink> batchRecordForms = new LinkedHashSet<>();
        private final Set<String> lossReportFormNames = new LinkedHashSet<>();
        private final Set<BatchRecordFormLink> lossReportForms = new LinkedHashSet<>();
        private final Set<String> processInspectionFormNames = new LinkedHashSet<>();
        private final Set<BatchRecordFormLink> processInspectionForms = new LinkedHashSet<>();
        private final Set<String> parameterRecordFormNames = new LinkedHashSet<>();
        private final Set<BatchRecordFormLink> parameterRecordForms = new LinkedHashSet<>();
        private final Set<String> productionFillerNames = new LinkedHashSet<>();
        private final Set<FillerLink> productionFillers = new LinkedHashSet<>();
        private final Set<String> qualityFillerNames = new LinkedHashSet<>();
        private final Set<FillerLink> qualityFillers = new LinkedHashSet<>();
        private final Set<String> equipmentFillerNames = new LinkedHashSet<>();
        private final Set<FillerLink> equipmentFillers = new LinkedHashSet<>();

        private boolean hasBatchRecordForm() {
            return CollUtil.isNotEmpty(batchRecordForms);
        }

        private BatchRecordSummary toSummary() {
            return new BatchRecordSummary(joinNames(batchRecordFormNames), toBatchRecordFormRespVOs(batchRecordForms),
                    joinNames(lossReportFormNames), toBatchRecordFormRespVOs(lossReportForms),
                    joinNames(processInspectionFormNames), toBatchRecordFormRespVOs(processInspectionForms),
                    joinNames(parameterRecordFormNames), toBatchRecordFormRespVOs(parameterRecordForms),
                    joinNames(productionFillerNames), toFillerRespVOs(productionFillers),
                    joinNames(qualityFillerNames), toFillerRespVOs(qualityFillers),
                    joinNames(equipmentFillerNames), toFillerRespVOs(equipmentFillers));
        }

        private static String joinNames(Collection<String> names) {
            return names.stream()
                    .filter(Objects::nonNull)
                    .map(StrUtil::trim)
                    .filter(StrUtil::isNotBlank)
                    .distinct()
                    .collect(Collectors.joining("、"));
        }

        private static List<MesProProcessRespVO.BatchRecordFormLinkRespVO> toBatchRecordFormRespVOs(
                Collection<BatchRecordFormLink> links) {
            return links.stream()
                    .filter(link -> link != null && StrUtil.isNotBlank(link.reportId())
                            && StrUtil.isNotBlank(link.reportName()))
                    .map(link -> {
                        MesProProcessRespVO.BatchRecordFormLinkRespVO respVO =
                                new MesProProcessRespVO.BatchRecordFormLinkRespVO();
                        respVO.setReportId(link.reportId());
                        respVO.setReportName(link.reportName());
                        return respVO;
                    })
                    .toList();
        }

        private static List<MesProProcessRespVO.FillerLinkRespVO> toFillerRespVOs(Collection<FillerLink> links) {
            return links.stream()
                    .filter(link -> link != null && StrUtil.isNotBlank(link.sourceType())
                            && link.sourceId() != null && StrUtil.isNotBlank(link.sourceName()))
                    .map(link -> {
                        MesProProcessRespVO.FillerLinkRespVO respVO = new MesProProcessRespVO.FillerLinkRespVO();
                        respVO.setSourceType(link.sourceType());
                        respVO.setSourceId(link.sourceId());
                        respVO.setSourceName(link.sourceName());
                        return respVO;
                    })
                    .toList();
        }

    }

}
