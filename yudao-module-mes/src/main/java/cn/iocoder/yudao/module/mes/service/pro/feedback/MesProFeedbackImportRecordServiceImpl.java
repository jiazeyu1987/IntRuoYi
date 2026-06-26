package cn.iocoder.yudao.module.mes.service.pro.feedback;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.MesProFeedbackSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportAttributeReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportCandidateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportRecordPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportRecordRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackSurplusAllocationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackSurplusPoolDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProTaskScheduleExtDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackImportRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackSurplusAllocationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackSurplusPoolMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProTaskScheduleExtMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.md.autocode.MesMdAutoCodeRuleCodeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProFeedbackTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.pro.feedback.importer.ThirdPartyFeedbackImportPayload;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.scheduleorder.MesProScheduleOrderService;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportAttributeReqVO.TARGET_TYPE_CURRENT_ORDER;
import static cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportAttributeReqVO.TARGET_TYPE_EXTERNAL_OTHER_ORDER;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_ATTRIBUTED;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_PENDING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.*;

@Service
@Validated
public class MesProFeedbackImportRecordServiceImpl implements MesProFeedbackImportRecordService {

    @Resource
    private MesProFeedbackImportRecordMapper importRecordMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Resource
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesMdItemMapper itemMapper;
    @Resource
    private MesProTaskScheduleExtMapper taskScheduleExtMapper;
    @Resource
    private MesProTaskMapper taskMapper;
    @Resource
    private AdminUserMapper adminUserMapper;
    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesMdAutoCodeRecordService autoCodeRecordService;
    @Resource
    private MesProFeedbackService feedbackService;
    @Resource
    private MesProFeedbackMapper feedbackMapper;
    @Resource
    private MesProScheduleOrderService scheduleOrderService;
    @Resource
    private MesProFeedbackSurplusPoolMapper surplusPoolMapper;
    @Resource
    private MesProFeedbackSurplusAllocationMapper surplusAllocationMapper;

    @Override
    public PageResult<MesProFeedbackImportRecordRespVO> getImportRecordPage(MesProFeedbackImportRecordPageReqVO reqVO) {
        PageResult<MesProFeedbackImportRecordDO> pageResult = importRecordMapper.selectPage(reqVO);
        List<MesProFeedbackImportRecordRespVO> list = pageResult.getList().stream()
                .map(this::toImportRecordResp)
                .toList();
        return new PageResult<>(list, pageResult.getTotal());
    }

    @Override
    public Map<Long, MesProFeedbackImportRecordDO> getImportRecordMapByFeedbackIds(Collection<Long> feedbackIds) {
        if (CollUtil.isEmpty(feedbackIds)) {
            return Map.of();
        }
        return importRecordMapper.selectListByFeedbackIds(feedbackIds).stream()
                .filter(record -> record.getFeedbackId() != null)
                .collect(LinkedHashMap::new,
                        (map, record) -> map.putIfAbsent(record.getFeedbackId(), record),
                        Map::putAll);
    }

