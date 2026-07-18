package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProTaskScheduleExtDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackImportRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProTaskScheduleExtMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.md.autocode.MesMdAutoCodeRuleCodeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProFeedbackTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteFlowConfigTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProTaskStatusEnum;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.MesProFeedbackSaveReqVO;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.pro.feedback.FeedbackScheduleLinkageGuard;
import cn.iocoder.yudao.module.mes.service.pro.feedback.MesProFeedbackService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteFlowContextMatcher;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import jakarta.annotation.Resource;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_ATTRIBUTED;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_PENDING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_DIRECT_MATCH_NOT_UNIQUE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FEEDBACK_USER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_ROW_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_ITEM_MISMATCH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_TARGET_TASK_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_QUANTITY_MUST_POSITIVE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_CURRENT_USER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_PROCESS_COUNT_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_SOURCE_NOT_ENOUGH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_SOURCE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_WORKBOOK_BUILD_FAILED;

@Service
@Validated
public class ThirdPartyFeedbackImportServiceImpl implements ThirdPartyFeedbackImportService {

    private static final List<String> REQUIRED_HEADERS = List.of(
            "报工日期", "报工人编码", "报工人名称", "工段长", "生产订单号", "生产资源组", "生产资源", "派工单号",
            "产品编码", "产品名称", "规格", "模具编码", "工序编码", "工序名称", "所属部门", "报工数量", "支数",
            "公斤数", "实腔数", "全程时间", "生产定额", "工作时长", "注塑合模/组装公斤数", "注塑个数/组装个重", "操作"
    );
    private static final DateTimeFormatter FEEDBACK_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MIN_SIMULATED_FEEDBACK_QUANTITY = 100;
    private static final int MAX_SIMULATED_FEEDBACK_QUANTITY = 10_000;
    private static final int MIN_SIMULATED_PROCESS_COUNT = 1;
    private static final int MAX_SIMULATED_PROCESS_COUNT = 20;
    @Resource
    private ThirdPartyFeedbackExcelParser parser;
    @Resource
    private MesProFeedbackImportRecordMapper importRecordMapper;
    @Resource
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Resource
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesMdItemMapper itemMapper;
    @Resource
    private MesMdWorkstationMapper workstationMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesProRouteFlowConfigMapper routeFlowConfigMapper;
    @Resource
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesProTaskScheduleExtMapper taskScheduleExtMapper;
    @Resource
    private MesProTaskMapper taskMapper;
    @Resource
    private AdminUserMapper adminUserMapper;
    @Resource
    private MesMdAutoCodeRecordService autoCodeRecordService;
    @Resource
    private MesProFeedbackService feedbackService;
    @Resource
    private MesProFeedbackMapper feedbackMapper;
    @Resource
    private FeedbackScheduleLinkageGuard feedbackScheduleLinkageGuard;
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ThirdPartyFeedbackImportResult importWorkbook(MultipartFile file) {
        validateFile(file);
        byte[] fileBytes = getFileBytes(file);
        return importWorkbook(StrUtil.blankToDefault(file.getOriginalFilename(), "third-party-feedback.xlsx"), fileBytes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ThirdPartyFeedbackImportResult importDirectWorkReportWorkbook(MultipartFile file) {
        validateFile(file);
        byte[] fileBytes = getFileBytes(file);
        return importDirectWorkReportWorkbook(StrUtil.blankToDefault(file.getOriginalFilename(), "direct-work-report.xlsx"), fileBytes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ThirdPartyFeedbackImportResult simulateImportWorkbook(Integer processCount) {
        int targetProcessCount = validateSimulatedProcessCount(processCount);
        AdminUserDO currentUser = resolveCurrentUser();
        List<SimulatedFeedbackSource> sources = resolveSimulatedFeedbackSources(targetProcessCount);
        Collections.shuffle(sources);
        List<SimulatedFeedbackSource> selectedSources = sources.subList(0, targetProcessCount);
        String uniqueToken = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String sheetName = "模拟报工-" + uniqueToken;
        String fileName = "simulated-third-party-feedback-" + uniqueToken + ".xlsx";
        byte[] workbookBytes = buildSimulatedWorkbook(selectedSources, currentUser, sheetName);
        return importWorkbook(fileName, workbookBytes);
    }

    private ThirdPartyFeedbackImportResult importWorkbook(String sourceFileName, byte[] fileBytes) {
        if (fileBytes == null || fileBytes.length == 0) {
            throw exception(PRO_FEEDBACK_IMPORT_FILE_EMPTY);
        }
        ThirdPartyFeedbackExcelParser.ImportWorkbookTemplate template =
                parser.detectTemplate(new ByteArrayInputStream(fileBytes));
        if (template == ThirdPartyFeedbackExcelParser.ImportWorkbookTemplate.LI_PING_DIRECT_WORK_REPORT) {
            return importDirectWorkReportWorkbook(sourceFileName, fileBytes);
        }
        String sourceFileSha256 = sha256Hex(fileBytes);
        ThirdPartyFeedbackExcelParseResult parseResult = parser.parse(new ByteArrayInputStream(fileBytes));
        List<Long> importRecordIds = new ArrayList<>();
        for (ThirdPartyFeedbackExcelRow row : parseResult.rows()) {
            if (importRecordMapper.selectBySourceFingerprint(sourceFileSha256, row.sheetName(), row.rowNo()) != null) {
                throw exception(PRO_FEEDBACK_IMPORT_ROW_DUPLICATE, row.sheetName(), row.rowNo());
            }
            MesProFeedbackImportRecordDO record = MesProFeedbackImportRecordDO.builder()
                    .sourceFileName(StrUtil.blankToDefault(sourceFileName, "third-party-feedback.xlsx"))
                    .sourceFileSha256(sourceFileSha256)
                    .sheetName(row.sheetName())
                    .rowNo(row.rowNo())
                    .feedbackId(0L)
                    .attributionStatus(ATTRIBUTION_STATUS_PENDING)
                    .taskCode(row.taskCode())
                    .workOrderCode(row.workOrderCode())
                    .itemCode(row.itemCode())
                    .processCode(row.processCode())
                    .sourcePayloadJson(JsonUtils.toJsonString(toPayload(row)))
                    .scheduleOrderId(null)
                    .scheduleOrderProcessId(null)
                    .candidateCount(null)
                    .remark(buildTraceRemark(row))
                    .build();
            importRecordMapper.insert(record);
            importRecordIds.add(record.getId());
        }

        ThirdPartyFeedbackImportResult result = new ThirdPartyFeedbackImportResult();
        result.setSheetCount(parseResult.sheetCount());
        result.setImportedCount(importRecordIds.size());
        result.setPendingCount(importRecordIds.size());
        result.setSubmittedCount(0);
        result.setSkippedRows(0);
        result.setFeedbackCodes(List.of());
        result.setImportRecordIds(importRecordIds);
        return result;
    }

    private ThirdPartyFeedbackImportResult importDirectWorkReportWorkbook(String sourceFileName, byte[] fileBytes) {
        if (fileBytes == null || fileBytes.length == 0) {
            throw exception(PRO_FEEDBACK_IMPORT_FILE_EMPTY);
        }
        String sourceFileSha256 = sha256Hex(fileBytes);
        DirectWorkReportExcelParseResult parseResult = parser.parseLiPingDirectWorkReport(new ByteArrayInputStream(fileBytes));
        List<DirectWorkReportExcelRow> rows = parseResult.rows();
        if (rows.isEmpty()) {
            ThirdPartyFeedbackImportResult result = new ThirdPartyFeedbackImportResult();
            result.setSheetCount(parseResult.sheetCount());
            result.setImportedCount(0);
            result.setPendingCount(0);
            result.setSubmittedCount(0);
            result.setSkippedRows(parseResult.skippedRows());
            result.setFeedbackCodes(List.of());
            result.setImportRecordIds(List.of());
            result.setDirectWorkReportDetails(List.of());
            result.setDirectWorkReportSkipWarnings(List.of());
            return result;
        }
        Map<String, AdminUserDO> feedbackUserMap = loadFeedbackUsers(rows);
        List<ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning> directWorkReportSkipWarnings = new ArrayList<>();
        List<DirectWorkReportExcelRow> importableRows = new ArrayList<>();
        int skippedRows = parseResult.skippedRows();
        for (DirectWorkReportExcelRow row : rows) {
            if (!feedbackUserMap.containsKey(row.feedbackUserCode())) {
                skippedRows++;
                directWorkReportSkipWarnings.add(buildDirectWorkReportSkipWarning(row, null, null, null,
                        Collections.emptyMap(), "FEEDBACK_USER_NOT_FOUND", "报工人工号未匹配到系统用户，本行未创建报工。"));
                continue;
            }
            importableRows.add(row);
        }
        if (importableRows.isEmpty()) {
            ThirdPartyFeedbackImportResult result = new ThirdPartyFeedbackImportResult();
            result.setSheetCount(parseResult.sheetCount());
            result.setImportedCount(0);
            result.setPendingCount(0);
            result.setSubmittedCount(0);
            result.setSkippedRows(skippedRows);
            result.setFeedbackCodes(List.of());
            result.setImportRecordIds(List.of());
            result.setDirectWorkReportDetails(List.of());
            result.setDirectWorkReportSkipWarnings(directWorkReportSkipWarnings);
            return result;
        }
        UniqueWorkOrderLoadResult workOrderLoadResult = loadUniqueWorkOrders(importableRows);
        Map<String, MesProWorkOrderDO> workOrderMap = workOrderLoadResult.uniqueWorkOrders();
        List<DirectWorkReportExcelRow> rowsWithWorkOrder = new ArrayList<>();
        for (DirectWorkReportExcelRow row : importableRows) {
            if (!workOrderMap.containsKey(row.workOrderCode())) {
                skippedRows++;
                boolean duplicated = workOrderLoadResult.duplicatedCodes().contains(row.workOrderCode());
                directWorkReportSkipWarnings.add(buildDirectWorkReportSkipWarning(row, null, null, null,
                        Collections.emptyMap(), duplicated ? "WORK_ORDER_NOT_UNIQUE" : "WORK_ORDER_NOT_FOUND",
                        duplicated ? "生产订单号匹配到多个系统工单，无法唯一归属，本行未创建报工。"
                                : "生产工单未匹配到唯一系统工单，本行未创建报工。"));
                continue;
            }
            rowsWithWorkOrder.add(row);
        }
        importableRows = rowsWithWorkOrder;
        if (importableRows.isEmpty()) {
            ThirdPartyFeedbackImportResult result = new ThirdPartyFeedbackImportResult();
            result.setSheetCount(parseResult.sheetCount());
            result.setImportedCount(0);
            result.setPendingCount(0);
            result.setSubmittedCount(0);
            result.setSkippedRows(skippedRows);
            result.setFeedbackCodes(List.of());
            result.setImportRecordIds(List.of());
            result.setDirectWorkReportDetails(List.of());
            result.setDirectWorkReportSkipWarnings(directWorkReportSkipWarnings);
            return result;
        }
        Map<Long, MesMdItemDO> itemMap = loadWorkOrderItems(workOrderMap);
        Map<String, AdminUserDO> approveUserMap = loadApproveUsers(importableRows);
        UniqueScheduleOrderLoadResult scheduleOrderLoadResult = loadUniqueScheduleOrders(importableRows, workOrderMap);
        Map<Long, MesProScheduleOrderDO> scheduleOrderMap = scheduleOrderLoadResult.uniqueScheduleOrders();
        Map<Long, List<MesProScheduleOrderProcessDO>> processMap = loadScheduleProcesses(scheduleOrderMap);
        Map<Long, MesProScheduleOrderDO> scheduleOrderById = scheduleOrderMap.values().stream()
                .collect(Collectors.toMap(MesProScheduleOrderDO::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
        Map<Long, Long> scheduleProcessIdentityProcessIdMap =
                resolveScheduleProcessIdentityProcessIdMap(processMap, scheduleOrderById);
        Map<Long, MesProProcessDO> processDoMap = loadProcesses(processMap, scheduleProcessIdentityProcessIdMap);
        Map<Long, List<MesProTaskDO>> taskByScheduleProcessId = loadTaskByScheduleProcessId(processMap);
        Map<Long, MesMdWorkstationDO> workstationMap = loadWorkstations(taskByScheduleProcessId);
        Map<Long, Long> processIdentityMap = routeProcessService.getProcessIdentityMap(
                scheduleProcessIdentityProcessIdMap.values().stream()
                        .filter(id -> id != null && id > 0)
                        .distinct()
                        .toList());

        List<Long> importRecordIds = new ArrayList<>();
        List<String> feedbackCodes = new ArrayList<>();
        List<ThirdPartyFeedbackImportResult.DirectWorkReportDetail> directWorkReportDetails = new ArrayList<>();
        for (DirectWorkReportExcelRow row : importableRows) {
            DirectImportResolution resolution = resolveDirectImportTarget(row, workOrderMap, feedbackUserMap,
                    approveUserMap, scheduleOrderMap, processMap, processDoMap, taskByScheduleProcessId, itemMap,
                    processIdentityMap, workstationMap, scheduleProcessIdentityProcessIdMap,
                    scheduleOrderLoadResult.duplicatedWorkOrderIds());
            if (resolution.target() == null) {
                skippedRows++;
                if (resolution.skipWarning() != null) {
                    directWorkReportSkipWarnings.add(resolution.skipWarning());
                }
                continue;
            }
            DirectImportTarget target = resolution.target();
            MesProScheduleOrderProcessDO beforeProgress = target.scheduleOrderProcess();
            MesMdWorkstationDO workstation = workstationMap.get(target.task().getWorkstationId());
            if (workstation == null) {
                throw exception(PRO_FEEDBACK_IMPORT_TARGET_TASK_NOT_EXISTS, row.rowNo());
            }
            MesProFeedbackImportRecordDO record = buildDirectImportRecord(sourceFileName, sourceFileSha256, row,
                    null, null, 1, buildTraceRemark(row));
            importRecordMapper.insert(record);

            String feedbackCode = autoCodeRecordService.generateAutoCode(MesMdAutoCodeRuleCodeEnum.PRO_FEEDBACK_CODE.getCode());
            MesProFeedbackSaveReqVO req = buildDirectFeedbackReq(row, target, feedbackCode, record.getRemark());
            Long feedbackId = feedbackService.createFeedbackWithScheduleSnapshot(req);
            feedbackMapper.updateById(MesProFeedbackDO.builder()
                    .id(feedbackId)
                    .sourceImportRecordId(record.getId())
                    .build());
            feedbackService.submitFeedback(feedbackId, true);
            MesProScheduleOrderProcessDO afterProgress = scheduleOrderProcessMapper.selectById(target.scheduleOrderProcess().getId());
            if (afterProgress == null) {
                throw exception(PRO_FEEDBACK_IMPORT_TARGET_TASK_NOT_EXISTS, row.rowNo());
            }
            importRecordMapper.updateById(MesProFeedbackImportRecordDO.builder()
                    .id(record.getId())
                    .feedbackId(feedbackId)
                    .attributionStatus(ATTRIBUTION_STATUS_ATTRIBUTED)
                    .attributionTargetType(MesProFeedbackImportRecordDO.ATTRIBUTION_TARGET_TYPE_CURRENT_ORDER)
                    .scheduleOrderId(target.scheduleOrder().getId())
                    .scheduleOrderProcessId(target.scheduleOrderProcess().getId())
                    .build());
            importRecordIds.add(record.getId());
            feedbackCodes.add(feedbackCode);
            directWorkReportDetails.add(buildDirectWorkReportDetail(row, target, itemMap, workstation,
                    beforeProgress, afterProgress, feedbackCode, record.getId()));
            target.scheduleOrderProcess().setReportedQuantity(afterProgress.getReportedQuantity());
            target.scheduleOrderProcess().setProgressPercent(afterProgress.getProgressPercent());
            target.scheduleOrderProcess().setRemainingQuantity(afterProgress.getRemainingQuantity());
        }

        ThirdPartyFeedbackImportResult result = new ThirdPartyFeedbackImportResult();
        result.setSheetCount(parseResult.sheetCount());
        result.setImportedCount(importRecordIds.size());
        result.setPendingCount(0);
        result.setSubmittedCount(feedbackCodes.size());
        result.setSkippedRows(skippedRows);
        result.setFeedbackCodes(feedbackCodes);
        result.setImportRecordIds(importRecordIds);
        result.setDirectWorkReportDetails(directWorkReportDetails);
        result.setDirectWorkReportSkipWarnings(directWorkReportSkipWarnings);
        return result;
    }

    private MesProFeedbackImportRecordDO buildDirectImportRecord(String sourceFileName,
                                                                 String sourceFileSha256,
                                                                 DirectWorkReportExcelRow row,
                                                                 Long scheduleOrderId,
                                                                 Long scheduleOrderProcessId,
                                                                 Integer candidateCount,
                                                                 String remark) {
        ThirdPartyFeedbackImportPayload payload = toPayload(row);
        return MesProFeedbackImportRecordDO.builder()
                .sourceFileName(sourceFileName)
                .sourceFileSha256(sourceFileSha256)
                .sheetName(row.sheetName())
                .rowNo(row.rowNo())
                .feedbackId(0L)
                .attributionStatus(ATTRIBUTION_STATUS_PENDING)
                .taskCode(row.taskCode())
                .workOrderCode(row.workOrderCode())
                .itemCode(row.itemCode())
                .processCode(row.processCode())
                .sourcePayloadJson(JsonUtils.toJsonString(payload))
                .scheduleOrderId(scheduleOrderId)
                .scheduleOrderProcessId(scheduleOrderProcessId)
                .candidateCount(candidateCount)
                .remark(remark)
                .build();
    }

    private String buildFailedTraceRemark(DirectWorkReportExcelRow row) {
        return buildTraceRemark(row)
                + "；归属失败：缺少唯一可用的 taskId -> scheduleOrderProcessId -> scheduleOrderId -> workOrderId 链路，或剩余数量/报工人/审批人不满足归属条件";
    }

    private AdminUserDO resolveCurrentUser() {
        Long currentUserId = SecurityFrameworkUtils.getLoginUserId();
        if (currentUserId == null) {
            throw exception(PRO_FEEDBACK_SIMULATE_CURRENT_USER_NOT_EXISTS);
        }
        AdminUserDO currentUser = adminUserMapper.selectById(currentUserId);
        if (currentUser == null || StrUtil.isBlank(currentUser.getUsername())) {
            throw exception(PRO_FEEDBACK_SIMULATE_CURRENT_USER_NOT_EXISTS);
        }
        return currentUser;
    }

    private int validateSimulatedProcessCount(Integer processCount) {
        if (processCount == null
                || processCount < MIN_SIMULATED_PROCESS_COUNT
                || processCount > MAX_SIMULATED_PROCESS_COUNT) {
            throw exception(PRO_FEEDBACK_SIMULATE_PROCESS_COUNT_INVALID);
        }
        return processCount;
    }

    private List<SimulatedFeedbackSource> resolveSimulatedFeedbackSources(int processCount) {
        List<MesProScheduleOrderProcessDO> processList = scheduleOrderProcessMapper.selectList(
                new LambdaQueryWrapperX<MesProScheduleOrderProcessDO>()
                        .eq(MesProScheduleOrderProcessDO::getEnabled, Boolean.TRUE)
                        .gt(MesProScheduleOrderProcessDO::getRemainingQuantity, BigDecimal.ZERO)
                        .orderByDesc(MesProScheduleOrderProcessDO::getId));
        List<SimulatedFeedbackSource> result = new ArrayList<>();
        for (MesProScheduleOrderProcessDO scheduleOrderProcess : processList) {
            MesProScheduleOrderDO scheduleOrder = scheduleOrderMapper.selectById(scheduleOrderProcess.getScheduleOrderId());
            if (!isAttributable(scheduleOrder) || StrUtil.isBlank(scheduleOrder.getErpWorkOrderCode())) {
                continue;
            }
            MesProTaskDO task = resolveTargetTask(scheduleOrderProcess.getId());
            if (task == null || StrUtil.isBlank(task.getCode())) {
                continue;
            }
            MesProWorkOrderDO workOrder = workOrderMapper.selectById(scheduleOrder.getWorkOrderId());
            if (workOrder == null || workOrder.getProductId() == null) {
                continue;
            }
            MesMdItemDO item = itemMapper.selectById(workOrder.getProductId());
            if (item == null || StrUtil.isBlank(item.getCode())) {
                continue;
            }
            MesProProcessDO process = processMapper.selectById(scheduleOrderProcess.getProcessId());
            if (process == null || StrUtil.isBlank(process.getCode()) || StrUtil.isBlank(process.getName())) {
                continue;
            }
            result.add(new SimulatedFeedbackSource(scheduleOrder, scheduleOrderProcess, workOrder, item, process, task));
        }
        if (result.isEmpty()) {
            throw exception(PRO_FEEDBACK_SIMULATE_SOURCE_NOT_EXISTS);
        }
        if (result.size() < processCount) {
            throw exception(PRO_FEEDBACK_SIMULATE_SOURCE_NOT_ENOUGH, processCount, result.size());
        }
        return result;
    }

    private boolean isAttributable(MesProScheduleOrderDO scheduleOrder) {
        if (scheduleOrder == null) {
            return false;
        }
        Integer status = scheduleOrder.getStatus();
        return !java.util.Objects.equals(status, MesProScheduleOrderStatusEnum.CANCELED.getStatus())
                && !java.util.Objects.equals(status, MesProScheduleOrderStatusEnum.FINISHED.getStatus());
    }

    private MesProTaskDO resolveTargetTask(Long scheduleOrderProcessId) {
        List<MesProTaskScheduleExtDO> extList = taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(scheduleOrderProcessId));
        if (extList == null || extList.isEmpty()) {
            return null;
        }
        List<Long> taskIds = extList.stream().map(MesProTaskScheduleExtDO::getTaskId).distinct().toList();
        List<MesProTaskDO> tasks = taskIds.isEmpty() ? Collections.emptyList() : taskMapper.selectListByIds(taskIds);
        return tasks.isEmpty() ? null : tasks.get(0);
    }

    private byte[] buildSimulatedWorkbook(List<SimulatedFeedbackSource> sources, AdminUserDO currentUser, String sheetName) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet(sheetName);
            var header = sheet.createRow(0);
            for (String headerName : REQUIRED_HEADERS) {
                header.createCell(header.getPhysicalNumberOfCells()).setCellValue(headerName);
            }
            String userDisplayName = StrUtil.blankToDefault(currentUser.getNickname(), currentUser.getUsername());
            for (int index = 0; index < sources.size(); index++) {
                writeSimulatedWorkbookRow(sheet.createRow(index + 1), sources.get(index), currentUser, userDisplayName);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (Exception ex) {
            throw exception(PRO_FEEDBACK_SIMULATE_WORKBOOK_BUILD_FAILED, ex.getMessage());
        }
    }

    private void writeSimulatedWorkbookRow(org.apache.poi.ss.usermodel.Row row, SimulatedFeedbackSource source,
                                           AdminUserDO currentUser, String userDisplayName) {
        BigDecimal feedbackQuantity = resolveSimulatedFeedbackQuantity(source.scheduleOrderProcess());
        row.createCell(0).setCellValue(LocalDateTime.now().format(FEEDBACK_TIME_FORMATTER));
        row.createCell(1).setCellValue(currentUser.getUsername());
        row.createCell(2).setCellValue(userDisplayName);
        row.createCell(3).setCellValue(currentUser.getUsername());
        row.createCell(4).setCellValue(source.scheduleOrder().getErpWorkOrderCode());
        row.createCell(5).setCellValue("模拟报工");
        row.createCell(6).setCellValue(source.process().getName());
        row.createCell(7).setCellValue(source.task().getCode());
        row.createCell(8).setCellValue(source.item().getCode());
        row.createCell(9).setCellValue(StrUtil.blankToDefault(source.item().getName(), source.item().getCode()));
        row.createCell(10).setCellValue(StrUtil.blankToDefault(source.item().getSpecification(), ""));
        row.createCell(11).setCellValue("");
        row.createCell(12).setCellValue(source.process().getCode());
        row.createCell(13).setCellValue(source.process().getName());
        row.createCell(14).setCellValue("模拟报工");
        row.createCell(15).setCellValue(feedbackQuantity.toPlainString());
        row.createCell(24).setCellValue("模拟报工");
    }

    private BigDecimal resolveSimulatedFeedbackQuantity(MesProScheduleOrderProcessDO scheduleOrderProcess) {
        return BigDecimal.valueOf(ThreadLocalRandom.current()
                .nextInt(MIN_SIMULATED_FEEDBACK_QUANTITY, MAX_SIMULATED_FEEDBACK_QUANTITY + 1));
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

    private String buildTraceRemark(ThirdPartyFeedbackExcelRow row) {
        return StrUtil.format("third-party import file row: sheet={}, row={}, userName={}, resourceGroup={}, resource={}, mold={}, dept={}",
                row.sheetName(), row.rowNo(), row.feedbackUserName(), row.resourceGroup(), row.resourceName(), row.moldCode(), row.department());
    }

    private String buildTraceRemark(DirectWorkReportExcelRow row) {
        return StrUtil.format("direct work report import file row: sheet={}, row={}, userName={}, dept={}",
                row.sheetName(), row.rowNo(), row.feedbackUserName(), row.department());
    }

    private ThirdPartyFeedbackImportPayload toPayload(ThirdPartyFeedbackExcelRow row) {
        ThirdPartyFeedbackImportPayload payload = new ThirdPartyFeedbackImportPayload();
        payload.setSheetName(row.sheetName());
        payload.setRowNo(row.rowNo());
        payload.setFeedbackTime(row.feedbackTime());
        payload.setFeedbackUserCode(row.feedbackUserCode());
        payload.setFeedbackUserName(row.feedbackUserName());
        payload.setApproverName(row.approverName());
        payload.setWorkOrderCode(row.workOrderCode());
        payload.setResourceGroup(row.resourceGroup());
        payload.setResourceName(row.resourceName());
        payload.setTaskCode(row.taskCode());
        payload.setItemCode(row.itemCode());
        payload.setItemName(row.itemName());
        payload.setSpecification(row.specification());
        payload.setMoldCode(row.moldCode());
        payload.setProcessCode(row.processCode());
        payload.setProcessName(row.processName());
        payload.setDepartment(row.department());
        payload.setFeedbackQuantity(row.feedbackQuantity());
        return payload;
    }

    private ThirdPartyFeedbackImportPayload toPayload(DirectWorkReportExcelRow row) {
        ThirdPartyFeedbackImportPayload payload = new ThirdPartyFeedbackImportPayload();
        payload.setSheetName(row.sheetName());
        payload.setRowNo(row.rowNo());
        payload.setFeedbackTime(row.feedbackTime());
        payload.setFeedbackUserCode(row.feedbackUserCode());
        payload.setFeedbackUserName(row.feedbackUserName());
        payload.setApproverName(row.approverName());
        payload.setWorkOrderCode(row.workOrderCode());
        payload.setResourceGroup(row.department());
        payload.setResourceName(row.processName());
        payload.setTaskCode(row.taskCode());
        payload.setItemCode(row.itemCode());
        payload.setItemName(row.itemName());
        payload.setProcessCode(row.processCode());
        payload.setProcessName(row.processName());
        payload.setDepartment(row.department());
        payload.setFeedbackQuantity(row.feedbackQuantity());
        return payload;
    }

    private UniqueWorkOrderLoadResult loadUniqueWorkOrders(List<DirectWorkReportExcelRow> rows) {
        List<String> codes = rows.stream().map(DirectWorkReportExcelRow::workOrderCode).distinct().toList();
        Map<String, List<MesProWorkOrderDO>> grouped = workOrderMapper.selectListByCodes(codes).stream()
                .collect(Collectors.groupingBy(MesProWorkOrderDO::getCode, LinkedHashMap::new, Collectors.toList()));
        Map<String, MesProWorkOrderDO> result = new LinkedHashMap<>();
        Set<String> duplicatedCodes = grouped.entrySet().stream()
                .filter(entry -> entry.getValue().size() > 1)
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        for (DirectWorkReportExcelRow row : rows) {
            List<MesProWorkOrderDO> matches = grouped.getOrDefault(row.workOrderCode(), List.of());
            if (matches.isEmpty()) {
                continue;
            }
            if (matches.size() > 1) {
                continue;
            }
            result.put(row.workOrderCode(), matches.get(0));
        }
        return new UniqueWorkOrderLoadResult(result, duplicatedCodes);
    }

    private Map<Long, MesMdItemDO> loadWorkOrderItems(Map<String, MesProWorkOrderDO> workOrderMap) {
        List<Long> itemIds = workOrderMap.values().stream()
                .map(MesProWorkOrderDO::getProductId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (itemIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return itemMapper.selectListByIds(itemIds).stream()
                .collect(Collectors.toMap(MesMdItemDO::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
    }

    private Map<String, AdminUserDO> loadFeedbackUsers(List<DirectWorkReportExcelRow> rows) {
        List<String> codes = rows.stream().map(DirectWorkReportExcelRow::feedbackUserCode).distinct().toList();
        return adminUserMapper.selectListByUsernames(codes).stream()
                .collect(Collectors.toMap(AdminUserDO::getUsername, item -> item, (left, right) -> left, LinkedHashMap::new));
    }

    private Map<String, AdminUserDO> loadApproveUsers(List<DirectWorkReportExcelRow> rows) {
        List<String> approverNames = rows.stream().map(DirectWorkReportExcelRow::approverName).distinct().toList();
        Map<String, AdminUserDO> result = new LinkedHashMap<>();
        Map<String, List<AdminUserDO>> nicknameMap = adminUserMapper.selectListByNicknamesExact(approverNames).stream()
                .collect(Collectors.groupingBy(AdminUserDO::getNickname, LinkedHashMap::new, Collectors.toList()));
        for (DirectWorkReportExcelRow row : rows) {
            List<AdminUserDO> nicknameMatches = nicknameMap.getOrDefault(row.approverName(), List.of());
            if (nicknameMatches.size() != 1) {
                continue;
            }
            result.put(row.approverName(), nicknameMatches.get(0));
        }
        return result;
    }

    private UniqueScheduleOrderLoadResult loadUniqueScheduleOrders(List<DirectWorkReportExcelRow> rows,
                                                                   Map<String, MesProWorkOrderDO> workOrderMap) {
        if (workOrderMap.isEmpty()) {
            return new UniqueScheduleOrderLoadResult(Collections.emptyMap(), Collections.emptySet());
        }
        Map<Long, List<MesProScheduleOrderDO>> grouped = scheduleOrderMapper.selectEffectiveListByWorkOrderIds(
                        workOrderMap.values().stream().map(MesProWorkOrderDO::getId).distinct().toList()).stream()
                .collect(Collectors.groupingBy(MesProScheduleOrderDO::getWorkOrderId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, MesProScheduleOrderDO> result = new LinkedHashMap<>();
        Set<Long> duplicatedWorkOrderIds = grouped.entrySet().stream()
                .filter(entry -> entry.getValue().size() > 1)
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        for (DirectWorkReportExcelRow row : rows) {
            MesProWorkOrderDO workOrder = workOrderMap.get(row.workOrderCode());
            List<MesProScheduleOrderDO> matches = grouped.getOrDefault(workOrder.getId(), List.of());
            if (matches.isEmpty()) {
                continue;
            }
            if (matches.size() > 1) {
                continue;
            }
            result.put(workOrder.getId(), matches.get(0));
        }
        return new UniqueScheduleOrderLoadResult(result, duplicatedWorkOrderIds);
    }

    private Map<Long, List<MesProScheduleOrderProcessDO>> loadScheduleProcesses(Map<Long, MesProScheduleOrderDO> scheduleOrderMap) {
        if (scheduleOrderMap.isEmpty()) {
            return Collections.emptyMap();
        }
        return scheduleOrderProcessMapper.selectListByScheduleOrderIds(
                        scheduleOrderMap.values().stream().map(MesProScheduleOrderDO::getId).toList()).stream()
                .collect(Collectors.groupingBy(MesProScheduleOrderProcessDO::getScheduleOrderId,
                        LinkedHashMap::new, Collectors.toList()));
    }

    private Map<Long, Long> resolveScheduleProcessIdentityProcessIdMap(
            Map<Long, List<MesProScheduleOrderProcessDO>> processMap,
            Map<Long, MesProScheduleOrderDO> scheduleOrderById) {
        Map<Long, Long> result = new LinkedHashMap<>();
        for (MesProScheduleOrderProcessDO scheduleOrderProcess : processMap.values().stream().flatMap(List::stream).toList()) {
            if (scheduleOrderProcess.getId() == null) {
                continue;
            }
            MesProScheduleOrderDO scheduleOrder = scheduleOrderById.get(scheduleOrderProcess.getScheduleOrderId());
            Long identityProcessId = resolveScheduleProcessIdentityProcessId(scheduleOrderProcess, scheduleOrder);
            if (identityProcessId != null) {
                result.put(scheduleOrderProcess.getId(), identityProcessId);
            }
        }
        return result;
    }

    private Long resolveScheduleProcessIdentityProcessId(MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                         MesProScheduleOrderDO scheduleOrder) {
        if (scheduleOrderProcess.getRouteProcessId() == null) {
            return scheduleOrderProcess.getProcessId();
        }
        Long routeId = scheduleOrder == null ? null : scheduleOrder.getRouteId();
        MesProRouteProcessDO routeProcess = routeProcessService.resolveFrozenRouteProcess(
                scheduleOrderProcess.getRouteProcessId(), routeId, scheduleOrderProcess.getProcessId());
        return routeProcess.getProcessId();
    }

    private Map<Long, MesProProcessDO> loadProcesses(Map<Long, List<MesProScheduleOrderProcessDO>> processMap,
                                                     Map<Long, Long> scheduleProcessIdentityProcessIdMap) {
        List<Long> processIds = processMap.values().stream()
                .flatMap(List::stream)
                .flatMap(process -> java.util.stream.Stream.of(
                        process.getProcessId(),
                        scheduleProcessIdentityProcessIdMap.get(process.getId())))
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
        if (processIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return processMapper.selectListByIds(processIds).stream()
                .collect(Collectors.toMap(MesProProcessDO::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
    }

    private Map<Long, List<MesProTaskDO>> loadTaskByScheduleProcessId(Map<Long, List<MesProScheduleOrderProcessDO>> processMap) {
        List<Long> scheduleProcessIds = processMap.values().stream()
                .flatMap(List::stream)
                .map(MesProScheduleOrderProcessDO::getId)
                .distinct()
                .toList();
        List<MesProTaskScheduleExtDO> extList = taskScheduleExtMapper.selectListByScheduleOrderProcessIds(scheduleProcessIds);
        Map<Long, MesProTaskDO> taskMap = taskMapper.selectListByIds(extList.stream().map(MesProTaskScheduleExtDO::getTaskId).distinct().toList()).stream()
                .filter(task -> !MesProTaskStatusEnum.isEndStatus(task.getStatus()))
                .collect(Collectors.toMap(MesProTaskDO::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
        Map<Long, List<MesProTaskDO>> result = new LinkedHashMap<>();
        for (MesProTaskScheduleExtDO ext : extList) {
            MesProTaskDO task = taskMap.get(ext.getTaskId());
            if (task != null) {
                result.computeIfAbsent(ext.getScheduleOrderProcessId(), key -> new ArrayList<>()).add(task);
            }
        }
        return result;
    }

    private Map<Long, MesMdWorkstationDO> loadWorkstations(Map<Long, List<MesProTaskDO>> taskByScheduleProcessId) {
        List<Long> workstationIds = taskByScheduleProcessId.values().stream()
                .flatMap(List::stream)
                .map(MesProTaskDO::getWorkstationId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (workstationIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return workstationMapper.selectBatchIds(workstationIds).stream()
                .collect(Collectors.toMap(MesMdWorkstationDO::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
    }

    private ThirdPartyFeedbackImportResult.DirectWorkReportDetail buildDirectWorkReportDetail(DirectWorkReportExcelRow row,
                                                                                              DirectImportTarget target,
                                                                                              Map<Long, MesMdItemDO> itemMap,
                                                                                              MesMdWorkstationDO workstation,
                                                                                              MesProScheduleOrderProcessDO beforeProgress,
                                                                                              MesProScheduleOrderProcessDO afterProgress,
                                                                                              String feedbackCode,
                                                                                              Long importRecordId) {
        MesMdItemDO item = itemMap.get(target.workOrder().getProductId());
        ThirdPartyFeedbackImportResult.DirectWorkReportDetail detail = new ThirdPartyFeedbackImportResult.DirectWorkReportDetail();
        detail.setWorkOrderCode(target.workOrder().getCode());
        detail.setScheduleOrderCode(target.scheduleOrder().getCode());
        detail.setProductCode(item == null ? row.itemCode() : item.getCode());
        detail.setProductName(item == null ? row.itemName() : item.getName());
        detail.setWorkstationCode(workstation.getCode());
        detail.setWorkstationName(workstation.getName());
        detail.setProcessCode(StrUtil.blankToDefault(beforeProgress.getProcessCode(), row.processCode()));
        detail.setProcessName(StrUtil.blankToDefault(beforeProgress.getProcessName(), row.processName()));
        fillDirectWorkReportSourceDetail(detail, row);
        detail.setAttributionStatus(ATTRIBUTION_STATUS_ATTRIBUTED);
        detail.setFeedbackQuantity(row.feedbackQuantity());
        detail.setBeforeReportedQuantity(defaultZero(beforeProgress.getReportedQuantity()));
        detail.setAfterReportedQuantity(defaultZero(afterProgress.getReportedQuantity()));
        detail.setReportedQuantityDelta(detail.getAfterReportedQuantity().subtract(detail.getBeforeReportedQuantity()));
        detail.setBeforeProgressPercent(clampProgressPercent(beforeProgress.getProgressPercent()));
        detail.setAfterProgressPercent(clampProgressPercent(afterProgress.getProgressPercent()));
        detail.setProgressDeltaPercent(detail.getAfterProgressPercent().subtract(detail.getBeforeProgressPercent()));
        detail.setFeedbackCode(feedbackCode);
        detail.setImportRecordId(importRecordId);
        return detail;
    }

    private void fillDirectWorkReportSourceDetail(ThirdPartyFeedbackImportResult.DirectWorkReportDetail detail,
                                                  DirectWorkReportExcelRow row) {
        detail.setSheetName(row.sheetName());
        detail.setRowNo(row.rowNo());
        detail.setWorkOrderCode(row.workOrderCode());
        detail.setProcessCode(row.processCode());
        detail.setProcessName(row.processName());
        detail.setFeedbackUserCode(row.feedbackUserCode());
        detail.setFeedbackUserName(row.feedbackUserName());
        detail.setApproverName(row.approverName());
    }

    private ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning buildDirectWorkReportSkipWarning(
            DirectWorkReportExcelRow row,
            MesProWorkOrderDO workOrder,
            MesProScheduleOrderDO scheduleOrder,
            MesProScheduleOrderProcessDO scheduleOrderProcess,
            Map<Long, MesMdItemDO> itemMap,
            String reasonCode,
            String reason) {
        MesMdItemDO item = workOrder == null ? null : itemMap.get(workOrder.getProductId());
        ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning warning = new ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning();
        warning.setSheetName(row.sheetName());
        warning.setRowNo(row.rowNo());
        warning.setWorkOrderCode(workOrder == null ? row.workOrderCode() : workOrder.getCode());
        warning.setScheduleOrderCode(scheduleOrder == null ? null : scheduleOrder.getCode());
        warning.setProductCode(item == null ? row.itemCode() : item.getCode());
        warning.setProductName(item == null ? row.itemName() : item.getName());
        warning.setProcessCode(scheduleOrderProcess == null ? row.processCode()
                : StrUtil.blankToDefault(scheduleOrderProcess.getProcessCode(), row.processCode()));
        warning.setProcessName(scheduleOrderProcess == null ? row.processName()
                : StrUtil.blankToDefault(scheduleOrderProcess.getProcessName(), row.processName()));
        warning.setFeedbackUserCode(row.feedbackUserCode());
        warning.setFeedbackUserName(row.feedbackUserName());
        warning.setApproverName(row.approverName());
        warning.setFeedbackQuantity(row.feedbackQuantity());
        if (scheduleOrderProcess != null) {
            warning.setReportedQuantity(defaultZero(scheduleOrderProcess.getReportedQuantity()));
            warning.setRemainingQuantity(defaultZero(scheduleOrderProcess.getRemainingQuantity()));
            warning.setProgressPercent(clampProgressPercent(scheduleOrderProcess.getProgressPercent()));
        }
        warning.setReasonCode(reasonCode);
        warning.setReason(reason);
        return warning;
    }

    private ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning buildFullyReportedSkipWarning(
            DirectWorkReportExcelRow row,
            MesProWorkOrderDO workOrder,
            MesProScheduleOrderDO scheduleOrder,
            MesProScheduleOrderProcessDO scheduleOrderProcess,
            Map<Long, MesMdItemDO> itemMap) {
        ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning warning = buildDirectWorkReportSkipWarning(row,
                workOrder, scheduleOrder, scheduleOrderProcess, itemMap,
                "FULLY_REPORTED", "已报满，当前工序剩余数量为 0，本行未创建报工。");
        return warning;
    }

    private ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning buildActiveTaskMissingSkipWarning(
            DirectWorkReportExcelRow row,
            MesProWorkOrderDO workOrder,
            MesProScheduleOrderDO scheduleOrder,
            MesProScheduleOrderProcessDO scheduleOrderProcess,
            Map<Long, MesMdItemDO> itemMap) {
        return buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder, scheduleOrderProcess, itemMap,
                "ACTIVE_TASK_NOT_FOUND", "未找到唯一可归属的正式活动任务，本行未创建报工。");
    }

    private ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning buildRemainingNotEnoughSkipWarning(
            DirectWorkReportExcelRow row,
            MesProWorkOrderDO workOrder,
            MesProScheduleOrderDO scheduleOrder,
            MesProScheduleOrderProcessDO scheduleOrderProcess,
            Map<Long, MesMdItemDO> itemMap) {
        return buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder, scheduleOrderProcess, itemMap,
                "REMAINING_NOT_ENOUGH", "本次报工数量超过剩余数量，本行未创建报工。");
    }

    private BigDecimal defaultZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private boolean isFullyReported(MesProScheduleOrderProcessDO scheduleOrderProcess) {
        return defaultZero(scheduleOrderProcess.getRemainingQuantity()).compareTo(BigDecimal.ZERO) <= 0
                || clampProgressPercent(scheduleOrderProcess.getProgressPercent()).compareTo(new BigDecimal("100.000000")) >= 0;
    }

    private BigDecimal clampProgressPercent(BigDecimal value) {
        BigDecimal progressPercent = defaultZero(value).setScale(6, java.math.RoundingMode.HALF_UP);
        if (progressPercent.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO.setScale(6);
        }
        BigDecimal maxProgressPercent = new BigDecimal("100.000000");
        if (progressPercent.compareTo(maxProgressPercent) > 0) {
            return maxProgressPercent;
        }
        return progressPercent;
    }

    private DirectImportResolution resolveDirectImportTarget(DirectWorkReportExcelRow row,
                                                             Map<String, MesProWorkOrderDO> workOrderMap,
                                                             Map<String, AdminUserDO> feedbackUserMap,
                                                             Map<String, AdminUserDO> approveUserMap,
                                                             Map<Long, MesProScheduleOrderDO> scheduleOrderMap,
                                                              Map<Long, List<MesProScheduleOrderProcessDO>> processMap,
                                                              Map<Long, MesProProcessDO> processDoMap,
                                                              Map<Long, List<MesProTaskDO>> taskByScheduleProcessId,
                                                              Map<Long, MesMdItemDO> itemMap,
                                                               Map<Long, Long> processIdentityMap,
                                                               Map<Long, MesMdWorkstationDO> workstationMap,
                                                               Map<Long, Long> scheduleProcessIdentityProcessIdMap,
                                                               Set<Long> duplicatedScheduleWorkOrderIds) {
        MesProWorkOrderDO workOrder = workOrderMap.get(row.workOrderCode());
        if (workOrder == null) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, null, null, null, itemMap,
                    "WORK_ORDER_NOT_FOUND", "生产工单未匹配到唯一系统工单，本行未创建报工。"));
        }
        MesProScheduleOrderDO scheduleOrder = scheduleOrderMap.get(workOrder.getId());
        if (scheduleOrder == null) {
            boolean duplicated = duplicatedScheduleWorkOrderIds.contains(workOrder.getId());
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, null, null, itemMap,
                    duplicated ? "SCHEDULE_ORDER_NOT_UNIQUE" : "SCHEDULE_ORDER_NOT_FOUND",
                    duplicated ? "生产工单存在多个有效排产工单，无法唯一归属，本行未创建报工。"
                            : "生产工单尚未生成有效排产工单，本行未创建报工。"));
        }
        List<MesProScheduleOrderProcessDO> processCodeCandidates = processMap.getOrDefault(scheduleOrder.getId(), List.of()).stream()
                .filter(process -> Boolean.TRUE.equals(process.getEnabled()))
                .filter(process -> {
                    Long identityProcessId = scheduleProcessIdentityProcessIdMap.getOrDefault(
                            process.getId(), process.getProcessId());
                    MesProProcessDO processDO = processDoMap.get(identityProcessId);
                    return (processDO != null && StrUtil.equals(processDO.getCode(), row.processCode()))
                            || StrUtil.equals(process.getProcessCode(), row.processCode());
                })
                .toList();
        if (processCodeCandidates.isEmpty()) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder, null,
                    itemMap, "PROCESS_NOT_FOUND", "排产工单未找到启用且工序编码匹配的工序，本行未创建报工。"));
        }
        List<MesProScheduleOrderProcessDO> candidates = processCodeCandidates.stream()
                .filter(process -> isEnabledScheduleRouteProcess(scheduleOrder, process))
                .toList();
        if (candidates.isEmpty()) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder,
                    processCodeCandidates.get(0), itemMap, "PROCESS_NOT_ENABLED",
                    "排产工艺路线未启用该工序，本行未创建报工。"));
        }
        if (candidates.size() > 1) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder,
                    candidates.get(0), itemMap, "PROCESS_NOT_UNIQUE",
                    "排产工单存在多个可匹配工序，无法唯一归属，本行未创建报工。"));
        }
        MesProScheduleOrderProcessDO scheduleOrderProcess = candidates.get(0);
        Optional<MesProTaskDO> rowTaskOptional = resolveUniqueTaskForScheduleProcess(row, workOrder, scheduleOrderProcess,
                taskByScheduleProcessId, processIdentityMap, workstationMap, scheduleProcessIdentityProcessIdMap);
        if (rowTaskOptional.isEmpty()) {
            return DirectImportResolution.skip(buildActiveTaskMissingSkipWarning(row, workOrder, scheduleOrder,
                    scheduleOrderProcess, itemMap));
        }
        MesProTaskDO rowTask = rowTaskOptional.get();
        MesMdItemDO workOrderItem = itemMap.get(workOrder.getProductId());
        if (workOrder.getProductId() == null || workOrderItem == null) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder,
                    scheduleOrderProcess, itemMap, "PRODUCT_NOT_FOUND",
                    "生产工单产品未找到系统产品资料，本行未创建报工。"));
        }
        if (!StrUtil.equals(row.itemCode(), workOrderItem.getCode())) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder,
                    scheduleOrderProcess, itemMap, "PRODUCT_CODE_MISMATCH",
                    "Excel 产品代码与生产工单产品代码不一致，本行未创建报工。"));
        }
        if (!Objects.equals(rowTask.getItemId(), workOrder.getProductId())) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder,
                    scheduleOrderProcess, itemMap, "TASK_PRODUCT_MISMATCH",
                    "活动任务产品与生产工单产品不一致，本行未创建报工。"));
        }
        Long scheduleProcessIdentityProcessId = scheduleProcessIdentityProcessIdMap.getOrDefault(
                scheduleOrderProcess.getId(), scheduleOrderProcess.getProcessId());
        if (!isSameProcessIdentity(rowTask.getProcessId(), scheduleProcessIdentityProcessId, processIdentityMap)) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder,
                    scheduleOrderProcess, itemMap, "PROCESS_IDENTITY_MISMATCH",
                    "活动任务工序与排产工序身份不一致，本行未创建报工。"));
        }
        if (!feedbackScheduleLinkageGuard.validateDirectImportAttributionChain(workOrder, rowTask,
                scheduleOrder, scheduleOrderProcess, row.feedbackQuantity())) {
            if (isFullyReported(scheduleOrderProcess)) {
                return DirectImportResolution.skip(buildFullyReportedSkipWarning(row, workOrder, scheduleOrder,
                        scheduleOrderProcess, itemMap));
            }
            return DirectImportResolution.skip(buildRemainingNotEnoughSkipWarning(row, workOrder, scheduleOrder,
                    scheduleOrderProcess, itemMap));
        }
        AdminUserDO feedbackUser = feedbackUserMap.get(row.feedbackUserCode());
        AdminUserDO approveUser = approveUserMap.get(row.approverName());
        if (feedbackUser == null) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder,
                    scheduleOrderProcess, itemMap, "FEEDBACK_USER_NOT_FOUND",
                    "报工人工号未匹配到系统用户，本行未创建报工。"));
        }
        if (approveUser == null) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder,
                    scheduleOrderProcess, itemMap, "APPROVE_USER_NOT_FOUND",
                    "工段长未唯一匹配到审批用户，本行未创建报工。"));
        }
        if (row.feedbackQuantity() == null || row.feedbackQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            return DirectImportResolution.skip(buildDirectWorkReportSkipWarning(row, workOrder, scheduleOrder,
                    scheduleOrderProcess, itemMap, "FEEDBACK_QUANTITY_INVALID",
                    "报工数量必须大于 0，本行未创建报工。"));
        }
        return DirectImportResolution.target(
                new DirectImportTarget(workOrder, rowTask, scheduleOrder, scheduleOrderProcess,
                        scheduleProcessIdentityProcessId, feedbackUser, approveUser));
    }

    private boolean isEnabledScheduleRouteProcess(MesProScheduleOrderDO scheduleOrder,
                                                  MesProScheduleOrderProcessDO scheduleOrderProcess) {
        if (scheduleOrder.getRouteId() == null || scheduleOrderProcess.getRouteProcessId() == null) {
            return false;
        }
        MesProRouteFlowConfigDO routeFlowConfig = routeFlowConfigMapper.selectByRouteIdAndUseType(
                scheduleOrder.getRouteId(), MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        if (!MesProRouteFlowContextMatcher.isEnabledFlowContext(
                routeFlowConfig, scheduleOrder.getRouteId(), MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())) {
            return false;
        }
        Long frozenRouteProcessId = routeProcessService.resolveFrozenRouteProcess(
                scheduleOrderProcess.getRouteProcessId(), scheduleOrder.getRouteId(),
                scheduleOrderProcess.getProcessId()).getId();
        MesProRouteFlowProcessConfigDO processConfig = routeFlowProcessConfigMapper.selectByRouteProcessIdAndUseType(
                frozenRouteProcessId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        return MesProRouteFlowContextMatcher.isProcessConfigOwnedBy(
                routeFlowConfig, processConfig, scheduleOrder.getRouteId(),
                MesProRouteFlowConfigTypeEnum.SCHEDULE.getType())
                && Boolean.TRUE.equals(processConfig.getEnabled());
    }

    private Optional<MesProTaskDO> resolveUniqueTaskForScheduleProcess(DirectWorkReportExcelRow row,
                                                                        MesProWorkOrderDO workOrder,
                                                                        MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                                        Map<Long, List<MesProTaskDO>> taskByScheduleProcessId,
                                                                        Map<Long, Long> processIdentityMap,
                                                                        Map<Long, MesMdWorkstationDO> workstationMap,
                                                                        Map<Long, Long> scheduleProcessIdentityProcessIdMap) {
        Long scheduleProcessIdentityProcessId = scheduleProcessIdentityProcessIdMap.getOrDefault(
                scheduleOrderProcess.getId(), scheduleOrderProcess.getProcessId());
        List<MesProTaskDO> tasks = taskByScheduleProcessId.getOrDefault(scheduleOrderProcess.getId(), List.of()).stream()
                .filter(task -> Objects.equals(task.getWorkOrderId(), workOrder.getId()))
                .filter(task -> isSameProcessIdentity(task.getProcessId(), scheduleProcessIdentityProcessId, processIdentityMap))
                .filter(task -> task.getWorkstationId() != null && workstationMap.containsKey(task.getWorkstationId()))
                .toList();
        if (tasks.isEmpty()) {
            return Optional.empty();
        }
        List<MesProTaskDO> taskCodeMatches = tasks.stream()
                .filter(task -> StrUtil.equals(task.getCode(), row.taskCode()))
                .toList();
        if (taskCodeMatches.size() == 1) {
            return Optional.of(taskCodeMatches.get(0));
        }
        if (taskCodeMatches.size() > 1) {
            return Optional.empty();
        }
        return tasks.stream()
                .sorted((left, right) -> {
                    BigDecimal leftQuantity = left.getQuantity() == null ? BigDecimal.ZERO : left.getQuantity();
                    BigDecimal rightQuantity = right.getQuantity() == null ? BigDecimal.ZERO : right.getQuantity();
                    int quantityCompare = rightQuantity.compareTo(leftQuantity);
                    if (quantityCompare != 0) {
                        return quantityCompare;
                    }
                    Long leftId = left.getId() == null ? Long.MAX_VALUE : left.getId();
                    Long rightId = right.getId() == null ? Long.MAX_VALUE : right.getId();
                    return leftId.compareTo(rightId);
                })
                .findFirst();
    }

    private boolean isSameProcessIdentity(Long sourceProcessId, Long targetProcessId, Map<Long, Long> processIdentityMap) {
        if (sourceProcessId == null || targetProcessId == null) {
            return false;
        }
        Long normalizedSourceProcessId = processIdentityMap.getOrDefault(sourceProcessId, sourceProcessId);
        Long normalizedTargetProcessId = processIdentityMap.getOrDefault(targetProcessId, targetProcessId);
        return Objects.equals(normalizedSourceProcessId, normalizedTargetProcessId);
    }

    private MesProFeedbackSaveReqVO buildDirectFeedbackReq(DirectWorkReportExcelRow row,
                                                           DirectImportTarget target,
                                                           String feedbackCode,
                                                           String remark) {
        if (row.feedbackQuantity() == null || row.feedbackQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PRO_FEEDBACK_QUANTITY_MUST_POSITIVE);
        }
        MesProFeedbackSaveReqVO req = new MesProFeedbackSaveReqVO();
        req.setCode(feedbackCode);
        req.setType(MesProFeedbackTypeEnum.SELF.getType());
        req.setWorkstationId(target.task().getWorkstationId());
        req.setRouteId(target.task().getRouteId());
        req.setProcessId(target.scheduleProcessIdentityProcessId());
        req.setWorkOrderId(target.task().getWorkOrderId());
        req.setTaskId(target.task().getId());
        req.setItemId(target.task().getItemId());
        req.setScheduledQuantity(target.task().getQuantity());
        req.setFeedbackQuantity(row.feedbackQuantity());
        req.setFeedbackUserId(target.feedbackUser().getId());
        req.setFeedbackTime(row.feedbackTime());
        req.setApproveUserId(target.approveUser().getId());
        req.setRemark(remark);
        req.setQualifiedQuantity(row.feedbackQuantity());
        req.setUnqualifiedQuantity(BigDecimal.ZERO);
        req.setUncheckQuantity(BigDecimal.ZERO);
        req.setLaborScrapQuantity(BigDecimal.ZERO);
        req.setMaterialScrapQuantity(BigDecimal.ZERO);
        req.setOtherScrapQuantity(BigDecimal.ZERO);
        req.setScheduleOrderId(target.scheduleOrder().getId());
        req.setScheduleOrderProcessId(target.scheduleOrderProcess().getId());
        return req;
    }

    private record SimulatedFeedbackSource(MesProScheduleOrderDO scheduleOrder,
                                           MesProScheduleOrderProcessDO scheduleOrderProcess,
                                           MesProWorkOrderDO workOrder,
                                           MesMdItemDO item,
                                           MesProProcessDO process,
                                           MesProTaskDO task) {
    }

    private record UniqueWorkOrderLoadResult(Map<String, MesProWorkOrderDO> uniqueWorkOrders,
                                             Set<String> duplicatedCodes) {
    }

    private record UniqueScheduleOrderLoadResult(Map<Long, MesProScheduleOrderDO> uniqueScheduleOrders,
                                                 Set<Long> duplicatedWorkOrderIds) {
    }

    private record DirectImportTarget(MesProWorkOrderDO workOrder,
                                      MesProTaskDO task,
                                      MesProScheduleOrderDO scheduleOrder,
                                      MesProScheduleOrderProcessDO scheduleOrderProcess,
                                      Long scheduleProcessIdentityProcessId,
                                      AdminUserDO feedbackUser,
                                      AdminUserDO approveUser) {
    }

    private record DirectImportResolution(DirectImportTarget target,
                                          ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning skipWarning) {

        private static DirectImportResolution empty() {
            return new DirectImportResolution(null, null);
        }

        private static DirectImportResolution target(DirectImportTarget target) {
            return new DirectImportResolution(target, null);
        }

        private static DirectImportResolution skip(ThirdPartyFeedbackImportResult.DirectWorkReportSkipWarning warning) {
            return new DirectImportResolution(null, warning);
        }
    }
}
