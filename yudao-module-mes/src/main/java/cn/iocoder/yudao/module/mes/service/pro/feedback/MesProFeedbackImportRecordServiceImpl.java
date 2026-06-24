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

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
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
        List<MesProScheduleOrderProcessDO> processList = scheduleOrderProcessMapper.selectListByProcessIds(List.of(process.getId()));
        if (processList.isEmpty()) {
            return List.of();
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
            if (!matchesPayloadItem(payload, item)) {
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
            candidate.setProcessCode(payload.getProcessCode());
            candidate.setProcessName(payload.getProcessName());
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
            candidates.add(candidate);
        }
        candidates.sort(Comparator
                .comparing((MesProFeedbackImportCandidateRespVO candidate) ->
                        !Boolean.TRUE.equals(candidate.getExactWorkOrderMatch()))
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
        MesProScheduleOrderDO scheduleOrder = scheduleOrderMapper.selectById(reqVO.getScheduleOrderId());
        if (scheduleOrder == null) {
            throw exception(PRO_SCHEDULE_ORDER_NOT_EXISTS);
        }
        if (!isAttributable(scheduleOrder)) {
            throw exception(PRO_SCHEDULE_ORDER_NOT_EXISTS);
        }
        MesProScheduleOrderProcessDO scheduleOrderProcess = scheduleOrderProcessMapper.selectById(reqVO.getScheduleOrderProcessId());
        if (scheduleOrderProcess == null || ObjUtil.notEqual(scheduleOrderProcess.getScheduleOrderId(), scheduleOrder.getId())) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_NOT_EXISTS);
        }
        BigDecimal feedbackQuantity = reqVO.getFeedbackQuantity();
        if (feedbackQuantity == null || feedbackQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PRO_FEEDBACK_QUANTITY_MUST_POSITIVE);
        }
        if (scheduleOrderProcess.getRemainingQuantity() == null
                || scheduleOrderProcess.getRemainingQuantity().compareTo(feedbackQuantity) < 0) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_REMAINING_NOT_ENOUGH);
        }
        validateSelectedProcessAndItem(payload, scheduleOrder, scheduleOrderProcess);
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
        importRecordMapper.updateById(MesProFeedbackImportRecordDO.builder()
                .id(importRecord.getId())
                .attributionStatus(ATTRIBUTION_STATUS_ATTRIBUTED)
                .scheduleOrderId(scheduleOrder.getId())
                .scheduleOrderProcessId(scheduleOrderProcess.getId())
                .feedbackId(feedbackId)
                .candidateCount(importRecord.getCandidateCount())
                .build());
        return feedbackId;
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

    private void validateSelectedProcessAndItem(ThirdPartyFeedbackImportPayload payload,
                                                MesProScheduleOrderDO scheduleOrder,
                                                MesProScheduleOrderProcessDO scheduleOrderProcess) {
        MesProProcessDO importProcess = processMapper.selectByCode(payload.getProcessCode());
        if (importProcess == null || ObjUtil.notEqual(importProcess.getId(), scheduleOrderProcess.getProcessId())) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_MISMATCH);
        }
        if (scheduleOrder.getProductId() == null) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_ITEM_MISMATCH);
        }
        MesMdItemDO selectedItem = itemMapper.selectById(scheduleOrder.getProductId());
        if (!matchesPayloadItem(payload, selectedItem)) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_ITEM_MISMATCH);
        }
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
        return respVO;
    }
}
