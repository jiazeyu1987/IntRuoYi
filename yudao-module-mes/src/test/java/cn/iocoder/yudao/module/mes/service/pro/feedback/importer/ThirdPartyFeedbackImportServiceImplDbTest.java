package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackImportRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProFeedbackStatusEnum;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.pro.feedback.MesProFeedbackServiceImpl;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.task.MesProTaskService;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import cn.iocoder.yudao.module.mes.service.wm.itemconsume.MesWmItemConsumeService;
import cn.iocoder.yudao.module.mes.service.wm.productproduce.MesWmProductProduceLineService;
import cn.iocoder.yudao.module.mes.service.wm.productproduce.MesWmProductProduceService;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import jakarta.annotation.Resource;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_APPROVER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_APPROVER_NOT_UNIQUE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_ROW_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_TASK_NOT_EXISTS;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@Import({
        ThirdPartyFeedbackImportServiceImpl.class,
        ThirdPartyFeedbackExcelParser.class,
        MesProFeedbackServiceImpl.class
})
class ThirdPartyFeedbackImportServiceImplDbTest extends BaseDbUnitTest {

    @Resource
    private ThirdPartyFeedbackImportService importService;
    @Resource
    private MesProFeedbackMapper feedbackMapper;
    @Resource
    private MesProFeedbackImportRecordMapper importRecordMapper;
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

    @MockitoBean
    private MesMdAutoCodeRecordService autoCodeRecordService;
    @MockitoBean
    private MesProWorkOrderService workOrderService;
    @MockitoBean
    private MesProRouteProcessService routeProcessService;
    @MockitoBean
    private MesMdWorkstationService workstationService;
    @MockitoBean
    private MesProTaskService taskService;
    @MockitoBean
    private MesWmItemConsumeService itemConsumeService;
    @MockitoBean
    private MesWmProductProduceService productProduceService;
    @MockitoBean
    private MesWmProductProduceLineService produceLineService;

    @Test
    void importWorkbook_success_createsApprovingFeedbacksAndAuditRows() throws Exception {
        SeedContext seed = seedReferenceData();
        MockMultipartFile file = buildWorkbook(
                List.of(
                        new WorkbookRow("棘突球囊报工", LocalDateTime.of(2026, 4, 9, 15, 27, 17), seed.feedbackUserCode1(), "吴廷", seed.approverName1(),
                                seed.workOrderCode1(), "包装工段", "纸塑袋封口全检", seed.taskCode1(), seed.itemCode1(), "产品A", "SPEC-A",
                                "", "PROC-001", "纸塑袋封口全检", "组装", 234),
                        new WorkbookRow("造影导管", LocalDateTime.of(2026, 4, 8, 21, 40, 37), seed.feedbackUserCode2(), "汤小芹", seed.approverName2(),
                                seed.workOrderCode2(), "造影导管工段", "多功能造影导管包装", seed.taskCode2(), seed.itemCode2(), "产品B", "SPEC-B",
                                "", "PROC-002", "多功能造影导管包装", "组装", 250)
                ));

        when(autoCodeRecordService.generateAutoCode(eq("PRO_FEEDBACK_CODE")))
                .thenReturn("FB-001", "FB-002");

        ThirdPartyFeedbackImportResult result = importService.importWorkbook(file);

        assertEquals(2, result.getSheetCount());
        assertEquals(2, result.getImportedCount());
        assertEquals(2, result.getSubmittedCount());
        assertEquals(2L, feedbackMapper.selectCount());
        assertEquals(2L, importRecordMapper.selectCount());

        List<MesProFeedbackDO> feedbackList = feedbackMapper.selectList();
        assertEquals(2, feedbackList.size());
        assertEquals(MesProFeedbackStatusEnum.APPROVING.getStatus(), feedbackList.get(0).getStatus());
        assertEquals(MesProFeedbackStatusEnum.APPROVING.getStatus(), feedbackList.get(1).getStatus());
    }

