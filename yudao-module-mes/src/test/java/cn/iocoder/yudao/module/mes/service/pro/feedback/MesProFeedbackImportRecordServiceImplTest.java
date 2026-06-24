package cn.iocoder.yudao.module.mes.service.pro.feedback;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.MesProFeedbackSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportAttributeReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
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
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.pro.feedback.importer.ThirdPartyFeedbackImportPayload;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.scheduleorder.MesProScheduleOrderService;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_ATTRIBUTED;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_PENDING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_APPROVER_NOT_UNIQUE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_ITEM_MISMATCH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_MISMATCH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_REMAINING_NOT_ENOUGH;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_QUANTITY_MUST_POSITIVE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProFeedbackImportRecordServiceImplTest {

    @InjectMocks
    private MesProFeedbackImportRecordServiceImpl service;

    @Mock
    private MesProFeedbackImportRecordMapper importRecordMapper;
    @Mock
    private MesProProcessMapper processMapper;
    @Mock
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Mock
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Mock
    private MesProWorkOrderMapper workOrderMapper;
    @Mock
    private MesMdItemMapper itemMapper;
    @Mock
    private MesProTaskScheduleExtMapper taskScheduleExtMapper;
    @Mock
    private MesProTaskMapper taskMapper;
    @Mock
    private AdminUserMapper adminUserMapper;
    @Mock
    private MesProRouteProcessService routeProcessService;
    @Mock
    private MesMdAutoCodeRecordService autoCodeRecordService;
    @Mock
    private MesProFeedbackService feedbackService;
    @Mock
    private MesProFeedbackMapper feedbackMapper;
    @Mock
    private MesProScheduleOrderService scheduleOrderService;

    private MesProFeedbackImportRecordDO importRecord;
    private ThirdPartyFeedbackImportPayload payload;
    private MesProScheduleOrderDO scheduleOrder;
    private MesProScheduleOrderProcessDO scheduleOrderProcess;
    private MesProWorkOrderDO workOrder;
    private MesMdItemDO item;
    private MesProTaskDO task;

    @BeforeEach
    void setUp() {
        payload = new ThirdPartyFeedbackImportPayload();
        payload.setSheetName("sheet-1");
        payload.setRowNo(2);
        payload.setWorkOrderCode("WO-001");
        payload.setTaskCode("TASK-001");
        payload.setItemCode("ITEM-001");
        payload.setItemName("产品A");
        payload.setSpecification("SPEC-A");
        payload.setProcessCode("PROC-001");
        payload.setProcessName("球囊裁剪");
        payload.setFeedbackQuantity(new BigDecimal("12"));
        payload.setFeedbackTime(LocalDateTime.of(2026, 6, 10, 8, 0));
        payload.setFeedbackUserCode("aoteman");
        payload.setFeedbackUserName("芋道1");
        payload.setApproverName("潘金华");
        importRecord = MesProFeedbackImportRecordDO.builder()
                .id(1L)
                .attributionStatus(ATTRIBUTION_STATUS_PENDING)
                .taskCode("TASK-001")
                .workOrderCode("WO-001")
                .itemCode("ITEM-001")
                .processCode("PROC-001")
                .sourcePayloadJson(JsonUtils.toJsonString(payload))
                .build();
        scheduleOrder = MesProScheduleOrderDO.builder()
                .id(10L)
                .code("SCH-001")
                .workOrderId(100L)
                .erpWorkOrderCode("WO-001")
                .productId(1000L)
                .build();
        scheduleOrderProcess = MesProScheduleOrderProcessDO.builder()
                .id(20L)
                .scheduleOrderId(10L)
                .processId(2000L)
                .plannedQuantity(new BigDecimal("100"))
                .reportedQuantity(new BigDecimal("10"))
                .remainingQuantity(new BigDecimal("90"))
                .enabled(true)
                .build();
        workOrder = MesProWorkOrderDO.builder().id(100L).code("WO-001").productId(1000L).build();
        item = MesMdItemDO.builder().id(1000L).code("ITEM-001").name("产品A").specification("SPEC-A").build();
        task = MesProTaskDO.builder()
                .id(300L)
                .code("PT-0001")
                .workOrderId(100L)
                .routeId(400L)
                .processId(2000L)
                .workstationId(500L)
                .itemId(1000L)
                .quantity(new BigDecimal("100"))
                .build();
    }

    @Test
    void getAttributionCandidates_shouldReturnOnlySameProcessWithRemainingAndSortExactWorkOrderFirst() {
        MesProScheduleOrderDO nonExactScheduleOrder = MesProScheduleOrderDO.builder()
                .id(11L)
                .code("SCH-002")
                .workOrderId(101L)
                .erpWorkOrderCode("WO-002")
                .productId(1000L)
                .build();
        MesProScheduleOrderDO zeroRemainingScheduleOrder = MesProScheduleOrderDO.builder()
                .id(12L)
                .code("SCH-003")
                .workOrderId(102L)
                .erpWorkOrderCode("WO-003")
                .productId(1000L)
                .build();
        MesProScheduleOrderProcessDO nonExactProcess = MesProScheduleOrderProcessDO.builder()
                .id(21L)
                .scheduleOrderId(11L)
                .processId(2000L)
                .plannedQuantity(new BigDecimal("100"))
                .reportedQuantity(new BigDecimal("95"))
                .remainingQuantity(new BigDecimal("5"))
                .enabled(true)
                .build();
        MesProScheduleOrderProcessDO zeroRemainingProcess = MesProScheduleOrderProcessDO.builder()
                .id(22L)
                .scheduleOrderId(12L)
                .processId(2000L)
                .plannedQuantity(new BigDecimal("100"))
                .reportedQuantity(new BigDecimal("100"))
                .remainingQuantity(BigDecimal.ZERO)
                .enabled(true)
                .build();
        MesProTaskDO nonExactTask = MesProTaskDO.builder().id(301L).code("PT-0002").build();
        MesProTaskDO zeroTask = MesProTaskDO.builder().id(302L).code("PT-0003").build();

        when(importRecordMapper.selectById(1L)).thenReturn(importRecord);
        when(processMapper.selectByCode("PROC-001")).thenReturn(cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO.builder().id(2000L).code("PROC-001").build());
        when(scheduleOrderProcessMapper.selectListByProcessIds(List.of(2000L))).thenReturn(List.of(
                nonExactProcess, zeroRemainingProcess, scheduleOrderProcess));
        when(scheduleOrderMapper.selectListByIds(List.of(11L, 12L, 10L))).thenReturn(List.of(
                nonExactScheduleOrder, zeroRemainingScheduleOrder, scheduleOrder));
        when(workOrderMapper.selectListByIds(List.of(101L, 102L, 100L))).thenReturn(List.of(
                MesProWorkOrderDO.builder().id(101L).code("WO-002").productId(1000L).build(),
                MesProWorkOrderDO.builder().id(102L).code("WO-003").productId(1000L).build(),
                workOrder));
        when(itemMapper.selectListByIds(List.of(1000L))).thenReturn(List.of(item));
        when(taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(21L, 22L, 20L)))
                .thenReturn(List.of(
                        MesProTaskScheduleExtDO.builder().taskId(301L).scheduleOrderProcessId(21L).build(),
                        MesProTaskScheduleExtDO.builder().taskId(302L).scheduleOrderProcessId(22L).build(),
                        MesProTaskScheduleExtDO.builder().taskId(300L).scheduleOrderProcessId(20L).build()));
        when(taskMapper.selectListByIds(List.of(301L, 302L, 300L))).thenReturn(List.of(nonExactTask, zeroTask, task));

        var candidates = service.getAttributionCandidates(1L);

        assertEquals(2, candidates.size());
        assertEquals(20L, candidates.get(0).getScheduleOrderProcessId());
        assertTrue(Boolean.TRUE.equals(candidates.get(0).getExactWorkOrderMatch()));
        assertEquals(21L, candidates.get(1).getScheduleOrderProcessId());
        assertFalse(Boolean.TRUE.equals(candidates.get(1).getExactWorkOrderMatch()));
        assertFalse(candidates.stream().anyMatch(candidate -> Long.valueOf(22L).equals(candidate.getScheduleOrderProcessId())));
    }

    @Test
    void getAttributionCandidates_shouldHideFinishedScheduleOrder() {
        scheduleOrder.setStatus(MesProScheduleOrderStatusEnum.FINISHED.getStatus());
        when(importRecordMapper.selectById(1L)).thenReturn(importRecord);
        when(processMapper.selectByCode("PROC-001")).thenReturn(cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO.builder().id(2000L).code("PROC-001").build());
        when(scheduleOrderProcessMapper.selectListByProcessIds(List.of(2000L))).thenReturn(List.of(scheduleOrderProcess));
        when(scheduleOrderMapper.selectListByIds(List.of(10L))).thenReturn(List.of(scheduleOrder));
        when(workOrderMapper.selectListByIds(List.of(100L))).thenReturn(List.of(workOrder));
        when(itemMapper.selectListByIds(List.of(1000L))).thenReturn(List.of(item));
        when(taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(20L))).thenReturn(List.of());
        when(taskMapper.selectListByIds(List.of())).thenReturn(List.of());

        var candidates = service.getAttributionCandidates(1L);

        assertTrue(candidates.isEmpty());
    }

    @Test
    void getImportRecordPage_shouldFilterByRecordIdFeedbackIdAndStatus() {
        var reqVO = new cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportRecordPageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        reqVO.setId(18L);
        reqVO.setFeedbackId(118L);
        reqVO.setAttributionStatus("ATTRIBUTED");
        LocalDateTime attributedAt = LocalDateTime.of(2026, 6, 10, 9, 35);
        importRecord.setAttributionStatus(ATTRIBUTION_STATUS_ATTRIBUTED);
        importRecord.setFeedbackId(118L);
        importRecord.setUpdateTime(attributedAt);
        when(importRecordMapper.selectPage(reqVO)).thenReturn(new PageResult<>(List.of(importRecord), 1L));

        var result = service.getImportRecordPage(reqVO);

        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getList().size());
        assertEquals(attributedAt, result.getList().get(0).getAttributionTime());
        verify(importRecordMapper).selectPage(reqVO);
    }

    @Test
    void getImportRecordMapByFeedbackIds_shouldKeepSourceRowForApprovalReview() {
        MesProFeedbackImportRecordDO attributedRecord = MesProFeedbackImportRecordDO.builder()
                .id(19L)
                .feedbackId(719L)
                .attributionStatus(ATTRIBUTION_STATUS_ATTRIBUTED)
                .sourceFileName("A4导入.xlsx")
                .sheetName("Sheet1")
                .rowNo(12)
                .sourcePayloadJson(JsonUtils.toJsonString(payload))
                .build();
        LocalDateTime attributedAt = LocalDateTime.of(2026, 6, 10, 10, 20);
        attributedRecord.setUpdateTime(attributedAt);
        when(importRecordMapper.selectListByFeedbackIds(List.of(719L))).thenReturn(List.of(attributedRecord));

        Map<Long, MesProFeedbackImportRecordDO> result = service.getImportRecordMapByFeedbackIds(List.of(719L));

        assertEquals(1, result.size());
        assertEquals("Sheet1", result.get(719L).getSheetName());
        assertEquals(12, result.get(719L).getRowNo());
        assertEquals(attributedAt, result.get(719L).getUpdateTime());
    }

    @Test
    void attributeImportRecord_shouldCreateFeedbackAndMarkRecordAttributed() {
        when(importRecordMapper.selectById(1L)).thenReturn(importRecord);
        when(scheduleOrderMapper.selectById(10L)).thenReturn(scheduleOrder);
        when(scheduleOrderProcessMapper.selectById(20L)).thenReturn(scheduleOrderProcess);
        when(processMapper.selectByCode("PROC-001"))
                .thenReturn(cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO.builder()
                        .id(2000L).code("PROC-001").build());
        when(itemMapper.selectById(1000L)).thenReturn(item);
        when(taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(20L)))
                .thenReturn(List.of(MesProTaskScheduleExtDO.builder().taskId(300L).scheduleOrderProcessId(20L).build()));
        when(taskMapper.selectListByIds(List.of(300L))).thenReturn(List.of(task));
        when(adminUserMapper.selectByUsername("aoteman")).thenReturn(AdminUserDO.builder().id(600L).username("aoteman").build());
        when(adminUserMapper.selectListByNicknamesExact(List.of("潘金华")))
                .thenReturn(List.of(AdminUserDO.builder().id(601L).nickname("潘金华").build()));
        when(routeProcessService.getRouteProcessByRouteIdAndProcessId(400L, 2000L))
                .thenReturn(MesProRouteProcessDO.builder().routeId(400L).processId(2000L).checkFlag(false).build());
        when(autoCodeRecordService.generateAutoCode(MesMdAutoCodeRuleCodeEnum.PRO_FEEDBACK_CODE.getCode())).thenReturn("FB-001");
        when(feedbackService.createFeedback(any())).thenReturn(700L);
        when(scheduleOrderProcessMapper.selectById(20L)).thenReturn(scheduleOrderProcess);

        Long feedbackId = service.attributeImportRecord(new MesProFeedbackImportAttributeReqVO()
                .setImportRecordId(1L)
                .setScheduleOrderId(10L)
                .setScheduleOrderProcessId(20L)
                .setFeedbackQuantity(new BigDecimal("8")));

        assertEquals(700L, feedbackId);
        ArgumentCaptor<MesProFeedbackSaveReqVO> feedbackReqCaptor = ArgumentCaptor.forClass(MesProFeedbackSaveReqVO.class);
        verify(feedbackService).createFeedback(feedbackReqCaptor.capture());
        assertEquals(new BigDecimal("8"), feedbackReqCaptor.getValue().getFeedbackQuantity());
        verify(feedbackService).submitFeedback(700L);
        verify(scheduleOrderProcessMapper).selectById(20L);
        verifyNoMoreInteractions(scheduleOrderProcessMapper);
        ArgumentCaptor<MesProFeedbackDO> feedbackUpdateCaptor = ArgumentCaptor.forClass(MesProFeedbackDO.class);
        verify(feedbackMapper).updateById(feedbackUpdateCaptor.capture());
        assertEquals(10L, feedbackUpdateCaptor.getValue().getScheduleOrderId());
        assertEquals(20L, feedbackUpdateCaptor.getValue().getScheduleOrderProcessId());
        verify(scheduleOrderService).syncFeedbackProgress(10L);
        ArgumentCaptor<MesProFeedbackImportRecordDO> recordCaptor = ArgumentCaptor.forClass(MesProFeedbackImportRecordDO.class);
        verify(importRecordMapper).updateById(recordCaptor.capture());
        assertEquals(700L, recordCaptor.getValue().getFeedbackId());
        assertEquals(10L, recordCaptor.getValue().getScheduleOrderId());
        assertEquals(20L, recordCaptor.getValue().getScheduleOrderProcessId());
    }

    @Test
    void attributeImportRecord_shouldFailWhenSelectedProcessDoesNotMatchImportProcess() {
        scheduleOrderProcess.setProcessId(9999L);
        when(importRecordMapper.selectById(1L)).thenReturn(importRecord);
        when(scheduleOrderMapper.selectById(10L)).thenReturn(scheduleOrder);
        when(scheduleOrderProcessMapper.selectById(20L)).thenReturn(scheduleOrderProcess);
        lenient().when(processMapper.selectByCode("PROC-001"))
                .thenReturn(cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO.builder()
                        .id(2000L).code("PROC-001").build());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.attributeImportRecord(
                new MesProFeedbackImportAttributeReqVO().setImportRecordId(1L).setScheduleOrderId(10L)
                        .setScheduleOrderProcessId(20L).setFeedbackQuantity(new BigDecimal("8"))));

        assertEquals(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_MISMATCH.getCode(), ex.getCode());
    }

    @Test
    void attributeImportRecord_shouldFailWhenSelectedOrderProductDoesNotMatchImportItem() {
        scheduleOrder.setProductId(1001L);
        when(importRecordMapper.selectById(1L)).thenReturn(importRecord);
        when(scheduleOrderMapper.selectById(10L)).thenReturn(scheduleOrder);
        when(scheduleOrderProcessMapper.selectById(20L)).thenReturn(scheduleOrderProcess);
        lenient().when(processMapper.selectByCode("PROC-001"))
                .thenReturn(cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO.builder()
                        .id(2000L).code("PROC-001").build());
        lenient().when(itemMapper.selectById(1001L))
                .thenReturn(MesMdItemDO.builder().id(1001L).code("ITEM-OTHER").name("产品B").specification("SPEC-B").build());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.attributeImportRecord(
                new MesProFeedbackImportAttributeReqVO().setImportRecordId(1L).setScheduleOrderId(10L)
                        .setScheduleOrderProcessId(20L).setFeedbackQuantity(new BigDecimal("8"))));

        assertEquals(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_ITEM_MISMATCH.getCode(), ex.getCode());
    }

    @Test
    void attributeImportRecord_shouldResolveApproverByUsernameBeforeNickname() {
        payload.setApproverName("messmokesupervisor");
        importRecord.setSourcePayloadJson(JsonUtils.toJsonString(payload));
        when(importRecordMapper.selectById(1L)).thenReturn(importRecord);
        when(scheduleOrderMapper.selectById(10L)).thenReturn(scheduleOrder);
        when(scheduleOrderProcessMapper.selectById(20L)).thenReturn(scheduleOrderProcess);
        when(processMapper.selectByCode("PROC-001"))
                .thenReturn(cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO.builder()
                        .id(2000L).code("PROC-001").build());
        when(itemMapper.selectById(1000L)).thenReturn(item);
        when(taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(20L)))
                .thenReturn(List.of(MesProTaskScheduleExtDO.builder().taskId(300L).scheduleOrderProcessId(20L).build()));
        when(taskMapper.selectListByIds(List.of(300L))).thenReturn(List.of(task));
        when(adminUserMapper.selectByUsername("aoteman")).thenReturn(AdminUserDO.builder().id(600L).username("aoteman").build());
        when(adminUserMapper.selectByUsername("messmokesupervisor"))
                .thenReturn(AdminUserDO.builder().id(910260L).username("messmokesupervisor").nickname("eDHR矩阵-审批人").build());
        when(routeProcessService.getRouteProcessByRouteIdAndProcessId(400L, 2000L))
                .thenReturn(MesProRouteProcessDO.builder().routeId(400L).processId(2000L).checkFlag(false).build());
        when(autoCodeRecordService.generateAutoCode(MesMdAutoCodeRuleCodeEnum.PRO_FEEDBACK_CODE.getCode())).thenReturn("FB-001");
        when(feedbackService.createFeedback(any())).thenReturn(700L);
        when(scheduleOrderProcessMapper.selectById(20L)).thenReturn(scheduleOrderProcess);

        Long feedbackId = service.attributeImportRecord(new MesProFeedbackImportAttributeReqVO()
                .setImportRecordId(1L)
                .setScheduleOrderId(10L)
                .setScheduleOrderProcessId(20L)
                .setFeedbackQuantity(new BigDecimal("12")));

        assertEquals(700L, feedbackId);
        verify(adminUserMapper).selectByUsername("messmokesupervisor");
        verify(adminUserMapper, never()).selectListByNicknamesExact(List.of("messmokesupervisor"));
    }

    @Test
    void attributeImportRecord_shouldFailWhenApproverNicknameNotUniqueAndUsernameMissing() {
        payload.setApproverName("eDHR矩阵-审批人");
        importRecord.setSourcePayloadJson(JsonUtils.toJsonString(payload));
        when(importRecordMapper.selectById(1L)).thenReturn(importRecord);
        when(scheduleOrderMapper.selectById(10L)).thenReturn(scheduleOrder);
        when(scheduleOrderProcessMapper.selectById(20L)).thenReturn(scheduleOrderProcess);
        when(processMapper.selectByCode("PROC-001"))
                .thenReturn(cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO.builder()
                        .id(2000L).code("PROC-001").build());
        when(itemMapper.selectById(1000L)).thenReturn(item);
        when(taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(20L)))
                .thenReturn(List.of(MesProTaskScheduleExtDO.builder().taskId(300L).scheduleOrderProcessId(20L).build()));
        when(taskMapper.selectListByIds(List.of(300L))).thenReturn(List.of(task));
        when(adminUserMapper.selectByUsername("aoteman")).thenReturn(AdminUserDO.builder().id(600L).username("aoteman").build());
        when(adminUserMapper.selectByUsername("eDHR矩阵-审批人")).thenReturn(null);
        when(adminUserMapper.selectListByNicknamesExact(List.of("eDHR矩阵-审批人")))
                .thenReturn(List.of(
                        AdminUserDO.builder().id(910253L).username("mes_smoke_supervisor").nickname("eDHR矩阵-审批人").build(),
                        AdminUserDO.builder().id(910260L).username("messmokesupervisor").nickname("eDHR矩阵-审批人").build()
                ));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.attributeImportRecord(
                new MesProFeedbackImportAttributeReqVO().setImportRecordId(1L).setScheduleOrderId(10L)
                        .setScheduleOrderProcessId(20L).setFeedbackQuantity(new BigDecimal("12"))));

        assertEquals(PRO_FEEDBACK_IMPORT_APPROVER_NOT_UNIQUE.getCode(), ex.getCode());
    }

    @Test
    void attributeImportRecord_shouldFailWhenSubmittedQuantityNotPositive() {
        when(importRecordMapper.selectById(1L)).thenReturn(importRecord);
        when(scheduleOrderMapper.selectById(10L)).thenReturn(scheduleOrder);
        when(scheduleOrderProcessMapper.selectById(20L)).thenReturn(scheduleOrderProcess);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.attributeImportRecord(
                new MesProFeedbackImportAttributeReqVO().setImportRecordId(1L).setScheduleOrderId(10L)
                        .setScheduleOrderProcessId(20L).setFeedbackQuantity(BigDecimal.ZERO)));

        assertEquals(PRO_FEEDBACK_QUANTITY_MUST_POSITIVE.getCode(), ex.getCode());
    }

    @Test
    void attributeImportRecord_shouldFailWhenRemainingQuantityNotEnough() {
        scheduleOrderProcess.setRemainingQuantity(new BigDecimal("5"));
        when(importRecordMapper.selectById(1L)).thenReturn(importRecord);
        when(scheduleOrderMapper.selectById(10L)).thenReturn(scheduleOrder);
        when(scheduleOrderProcessMapper.selectById(20L)).thenReturn(scheduleOrderProcess);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.attributeImportRecord(
                new MesProFeedbackImportAttributeReqVO().setImportRecordId(1L).setScheduleOrderId(10L)
                        .setScheduleOrderProcessId(20L).setFeedbackQuantity(new BigDecimal("6"))));

        assertEquals(PRO_FEEDBACK_IMPORT_SCHEDULE_ORDER_PROCESS_REMAINING_NOT_ENOUGH.getCode(), ex.getCode());
    }
}