    @Override
    public List<MesProFeedbackImportCandidateRespVO> getAttributionCandidates(Long importRecordId) {
        MesProFeedbackImportRecordDO importRecord = validateImportRecordExists(importRecordId);
        ThirdPartyFeedbackImportPayload payload = parsePayload(importRecord);
        MesProProcessDO process = processMapper.selectByCode(payload.getProcessCode());
        if (process == null) {
            return List.of();
        }
        List<MesProProcessDO> importProcessList = processMapper.selectListByCodes(List.of(payload.getProcessCode()));
        if (CollUtil.isEmpty(importProcessList)) {
            importProcessList = List.of(process);
        }
        List<Long> importProcessIds = importProcessList.stream().map(MesProProcessDO::getId).distinct().toList();
        if (CollUtil.isEmpty(importProcessIds)) {
            importProcessIds = List.of(process.getId());
        }
        BigDecimal processSurplusPoolQuantity = surplusPoolMapper.sumAvailableQuantityByProcessId(process.getId());
        List<MesProScheduleOrderProcessDO> processList = scheduleOrderProcessMapper.selectListByProcessIds(importProcessIds);
        if (processList.isEmpty()) {
            List<MesProFeedbackImportCandidateRespVO> candidates = List.of(
                    buildExternalOtherOrderCandidate(importRecord, payload, process, processSurplusPoolQuantity));
            importRecordMapper.updateById(new MesProFeedbackImportRecordDO()
                    .setId(importRecordId)
                    .setCandidateCount(candidates.size()));
            return candidates;
        }
        Map<Long, MesProScheduleOrderDO> scheduleOrderMap = toScheduleOrderMap(processList);
        Map<Long, MesProWorkOrderDO> workOrderMap = toWorkOrderMap(scheduleOrderMap.values());
        Map<Long, MesMdItemDO> itemMap = toItemMap(workOrderMap.values());
        Map<Long, MesProTaskDO> taskByScheduleOrderProcessId = resolveActiveTaskByScheduleOrderProcessId(processList);

        List<MesProFeedbackImportCandidateRespVO> candidates = new ArrayList<>();
        for (MesProScheduleOrderProcessDO processDO : processList) {
            if (!hasRemainingQuantity(processDO)) {
                continue;
            }
            MesProScheduleOrderDO scheduleOrder = scheduleOrderMap.get(processDO.getScheduleOrderId());
            if (!isAttributable(scheduleOrder)) {
                continue;
            }
            MesProWorkOrderDO workOrder = workOrderMap.get(scheduleOrder.getWorkOrderId());
            MesMdItemDO item = workOrder == null ? null : itemMap.get(workOrder.getProductId());
            MesProFeedbackImportCandidateRespVO candidate = new MesProFeedbackImportCandidateRespVO();
            candidate.setScheduleOrderId(scheduleOrder.getId());
            candidate.setScheduleOrderCode(scheduleOrder.getCode());
            candidate.setScheduleOrderProcessId(processDO.getId());
            candidate.setWorkOrderId(scheduleOrder.getWorkOrderId());
            candidate.setWorkOrderCode(scheduleOrder.getErpWorkOrderCode());
            candidate.setProductId(scheduleOrder.getProductId());
            candidate.setItemCode(item == null ? null : item.getCode());
            candidate.setItemName(item == null ? null : item.getName());
            candidate.setSpecification(item == null ? null : item.getSpecification());
            candidate.setProcessId(processDO.getProcessId());
            candidate.setProcessCode(StrUtil.blankToDefault(processDO.getProcessCode(), payload.getProcessCode()));
            candidate.setProcessName(StrUtil.blankToDefault(processDO.getProcessName(), payload.getProcessName()));
            candidate.setPlannedQuantity(processDO.getPlannedQuantity());
            candidate.setReportedQuantity(processDO.getReportedQuantity());
            candidate.setRemainingQuantity(processDO.getRemainingQuantity());
            MesProTaskDO task = taskByScheduleOrderProcessId.get(processDO.getId());
            if (task != null) {
                candidate.setTaskId(task.getId());
                candidate.setTaskCode(task.getCode());
            }
            candidate.setExactWorkOrderMatch(StrUtil.isNotBlank(payload.getWorkOrderCode())
                    && StrUtil.equals(payload.getWorkOrderCode(), scheduleOrder.getErpWorkOrderCode()));
            candidate.setTargetType(TARGET_TYPE_CURRENT_ORDER);
            candidate.setExternalOtherOrder(false);
            candidate.setTargetOrderLabel(scheduleOrder.getCode());
            candidate.setTargetProductLabel(item == null ? null : item.getName());
            candidate.setOverproduceQuantity(calculateOverproduceQuantity(payload.getFeedbackQuantity(), processDO.getRemainingQuantity()));
            candidate.setSurplusPoolQuantity(processSurplusPoolQuantity);
            candidate.setAvailableFeedbackQuantity(payload.getFeedbackQuantity().add(processSurplusPoolQuantity));
            candidates.add(candidate);
        }
        candidates.add(buildExternalOtherOrderCandidate(importRecord, payload, process, processSurplusPoolQuantity));
        candidates.sort(Comparator
                .comparing((MesProFeedbackImportCandidateRespVO candidate) ->
                        !StrUtil.equals(candidate.getTargetType(), TARGET_TYPE_CURRENT_ORDER))
                .thenComparing(candidate -> !Boolean.TRUE.equals(candidate.getExactWorkOrderMatch()))
                .thenComparing(candidate -> StrUtil.nullToDefault(candidate.getScheduleOrderCode(), ""))
                .thenComparing(candidate -> StrUtil.nullToDefault(candidate.getWorkOrderCode(), ""))
                .thenComparing(candidate -> candidate.getScheduleOrderProcessId() == null
                        ? Long.MAX_VALUE : candidate.getScheduleOrderProcessId()));
        importRecordMapper.updateById(new MesProFeedbackImportRecordDO()
                .setId(importRecordId)
                .setCandidateCount(candidates.size()));
        return candidates;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long attributeImportRecord(MesProFeedbackImportAttributeReqVO reqVO) {
        MesProFeedbackImportRecordDO importRecord = validateImportRecordPending(reqVO.getImportRecordId());
        ThirdPartyFeedbackImportPayload payload = parsePayload(importRecord);
        List<MesProFeedbackImportAttributeReqVO.Allocation> allocations = normalizeAttributionAllocations(reqVO);
        BigDecimal availableFeedbackQuantity = resolveAvailableFeedbackQuantity(payload);
        validateAllocationTotal(availableFeedbackQuantity, allocations);
        Long firstFeedbackId = 0L;
        AttributionResult firstCurrentResult = null;
        String finalTargetType = TARGET_TYPE_EXTERNAL_OTHER_ORDER;
        for (MesProFeedbackImportAttributeReqVO.Allocation allocation : allocations) {
            AttributionResult result = attributeImportRecordAllocation(importRecord, payload, allocation);
            if (result.feedbackId() != null && result.feedbackId() > 0 && firstFeedbackId == 0L) {
                firstFeedbackId = result.feedbackId();
            }
            if (StrUtil.equals(result.targetType(), TARGET_TYPE_CURRENT_ORDER) && firstCurrentResult == null) {
                firstCurrentResult = result;
            }
            if (StrUtil.equals(result.targetType(), TARGET_TYPE_CURRENT_ORDER)) {
                finalTargetType = TARGET_TYPE_CURRENT_ORDER;
            }
        }
        consumeSurplusPoolIfNeeded(payload, allocations);
        createResidualSurplusPool(importRecord, payload, availableFeedbackQuantity, allocations);
        MesProFeedbackImportRecordDO.MesProFeedbackImportRecordDOBuilder updateBuilder = MesProFeedbackImportRecordDO.builder()
                .id(importRecord.getId())
                .attributionStatus(ATTRIBUTION_STATUS_ATTRIBUTED)
                .feedbackId(firstFeedbackId)
                .attributionTargetType(finalTargetType)
                .candidateCount(importRecord.getCandidateCount());
        if (allocations.size() == 1 && firstCurrentResult != null) {
            updateBuilder.scheduleOrderId(firstCurrentResult.scheduleOrderId())
                    .scheduleOrderProcessId(firstCurrentResult.scheduleOrderProcessId());
        }
        importRecordMapper.updateById(updateBuilder.build());
        return firstFeedbackId;
    }

    private List<MesProFeedbackImportAttributeReqVO.Allocation> normalizeAttributionAllocations(
            MesProFeedbackImportAttributeReqVO reqVO) {
        if (CollUtil.isNotEmpty(reqVO.getAllocations())) {
            return reqVO.getAllocations();
        }
        return List.of(new MesProFeedbackImportAttributeReqVO.Allocation()
                .setTargetType(reqVO.getTargetType())
                .setScheduleOrderId(reqVO.getScheduleOrderId())
                .setScheduleOrderProcessId(reqVO.getScheduleOrderProcessId())
                .setFeedbackQuantity(reqVO.getFeedbackQuantity()));
    }

    private BigDecimal resolveAvailableFeedbackQuantity(ThirdPartyFeedbackImportPayload payload) {
        BigDecimal importFeedbackQuantity = payload.getFeedbackQuantity() == null ? BigDecimal.ZERO : payload.getFeedbackQuantity();
        MesProProcessDO process = processMapper.selectByCode(payload.getProcessCode());
        if (process == null) {
            return importFeedbackQuantity;
        }
        BigDecimal surplusPoolQuantity = surplusPoolMapper.sumAvailableQuantityByProcessId(process.getId());
        return importFeedbackQuantity.add(surplusPoolQuantity == null ? BigDecimal.ZERO : surplusPoolQuantity);
    }

    private void validateAllocationTotal(BigDecimal availableFeedbackQuantity,
                                         List<MesProFeedbackImportAttributeReqVO.Allocation> allocations) {
        if (CollUtil.isEmpty(allocations)) {
            throw exception(PRO_FEEDBACK_IMPORT_ATTRIBUTION_TARGET_INVALID);
        }
        BigDecimal totalQuantity = allocations.stream()
                .map(MesProFeedbackImportAttributeReqVO.Allocation::getFeedbackQuantity)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalQuantity.compareTo(availableFeedbackQuantity) > 0) {
            throw exception(PRO_FEEDBACK_IMPORT_ATTRIBUTION_TARGET_INVALID);
        }
    }

