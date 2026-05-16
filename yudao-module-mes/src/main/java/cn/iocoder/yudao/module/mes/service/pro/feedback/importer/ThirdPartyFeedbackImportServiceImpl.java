package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.MesProFeedbackSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackImportRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.md.autocode.MesMdAutoCodeRuleCodeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProFeedbackTypeEnum;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.pro.feedback.MesProFeedbackService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_APPROVER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_APPROVER_NOT_UNIQUE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FEEDBACK_USER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_ITEM_MISMATCH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_PROCESS_MISMATCH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_ROW_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_TASK_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_TASK_NOT_UNIQUE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_WORK_ORDER_MISMATCH;

@Service
@Validated
public class ThirdPartyFeedbackImportServiceImpl implements ThirdPartyFeedbackImportService {

    @Resource
    private ThirdPartyFeedbackExcelParser parser;
    @Resource
    private MesProTaskMapper taskMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesMdItemMapper itemMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private AdminUserMapper adminUserMapper;
    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesMdAutoCodeRecordService autoCodeRecordService;
    @Resource
    private MesProFeedbackService feedbackService;
    @Resource
    private MesProFeedbackImportRecordMapper importRecordMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ThirdPartyFeedbackImportResult importWorkbook(MultipartFile file) {
        validateFile(file);
        byte[] fileBytes = getFileBytes(file);
        String sourceFileSha256 = sha256Hex(fileBytes);
        ThirdPartyFeedbackExcelParseResult parseResult = parser.parse(new java.io.ByteArrayInputStream(fileBytes));

        Map<String, List<MesProTaskDO>> taskMap = groupByCode(taskMapper.selectListByCodes(distinct(parseResult.rows(), ThirdPartyFeedbackExcelRow::taskCode)), MesProTaskDO::getCode);
        Map<Long, MesProWorkOrderDO> workOrderById = toIdMap(workOrderMapper.selectListByIds(distinctIds(flatMapValues(taskMap), MesProTaskDO::getWorkOrderId)));
        Map<Long, MesMdItemDO> itemById = toIdMap(itemMapper.selectListByIds(distinctIds(flatMapValues(taskMap), MesProTaskDO::getItemId)));
        Map<Long, MesProProcessDO> processById = toIdMap(processMapper.selectListByIds(distinctIds(flatMapValues(taskMap), MesProTaskDO::getProcessId)));
        Map<String, AdminUserDO> feedbackUserByUsername = toUniqueMap(adminUserMapper.selectListByUsernames(distinct(parseResult.rows(), ThirdPartyFeedbackExcelRow::feedbackUserCode)), AdminUserDO::getUsername);
        Map<String, List<AdminUserDO>> approverByNickname = groupByCode(adminUserMapper.selectListByNicknamesExact(distinct(parseResult.rows(), ThirdPartyFeedbackExcelRow::approverName)), AdminUserDO::getNickname);

        List<String> feedbackCodes = new ArrayList<>();
        for (ThirdPartyFeedbackExcelRow row : parseResult.rows()) {
            if (importRecordMapper.selectBySourceFingerprint(sourceFileSha256, row.sheetName(), row.rowNo()) != null) {
                throw exception(PRO_FEEDBACK_IMPORT_ROW_DUPLICATE, row.sheetName(), row.rowNo());
            }
            MesProTaskDO task = resolveTask(row, taskMap);
            MesProWorkOrderDO workOrder = workOrderById.get(task.getWorkOrderId());
            MesMdItemDO item = itemById.get(task.getItemId());
            MesProProcessDO process = processById.get(task.getProcessId());
            validateTaskConsistency(row, workOrder, item, process);

            AdminUserDO feedbackUser = feedbackUserByUsername.get(row.feedbackUserCode());
            if (feedbackUser == null) {
                throw exception(PRO_FEEDBACK_IMPORT_FEEDBACK_USER_NOT_EXISTS, row.sheetName(), row.rowNo(), row.feedbackUserCode());
            }
            List<AdminUserDO> approvers = approverByNickname.get(row.approverName());
            if (approvers == null || approvers.isEmpty()) {
                throw exception(PRO_FEEDBACK_IMPORT_APPROVER_NOT_EXISTS, row.sheetName(), row.rowNo(), row.approverName());
            }
            if (approvers.size() > 1) {
                throw exception(PRO_FEEDBACK_IMPORT_APPROVER_NOT_UNIQUE, row.sheetName(), row.rowNo(), row.approverName());
            }

            MesProRouteProcessDO routeProcess = routeProcessService.getRouteProcessByRouteIdAndProcessId(task.getRouteId(), task.getProcessId());
            boolean checkFlag = routeProcess != null && Boolean.TRUE.equals(routeProcess.getCheckFlag());

            String feedbackCode = autoCodeRecordService.generateAutoCode(MesMdAutoCodeRuleCodeEnum.PRO_FEEDBACK_CODE.getCode());
            MesProFeedbackSaveReqVO reqVO = buildSaveReqVO(row, task, feedbackUser.getId(), approvers.get(0).getId(), feedbackCode, checkFlag);
            Long feedbackId = feedbackService.createFeedback(reqVO);
            feedbackService.submitFeedback(feedbackId);

            importRecordMapper.insert(MesProFeedbackImportRecordDO.builder()
                    .sourceFileName(StrUtil.blankToDefault(file.getOriginalFilename(), "third-party-feedback.xlsx"))
                    .sourceFileSha256(sourceFileSha256)
                    .sheetName(row.sheetName())
                    .rowNo(row.rowNo())
                    .feedbackId(feedbackId)
                    .taskCode(task.getCode())
                    .remark(buildTraceRemark(row))
                    .build());
            feedbackCodes.add(feedbackCode);
        }

        ThirdPartyFeedbackImportResult result = new ThirdPartyFeedbackImportResult();
        result.setSheetCount(parseResult.sheetCount());
        result.setImportedCount(feedbackCodes.size());
        result.setSubmittedCount(feedbackCodes.size());
        result.setFeedbackCodes(feedbackCodes);
        return result;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw exception(PRO_FEEDBACK_IMPORT_FILE_EMPTY);
        }
        String originalFilename = StrUtil.blankToDefault(file.getOriginalFilename(), "");
        if (!StrUtil.endWithIgnoreCase(originalFilename, ".xlsx")) {
            throw exception(PRO_FEEDBACK_IMPORT_FILE_TYPE_INVALID);
        }
    }

    private byte[] getFileBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (Exception ex) {
            throw exception(PRO_FEEDBACK_IMPORT_FILE_EMPTY);
        }
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private MesProTaskDO resolveTask(ThirdPartyFeedbackExcelRow row, Map<String, List<MesProTaskDO>> taskMap) {
        List<MesProTaskDO> tasks = taskMap.get(row.taskCode());
        if (tasks == null || tasks.isEmpty()) {
            throw exception(PRO_FEEDBACK_IMPORT_TASK_NOT_EXISTS, row.sheetName(), row.rowNo(), row.taskCode());
        }
        if (tasks.size() > 1) {
            throw exception(PRO_FEEDBACK_IMPORT_TASK_NOT_UNIQUE, row.sheetName(), row.rowNo(), row.taskCode());
        }
        return tasks.get(0);
    }

    private void validateTaskConsistency(ThirdPartyFeedbackExcelRow row, MesProWorkOrderDO workOrder, MesMdItemDO item, MesProProcessDO process) {
        if (workOrder == null || !StrUtil.equals(row.workOrderCode(), workOrder.getCode())) {
            throw exception(PRO_FEEDBACK_IMPORT_WORK_ORDER_MISMATCH, row.sheetName(), row.rowNo(), row.workOrderCode(),
                    workOrder == null ? "" : workOrder.getCode());
        }
        if (item == null || !StrUtil.equals(row.itemCode(), item.getCode())) {
            throw exception(PRO_FEEDBACK_IMPORT_ITEM_MISMATCH, row.sheetName(), row.rowNo(), row.itemCode(),
                    item == null ? "" : item.getCode());
        }
        if (process == null || !StrUtil.equals(row.processCode(), process.getCode())) {
            throw exception(PRO_FEEDBACK_IMPORT_PROCESS_MISMATCH, row.sheetName(), row.rowNo(), row.processCode(),
                    process == null ? "" : process.getCode());
        }
    }

    private MesProFeedbackSaveReqVO buildSaveReqVO(ThirdPartyFeedbackExcelRow row, MesProTaskDO task, Long feedbackUserId,
                                                   Long approveUserId, String feedbackCode, boolean checkFlag) {
        MesProFeedbackSaveReqVO reqVO = new MesProFeedbackSaveReqVO();
        reqVO.setCode(feedbackCode);
        reqVO.setType(MesProFeedbackTypeEnum.SELF.getType());
        reqVO.setWorkstationId(task.getWorkstationId());
        reqVO.setRouteId(task.getRouteId());
        reqVO.setProcessId(task.getProcessId());
        reqVO.setWorkOrderId(task.getWorkOrderId());
        reqVO.setTaskId(task.getId());
        reqVO.setItemId(task.getItemId());
        reqVO.setScheduledQuantity(task.getQuantity());
        reqVO.setFeedbackQuantity(row.feedbackQuantity());
        reqVO.setFeedbackUserId(feedbackUserId);
        reqVO.setFeedbackTime(row.feedbackTime());
        reqVO.setApproveUserId(approveUserId);
        reqVO.setRemark(buildTraceRemark(row));
        if (checkFlag) {
            reqVO.setQualifiedQuantity(BigDecimal.ZERO);
            reqVO.setUnqualifiedQuantity(BigDecimal.ZERO);
            reqVO.setUncheckQuantity(row.feedbackQuantity());
        } else {
            reqVO.setQualifiedQuantity(row.feedbackQuantity());
            reqVO.setUnqualifiedQuantity(BigDecimal.ZERO);
            reqVO.setUncheckQuantity(BigDecimal.ZERO);
        }
        reqVO.setLaborScrapQuantity(BigDecimal.ZERO);
        reqVO.setMaterialScrapQuantity(BigDecimal.ZERO);
        reqVO.setOtherScrapQuantity(BigDecimal.ZERO);
        return reqVO;
    }

    private String buildTraceRemark(ThirdPartyFeedbackExcelRow row) {
        return StrUtil.format("third-party import file row: sheet={}, row={}, userName={}, resourceGroup={}, resource={}, mold={}, dept={}",
                row.sheetName(), row.rowNo(), row.feedbackUserName(), row.resourceGroup(), row.resourceName(), row.moldCode(), row.department());
    }

    private <T> List<String> distinct(List<ThirdPartyFeedbackExcelRow> rows, java.util.function.Function<ThirdPartyFeedbackExcelRow, String> getter) {
        return rows.stream()
                .map(getter)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
    }

    private <T> List<Long> distinctIds(Collection<MesProTaskDO> tasks, java.util.function.Function<MesProTaskDO, Long> getter) {
        return tasks.stream().map(getter).distinct().toList();
    }

    private Collection<MesProTaskDO> flatMapValues(Map<String, List<MesProTaskDO>> taskMap) {
        return taskMap.values().stream().flatMap(List::stream).toList();
    }

    private <T> Map<Long, T> toIdMap(List<T> list) {
        Map<Long, T> result = new LinkedHashMap<>();
        for (T value : list) {
            if (value instanceof MesProWorkOrderDO workOrder) {
                result.put(workOrder.getId(), value);
            } else if (value instanceof MesMdItemDO item) {
                result.put(item.getId(), value);
            } else if (value instanceof MesProProcessDO process) {
                result.put(process.getId(), value);
            }
        }
        return result;
    }

    private <T> Map<String, List<T>> groupByCode(List<T> list, java.util.function.Function<T, String> keyGetter) {
        Map<String, List<T>> result = new LinkedHashMap<>();
        for (T value : list) {
            result.computeIfAbsent(keyGetter.apply(value), key -> new ArrayList<>()).add(value);
        }
        return result;
    }

    private Map<String, AdminUserDO> toUniqueMap(List<AdminUserDO> users, java.util.function.Function<AdminUserDO, String> keyGetter) {
        Map<String, AdminUserDO> result = new LinkedHashMap<>();
        for (AdminUserDO user : users) {
            result.putIfAbsent(keyGetter.apply(user), user);
        }
        return result;
    }
}
