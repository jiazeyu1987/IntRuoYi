package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProTaskScheduleExtDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackImportRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProTaskScheduleExtMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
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
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_PENDING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_ROW_DUPLICATE;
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
    private MesProProcessMapper processMapper;
    @Resource
    private MesProTaskScheduleExtMapper taskScheduleExtMapper;
    @Resource
    private MesProTaskMapper taskMapper;
    @Resource
    private AdminUserMapper adminUserMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ThirdPartyFeedbackImportResult importWorkbook(MultipartFile file) {
        validateFile(file);
        byte[] fileBytes = getFileBytes(file);
        return importWorkbook(StrUtil.blankToDefault(file.getOriginalFilename(), "third-party-feedback.xlsx"), fileBytes);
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
        result.setFeedbackCodes(List.of());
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

    private record SimulatedFeedbackSource(MesProScheduleOrderDO scheduleOrder,
                                           MesProScheduleOrderProcessDO scheduleOrderProcess,
                                           MesProWorkOrderDO workOrder,
                                           MesMdItemDO item,
                                           MesProProcessDO process,
                                           MesProTaskDO task) {
    }
}