    @Test
    void importWorkbook_whenTaskMissing_rollsBackEverything() throws Exception {
        UserSeed userSeed = seedUsersOnly();
        MockMultipartFile file = buildWorkbook(List.of(
                new WorkbookRow("棘突球囊报工", LocalDateTime.of(2026, 4, 9, 15, 27, 17), userSeed.feedbackUserCode1(), "吴廷", userSeed.approverName1(),
                        "MO-001", "包装工段", "纸塑袋封口全检", "TASK-404", "ITEM-001", "产品A", "SPEC-A",
                        "", "PROC-001", "纸塑袋封口全检", "组装", 234)
        ));

        ServiceException exception = assertThrows(ServiceException.class, () -> importService.importWorkbook(file));

        assertEquals(PRO_FEEDBACK_IMPORT_TASK_NOT_EXISTS.getCode(), exception.getCode());
        assertEquals(0L, feedbackMapper.selectCount());
        assertEquals(0L, importRecordMapper.selectCount());
    }

    @Test
    void importWorkbook_whenApproverNicknameAmbiguous_failsFast() throws Exception {
        SeedContext seed = seedReferenceData();
        adminUserMapper.insert(AdminUserDO.builder().id(randomLongId()).username("leader-dup-" + randomLongId()).password("")
                .nickname(seed.approverName1()).status(0).build());
        MockMultipartFile file = buildWorkbook(List.of(
                new WorkbookRow("棘突球囊报工", LocalDateTime.of(2026, 4, 9, 15, 27, 17), seed.feedbackUserCode1(), "吴廷", seed.approverName1(),
                        seed.workOrderCode1(), "包装工段", "纸塑袋封口全检", seed.taskCode1(), seed.itemCode1(), "产品A", "SPEC-A",
                        "", "PROC-001", "纸塑袋封口全检", "组装", 234)
        ));

        ServiceException exception = assertThrows(ServiceException.class, () -> importService.importWorkbook(file));

        assertEquals(PRO_FEEDBACK_IMPORT_APPROVER_NOT_UNIQUE.getCode(), exception.getCode());
        assertEquals(0L, feedbackMapper.selectCount());
        assertEquals(0L, importRecordMapper.selectCount());
    }

    @Test
    void importWorkbook_whenSameFileImportedTwice_rejectsDuplicateRow() throws Exception {
        SeedContext seed = seedReferenceData();
        MockMultipartFile file = buildWorkbook(List.of(
                new WorkbookRow("棘突球囊报工", LocalDateTime.of(2026, 4, 9, 15, 27, 17), seed.feedbackUserCode1(), "吴廷", seed.approverName1(),
                        seed.workOrderCode1(), "包装工段", "纸塑袋封口全检", seed.taskCode1(), seed.itemCode1(), "产品A", "SPEC-A",
                        "", "PROC-001", "纸塑袋封口全检", "组装", 234)
        ));

        when(autoCodeRecordService.generateAutoCode(eq("PRO_FEEDBACK_CODE")))
                .thenReturn("FB-001", "FB-002");

        importService.importWorkbook(file);

        ServiceException exception = assertThrows(ServiceException.class, () -> importService.importWorkbook(file));

        assertEquals(PRO_FEEDBACK_IMPORT_ROW_DUPLICATE.getCode(), exception.getCode());
        assertEquals(1L, feedbackMapper.selectCount());
        assertEquals(1L, importRecordMapper.selectCount());
    }