    private void createResidualSurplusPool(MesProFeedbackImportRecordDO importRecord,
                                           ThirdPartyFeedbackImportPayload payload,
                                           BigDecimal availableFeedbackQuantity,
                                           List<MesProFeedbackImportAttributeReqVO.Allocation> allocations) {
        BigDecimal allocatedQuantity = allocations.stream()
                .map(MesProFeedbackImportAttributeReqVO.Allocation::getFeedbackQuantity)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal importFeedbackQuantity = payload.getFeedbackQuantity() == null ? BigDecimal.ZERO : payload.getFeedbackQuantity();
        BigDecimal residualQuantity = importFeedbackQuantity.subtract(allocatedQuantity).max(BigDecimal.ZERO);
        if (residualQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        MesProProcessDO process = processMapper.selectByCode(payload.getProcessCode());
        if (process == null) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_NOT_EXISTS);
        }
        MesProFeedbackSurplusPoolDO pool = buildBaseSurplusPool(importRecord, payload)
                .sourceType(MesProFeedbackSurplusPoolDO.SOURCE_TYPE_EXTERNAL_OTHER_ORDER)
                .processId(process.getId())
                .totalQuantity(residualQuantity)
                .allocatedQuantity(BigDecimal.ZERO)
                .availableQuantity(residualQuantity)
                .status(MesProFeedbackSurplusPoolDO.STATUS_AVAILABLE)
                .build();
        surplusPoolMapper.insert(pool);
    }

    private void consumeSurplusPoolIfNeeded(ThirdPartyFeedbackImportPayload payload,
                                            List<MesProFeedbackImportAttributeReqVO.Allocation> allocations) {
        BigDecimal importFeedbackQuantity = payload.getFeedbackQuantity() == null ? BigDecimal.ZERO : payload.getFeedbackQuantity();
        BigDecimal allocatedQuantity = allocations.stream()
                .map(MesProFeedbackImportAttributeReqVO.Allocation::getFeedbackQuantity)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal quantityToConsume = allocatedQuantity.subtract(importFeedbackQuantity).max(BigDecimal.ZERO);
        if (quantityToConsume.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        MesProProcessDO process = processMapper.selectByCode(payload.getProcessCode());
        if (process == null) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_NOT_EXISTS);
        }
        List<MesProFeedbackSurplusPoolDO> availablePools = surplusPoolMapper.selectAvailableListByProcessId(process.getId());
        BigDecimal remainingToConsume = quantityToConsume;
        for (MesProFeedbackSurplusPoolDO pool : availablePools) {
            if (remainingToConsume.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal poolAvailable = pool.getAvailableQuantity() == null ? BigDecimal.ZERO : pool.getAvailableQuantity();
            if (poolAvailable.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal consumeQuantity = poolAvailable.min(remainingToConsume);
            BigDecimal nextAvailable = poolAvailable.subtract(consumeQuantity);
            BigDecimal nextAllocated = (pool.getAllocatedQuantity() == null ? BigDecimal.ZERO : pool.getAllocatedQuantity())
                    .add(consumeQuantity);
            pool.setAvailableQuantity(nextAvailable);
            pool.setAllocatedQuantity(nextAllocated);
            pool.setStatus(nextAvailable.compareTo(BigDecimal.ZERO) > 0
                    ? MesProFeedbackSurplusPoolDO.STATUS_AVAILABLE
                    : MesProFeedbackSurplusPoolDO.STATUS_ALLOCATED);
            surplusPoolMapper.updateById(pool);
            remainingToConsume = remainingToConsume.subtract(consumeQuantity);
        }
        if (remainingToConsume.compareTo(BigDecimal.ZERO) > 0) {
            throw exception(PRO_FEEDBACK_IMPORT_ATTRIBUTION_TARGET_INVALID);
        }
    }

    private AttributionResult attributeImportRecordAllocation(MesProFeedbackImportRecordDO importRecord,
                                                             ThirdPartyFeedbackImportPayload payload,
                                                             MesProFeedbackImportAttributeReqVO.Allocation allocation) {
        BigDecimal feedbackQuantity = allocation.getFeedbackQuantity();
        if (feedbackQuantity == null || feedbackQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PRO_FEEDBACK_QUANTITY_MUST_POSITIVE);
        }
        String targetType = StrUtil.blankToDefault(allocation.getTargetType(), TARGET_TYPE_CURRENT_ORDER);
        if (StrUtil.equals(targetType, TARGET_TYPE_EXTERNAL_OTHER_ORDER)) {
            return attributeExternalOtherOrder(importRecord, payload, feedbackQuantity);
        }
        if (!StrUtil.equals(targetType, TARGET_TYPE_CURRENT_ORDER)) {
            throw exception(PRO_FEEDBACK_IMPORT_ATTRIBUTION_TARGET_INVALID);
        }
        if (allocation.getScheduleOrderId() == null || allocation.getScheduleOrderProcessId() == null) {
            throw exception(PRO_FEEDBACK_IMPORT_ATTRIBUTION_TARGET_INVALID);
        }
        MesProScheduleOrderDO scheduleOrder = scheduleOrderMapper.selectById(allocation.getScheduleOrderId());
        if (scheduleOrder == null) {
            throw exception(PRO_SCHEDULE_ORDER_NOT_EXISTS);
        }
        if (!isAttributable(scheduleOrder)) {
            throw exception(PRO_SCHEDULE_ORDER_NOT_EXISTS);
        }
        MesProScheduleOrderProcessDO scheduleOrderProcess = scheduleOrderProcessMapper.selectById(allocation.getScheduleOrderProcessId());
        if (scheduleOrderProcess == null || ObjUtil.notEqual(scheduleOrderProcess.getScheduleOrderId(), scheduleOrder.getId())) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_NOT_EXISTS);
        }
        BigDecimal remainingQuantity = scheduleOrderProcess.getRemainingQuantity();
        if (remainingQuantity == null || remainingQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_REMAINING_NOT_ENOUGH);
        }
        MesMdItemDO selectedItem = validateSelectedProcess(payload, scheduleOrder, scheduleOrderProcess);
        MesProTaskDO task = resolveTargetTask(scheduleOrderProcess.getId());
        if (task == null) {
            throw exception(PRO_FEEDBACK_IMPORT_TARGET_TASK_NOT_EXISTS);
        }
        Long feedbackUserId = resolveFeedbackUserId(importRecord, payload);
        Long approveUserId = resolveApproveUserId(importRecord, payload);
        boolean checkFlag = resolveCheckFlag(task.getRouteId(), task.getProcessId());

        String feedbackCode = autoCodeRecordService.generateAutoCode(MesMdAutoCodeRuleCodeEnum.PRO_FEEDBACK_CODE.getCode());
        MesProFeedbackSaveReqVO req = new MesProFeedbackSaveReqVO();
        req.setCode(feedbackCode);
        req.setType(MesProFeedbackTypeEnum.SELF.getType());
        req.setWorkstationId(task.getWorkstationId());
        req.setRouteId(task.getRouteId());
        req.setProcessId(task.getProcessId());
        req.setWorkOrderId(task.getWorkOrderId());
        req.setTaskId(task.getId());
        req.setItemId(task.getItemId());
        req.setScheduledQuantity(task.getQuantity());
        req.setFeedbackQuantity(feedbackQuantity);
        req.setFeedbackUserId(feedbackUserId);
        req.setFeedbackTime(payload.getFeedbackTime());
        req.setApproveUserId(approveUserId);
        req.setRemark(importRecord.getRemark());
        if (checkFlag) {
            req.setQualifiedQuantity(BigDecimal.ZERO);
            req.setUnqualifiedQuantity(BigDecimal.ZERO);
            req.setUncheckQuantity(feedbackQuantity);
        } else {
            req.setQualifiedQuantity(feedbackQuantity);
            req.setUnqualifiedQuantity(BigDecimal.ZERO);
            req.setUncheckQuantity(BigDecimal.ZERO);
        }
        req.setLaborScrapQuantity(BigDecimal.ZERO);
        req.setMaterialScrapQuantity(BigDecimal.ZERO);
        req.setOtherScrapQuantity(BigDecimal.ZERO);

        Long feedbackId = feedbackService.createFeedback(req);
        feedbackMapper.updateById(MesProFeedbackDO.builder()
                .id(feedbackId)
                .scheduleOrderId(scheduleOrder.getId())
                .scheduleOrderProcessId(scheduleOrderProcess.getId())
                .build());
        feedbackService.submitFeedback(feedbackId);
        scheduleOrderService.syncFeedbackProgress(scheduleOrder.getId());
        createCurrentOrderOverproduceSurplusPool(importRecord, payload, scheduleOrder, scheduleOrderProcess,
                selectedItem, feedbackId, feedbackQuantity, remainingQuantity);
        return new AttributionResult(feedbackId, scheduleOrder.getId(), scheduleOrderProcess.getId(), TARGET_TYPE_CURRENT_ORDER);
    }

    private record AttributionResult(Long feedbackId, Long scheduleOrderId, Long scheduleOrderProcessId, String targetType) {
    }

    private void createCurrentOrderOverproduceSurplusPool(MesProFeedbackImportRecordDO importRecord,
                                                          ThirdPartyFeedbackImportPayload payload,
                                                          MesProScheduleOrderDO scheduleOrder,
                                                          MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                          MesMdItemDO selectedItem,
                                                          Long feedbackId,
                                                          BigDecimal feedbackQuantity,
                                                          BigDecimal remainingQuantity) {
        BigDecimal overproduceQuantity = calculateOverproduceQuantity(feedbackQuantity, remainingQuantity);
        if (overproduceQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        MesProFeedbackSurplusPoolDO pool = buildBaseSurplusPool(importRecord, payload)
                .sourceType(MesProFeedbackSurplusPoolDO.SOURCE_TYPE_CURRENT_ORDER_OVERPRODUCE)
                .sourceFeedbackId(feedbackId)
                .sourceScheduleOrderId(scheduleOrder.getId())
                .sourceScheduleOrderProcessId(scheduleOrderProcess.getId())
                .processId(scheduleOrderProcess.getProcessId())
                .processCode(StrUtil.blankToDefault(scheduleOrderProcess.getProcessCode(), payload.getProcessCode()))
                .processName(StrUtil.blankToDefault(scheduleOrderProcess.getProcessName(), payload.getProcessName()))
                .productId(scheduleOrder.getProductId())
                .itemCode(selectedItem == null ? payload.getItemCode() : selectedItem.getCode())
                .itemName(selectedItem == null ? payload.getItemName() : selectedItem.getName())
                .specification(selectedItem == null ? payload.getSpecification() : selectedItem.getSpecification())
                .totalQuantity(overproduceQuantity)
                .allocatedQuantity(BigDecimal.ZERO)
                .availableQuantity(overproduceQuantity)
                .status(MesProFeedbackSurplusPoolDO.STATUS_AVAILABLE)
                .build();
        surplusPoolMapper.insert(pool);
    }

    private AttributionResult attributeExternalOtherOrder(MesProFeedbackImportRecordDO importRecord,
                                                          ThirdPartyFeedbackImportPayload payload,
                                                          BigDecimal feedbackQuantity) {
        MesProProcessDO process = processMapper.selectByCode(payload.getProcessCode());
        if (process == null) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_NOT_EXISTS);
        }
        MesProFeedbackSurplusPoolDO pool = buildBaseSurplusPool(importRecord, payload)
                .sourceType(MesProFeedbackSurplusPoolDO.SOURCE_TYPE_EXTERNAL_OTHER_ORDER)
                .processId(process.getId())
                .totalQuantity(feedbackQuantity)
                .allocatedQuantity(feedbackQuantity)
                .availableQuantity(BigDecimal.ZERO)
                .status(MesProFeedbackSurplusPoolDO.STATUS_ALLOCATED)
                .build();
        surplusPoolMapper.insert(pool);
        surplusAllocationMapper.insert(MesProFeedbackSurplusAllocationDO.builder()
                .poolId(pool.getId())
                .importRecordId(importRecord.getId())
                .targetType(MesProFeedbackSurplusAllocationDO.TARGET_TYPE_EXTERNAL_OTHER_ORDER)
                .targetOrderLabel("其他订单")
                .targetProductLabel("其他产品")
                .allocatedQuantity(feedbackQuantity)
                .remark(importRecord.getRemark())
                .build());
        return new AttributionResult(0L, null, null, TARGET_TYPE_EXTERNAL_OTHER_ORDER);
    }

    private MesProFeedbackSurplusPoolDO.MesProFeedbackSurplusPoolDOBuilder buildBaseSurplusPool(
            MesProFeedbackImportRecordDO importRecord,
            ThirdPartyFeedbackImportPayload payload) {
        return MesProFeedbackSurplusPoolDO.builder()
                .sourceImportRecordId(importRecord.getId())
                .sourceWorkOrderCode(StrUtil.blankToDefault(payload.getWorkOrderCode(), importRecord.getWorkOrderCode()))
                .sourceTaskCode(StrUtil.blankToDefault(payload.getTaskCode(), importRecord.getTaskCode()))
                .processCode(StrUtil.blankToDefault(payload.getProcessCode(), importRecord.getProcessCode()))
                .processName(payload.getProcessName())
                .itemCode(StrUtil.blankToDefault(payload.getItemCode(), importRecord.getItemCode()))
                .itemName(payload.getItemName())
                .specification(payload.getSpecification())
                .remark(importRecord.getRemark());
    }

    private MesProFeedbackImportRecordDO validateImportRecordExists(Long id) {
        MesProFeedbackImportRecordDO importRecord = importRecordMapper.selectById(id);
        if (importRecord == null) {
            throw exception(PRO_FEEDBACK_IMPORT_RECORD_NOT_EXISTS);
        }
        return importRecord;
    }

    private MesProFeedbackImportRecordDO validateImportRecordPending(Long id) {
        MesProFeedbackImportRecordDO importRecord = validateImportRecordExists(id);
        if (!StrUtil.equals(importRecord.getAttributionStatus(), ATTRIBUTION_STATUS_PENDING)) {
            throw exception(PRO_FEEDBACK_IMPORT_RECORD_NOT_PENDING);
        }
        return importRecord;
    }

    private ThirdPartyFeedbackImportPayload parsePayload(MesProFeedbackImportRecordDO importRecord) {
        ThirdPartyFeedbackImportPayload payload = JsonUtils.parseObject(importRecord.getSourcePayloadJson(), ThirdPartyFeedbackImportPayload.class);
        if (payload == null) {
            throw exception(PRO_FEEDBACK_IMPORT_RECORD_NOT_EXISTS);
        }
        return payload;
    }

    private Map<Long, MesProScheduleOrderDO> toScheduleOrderMap(List<MesProScheduleOrderProcessDO> processList) {
        List<Long> scheduleOrderIds = processList.stream().map(MesProScheduleOrderProcessDO::getScheduleOrderId).distinct().toList();
        return scheduleOrderMapper.selectListByIds(scheduleOrderIds).stream()
                .collect(LinkedHashMap::new, (map, item) -> map.put(item.getId(), item), Map::putAll);
    }

    private Map<Long, MesProWorkOrderDO> toWorkOrderMap(Collection<MesProScheduleOrderDO> scheduleOrders) {
        List<Long> workOrderIds = scheduleOrders.stream().map(MesProScheduleOrderDO::getWorkOrderId).distinct().toList();
        return workOrderMapper.selectListByIds(workOrderIds).stream()
                .collect(LinkedHashMap::new, (map, item) -> map.put(item.getId(), item), Map::putAll);
    }

    private Map<Long, MesMdItemDO> toItemMap(Collection<MesProWorkOrderDO> workOrders) {
        List<Long> itemIds = workOrders.stream().map(MesProWorkOrderDO::getProductId).distinct().toList();
        return itemMapper.selectListByIds(itemIds).stream()
                .collect(LinkedHashMap::new, (map, item) -> map.put(item.getId(), item), Map::putAll);
    }

    private Map<Long, MesProTaskDO> resolveActiveTaskByScheduleOrderProcessId(List<MesProScheduleOrderProcessDO> processList) {
        List<Long> processIds = processList.stream().map(MesProScheduleOrderProcessDO::getId).toList();
        List<MesProTaskScheduleExtDO> extList = taskScheduleExtMapper.selectListByScheduleOrderProcessIds(processIds);
        Map<Long, MesProTaskDO> taskMap = taskMapper.selectListByIds(extList.stream().map(MesProTaskScheduleExtDO::getTaskId).toList()).stream()
                .collect(LinkedHashMap::new, (map, item) -> map.put(item.getId(), item), Map::putAll);
        Map<Long, MesProTaskDO> result = new LinkedHashMap<>();
        for (MesProTaskScheduleExtDO ext : extList) {
            MesProTaskDO task = taskMap.get(ext.getTaskId());
            if (task == null) {
                continue;
            }
            result.putIfAbsent(ext.getScheduleOrderProcessId(), task);
        }
        return result;
    }

    private boolean matchesPayloadItem(ThirdPartyFeedbackImportPayload payload, MesMdItemDO item) {
        if (item == null) {
            return false;
        }
        if (StrUtil.isNotBlank(payload.getItemCode()) && !StrUtil.equals(payload.getItemCode(), item.getCode())) {
            return false;
        }
        return StrUtil.isBlank(payload.getSpecification()) || StrUtil.equals(payload.getSpecification(), item.getSpecification());
    }

    private boolean hasRemainingQuantity(MesProScheduleOrderProcessDO processDO) {
        return processDO != null
                && processDO.getRemainingQuantity() != null
                && processDO.getRemainingQuantity().compareTo(BigDecimal.ZERO) > 0;
    }

    private MesProFeedbackImportCandidateRespVO buildExternalOtherOrderCandidate(MesProFeedbackImportRecordDO importRecord,
                                                                                ThirdPartyFeedbackImportPayload payload,
                                                                                MesProProcessDO process,
                                                                                BigDecimal processSurplusPoolQuantity) {
        MesProFeedbackImportCandidateRespVO candidate = new MesProFeedbackImportCandidateRespVO();
        candidate.setTargetType(TARGET_TYPE_EXTERNAL_OTHER_ORDER);
        candidate.setExternalOtherOrder(true);
        candidate.setScheduleOrderCode("其他订单");
        candidate.setScheduleOrderProcessId(-importRecord.getId());
        candidate.setWorkOrderCode("其他订单");
        candidate.setItemCode(payload.getItemCode());
        candidate.setItemName("其他产品");
        candidate.setSpecification(payload.getSpecification());
        candidate.setProcessId(process.getId());
        candidate.setProcessCode(process.getCode());
        candidate.setProcessName(StrUtil.blankToDefault(process.getName(), payload.getProcessName()));
        candidate.setReportedQuantity(BigDecimal.ZERO);
        candidate.setRemainingQuantity(BigDecimal.ZERO);
        candidate.setExactWorkOrderMatch(false);
        candidate.setTargetOrderLabel("其他订单");
        candidate.setTargetProductLabel("其他产品");
        candidate.setOverproduceQuantity(payload.getFeedbackQuantity());
        candidate.setSurplusPoolQuantity(processSurplusPoolQuantity);
        candidate.setAvailableFeedbackQuantity((payload.getFeedbackQuantity() == null ? BigDecimal.ZERO : payload.getFeedbackQuantity())
                .add(processSurplusPoolQuantity == null ? BigDecimal.ZERO : processSurplusPoolQuantity));
        return candidate;
    }

    private BigDecimal calculateOverproduceQuantity(BigDecimal feedbackQuantity, BigDecimal remainingQuantity) {
        if (feedbackQuantity == null || feedbackQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal remaining = remainingQuantity == null ? BigDecimal.ZERO : remainingQuantity;
        return feedbackQuantity.subtract(remaining).max(BigDecimal.ZERO);
    }

    private MesMdItemDO validateSelectedProcess(ThirdPartyFeedbackImportPayload payload,
                                                MesProScheduleOrderDO scheduleOrder,
                                                MesProScheduleOrderProcessDO scheduleOrderProcess) {
        List<MesProProcessDO> importProcessList = processMapper.selectListByCodes(List.of(payload.getProcessCode()));
        if (CollUtil.isEmpty(importProcessList)) {
            MesProProcessDO importProcess = processMapper.selectByCode(payload.getProcessCode());
            importProcessList = importProcess == null ? List.of() : List.of(importProcess);
        }
        boolean processMatched = importProcessList.stream()
                .anyMatch(process -> ObjUtil.equal(process.getId(), scheduleOrderProcess.getProcessId()));
        if (!processMatched && !StrUtil.equals(payload.getProcessCode(), scheduleOrderProcess.getProcessCode())) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_MISMATCH);
        }
        if (scheduleOrder.getProductId() == null) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_ITEM_MISMATCH);
        }
        return itemMapper.selectById(scheduleOrder.getProductId());
    }

    private boolean isAttributable(MesProScheduleOrderDO scheduleOrder) {
        if (scheduleOrder == null) {
            return false;
        }
        Integer status = scheduleOrder.getStatus();
        return !ObjUtil.equal(status, MesProScheduleOrderStatusEnum.CANCELED.getStatus())
                && !ObjUtil.equal(status, MesProScheduleOrderStatusEnum.FINISHED.getStatus());
    }

    private MesProTaskDO resolveTargetTask(Long scheduleOrderProcessId) {
        List<MesProTaskScheduleExtDO> extList = taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(scheduleOrderProcessId));
        if (CollUtil.isEmpty(extList)) {
            return null;
        }
        List<MesProTaskDO> tasks = taskMapper.selectListByIds(extList.stream().map(MesProTaskScheduleExtDO::getTaskId).toList());
        return tasks.isEmpty() ? null : tasks.get(0);
    }

    private Long resolveFeedbackUserId(MesProFeedbackImportRecordDO importRecord, ThirdPartyFeedbackImportPayload payload) {
        AdminUserDO user = adminUserMapper.selectByUsername(payload.getFeedbackUserCode());
        if (user == null) {
            throw exception(PRO_FEEDBACK_IMPORT_FEEDBACK_USER_NOT_EXISTS, payload.getSheetName(), payload.getRowNo(), payload.getFeedbackUserCode());
        }
        return user.getId();
    }

    private Long resolveApproveUserId(MesProFeedbackImportRecordDO importRecord, ThirdPartyFeedbackImportPayload payload) {
        AdminUserDO approverByUsername = adminUserMapper.selectByUsername(payload.getApproverName());
        if (approverByUsername != null) {
            return approverByUsername.getId();
        }
        List<AdminUserDO> approvers = adminUserMapper.selectListByNicknamesExact(List.of(payload.getApproverName()));
        if (approvers == null || approvers.isEmpty()) {
            throw exception(PRO_FEEDBACK_IMPORT_APPROVER_NOT_EXISTS, payload.getSheetName(), payload.getRowNo(), payload.getApproverName());
        }
        if (approvers.size() > 1) {
            throw exception(PRO_FEEDBACK_IMPORT_APPROVER_NOT_UNIQUE, payload.getSheetName(), payload.getRowNo(), payload.getApproverName());
        }
        return approvers.get(0).getId();
    }

    private boolean resolveCheckFlag(Long routeId, Long processId) {
        MesProRouteProcessDO routeProcess = routeProcessService.getRouteProcessByRouteIdAndProcessId(routeId, processId);
        return routeProcess != null && Boolean.TRUE.equals(routeProcess.getCheckFlag());
    }

    private MesProFeedbackImportRecordRespVO toImportRecordResp(MesProFeedbackImportRecordDO importRecord) {
        MesProFeedbackImportRecordRespVO respVO = BeanUtils.toBean(importRecord, MesProFeedbackImportRecordRespVO.class);
        if (respVO.getFeedbackId() != null && respVO.getFeedbackId() <= 0) {
            respVO.setFeedbackId(null);
        }
        if (StrUtil.equals(respVO.getAttributionStatus(), ATTRIBUTION_STATUS_ATTRIBUTED)) {
            respVO.setAttributionTime(importRecord.getUpdateTime());
        }
        ThirdPartyFeedbackImportPayload payload = parsePayload(importRecord);
        respVO.setWorkOrderCode(payload.getWorkOrderCode());
        respVO.setTaskCode(payload.getTaskCode());
        respVO.setItemCode(payload.getItemCode());
        respVO.setItemName(payload.getItemName());
        respVO.setSpecification(payload.getSpecification());
        respVO.setProcessCode(payload.getProcessCode());
        respVO.setProcessName(payload.getProcessName());
        respVO.setFeedbackQuantity(payload.getFeedbackQuantity());
        respVO.setFeedbackTime(payload.getFeedbackTime());
        respVO.setFeedbackUserCode(payload.getFeedbackUserCode());
        respVO.setFeedbackUserName(payload.getFeedbackUserName());
        respVO.setApproverName(payload.getApproverName());
        MesProProcessDO process = processMapper.selectByCode(payload.getProcessCode());
        respVO.setSurplusPoolQuantity(process == null ? BigDecimal.ZERO : surplusPoolMapper.sumAvailableQuantityByProcessId(process.getId()));
        return respVO;
    }
}
