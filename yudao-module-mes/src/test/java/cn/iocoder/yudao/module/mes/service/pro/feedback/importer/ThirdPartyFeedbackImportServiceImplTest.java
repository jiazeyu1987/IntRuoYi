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

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_SIMULATE_SOURCE_NOT_EXISTS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockStatic;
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

            ThirdPartyFeedbackImportResult result = service.simulateImportWorkbook();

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
        assertEquals(new BigDecimal("1"), payload.getFeedbackQuantity());
        assertEquals("WO-001", payload.getWorkOrderCode());
        assertEquals("TASK-001", payload.getTaskCode());
    }

    @Test
    void simulateImportWorkbook_shouldFailWhenNoEligibleSourceExists() {
        when(scheduleOrderProcessMapper.selectList(any())).thenReturn(List.of());

        try (MockedStatic<SecurityFrameworkUtils> mockedSecurity = mockStatic(SecurityFrameworkUtils.class)) {
            mockedSecurity.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1L);
            when(adminUserMapper.selectById(1L)).thenReturn(AdminUserDO.builder().id(1L).username("aoteman").build());

            ServiceException ex = assertThrows(ServiceException.class, () -> service.simulateImportWorkbook());
            assertEquals(PRO_FEEDBACK_SIMULATE_SOURCE_NOT_EXISTS.getCode(), ex.getCode());
        }
    }
}