    private SeedContext seedReferenceData() {
        UserSeed userSeed = seedUsersOnly();
        String itemCode1 = "ITEM-1-" + randomLongId();
        String itemCode2 = "ITEM-2-" + randomLongId();
        String workOrderCode1 = "MO-1-" + randomLongId();
        String workOrderCode2 = "MO-2-" + randomLongId();
        String taskCode1 = "TASK-1-" + randomLongId();
        String taskCode2 = "TASK-2-" + randomLongId();

        long itemId1 = randomLongId();
        long itemId2 = randomLongId();
        long processId1 = randomLongId();
        long processId2 = randomLongId();
        long workOrderId1 = randomLongId();
        long workOrderId2 = randomLongId();
        long taskId1 = randomLongId();
        long taskId2 = randomLongId();
        long workstationId1 = randomLongId();
        long workstationId2 = randomLongId();
        long routeId1 = randomLongId();
        long routeId2 = randomLongId();

        itemMapper.insert(MesMdItemDO.builder().id(itemId1).code(itemCode1).name("产品A").specification("SPEC-A").build());
        itemMapper.insert(MesMdItemDO.builder().id(itemId2).code(itemCode2).name("产品B").specification("SPEC-B").build());
        processMapper.insert(MesProProcessDO.builder().id(processId1).code("PROC-001").name("纸塑袋封口全检").build());
        processMapper.insert(MesProProcessDO.builder().id(processId2).code("PROC-002").name("多功能造影导管包装").build());
        workOrderMapper.insert(MesProWorkOrderDO.builder().id(workOrderId1).code(workOrderCode1).productId(itemId1).build());
        workOrderMapper.insert(MesProWorkOrderDO.builder().id(workOrderId2).code(workOrderCode2).productId(itemId2).build());
        taskMapper.insert(MesProTaskDO.builder().id(taskId1).code(taskCode1).workOrderId(workOrderId1)
                .workstationId(workstationId1).routeId(routeId1).processId(processId1).itemId(itemId1).quantity(BigDecimal.valueOf(234)).build());
        taskMapper.insert(MesProTaskDO.builder().id(taskId2).code(taskCode2).workOrderId(workOrderId2)
                .workstationId(workstationId2).routeId(routeId2).processId(processId2).itemId(itemId2).quantity(BigDecimal.valueOf(250)).build());

        when(workstationService.validateWorkstationExists(workstationId1))
                .thenReturn(MesMdWorkstationDO.builder().id(workstationId1).processId(processId1).build());
        when(workstationService.validateWorkstationExists(workstationId2))
                .thenReturn(MesMdWorkstationDO.builder().id(workstationId2).processId(processId2).build());

        when(workOrderService.validateWorkOrderConfirmed(workOrderId1))
                .thenReturn(MesProWorkOrderDO.builder().id(workOrderId1).productId(itemId1).build());
        when(workOrderService.validateWorkOrderConfirmed(workOrderId2))
                .thenReturn(MesProWorkOrderDO.builder().id(workOrderId2).productId(itemId2).build());

        when(taskService.validateTaskNotFinished(taskId1))
                .thenReturn(MesProTaskDO.builder().id(taskId1).workOrderId(workOrderId1)
                        .workstationId(workstationId1).routeId(routeId1).processId(processId1).itemId(itemId1).quantity(BigDecimal.valueOf(234)).build());
        when(taskService.validateTaskNotFinished(taskId2))
                .thenReturn(MesProTaskDO.builder().id(taskId2).workOrderId(workOrderId2)
                        .workstationId(workstationId2).routeId(routeId2).processId(processId2).itemId(itemId2).quantity(BigDecimal.valueOf(250)).build());

        when(routeProcessService.getRouteProcessByRouteIdAndProcessId(routeId1, processId1))
                .thenReturn(MesProRouteProcessDO.builder().routeId(routeId1).processId(processId1).checkFlag(false).build());
        when(routeProcessService.getRouteProcessByRouteIdAndProcessId(routeId2, processId2))
                .thenReturn(MesProRouteProcessDO.builder().routeId(routeId2).processId(processId2).checkFlag(true).build());

        return new SeedContext(
                userSeed.feedbackUserCode1(), userSeed.feedbackUserCode2(), userSeed.approverName1(), userSeed.approverName2(),
                taskCode1, taskCode2, workOrderCode1, workOrderCode2, itemCode1, itemCode2
        );
    }

