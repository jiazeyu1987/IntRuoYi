package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_SOURCE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_SOURCE_NOT_ENOUGH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ThirdPartyFeedbackImportServiceImplTest {

    @InjectMocks
    private ThirdPartyFeedbackImportServiceImpl service;

    @Spy
    private ThirdPartyFeedbackExcelParser parser = new ThirdPartyFeedbackExcelParser();
    @Mock
    private MesProFeedbackImportRecordMapper importRecordMapper;
    @Mock
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Mock
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Mock
    private MesProWorkOrderMapper workOrderMapper;
    @Mock
    private MesMdItemMapper itemMapper;
    @Mock
    private MesProProcessMapper processMapper;
    @Mock
    private MesProTaskScheduleExtMapper taskScheduleExtMapper;
    @Mock
    private MesProTaskMapper taskMapper;
    @Mock
    private AdminUserMapper adminUserMapper;

    @Test
    void simulateImportWorkbook_shouldGeneratePendingImportRecordFromRealSource() {
        AdminUserDO currentUser = AdminUserDO.builder().id(1L).username("aoteman").nickname("芋道1").build();
        MesProScheduleOrderProcessDO scheduleOrderProcess = MesProScheduleOrderProcessDO.builder()
                .id(20L)
                .scheduleOrderId(10L)
                .processId(2000L)
                .remainingQuantity(new BigDecimal("8"))
                .enabled(true)
                .build();
        MesProScheduleOrderDO scheduleOrder = MesProScheduleOrderDO.builder()
                .id(10L)
                .erpWorkOrderCode("WO-001")
                .workOrderId(100L)
                .productId(1000L)
                .status(MesProScheduleOrderStatusEnum.IN_PROGRESS.getStatus())
                .build();
        MesProWorkOrderDO workOrder = MesProWorkOrderDO.builder().id(100L).productId(1000L).build();
        MesMdItemDO item = MesMdItemDO.builder().id(1000L).code("ITEM-001").name("产品A").specification("SPEC-A").build();
        MesProProcessDO process = MesProProcessDO.builder().id(2000L).code("PROC-001").name("球囊裁剪").build();
        MesProTaskDO task = MesProTaskDO.builder().id(300L).code("TASK-001").build();

        when(adminUserMapper.selectById(1L)).thenReturn(currentUser);
        when(scheduleOrderProcessMapper.selectList(any())).thenReturn(List.of(scheduleOrderProcess));
        when(scheduleOrderMapper.selectById(10L)).thenReturn(scheduleOrder);
        when(taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(20L)))
                .thenReturn(List.of(MesProTaskScheduleExtDO.builder().taskId(300L).scheduleOrderProcessId(20L).build()));
        when(taskMapper.selectListByIds(List.of(300L))).thenReturn(List.of(task));
        when(workOrderMapper.selectById(100L)).thenReturn(workOrder);
        when(itemMapper.selectById(1000L)).thenReturn(item);
        when(processMapper.selectById(2000L)).thenReturn(process);
        when(importRecordMapper.selectBySourceFingerprint(any(), any(), any())).thenReturn(null);
        doAnswer(invocation -> {
            MesProFeedbackImportRecordDO record = invocation.getArgument(0);
            record.setId(700L);
            return 1;
        }).when(importRecordMapper).insert(any(MesProFeedbackImportRecordDO.class));

        try (MockedStatic<SecurityFrameworkUtils> mockedSecurity = mockStatic(SecurityFrameworkUtils.class)) {
            mockedSecurity.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1L);

            ThirdPartyFeedbackImportResult result = service.simulateImportWorkbook(1);

            assertEquals(1, result.getSheetCount());
            assertEquals(1, result.getImportedCount());
            assertEquals(1, result.getPendingCount());
            assertEquals(List.of(700L), result.getImportRecordIds());
        }

        ArgumentCaptor<MesProFeedbackImportRecordDO> recordCaptor = ArgumentCaptor.forClass(MesProFeedbackImportRecordDO.class);
        org.mockito.Mockito.verify(importRecordMapper).insert(recordCaptor.capture());
        MesProFeedbackImportRecordDO record = recordCaptor.getValue();
        assertTrue(record.getSourceFileName().startsWith("simulated-third-party-feedback-"));
        ThirdPartyFeedbackImportPayload payload = JsonUtils.parseObject(record.getSourcePayloadJson(), ThirdPartyFeedbackImportPayload.class);
        assertEquals("aoteman", payload.getFeedbackUserCode());
        assertEquals("aoteman", payload.getApproverName());
        assertTrue(payload.getFeedbackQuantity().compareTo(new BigDecimal("100")) >= 0);
        assertTrue(payload.getFeedbackQuantity().compareTo(new BigDecimal("10000")) <= 0);
        assertEquals(0, payload.getFeedbackQuantity().stripTrailingZeros().scale());
        assertEquals("WO-001", payload.getWorkOrderCode());
        assertEquals("TASK-001", payload.getTaskCode());
    }

    @Test
    void simulateImportWorkbook_shouldGenerateRequestedPendingImportRecordsFromDistinctSources() {
        AdminUserDO currentUser = AdminUserDO.builder().id(1L).username("aoteman").nickname("芋道1").build();
        MesProScheduleOrderProcessDO processA = MesProScheduleOrderProcessDO.builder()
                .id(20L).scheduleOrderId(10L).processId(2000L)
                .remainingQuantity(new BigDecimal("8")).enabled(true).build();
        MesProScheduleOrderProcessDO processB = MesProScheduleOrderProcessDO.builder()
                .id(21L).scheduleOrderId(11L).processId(2001L)
                .remainingQuantity(new BigDecimal("3")).enabled(true).build();
        MesProScheduleOrderDO orderA = MesProScheduleOrderDO.builder()
                .id(10L).erpWorkOrderCode("WO-001").workOrderId(100L).productId(1000L)
                .status(MesProScheduleOrderStatusEnum.IN_PROGRESS.getStatus()).build();
        MesProScheduleOrderDO orderB = MesProScheduleOrderDO.builder()
                .id(11L).erpWorkOrderCode("WO-002").workOrderId(101L).productId(1001L)
                .status(MesProScheduleOrderStatusEnum.IN_PROGRESS.getStatus()).build();
        MesProWorkOrderDO workOrderA = MesProWorkOrderDO.builder().id(100L).productId(1000L).build();
        MesProWorkOrderDO workOrderB = MesProWorkOrderDO.builder().id(101L).productId(1001L).build();
        MesMdItemDO itemA = MesMdItemDO.builder().id(1000L).code("ITEM-001").name("产品A").specification("SPEC-A").build();
        MesMdItemDO itemB = MesMdItemDO.builder().id(1001L).code("ITEM-002").name("产品B").specification("SPEC-B").build();
        MesProProcessDO proProcessA = MesProProcessDO.builder().id(2000L).code("PROC-001").name("球囊裁剪").build();
        MesProProcessDO proProcessB = MesProProcessDO.builder().id(2001L).code("PROC-002").name("焊接").build();
        MesProTaskDO taskA = MesProTaskDO.builder().id(300L).code("TASK-001").build();
        MesProTaskDO taskB = MesProTaskDO.builder().id(301L).code("TASK-002").build();

        when(adminUserMapper.selectById(1L)).thenReturn(currentUser);
        when(scheduleOrderProcessMapper.selectList(any())).thenReturn(List.of(processA, processB));
        when(scheduleOrderMapper.selectById(10L)).thenReturn(orderA);
        when(scheduleOrderMapper.selectById(11L)).thenReturn(orderB);
        when(taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(20L)))
                .thenReturn(List.of(MesProTaskScheduleExtDO.builder().taskId(300L).scheduleOrderProcessId(20L).build()));
        when(taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(21L)))
                .thenReturn(List.of(MesProTaskScheduleExtDO.builder().taskId(301L).scheduleOrderProcessId(21L).build()));
        when(taskMapper.selectListByIds(List.of(300L))).thenReturn(List.of(taskA));
        when(taskMapper.selectListByIds(List.of(301L))).thenReturn(List.of(taskB));
        when(workOrderMapper.selectById(100L)).thenReturn(workOrderA);
        when(workOrderMapper.selectById(101L)).thenReturn(workOrderB);
        when(itemMapper.selectById(1000L)).thenReturn(itemA);
        when(itemMapper.selectById(1001L)).thenReturn(itemB);
        when(processMapper.selectById(2000L)).thenReturn(proProcessA);
        when(processMapper.selectById(2001L)).thenReturn(proProcessB);
        when(importRecordMapper.selectBySourceFingerprint(any(), any(), any())).thenReturn(null);
        AtomicLong idSequence = new AtomicLong(700L);
        doAnswer(invocation -> {
            MesProFeedbackImportRecordDO record = invocation.getArgument(0);
            record.setId(idSequence.getAndIncrement());
            return 1;
        }).when(importRecordMapper).insert(any(MesProFeedbackImportRecordDO.class));

        ThirdPartyFeedbackImportResult result;
        try (MockedStatic<SecurityFrameworkUtils> mockedSecurity = mockStatic(SecurityFrameworkUtils.class)) {
            mockedSecurity.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1L);

            result = service.simulateImportWorkbook(2);
        }

        assertEquals(1, result.getSheetCount());
        assertEquals(2, result.getImportedCount());
        assertEquals(2, result.getPendingCount());
        assertEquals(List.of(700L, 701L), result.getImportRecordIds());
        ArgumentCaptor<MesProFeedbackImportRecordDO> recordCaptor = ArgumentCaptor.forClass(MesProFeedbackImportRecordDO.class);
        org.mockito.Mockito.verify(importRecordMapper, times(2)).insert(recordCaptor.capture());
        Set<String> taskCodes = recordCaptor.getAllValues().stream()
                .map(record -> JsonUtils.parseObject(record.getSourcePayloadJson(), ThirdPartyFeedbackImportPayload.class))
                .map(ThirdPartyFeedbackImportPayload::getTaskCode)
                .collect(java.util.stream.Collectors.toSet());
        assertEquals(Set.of("TASK-001", "TASK-002"), taskCodes);
        for (MesProFeedbackImportRecordDO record : recordCaptor.getAllValues()) {
            BigDecimal simulatedQuantity = JsonUtils.parseObject(record.getSourcePayloadJson(),
                    ThirdPartyFeedbackImportPayload.class).getFeedbackQuantity();
            assertTrue(simulatedQuantity.compareTo(new BigDecimal("100")) >= 0);
            assertTrue(simulatedQuantity.compareTo(new BigDecimal("10000")) <= 0);
            assertTrue(simulatedQuantity.stripTrailingZeros().scale() <= 0);
        }
    }

    @Test
    void simulateImportWorkbook_shouldFailWhenNoEligibleSourceExists() {
        when(scheduleOrderProcessMapper.selectList(any())).thenReturn(List.of());

        try (MockedStatic<SecurityFrameworkUtils> mockedSecurity = mockStatic(SecurityFrameworkUtils.class)) {
            mockedSecurity.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1L);
            when(adminUserMapper.selectById(1L)).thenReturn(AdminUserDO.builder().id(1L).username("aoteman").build());

            ServiceException ex = assertThrows(ServiceException.class, () -> service.simulateImportWorkbook(2));
            assertEquals(PRO_FEEDBACK_SIMULATE_SOURCE_NOT_EXISTS.getCode(), ex.getCode());
        }
    }

    @Test
    void simulateImportWorkbook_shouldFailWhenEligibleSourceLessThanRequestedCount() {
        AdminUserDO currentUser = AdminUserDO.builder().id(1L).username("aoteman").nickname("芋道1").build();
        MesProScheduleOrderProcessDO scheduleOrderProcess = MesProScheduleOrderProcessDO.builder()
                .id(20L)
                .scheduleOrderId(10L)
                .processId(2000L)
                .remainingQuantity(new BigDecimal("8"))
                .enabled(true)
                .build();
        MesProScheduleOrderDO scheduleOrder = MesProScheduleOrderDO.builder()
                .id(10L)
                .erpWorkOrderCode("WO-001")
                .workOrderId(100L)
                .productId(1000L)
                .status(MesProScheduleOrderStatusEnum.IN_PROGRESS.getStatus())
                .build();

        when(adminUserMapper.selectById(1L)).thenReturn(currentUser);
        when(scheduleOrderProcessMapper.selectList(any())).thenReturn(List.of(scheduleOrderProcess));
        when(scheduleOrderMapper.selectById(10L)).thenReturn(scheduleOrder);
        when(taskScheduleExtMapper.selectListByScheduleOrderProcessIds(List.of(20L)))
                .thenReturn(List.of(MesProTaskScheduleExtDO.builder().taskId(300L).scheduleOrderProcessId(20L).build()));
        when(taskMapper.selectListByIds(List.of(300L))).thenReturn(List.of(MesProTaskDO.builder().id(300L).code("TASK-001").build()));
        when(workOrderMapper.selectById(100L)).thenReturn(MesProWorkOrderDO.builder().id(100L).productId(1000L).build());
        when(itemMapper.selectById(1000L)).thenReturn(MesMdItemDO.builder().id(1000L).code("ITEM-001").build());
        when(processMapper.selectById(2000L)).thenReturn(MesProProcessDO.builder().id(2000L).code("PROC-001").name("球囊裁剪").build());

        try (MockedStatic<SecurityFrameworkUtils> mockedSecurity = mockStatic(SecurityFrameworkUtils.class)) {
            mockedSecurity.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1L);

            ServiceException ex = assertThrows(ServiceException.class, () -> service.simulateImportWorkbook(2));
            assertEquals(PRO_FEEDBACK_SIMULATE_SOURCE_NOT_ENOUGH.getCode(), ex.getCode());
        }
    }
}
