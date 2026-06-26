package cn.iocoder.yudao.module.mes.service.pro.feedback;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.MesProFeedbackSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportAttributeReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportBatchSummaryRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportCandidateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportConfirmBatchReqVO;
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
import cn.iocoder.yudao.module.mes.enums.pro.MesProFeedbackStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProFeedbackTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProTaskStatusEnum;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportAttributeReqVO.TARGET_TYPE_CURRENT_ORDER;
import static cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportAttributeReqVO.TARGET_TYPE_EXTERNAL_OTHER_ORDER;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_ATTRIBUTED;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_PENDING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.*;

@Service
@Validated
public class MesProFeedbackImportRecordServiceImpl implements MesProFeedbackImportRecordService {

    private static final String MODIFY_BLOCK_LINK_INCOMPLETE = "LINK_INCOMPLETE";
    private static final String MODIFY_BLOCK_FEEDBACK_NOT_PREPARE = "FEEDBACK_NOT_PREPARE";
    private static final String MODIFY_BLOCK_POOL_CONSUMED = "POOL_CONSUMED";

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
        Map<Long, LinkedFeedbackSnapshot> snapshotMap = buildLinkedFeedbackSnapshotMap(pageResult.getList());
        List<MesProFeedbackImportRecordRespVO> list = pageResult.getList().stream()
                .map(record -> toImportRecordResp(record, snapshotMap.get(record.getId())))
                .toList();
        return new PageResult<>(list, pageResult.getTotal());
    }

    @Override
    public MesProFeedbackImportBatchSummaryRespVO getImportRecordBatchSummary(Collection<Long> importRecordIds) {
        return buildBatchSummary(importRecordMapper.selectListByIds(importRecordIds),
                buildLinkedFeedbackSnapshotMap(importRecordMapper.selectListByIds(importRecordIds)));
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
    public Map<Long, MesProFeedbackImportRecordDO> getImportRecordMapByFeedbacks(Collection<MesProFeedbackDO> feedbacks) {
        if (CollUtil.isEmpty(feedbacks)) {
            return Map.of();
        }
        Map<Long, MesProFeedbackImportRecordDO> result = new LinkedHashMap<>();
        List<MesProFeedbackDO> linkedBySourceImportRecord = feedbacks.stream()
                .filter(feedback -> feedback.getId() != null && feedback.getSourceImportRecordId() != null)
                .toList();
        if (CollUtil.isNotEmpty(linkedBySourceImportRecord)) {
            Map<Long, MesProFeedbackImportRecordDO> importRecordById = importRecordMapper.selectListByIds(
                            linkedBySourceImportRecord.stream()
                                    .map(MesProFeedbackDO::getSourceImportRecordId)
                                    .distinct()
                                    .toList())
                    .stream()
                    .collect(LinkedHashMap::new, (map, record) -> map.put(record.getId(), record), Map::putAll);
            linkedBySourceImportRecord.forEach(feedback -> {
                MesProFeedbackImportRecordDO importRecord = importRecordById.get(feedback.getSourceImportRecordId());
                if (importRecord != null) {
                    result.putIfAbsent(feedback.getId(), importRecord);
                }
            });
        }
        List<Long> unresolvedFeedbackIds = feedbacks.stream()
                .map(MesProFeedbackDO::getId)
                .filter(Objects::nonNull)
                .filter(feedbackId -> !result.containsKey(feedbackId))
                .toList();
        if (CollUtil.isNotEmpty(unresolvedFeedbackIds)) {
            getImportRecordMapByFeedbackIds(unresolvedFeedbackIds).forEach(result::putIfAbsent);
        }
        return result;
    }

    @Override
    public List<MesProFeedbackImportCandidateRespVO> getAttributionCandidates(Long importRecordId) {
        MesProFeedbackImportRecordDO importRecord = validateImportRecordExists(importRecordId);
        ThirdPartyFeedbackImportPayload payload = parsePayload(importRecord);
        MesProProcessDO process = processMapper.selectByCode(payload.getProcessCode());
        if (process == null) {
            return List.of();
        }
        ModifyEligibility modifyEligibility = null;
        Map<Long, BigDecimal> selectedQuantityByProcessId = new LinkedHashMap<>();
        BigDecimal externalOtherSelectedQuantity = BigDecimal.ZERO;
        List<MesProProcessDO> importProcessList = processMapper.selectListByCodes(List.of(payload.getProcessCode()));
        if (CollUtil.isEmpty(importProcessList)) {
            importProcessList = List.of(process);
        }
        List<Long> importProcessIds = importProcessList.stream().map(MesProProcessDO::getId).distinct().toList();
        if (CollUtil.isEmpty(importProcessIds)) {
            importProcessIds = List.of(process.getId());
        }
        BigDecimal processSurplusPoolQuantity = surplusPoolMapper.sumAvailableQuantityByProcessId(process.getId());
        if (StrUtil.equals(importRecord.getAttributionStatus(), ATTRIBUTION_STATUS_ATTRIBUTED)) {
            modifyEligibility = evaluateModifyEligibility(importRecord);
            if (!modifyEligibility.canModify()) {
                throwModifyBlockedException(modifyEligibility);
            }
            selectedQuantityByProcessId = toSelectedQuantityByProcessId(modifyEligibility.linkedFeedbacks());
            externalOtherSelectedQuantity = sumAllocatedQuantity(filterAllocationsByTargetType(
                    modifyEligibility.importRecordAllocations(), MesProFeedbackSurplusAllocationDO.TARGET_TYPE_EXTERNAL_OTHER_ORDER));
            processSurplusPoolQuantity = processSurplusPoolQuantity
                    .subtract(modifyEligibility.ownedAvailablePoolQuantity())
                    .add(modifyEligibility.restorableConsumedQuantity())
                    .max(BigDecimal.ZERO);
        }
        List<MesProScheduleOrderProcessDO> processList = scheduleOrderProcessMapper.selectListByProcessIds(importProcessIds);
        if (processList.isEmpty()) {
            List<MesProFeedbackImportCandidateRespVO> candidates = List.of(
                    buildExternalOtherOrderCandidate(importRecord, payload, process, processSurplusPoolQuantity));
            if (modifyEligibility != null) {
                candidates.get(0).setSelectedQuantity(externalOtherSelectedQuantity);
            }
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
            MesProTaskDO task = taskByScheduleOrderProcessId.get(processDO.getId());
            if (task == null) {
                continue;
            }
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
            candidate.setTaskId(task.getId());
            candidate.setTaskCode(task.getCode());
            candidate.setExactWorkOrderMatch(StrUtil.isNotBlank(payload.getWorkOrderCode())
                    && StrUtil.equals(payload.getWorkOrderCode(), scheduleOrder.getErpWorkOrderCode()));
            candidate.setTargetType(TARGET_TYPE_CURRENT_ORDER);
            candidate.setExternalOtherOrder(false);
            candidate.setTargetOrderLabel(scheduleOrder.getCode());
            candidate.setTargetProductLabel(item == null ? null : item.getName());
            candidate.setOverproduceQuantity(calculateOverproduceQuantity(payload.getFeedbackQuantity(), processDO.getRemainingQuantity()));
            candidate.setSurplusPoolQuantity(processSurplusPoolQuantity);
            candidate.setAvailableFeedbackQuantity(payload.getFeedbackQuantity().add(processSurplusPoolQuantity));
            candidate.setSelectedQuantity(selectedQuantityByProcessId.get(processDO.getId()));
            candidates.add(candidate);
        }
        MesProFeedbackImportCandidateRespVO externalOtherOrderCandidate =
                buildExternalOtherOrderCandidate(importRecord, payload, process, processSurplusPoolQuantity);
        externalOtherOrderCandidate.setSelectedQuantity(externalOtherSelectedQuantity);
        candidates.add(externalOtherOrderCandidate);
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
        return applyAttribution(importRecord, parsePayload(importRecord), normalizeAttributionAllocations(reqVO));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long reattributeImportRecord(MesProFeedbackImportAttributeReqVO reqVO) {
        MesProFeedbackImportRecordDO importRecord = validateImportRecordExists(reqVO.getImportRecordId());
        if (StrUtil.equals(importRecord.getAttributionStatus(), ATTRIBUTION_STATUS_PENDING)) {
            throw exception(PRO_FEEDBACK_IMPORT_REATTRIBUTION_NOT_ALLOWED);
        }
        ModifyEligibility modifyEligibility = evaluateModifyEligibility(importRecord);
        if (!modifyEligibility.canModify()) {
            throwModifyBlockedException(modifyEligibility);
        }
        rollbackExistingAttribution(importRecord, modifyEligibility);
        return applyAttribution(importRecord, parsePayload(importRecord), normalizeAttributionAllocations(reqVO));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmImportRecordBatch(MesProFeedbackImportConfirmBatchReqVO reqVO) {
        List<MesProFeedbackImportRecordDO> importRecords = importRecordMapper.selectListByIds(reqVO.getImportRecordIds());
        if (CollUtil.isEmpty(importRecords)) {
            throw exception(PRO_FEEDBACK_IMPORT_RECORD_NOT_EXISTS);
        }
        Map<Long, MesProFeedbackImportRecordDO> importRecordMap = importRecords.stream()
                .collect(Collectors.toMap(MesProFeedbackImportRecordDO::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
        Map<Long, LinkedFeedbackSnapshot> snapshotMap = buildLinkedFeedbackSnapshotMap(importRecords);
        Map<Long, MesProFeedbackImportConfirmBatchReqVO.Row> rowMap = reqVO.getRows() == null ? Map.of() : reqVO.getRows().stream()
                .collect(Collectors.toMap(MesProFeedbackImportConfirmBatchReqVO.Row::getImportRecordId,
                        item -> item, (left, right) -> right, LinkedHashMap::new));

        List<String> pendingRows = new ArrayList<>();
        List<String> requiredFieldMissingRows = new ArrayList<>();
        List<String> linkIncompleteRows = new ArrayList<>();
        List<String> feedbackNotPrepareRows = new ArrayList<>();
        List<BatchConfirmSubmission> submissions = new ArrayList<>();

        for (MesProFeedbackImportRecordDO importRecord : importRecords) {
            LinkedFeedbackSnapshot snapshot = snapshotMap.get(importRecord.getId());
            if (StrUtil.equals(importRecord.getAttributionStatus(), ATTRIBUTION_STATUS_PENDING)) {
                pendingRows.add(describeImportRecord(importRecord));
                continue;
            }
            if (isExternalOtherOrderRecord(importRecord, snapshot)) {
                continue;
            }
            if (snapshot == null || CollUtil.isEmpty(snapshot.linkedFeedbacks())) {
                linkIncompleteRows.add(describeImportRecord(importRecord));
                continue;
            }
            if (!snapshot.allPrepare()) {
                feedbackNotPrepareRows.add(describeImportRecord(importRecord));
                continue;
            }
            MesProFeedbackImportConfirmBatchReqVO.Row row = rowMap.get(importRecord.getId());
            if (row == null
                    || row.getFeedbackUserId() == null
                    || row.getFeedbackTime() == null
                    || row.getApproveUserId() == null) {
                requiredFieldMissingRows.add(describeImportRecord(importRecord));
                continue;
            }
            submissions.add(new BatchConfirmSubmission(importRecord, snapshot.linkedFeedbacks(), row));
        }

        if (CollUtil.isNotEmpty(pendingRows)) {
            throw exception(PRO_FEEDBACK_IMPORT_CONFIRM_BATCH_PENDING_EXISTS, String.join("、", pendingRows));
        }
        if (CollUtil.isNotEmpty(linkIncompleteRows)) {
            throw exception(PRO_FEEDBACK_IMPORT_CONFIRM_BATCH_LINK_INCOMPLETE, String.join("、", linkIncompleteRows));
        }
        if (CollUtil.isNotEmpty(feedbackNotPrepareRows)) {
            throw exception(PRO_FEEDBACK_IMPORT_CONFIRM_BATCH_FEEDBACK_NOT_PREPARE, String.join("、", feedbackNotPrepareRows));
        }
        if (CollUtil.isNotEmpty(requiredFieldMissingRows)) {
            throw exception(PRO_FEEDBACK_IMPORT_CONFIRM_BATCH_REQUIRED_FIELD_MISSING, String.join("、", requiredFieldMissingRows));
        }

        for (BatchConfirmSubmission submission : submissions) {
            for (MesProFeedbackDO linkedFeedback : submission.linkedFeedbacks()) {
                feedbackMapper.updateById(MesProFeedbackDO.builder()
                        .id(linkedFeedback.getId())
                        .feedbackUserId(submission.row().getFeedbackUserId())
                        .feedbackTime(submission.row().getFeedbackTime())
                        .approveUserId(submission.row().getApproveUserId())
                        .remark(submission.row().getRemark())
                        .build());
            }
        }
        for (BatchConfirmSubmission submission : submissions) {
            for (MesProFeedbackDO linkedFeedback : submission.linkedFeedbacks()) {
                feedbackService.submitFeedback(linkedFeedback.getId(), true);
            }
        }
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

    private Long applyAttribution(MesProFeedbackImportRecordDO importRecord,
                                  ThirdPartyFeedbackImportPayload payload,
                                  List<MesProFeedbackImportAttributeReqVO.Allocation> allocations) {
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
        consumeSurplusPoolIfNeeded(importRecord, payload, allocations);
        createResidualSurplusPool(importRecord, payload, allocations);
        MesProFeedbackImportRecordDO.MesProFeedbackImportRecordDOBuilder updateBuilder = MesProFeedbackImportRecordDO.builder()
                .id(importRecord.getId())
                .attributionStatus(ATTRIBUTION_STATUS_ATTRIBUTED)
                .feedbackId(firstFeedbackId > 0 ? firstFeedbackId : null)
                .attributionTargetType(finalTargetType)
                .candidateCount(importRecord.getCandidateCount());
        if (allocations.size() == 1 && firstCurrentResult != null) {
            updateBuilder.scheduleOrderId(firstCurrentResult.scheduleOrderId())
                    .scheduleOrderProcessId(firstCurrentResult.scheduleOrderProcessId());
        } else {
            updateBuilder.scheduleOrderId(null).scheduleOrderProcessId(null);
        }
        importRecordMapper.updateById(updateBuilder.build());
        return firstFeedbackId;
    }

    private void createResidualSurplusPool(MesProFeedbackImportRecordDO importRecord,
                                           ThirdPartyFeedbackImportPayload payload,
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

    private void consumeSurplusPoolIfNeeded(MesProFeedbackImportRecordDO importRecord,
                                            ThirdPartyFeedbackImportPayload payload,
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
            surplusAllocationMapper.insert(MesProFeedbackSurplusAllocationDO.builder()
                    .poolId(pool.getId())
                    .importRecordId(importRecord.getId())
                    .targetType(MesProFeedbackSurplusAllocationDO.TARGET_TYPE_POOL_CONSUME)
                    .allocatedQuantity(consumeQuantity)
                    .remark(importRecord.getRemark())
                    .build());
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

        req.setScheduleOrderId(scheduleOrder.getId());
        req.setScheduleOrderProcessId(scheduleOrderProcess.getId());
        Long feedbackId = feedbackService.createFeedbackWithScheduleSnapshot(req);
        feedbackMapper.updateById(MesProFeedbackDO.builder()
                .id(feedbackId)
                .sourceImportRecordId(importRecord.getId())
                .build());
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

    private ModifyEligibility evaluateModifyEligibility(MesProFeedbackImportRecordDO importRecord) {
        List<MesProFeedbackDO> linkedFeedbacks = feedbackMapper.selectListBySourceImportRecordId(importRecord.getId());
        List<MesProFeedbackSurplusPoolDO> ownedPools = surplusPoolMapper.selectListBySourceImportRecordId(importRecord.getId());
        List<MesProFeedbackSurplusAllocationDO> importRecordAllocations =
                surplusAllocationMapper.selectListByImportRecordId(importRecord.getId());
        if (CollUtil.isEmpty(linkedFeedbacks) && CollUtil.isEmpty(ownedPools) && CollUtil.isEmpty(importRecordAllocations)) {
            return ModifyEligibility.blocked(MODIFY_BLOCK_LINK_INCOMPLETE,
                    PRO_FEEDBACK_IMPORT_REATTRIBUTION_LINK_INCOMPLETE.getMsg(),
                    linkedFeedbacks, ownedPools, importRecordAllocations, List.of(), BigDecimal.ZERO, BigDecimal.ZERO);
        }
        if (linkedFeedbacks.stream().anyMatch(feedback ->
                !ObjUtil.equal(feedback.getStatus(), cn.iocoder.yudao.module.mes.enums.pro.MesProFeedbackStatusEnum.PREPARE.getStatus()))) {
            return ModifyEligibility.blocked(MODIFY_BLOCK_FEEDBACK_NOT_PREPARE,
                    PRO_FEEDBACK_IMPORT_REATTRIBUTION_FEEDBACK_NOT_PREPARE.getMsg(),
                    linkedFeedbacks, ownedPools, importRecordAllocations, List.of(), BigDecimal.ZERO, BigDecimal.ZERO);
        }
        List<MesProFeedbackSurplusAllocationDO> ownPoolAllocations = CollUtil.isEmpty(ownedPools)
                ? List.of()
                : surplusAllocationMapper.selectListByPoolIds(ownedPools.stream().map(MesProFeedbackSurplusPoolDO::getId).toList());
        if (ownPoolAllocations.stream().anyMatch(allocation -> !ObjUtil.equal(allocation.getImportRecordId(), importRecord.getId()))) {
            return ModifyEligibility.blocked(MODIFY_BLOCK_POOL_CONSUMED,
                    PRO_FEEDBACK_IMPORT_REATTRIBUTION_POOL_CONSUMED.getMsg(),
                    linkedFeedbacks, ownedPools, importRecordAllocations, ownPoolAllocations, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        List<MesProFeedbackSurplusAllocationDO> poolConsumeAllocations =
                filterAllocationsByTargetType(importRecordAllocations, MesProFeedbackSurplusAllocationDO.TARGET_TYPE_POOL_CONSUME);
        List<MesProFeedbackSurplusPoolDO> restorePools = poolConsumeAllocations.isEmpty()
                ? List.of()
                : surplusPoolMapper.selectListByIds(poolConsumeAllocations.stream()
                .map(MesProFeedbackSurplusAllocationDO::getPoolId).distinct().toList());
        if (restorePools.size() != poolConsumeAllocations.stream()
                .map(MesProFeedbackSurplusAllocationDO::getPoolId).filter(Objects::nonNull).distinct().count()) {
            return ModifyEligibility.blocked(MODIFY_BLOCK_LINK_INCOMPLETE,
                    PRO_FEEDBACK_IMPORT_REATTRIBUTION_LINK_INCOMPLETE.getMsg(),
                    linkedFeedbacks, ownedPools, importRecordAllocations, ownPoolAllocations, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        BigDecimal restorableConsumedQuantity = sumAllocatedQuantity(poolConsumeAllocations);
        BigDecimal ownedAvailablePoolQuantity = ownedPools.stream()
                .map(MesProFeedbackSurplusPoolDO::getAvailableQuantity)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return ModifyEligibility.allowed(linkedFeedbacks, ownedPools, importRecordAllocations, ownPoolAllocations,
                restorableConsumedQuantity, ownedAvailablePoolQuantity);
    }

    private void rollbackExistingAttribution(MesProFeedbackImportRecordDO importRecord, ModifyEligibility modifyEligibility) {
        restoreConsumedPools(importRecord, modifyEligibility.importRecordAllocations());
        for (MesProFeedbackDO linkedFeedback : modifyEligibility.linkedFeedbacks()) {
            feedbackMapper.deleteById(linkedFeedback.getId());
        }
        Set<Long> allocationIdsToDelete = new LinkedHashSet<>();
        modifyEligibility.importRecordAllocations().stream()
                .map(MesProFeedbackSurplusAllocationDO::getId)
                .filter(Objects::nonNull)
                .forEach(allocationIdsToDelete::add);
        modifyEligibility.ownedPoolAllocations().stream()
                .map(MesProFeedbackSurplusAllocationDO::getId)
                .filter(Objects::nonNull)
                .forEach(allocationIdsToDelete::add);
        for (Long allocationId : allocationIdsToDelete) {
            surplusAllocationMapper.deleteById(allocationId);
        }
        for (MesProFeedbackSurplusPoolDO ownedPool : modifyEligibility.ownedPools()) {
            surplusPoolMapper.deleteById(ownedPool.getId());
        }
    }

    private void restoreConsumedPools(MesProFeedbackImportRecordDO importRecord,
                                      List<MesProFeedbackSurplusAllocationDO> importRecordAllocations) {
        List<MesProFeedbackSurplusAllocationDO> poolConsumeAllocations =
                filterAllocationsByTargetType(importRecordAllocations, MesProFeedbackSurplusAllocationDO.TARGET_TYPE_POOL_CONSUME);
        if (poolConsumeAllocations.isEmpty()) {
            return;
        }
        Map<Long, MesProFeedbackSurplusPoolDO> poolMap = surplusPoolMapper.selectListByIds(poolConsumeAllocations.stream()
                        .map(MesProFeedbackSurplusAllocationDO::getPoolId).distinct().toList())
                .stream()
                .collect(LinkedHashMap::new, (map, item) -> map.put(item.getId(), item), Map::putAll);
        for (MesProFeedbackSurplusAllocationDO allocation : poolConsumeAllocations) {
            MesProFeedbackSurplusPoolDO pool = poolMap.get(allocation.getPoolId());
            if (pool == null) {
                throw exception(PRO_FEEDBACK_IMPORT_REATTRIBUTION_LINK_INCOMPLETE);
            }
            BigDecimal restoreQuantity = allocation.getAllocatedQuantity() == null ? BigDecimal.ZERO : allocation.getAllocatedQuantity();
            pool.setAvailableQuantity((pool.getAvailableQuantity() == null ? BigDecimal.ZERO : pool.getAvailableQuantity()).add(restoreQuantity));
            pool.setAllocatedQuantity((pool.getAllocatedQuantity() == null ? BigDecimal.ZERO : pool.getAllocatedQuantity())
                    .subtract(restoreQuantity).max(BigDecimal.ZERO));
            pool.setStatus(pool.getAvailableQuantity().compareTo(BigDecimal.ZERO) > 0
                    ? MesProFeedbackSurplusPoolDO.STATUS_AVAILABLE
                    : MesProFeedbackSurplusPoolDO.STATUS_ALLOCATED);
            surplusPoolMapper.updateById(pool);
        }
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
        return resolveActiveTaskByScheduleOrderProcessIds(processIds);
    }

    private Map<Long, MesProTaskDO> resolveActiveTaskByScheduleOrderProcessIds(Collection<Long> processIds) {
        List<MesProTaskScheduleExtDO> extList = taskScheduleExtMapper.selectListByScheduleOrderProcessIds(processIds);
        Map<Long, MesProTaskDO> taskMap = taskMapper.selectListByIds(extList.stream().map(MesProTaskScheduleExtDO::getTaskId).toList()).stream()
                .filter(task -> !MesProTaskStatusEnum.isEndStatus(task.getStatus()))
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
        return resolveActiveTaskByScheduleOrderProcessIds(List.of(scheduleOrderProcessId)).get(scheduleOrderProcessId);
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

    private MesProFeedbackImportRecordRespVO toImportRecordResp(MesProFeedbackImportRecordDO importRecord,
                                                                LinkedFeedbackSnapshot snapshot) {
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
        if (snapshot != null) {
            respVO.setGeneratedFeedbackDraft(snapshot.generatedFeedbackDraft());
            respVO.setLinkedFeedbackStatus(snapshot.primaryStatus());
            respVO.setFeedbackUserId(snapshot.feedbackUserId());
            respVO.setFeedbackUserNickname(snapshot.feedbackUserNickname());
            respVO.setApproveUserId(snapshot.approveUserId());
            respVO.setApproveUserNickname(snapshot.approveUserNickname());
            respVO.setFeedbackTime(snapshot.feedbackTime());
            respVO.setRemark(snapshot.remark());
        } else {
            respVO.setGeneratedFeedbackDraft(false);
        }
        if (StrUtil.equals(importRecord.getAttributionStatus(), ATTRIBUTION_STATUS_ATTRIBUTED)) {
            ModifyEligibility modifyEligibility = evaluateModifyEligibility(importRecord);
            respVO.setCanModifyAttribution(modifyEligibility.canModify());
            respVO.setModifyBlockedReason(modifyEligibility.canModify() ? null : modifyEligibility.blockedReason());
            respVO.setLinkedFeedbackCount(modifyEligibility.linkedFeedbacks().size());
        } else {
            respVO.setCanModifyAttribution(false);
            respVO.setLinkedFeedbackCount(0);
        }
        return respVO;
    }

    private Map<Long, LinkedFeedbackSnapshot> buildLinkedFeedbackSnapshotMap(Collection<MesProFeedbackImportRecordDO> importRecords) {
        if (CollUtil.isEmpty(importRecords)) {
            return Map.of();
        }
        List<Long> importRecordIds = importRecords.stream().map(MesProFeedbackImportRecordDO::getId).distinct().toList();
        Map<Long, List<MesProFeedbackDO>> feedbackMap = feedbackMapper.selectListBySourceImportRecordIds(importRecordIds).stream()
                .collect(Collectors.groupingBy(MesProFeedbackDO::getSourceImportRecordId, LinkedHashMap::new, Collectors.toList()));
        Set<Long> userIds = new LinkedHashSet<>();
        feedbackMap.values().forEach(feedbacks -> feedbacks.forEach(feedback -> {
            if (feedback.getFeedbackUserId() != null) {
                userIds.add(feedback.getFeedbackUserId());
            }
            if (feedback.getApproveUserId() != null) {
                userIds.add(feedback.getApproveUserId());
            }
        }));
        Map<Long, AdminUserDO> userMap = userIds.stream()
                .map(adminUserMapper::selectById)
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(AdminUserDO::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
        Map<Long, LinkedFeedbackSnapshot> result = new LinkedHashMap<>();
        for (MesProFeedbackImportRecordDO importRecord : importRecords) {
            List<MesProFeedbackDO> linkedFeedbacks = feedbackMap.getOrDefault(importRecord.getId(), List.of());
            if (CollUtil.isEmpty(linkedFeedbacks)) {
                continue;
            }
            MesProFeedbackDO firstFeedback = linkedFeedbacks.get(0);
            AdminUserDO feedbackUser = firstFeedback.getFeedbackUserId() == null ? null : userMap.get(firstFeedback.getFeedbackUserId());
            AdminUserDO approveUser = firstFeedback.getApproveUserId() == null ? null : userMap.get(firstFeedback.getApproveUserId());
            result.put(importRecord.getId(), new LinkedFeedbackSnapshot(
                    linkedFeedbacks,
                    true,
                    firstFeedback.getStatus(),
                    linkedFeedbacks.stream().allMatch(feedback ->
                            ObjUtil.equal(feedback.getStatus(), MesProFeedbackStatusEnum.PREPARE.getStatus())),
                    firstFeedback.getFeedbackUserId(),
                    feedbackUser == null ? null : feedbackUser.getNickname(),
                    firstFeedback.getApproveUserId(),
                    approveUser == null ? null : approveUser.getNickname(),
                    firstFeedback.getFeedbackTime(),
                    firstFeedback.getRemark()
            ));
        }
        return result;
    }

    private MesProFeedbackImportBatchSummaryRespVO buildBatchSummary(Collection<MesProFeedbackImportRecordDO> importRecords,
                                                                    Map<Long, LinkedFeedbackSnapshot> snapshotMap) {
        MesProFeedbackImportBatchSummaryRespVO summary = new MesProFeedbackImportBatchSummaryRespVO();
        if (CollUtil.isEmpty(importRecords)) {
            summary.setTotalCount(0);
            summary.setPendingCount(0);
            summary.setAttributedCount(0);
            summary.setConfirmableCount(0);
            summary.setSkippedOtherOrderCount(0);
            return summary;
        }
        summary.setSourceFileName(importRecords.stream()
                .map(MesProFeedbackImportRecordDO::getSourceFileName)
                .filter(StrUtil::isNotBlank)
                .findFirst()
                .orElse(null));
        int totalCount = importRecords.size();
        int pendingCount = 0;
        int attributedCount = 0;
        int confirmableCount = 0;
        int skippedOtherOrderCount = 0;
        for (MesProFeedbackImportRecordDO importRecord : importRecords) {
            if (StrUtil.equals(importRecord.getAttributionStatus(), ATTRIBUTION_STATUS_PENDING)) {
                pendingCount++;
                continue;
            }
            attributedCount++;
            LinkedFeedbackSnapshot snapshot = snapshotMap.get(importRecord.getId());
            if (isExternalOtherOrderRecord(importRecord, snapshot)) {
                skippedOtherOrderCount++;
                continue;
            }
            if (snapshot != null && snapshot.allPrepare()) {
                confirmableCount++;
            }
        }
        summary.setTotalCount(totalCount);
        summary.setPendingCount(pendingCount);
        summary.setAttributedCount(attributedCount);
        summary.setConfirmableCount(confirmableCount);
        summary.setSkippedOtherOrderCount(skippedOtherOrderCount);
        return summary;
    }

    private boolean isExternalOtherOrderRecord(MesProFeedbackImportRecordDO importRecord, LinkedFeedbackSnapshot snapshot) {
        return StrUtil.equals(importRecord.getAttributionTargetType(),
                MesProFeedbackImportRecordDO.ATTRIBUTION_TARGET_TYPE_EXTERNAL_OTHER_ORDER)
                || (snapshot == null && importRecord.getFeedbackId() == null);
    }

    private String describeImportRecord(MesProFeedbackImportRecordDO importRecord) {
        ThirdPartyFeedbackImportPayload payload = parsePayload(importRecord);
        return "#" + importRecord.getId() + "("
                + StrUtil.blankToDefault(payload.getWorkOrderCode(), "-") + "/"
                + StrUtil.blankToDefault(payload.getProcessName(), StrUtil.blankToDefault(payload.getProcessCode(), "-"))
                + ")";
    }

    private record BatchConfirmSubmission(MesProFeedbackImportRecordDO importRecord,
                                          List<MesProFeedbackDO> linkedFeedbacks,
                                          MesProFeedbackImportConfirmBatchReqVO.Row row) {
    }

    private record LinkedFeedbackSnapshot(List<MesProFeedbackDO> linkedFeedbacks,
                                          boolean generatedFeedbackDraft,
                                          Integer primaryStatus,
                                          boolean allPrepare,
                                          Long feedbackUserId,
                                          String feedbackUserNickname,
                                          Long approveUserId,
                                          String approveUserNickname,
                                          java.time.LocalDateTime feedbackTime,
                                          String remark) {
    }

    private Map<Long, BigDecimal> toSelectedQuantityByProcessId(List<MesProFeedbackDO> linkedFeedbacks) {
        Map<Long, BigDecimal> selectedQuantityByProcessId = new LinkedHashMap<>();
        for (MesProFeedbackDO linkedFeedback : linkedFeedbacks) {
            if (linkedFeedback.getScheduleOrderProcessId() == null || linkedFeedback.getFeedbackQuantity() == null) {
                continue;
            }
            selectedQuantityByProcessId.merge(linkedFeedback.getScheduleOrderProcessId(),
                    linkedFeedback.getFeedbackQuantity(), BigDecimal::add);
        }
        return selectedQuantityByProcessId;
    }

    private List<MesProFeedbackSurplusAllocationDO> filterAllocationsByTargetType(
            List<MesProFeedbackSurplusAllocationDO> allocations, String targetType) {
        if (CollUtil.isEmpty(allocations)) {
            return List.of();
        }
        return allocations.stream()
                .filter(allocation -> StrUtil.equals(targetType, allocation.getTargetType()))
                .toList();
    }

    private BigDecimal sumAllocatedQuantity(List<MesProFeedbackSurplusAllocationDO> allocations) {
        if (CollUtil.isEmpty(allocations)) {
            return BigDecimal.ZERO;
        }
        return allocations.stream()
                .map(MesProFeedbackSurplusAllocationDO::getAllocatedQuantity)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void throwModifyBlockedException(ModifyEligibility modifyEligibility) {
        String blockType = modifyEligibility.blockType();
        if (StrUtil.equals(blockType, MODIFY_BLOCK_FEEDBACK_NOT_PREPARE)) {
            throw exception(PRO_FEEDBACK_IMPORT_REATTRIBUTION_FEEDBACK_NOT_PREPARE);
        }
        if (StrUtil.equals(blockType, MODIFY_BLOCK_POOL_CONSUMED)) {
            throw exception(PRO_FEEDBACK_IMPORT_REATTRIBUTION_POOL_CONSUMED);
        }
        if (StrUtil.equals(blockType, MODIFY_BLOCK_LINK_INCOMPLETE)) {
            throw exception(PRO_FEEDBACK_IMPORT_REATTRIBUTION_LINK_INCOMPLETE);
        }
        throw exception(PRO_FEEDBACK_IMPORT_REATTRIBUTION_NOT_ALLOWED);
    }

    private record ModifyEligibility(
            boolean canModify,
            String blockType,
            String blockedReason,
            List<MesProFeedbackDO> linkedFeedbacks,
            List<MesProFeedbackSurplusPoolDO> ownedPools,
            List<MesProFeedbackSurplusAllocationDO> importRecordAllocations,
            List<MesProFeedbackSurplusAllocationDO> ownedPoolAllocations,
            BigDecimal restorableConsumedQuantity,
            BigDecimal ownedAvailablePoolQuantity) {

        private static ModifyEligibility allowed(List<MesProFeedbackDO> linkedFeedbacks,
                                                 List<MesProFeedbackSurplusPoolDO> ownedPools,
                                                 List<MesProFeedbackSurplusAllocationDO> importRecordAllocations,
                                                 List<MesProFeedbackSurplusAllocationDO> ownedPoolAllocations,
                                                 BigDecimal restorableConsumedQuantity,
                                                 BigDecimal ownedAvailablePoolQuantity) {
            return new ModifyEligibility(true, null, null, linkedFeedbacks, ownedPools,
                    importRecordAllocations, ownedPoolAllocations, restorableConsumedQuantity, ownedAvailablePoolQuantity);
        }

        private static ModifyEligibility blocked(String blockType, String blockedReason,
                                                 List<MesProFeedbackDO> linkedFeedbacks,
                                                 List<MesProFeedbackSurplusPoolDO> ownedPools,
                                                 List<MesProFeedbackSurplusAllocationDO> importRecordAllocations,
                                                 List<MesProFeedbackSurplusAllocationDO> ownedPoolAllocations,
                                                 BigDecimal restorableConsumedQuantity,
                                                 BigDecimal ownedAvailablePoolQuantity) {
            return new ModifyEligibility(false, blockType, blockedReason, linkedFeedbacks, ownedPools,
                    importRecordAllocations, ownedPoolAllocations, restorableConsumedQuantity, ownedAvailablePoolQuantity);
        }
    }
}