    private UserSeed seedUsersOnly() {
        String feedbackUserCode1 = "A" + randomLongId();
        String feedbackUserCode2 = "B" + randomLongId();
        String approverName1 = "潘金华-" + randomLongId();
        String approverName2 = "刘青-" + randomLongId();
        adminUserMapper.insert(AdminUserDO.builder().id(randomLongId()).username(feedbackUserCode1).password("")
                .nickname("吴廷").status(0).build());
        adminUserMapper.insert(AdminUserDO.builder().id(randomLongId()).username("leader-1-" + randomLongId()).password("")
                .nickname(approverName1).status(0).build());
        adminUserMapper.insert(AdminUserDO.builder().id(randomLongId()).username(feedbackUserCode2).password("")
                .nickname("汤小芹").status(0).build());
        adminUserMapper.insert(AdminUserDO.builder().id(randomLongId()).username("leader-2-" + randomLongId()).password("")
                .nickname(approverName2).status(0).build());
        return new UserSeed(feedbackUserCode1, feedbackUserCode2, approverName1, approverName2);
    }

    private MockMultipartFile buildWorkbook(List<WorkbookRow> rows) throws Exception {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            for (WorkbookRow workbookRow : rows) {
                var sheet = workbook.getSheet(workbookRow.sheetName());
                if (sheet == null) {
                    sheet = workbook.createSheet(workbookRow.sheetName());
                    createHeader(sheet);
                }
                var row = sheet.createRow(sheet.getLastRowNum() + 1);
                fillRow(row, workbookRow);
            }
            workbook.write(outputStream);
            return new MockMultipartFile("file", "third-party-feedback.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", outputStream.toByteArray());
        }
    }

    private void createHeader(org.apache.poi.ss.usermodel.Sheet sheet) {
        var header = sheet.createRow(0);
        List.of(
                "报工日期", "报工人编码", "报工人名称", "工段长", "生产订单号", "生产资源组", "生产资源", "派工单号",
                "产品编码", "产品名称", "规格", "模具编码", "工序编码", "工序名称", "所属部门", "报工数量", "支数",
                "公斤数", "实腔数", "全程时间", "生产定额", "工作时长", "注塑合模/组装公斤数", "注塑个数/组装个重", "操作"
        ).forEach(value -> header.createCell(header.getPhysicalNumberOfCells()).setCellValue(value));
    }

    private void fillRow(org.apache.poi.ss.usermodel.Row row, WorkbookRow workbookRow) {
        row.createCell(0).setCellValue(Date.from(workbookRow.feedbackTime().atZone(ZoneId.systemDefault()).toInstant()));
        row.createCell(1).setCellValue(workbookRow.feedbackUserCode());
        row.createCell(2).setCellValue(workbookRow.feedbackUserName());
        row.createCell(3).setCellValue(workbookRow.approverName());
        row.createCell(4).setCellValue(workbookRow.workOrderCode());
        row.createCell(5).setCellValue(workbookRow.resourceGroup());
        row.createCell(6).setCellValue(workbookRow.resourceName());
        row.createCell(7).setCellValue(workbookRow.taskCode());
        row.createCell(8).setCellValue(workbookRow.itemCode());
        row.createCell(9).setCellValue(workbookRow.itemName());
        row.createCell(10).setCellValue(workbookRow.specification());
        row.createCell(11).setCellValue(workbookRow.moldCode());
        row.createCell(12).setCellValue(workbookRow.processCode());
        row.createCell(13).setCellValue(workbookRow.processName());
        row.createCell(14).setCellValue(workbookRow.department());
        row.createCell(15).setCellValue(workbookRow.feedbackQuantity());
        row.createCell(24).setCellValue("删除");
    }

    private record WorkbookRow(String sheetName, LocalDateTime feedbackTime, String feedbackUserCode, String feedbackUserName,
                               String approverName, String workOrderCode, String resourceGroup, String resourceName,
                               String taskCode, String itemCode, String itemName, String specification, String moldCode,
                               String processCode, String processName, String department, int feedbackQuantity) {
    }

    private record UserSeed(String feedbackUserCode1, String feedbackUserCode2, String approverName1, String approverName2) {
    }

    private record SeedContext(String feedbackUserCode1, String feedbackUserCode2, String approverName1, String approverName2,
                               String taskCode1, String taskCode2, String workOrderCode1, String workOrderCode2,
                               String itemCode1, String itemCode2) {
    }
}
