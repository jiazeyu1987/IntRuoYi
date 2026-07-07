package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProTaskScheduleExtDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackImportRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseProcessConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProTaskScheduleExtMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.md.autocode.MesMdAutoCodeRuleCodeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProFeedbackTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteUseTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProTaskStatusEnum;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.MesProFeedbackSaveReqVO;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.pro.feedback.MesProFeedbackService;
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
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_ATTRIBUTED;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_PENDING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_APPROVER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_APPROVER_NOT_UNIQUE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_DIRECT_MATCH_FAILED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_DIRECT_MATCH_NOT_UNIQUE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FEEDBACK_USER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_ROW_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_ITEM_MISMATCH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_MISMATCH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_TARGET_TASK_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_QUANTITY_MUST_POSITIVE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_CURRENT_USER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_PROCESS_COUNT_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_SOURCE_NOT_ENOUGH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_SOURCE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_WORKBOOK_BUILD_FAILED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_WORK_ORDER_NOT_EXISTS;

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
    private MesProProcessMapper processMapper;
    @Resource
    private MesProRouteUseConfigMapper routeUseConfigMapper;
    @Resource
    private MesProRouteUseProcessConfigMapper routeUseProcessConfigMapper;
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
            return result;
        }
        validateDirectRowsNoDuplicateFingerprint(sourceFileSha256, rows);
        Map<String, AdminUserDO> feedbackUserMap = loadFeedbackUsers(rows);
        List<DirectWorkReportExcelRow> importableRows = rows.stream()
                .filter(row -> feedbackUserMap.containsKey(row.feedbackUserCode()))
                .toList();
        int skippedRows = parseResult.skippedRows() + rows.size() - importableRows.size();
        if (importableRows.isEmpty()) {
            ThirdPartyFeedbackImportResult result = new ThirdPartyFeedbackImportResult();
            result.setSheetCount(parseResult.sheetCount());
            result.setImportedCount(0);
            result.setPendingCount(0);
            result.setSubmittedCount(0);
            result.setSkippedRows(skippedRows);
            result.setFeedbackCodes(List.of());
            result.setImportRecordIds(List.of());
            return result;
        }
        Map<String, MesProWorkOrderDO> workOrderMap = loadUniqueWorkOrders(importableRows);
        Map<Long, MesMdItemDO> itemMap = loadWorkOrderItems(workOrderMap);
        Map<String, AdminUserDO> approveUserMap = loadApproveUsers(importableRows);
        Map<Long, MesProScheduleOrderDO> scheduleOrderMap = loadUniqueScheduleOrders(importableRows, workOrderMap);
        Map<Long, List<MesProScheduleOrderProcessDO>> processMap = loadScheduleProcesses(scheduleOrderMap);
        Map<Long, MesProProcessDO> processDoMap = loadProcesses(processMap);
        Map<Long, List<MesProTaskDO>> taskByScheduleProcessId = loadTaskByScheduleProcessId(processMap);

        List<Long> importRecordIds = new ArrayList<>();
        List<String> feedbackCodes = new ArrayList<>();
        for (DirectWorkReportExcelRow row : importableRows) {
            DirectImportTarget target = resolveDirectImportTarget(row, workOrderMap, feedbackUserMap,
                    approveUserMap, scheduleOrderMap, processMap, processDoMap, taskByScheduleProcessId, itemMap);
            if (importRecordMapper.selectBySourceFingerprint(sourceFileSha256, row.sheetName(), row.rowNo()) != null) {
                throw exception(PRO_FEEDBACK_IMPORT_ROW_DUPLICATE, row.sheetName(), row.rowNo());
            }
            ThirdPartyFeedbackImportPayload payload = toPayload(row);
            MesProFeedbackImportRecordDO record = MesProFeedbackImportRecordDO.builder()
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
                    .scheduleOrderId(null)
                    .scheduleOrderProcessId(null)
                    .candidateCount(1)
                    .remark(buildTraceRemark(row))
                    .build();
            importRecordMapper.insert(record);

            String feedbackCode = autoCodeRecordService.generateAutoCode(MesMdAutoCodeRuleCodeEnum.PRO_FEEDBACK_CODE.getCode());
            MesProFeedbackSaveReqVO req = buildDirectFeedbackReq(row, target, feedbackCode, record.getRemark());
            Long feedbackId = feedbackService.createFeedbackWithScheduleSnapshot(req);
            feedbackMapper.updateById(MesProFeedbackDO.builder()
                    .id(feedbackId)
                    .sourceImportRecordId(record.getId())
                    .build());
            feedbackService.submitFeedback(feedbackId, true);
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
        }

        ThirdPartyFeedbackImportResult result = new ThirdPartyFeedbackImportResult();
        result.setSheetCount(parseResult.sheetCount());
        result.setImportedCount(importableRows.size());
        result.setPendingCount(0);
        result.setSubmittedCount(importableRows.size());
        result.setSkippedRows(skippedRows);
        result.setFeedbackCodes(feedbackCodes);
        result.setImportRecordIds(importRecordIds);
        return result;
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

    private void validateDirectRowsNoDuplicateFingerprint(String sourceFileSha256, List<DirectWorkReportExcelRow> rows) {
        for (DirectWorkReportExcelRow row : rows) {
            if (importRecordMapper.selectBySourceFingerprint(sourceFileSha256, row.sheetName(), row.rowNo()) != null) {
                throw exception(PRO_FEEDBACK_IMPORT_ROW_DUPLICATE, row.sheetName(), row.rowNo());
            }
        }
    }

    private Map<String, MesProWorkOrderDO> loadUniqueWorkOrders(List<DirectWorkReportExcelRow> rows) {
        List<String> codes = rows.stream().map(DirectWorkReportExcelRow::workOrderCode).distinct().toList();
        Map<String, List<MesProWorkOrderDO>> grouped = workOrderMapper.selectListByCodes(codes).stream()
                .collect(Collectors.groupingBy(MesProWorkOrderDO::getCode, LinkedHashMap::new, Collectors.toList()));
        Map<String, MesProWorkOrderDO> result = new LinkedHashMap<>();
        for (DirectWorkReportExcelRow row : rows) {
            List<MesProWorkOrderDO> matches = grouped.getOrDefault(row.workOrderCode(), List.of());
            if (matches.isEmpty()) {
                throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_FAILED, row.rowNo(), "生产订单不存在：" + row.workOrderCode());
            }
            if (matches.size() > 1) {
                throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_NOT_UNIQUE, row.rowNo(), "生产订单");
            }
            result.put(row.workOrderCode(), matches.get(0));
        }
        return result;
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
            if (nicknameMatches.isEmpty()) {
                throw exception(PRO_FEEDBACK_IMPORT_APPROVER_NOT_EXISTS, row.sheetName(), row.rowNo(), row.approverName());
            }
            if (nicknameMatches.size() > 1) {
                throw exception(PRO_FEEDBACK_IMPORT_APPROVER_NOT_UNIQUE, row.sheetName(), row.rowNo(), row.approverName());
            }
            result.put(row.approverName(), nicknameMatches.get(0));
        }
        return result;
    }

    private Map<Long, MesProScheduleOrderDO> loadUniqueScheduleOrders(List<DirectWorkReportExcelRow> rows,
                                                                     Map<String, MesProWorkOrderDO> workOrderMap) {
        Map<Long, List<MesProScheduleOrderDO>> grouped = scheduleOrderMapper.selectEffectiveListByWorkOrderIds(
                        workOrderMap.values().stream().map(MesProWorkOrderDO::getId).distinct().toList()).stream()
                .collect(Collectors.groupingBy(MesProScheduleOrderDO::getWorkOrderId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, MesProScheduleOrderDO> result = new LinkedHashMap<>();
        for (DirectWorkReportExcelRow row : rows) {
            MesProWorkOrderDO workOrder = workOrderMap.get(row.workOrderCode());
            List<MesProScheduleOrderDO> matches = grouped.getOrDefault(workOrder.getId(), List.of());
            if (matches.isEmpty()) {
                throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_FAILED, row.rowNo(), "生产订单未生成有效排产工单：" + workOrder.getCode());
            }
            if (matches.size() > 1) {
                throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_NOT_UNIQUE, row.rowNo(), "有效排产工单");
            }
            result.put(workOrder.getId(), matches.get(0));
        }
        return result;
    }

    private Map<Long, List<MesProScheduleOrderProcessDO>> loadScheduleProcesses(Map<Long, MesProScheduleOrderDO> scheduleOrderMap) {
        return scheduleOrderProcessMapper.selectListByScheduleOrderIds(
                        scheduleOrderMap.values().stream().map(MesProScheduleOrderDO::getId).toList()).stream()
                .collect(Collectors.groupingBy(MesProScheduleOrderProcessDO::getScheduleOrderId,
                        LinkedHashMap::new, Collectors.toList()));
    }

    private Map<Long, MesProProcessDO> loadProcesses(Map<Long, List<MesProScheduleOrderProcessDO>> processMap) {
        List<Long> processIds = processMap.values().stream()
                .flatMap(List::stream)
                .map(MesProScheduleOrderProcessDO::getProcessId)
                .distinct()
                .toList();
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

    private DirectImportTarget resolveDirectImportTarget(DirectWorkReportExcelRow row,
                                                          Map<String, MesProWorkOrderDO> workOrderMap,
                                                          Map<String, AdminUserDO> feedbackUserMap,
                                                          Map<String, AdminUserDO> approveUserMap,
                                                          Map<Long, MesProScheduleOrderDO> scheduleOrderMap,
                                                          Map<Long, List<MesProScheduleOrderProcessDO>> processMap,
                                                          Map<Long, MesProProcessDO> processDoMap,
                                                          Map<Long, List<MesProTaskDO>> taskByScheduleProcessId,
                                                          Map<Long, MesMdItemDO> itemMap) {
        MesProWorkOrderDO workOrder = workOrderMap.get(row.workOrderCode());
        if (workOrder == null) {
            throw exception(PRO_WORK_ORDER_NOT_EXISTS);
        }
        MesProScheduleOrderDO scheduleOrder = scheduleOrderMap.get(workOrder.getId());
        if (scheduleOrder == null) {
            throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_FAILED, row.rowNo(), "生产订单未生成有效排产工单：" + row.workOrderCode());
        }
        List<MesProScheduleOrderProcessDO> candidates = processMap.getOrDefault(scheduleOrder.getId(), List.of()).stream()
                .filter(process -> Boolean.TRUE.equals(process.getEnabled()))
                .filter(process -> {
                    MesProProcessDO processDO = processDoMap.get(process.getProcessId());
                    return (processDO != null && StrUtil.equals(processDO.getCode(), row.processCode()))
                            || StrUtil.equals(process.getProcessCode(), row.processCode());
                })
                .filter(process -> isEnabledScheduleRouteProcess(scheduleOrder, process))
                .toList();
        if (candidates.isEmpty()) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_NOT_EXISTS);
        }
        if (candidates.size() > 1) {
            throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_NOT_UNIQUE, row.rowNo(), "排产工序");
        }
        MesProScheduleOrderProcessDO scheduleOrderProcess = candidates.get(0);
        MesProTaskDO rowTask = resolveUniqueTaskForScheduleProcess(row, workOrder, scheduleOrderProcess, taskByScheduleProcessId);
        MesMdItemDO workOrderItem = itemMap.get(workOrder.getProductId());
        if (workOrder.getProductId() == null || workOrderItem == null) {
            throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_FAILED, row.rowNo(), "生产订单未关联产品：" + row.workOrderCode());
        }
        if (!StrUtil.equals(row.itemCode(), workOrderItem.getCode())) {
            throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_FAILED, row.rowNo(),
                    "产品代码与生产订单产品不一致，Excel=" + row.itemCode() + "，工单=" + workOrderItem.getCode());
        }
        if (!java.util.Objects.equals(rowTask.getItemId(), workOrder.getProductId())) {
            throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_FAILED, row.rowNo(), "任务单产品不属于生产订单产品：" + row.taskCode());
        }
        if (!java.util.Objects.equals(rowTask.getProcessId(), scheduleOrderProcess.getProcessId())) {
            throw exception(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_MISMATCH);
        }
        AdminUserDO feedbackUser = feedbackUserMap.get(row.feedbackUserCode());
        AdminUserDO approveUser = approveUserMap.get(row.approverName());
        return new DirectImportTarget(workOrder, rowTask, scheduleOrder, scheduleOrderProcess, feedbackUser, approveUser);
    }

    private boolean isEnabledScheduleRouteProcess(MesProScheduleOrderDO scheduleOrder,
                                                  MesProScheduleOrderProcessDO scheduleOrderProcess) {
        if (scheduleOrder.getRouteId() == null || scheduleOrderProcess.getRouteProcessId() == null) {
            return false;
        }
        MesProRouteUseConfigDO routeUseConfig = routeUseConfigMapper.selectByRouteIdAndUseType(
                scheduleOrder.getRouteId(), MesProRouteUseTypeEnum.SCHEDULE.getType());
        if (routeUseConfig == null) {
            return false;
        }
        MesProRouteUseProcessConfigDO processConfig = routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(
                scheduleOrderProcess.getRouteProcessId(), MesProRouteUseTypeEnum.SCHEDULE.getType());
        return processConfig != null
                && java.util.Objects.equals(processConfig.getRouteUseConfigId(), routeUseConfig.getId())
                && java.util.Objects.equals(processConfig.getRouteId(), scheduleOrder.getRouteId())
                && Boolean.TRUE.equals(processConfig.getEnabled());
    }

    private MesProTaskDO resolveUniqueTaskForScheduleProcess(DirectWorkReportExcelRow row,
                                                             MesProWorkOrderDO workOrder,
                                                             MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                             Map<Long, List<MesProTaskDO>> taskByScheduleProcessId) {
        List<MesProTaskDO> tasks = taskByScheduleProcessId.getOrDefault(scheduleOrderProcess.getId(), List.of()).stream()
                .filter(task -> java.util.Objects.equals(task.getWorkOrderId(), workOrder.getId()))
                .filter(task -> java.util.Objects.equals(task.getProcessId(), scheduleOrderProcess.getProcessId()))
                .toList();
        if (tasks.isEmpty()) {
            throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_FAILED, row.rowNo(),
                    "排产工序未关联有效任务：" + row.processCode());
        }
        if (tasks.size() > 1) {
            throw exception(PRO_FEEDBACK_IMPORT_DIRECT_MATCH_NOT_UNIQUE, row.rowNo(), "排产工序关联任务");
        }
        return tasks.get(0);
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
        req.setProcessId(target.task().getProcessId());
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

    private record DirectImportTarget(MesProWorkOrderDO workOrder,
                                      MesProTaskDO task,
                                      MesProScheduleOrderDO scheduleOrder,
                                      MesProScheduleOrderProcessDO scheduleOrderProcess,
                                      AdminUserDO feedbackUser,
                                      AdminUserDO approveUser) {
    }
}
