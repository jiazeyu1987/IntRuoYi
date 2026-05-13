package cn.iocoder.yudao.module.mes.service.pro.schedule;

import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.MesProAutoSchedulePreviewReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.MesProAutoSchedulePreviewRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.cal.plan.MesCalPlanDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.cal.plan.MesCalPlanShiftDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdProductionLineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProCapacityPlanDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProTaskScheduleExtDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderBomDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.materialstock.MesWmMaterialStockDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.*;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderBomMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.wm.materialstock.MesWmMaterialStockMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesTimeUnitTypeEnum;
import cn.iocoder.yudao.module.mes.service.cal.holiday.MesCalHolidayService;
import cn.iocoder.yudao.module.mes.service.cal.plan.MesCalPlanService;
import cn.iocoder.yudao.module.mes.service.cal.plan.MesCalPlanShiftService;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdProductionLineService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProductService;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MesProAutoScheduleServiceImplTest {

    @InjectMocks
    private MesProAutoScheduleServiceImpl autoScheduleService;

    @Mock
    private MesProWorkOrderService workOrderService;
    @Mock
    private MesProWorkOrderMapper workOrderMapper;
    @Mock
    private MesProWorkOrderBomMapper workOrderBomMapper;
    @Mock
    private MesProTaskMapper taskMapper;
    @Mock
    private MesMdWorkstationMapper workstationMapper;
    @Mock
    private MesWmMaterialStockMapper materialStockMapper;
    @Mock
    private MesProRouteProductService routeProductService;
    @Mock
    private MesProRouteProcessService routeProcessService;
    @Mock
    private MesMdProductionLineService productionLineService;
    @Mock
    private MesCalPlanService planService;
    @Mock
    private MesCalPlanShiftService planShiftService;
    @Mock
    private MesCalHolidayService holidayService;
    @Mock
    private MesMdItemService itemService;
    @Mock
    private MesProProcessService processService;
    @Mock
    private MesMdAutoCodeRecordService autoCodeRecordService;
    @Mock
    private MesProCapacityPlanMapper capacityPlanMapper;
    @Mock
    private MesProCapacityActualMapper capacityActualMapper;
    @Mock
    private MesProTaskScheduleExtMapper taskScheduleExtMapper;
    @Mock
    private MesProTaskDependencyMapper taskDependencyMapper;
    @Mock
    private MesProScheduleIssueMapper scheduleIssueMapper;

    private MesProWorkOrderDO workOrder;
    private MesProRouteProductDO routeProduct;
    private MesProRouteProcessDO routeProcess;
    private MesProWorkOrderBomDO workOrderBom;
    private MesMdItemDO productItem;
    private MesMdItemDO materialItem;
    private MesMdWorkstationDO workstation;
    private MesMdProductionLineDO productionLine;
    private MesCalPlanDO plan;
    private MesCalPlanShiftDO shift;
    private MesProCapacityPlanDO capacityPlan;
    private MesWmMaterialStockDO stock;

    @BeforeEach
    void setUp() {
        workOrder = MesProWorkOrderDO.builder()
                .id(1L)
                .code("WO-001")
                .productId(100L)
                .quantity(BigDecimal.ONE)
                .clientId(10L)
                .build();
        routeProduct = MesProRouteProductDO.builder()
                .id(2L)
                .routeId(20L)
                .itemId(100L)
                .quantity(1)
                .productionTime(new BigDecimal("8"))
                .timeUnitType(MesTimeUnitTypeEnum.HOUR.getType())
                .build();
        routeProcess = MesProRouteProcessDO.builder()
                .id(3L)
                .routeId(20L)
                .processId(300L)
                .sort(1)
                .prepareTime(0)
                .waitTime(0)
                .colorCode("#1677ff")
                .build();
        workOrderBom = MesProWorkOrderBomDO.builder()
                .id(4L)
                .workOrderId(1L)
                .itemId(200L)
                .quantity(BigDecimal.ONE)
                .build();
        productItem = new MesMdItemDO();
        productItem.setId(100L);
        productItem.setCode("ITEM-PROD");
        productItem.setName("成品A");
        materialItem = new MesMdItemDO();
        materialItem.setId(200L);
        materialItem.setCode("ITEM-BOM");
        materialItem.setName("物料B");
        workstation = MesMdWorkstationDO.builder()
                .id(30L)
                .name("WS-1")
                .processId(300L)
                .productionLineId(40L)
                .status(0)
                .build();
        productionLine = MesMdProductionLineDO.builder()
                .id(40L)
                .name("LINE-1")
                .calendarPlanId(50L)
                .status(0)
                .workshopId(60L)
                .build();
        plan = MesCalPlanDO.builder()
                .id(50L)
                .startDate(LocalDateTime.of(2026, 5, 14, 0, 0))
                .endDate(LocalDateTime.of(2026, 5, 20, 0, 0))
                .build();
        shift = MesCalPlanShiftDO.builder()
                .id(11L)
                .planId(50L)
                .name("DAY")
                .startTime("08:00")
                .endTime("16:00")
                .build();
        capacityPlan = MesProCapacityPlanDO.builder()
                .id(70L)
                .lineId(40L)
                .calendarDate(LocalDateTime.of(2026, 5, 14, 0, 0))
                .shiftId(11L)
                .capacityMinutes(480)
                .enabled(Boolean.TRUE)
                .build();
        stock = MesWmMaterialStockDO.builder()
                .id(80L)
                .itemId(200L)
                .quantity(new BigDecimal("10"))
                .frozen(Boolean.FALSE)
                .build();

        when(workOrderService.getWorkOrderList(any())).thenReturn(List.of(workOrder));
        lenient().when(workOrderService.getWorkOrderMap(any())).thenReturn(Map.of(workOrder.getId(), workOrder));
        when(routeProductService.getRouteProductByItemId(100L)).thenReturn(routeProduct);
        when(routeProcessService.getRouteProcessListByRouteId(20L)).thenReturn(List.of(routeProcess));
        when(itemService.getItemMap(any())).thenAnswer(invocation -> {
            Collection<Long> ids = invocation.getArgument(0);
            Map<Long, MesMdItemDO> map = new LinkedHashMap<>();
            if (ids.contains(100L)) {
                map.put(100L, productItem);
            }
            if (ids.contains(200L)) {
                map.put(200L, materialItem);
            }
            return map;
        });
        lenient().when(processService.getProcessMap(any())).thenReturn(Map.of());
        lenient().when(taskScheduleExtMapper.selectListByTaskIds(any())).thenReturn(Collections.emptyList());
        lenient().when(taskMapper.selectListByWorkstationIds(any())).thenReturn(Collections.emptyList());
        lenient().when(capacityActualMapper.selectListByLineIdsAndDate(any(), any())).thenReturn(Collections.emptyList());
        lenient().when(holidayService.getHolidayByDay(any())).thenReturn(null);
    }

    @Test
    void preview_shouldBlockShortageAndNotWriteTasks() {
        MesWmMaterialStockDO shortageStock = MesWmMaterialStockDO.builder()
                .id(81L)
                .itemId(200L)
                .quantity(new BigDecimal("0.5"))
                .frozen(Boolean.FALSE)
                .build();
        when(workOrderBomMapper.selectListByWorkOrderIds(any())).thenReturn(List.of(workOrderBom));
        when(materialStockMapper.selectListByItemIds(any())).thenReturn(List.of(shortageStock));
        when(workstationMapper.selectListByProcessIds(any(), any())).thenReturn(Collections.emptyList());
        when(productionLineService.getProductionLineMap(any())).thenReturn(Collections.emptyMap());
        when(planService.getPlanMap(any())).thenReturn(Collections.emptyMap());
        when(capacityPlanMapper.selectListByLineIdsAndDate(any(), any())).thenReturn(Collections.emptyList());
        when(taskMapper.selectListByWorkOrderIds(any())).thenReturn(Collections.emptyList());

        MesProAutoSchedulePreviewRespVO preview = autoScheduleService.preview(buildReq());

        assertTrue(preview.getPreviewOnly());
        assertEquals(1, preview.getSummary().getBlockingIssueCount());
        assertEquals(1, preview.getSummary().getShortageCount());
        assertEquals("MATERIAL", preview.getIssues().get(0).getIssueType());
        assertEquals(1, preview.getTasks().size());
        verify(taskMapper, never()).insert(any(MesProTaskDO.class));
        verify(taskScheduleExtMapper, never()).insert(any(MesProTaskScheduleExtDO.class));
        verify(workOrderMapper, never()).updateQuantityScheduled(anyLong(), any());
    }

    @Test
    void apply_shouldCreateTaskAndSyncQuantityScheduled() {
        List<MesProTaskDO> storedTasks = new ArrayList<>();
        when(workOrderBomMapper.selectListByWorkOrderIds(any())).thenReturn(List.of(workOrderBom));
        when(materialStockMapper.selectListByItemIds(any())).thenReturn(List.of(stock));
        when(workstationMapper.selectListByProcessIds(any(), any())).thenReturn(List.of(workstation));
        when(productionLineService.getProductionLineMap(any())).thenReturn(Map.of(40L, productionLine));
        when(planService.getPlanMap(any())).thenReturn(Map.of(50L, plan));
        when(planShiftService.getPlanShiftListByPlanId(50L)).thenReturn(List.of(shift));
        when(capacityPlanMapper.selectListByLineIdsAndDate(any(), any())).thenReturn(List.of(capacityPlan));
        when(taskMapper.selectListByWorkOrderIds(any())).thenAnswer(invocation -> new ArrayList<>(storedTasks));
        when(autoCodeRecordService.generateAutoCode(anyString())).thenReturn("PT-001");
        doAnswer(invocation -> {
            MesProTaskDO task = invocation.getArgument(0);
            task.setId(500L + storedTasks.size());
            storedTasks.add(task);
            return 1;
        }).when(taskMapper).insert(any(MesProTaskDO.class));

        var response = autoScheduleService.apply(buildReq());

        assertTrue(response.getApplied());
        assertEquals(1, response.getCreatedTaskIds().size());
        assertEquals(1, storedTasks.size());
        assertEquals(LocalDateTime.of(2026, 5, 14, 8, 0), storedTasks.get(0).getStartTime());
        assertEquals(LocalDateTime.of(2026, 5, 14, 16, 0), storedTasks.get(0).getEndTime());
        assertEquals(1, storedTasks.get(0).getDuration());

        verify(taskScheduleExtMapper, times(1)).insert(any(MesProTaskScheduleExtDO.class));
        ArgumentCaptor<BigDecimal> quantityCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(workOrderMapper).updateQuantityScheduled(eq(1L), quantityCaptor.capture());
        assertEquals(0, BigDecimal.ONE.compareTo(quantityCaptor.getValue()));
        verify(scheduleIssueMapper, never()).insertBatch(any());
    }

    private MesProAutoSchedulePreviewReqVO buildReq() {
        MesProAutoSchedulePreviewReqVO reqVO = new MesProAutoSchedulePreviewReqVO();
        reqVO.setWorkOrderIds(List.of(1L));
        reqVO.setStartTime(LocalDateTime.of(2026, 5, 14, 8, 0));
        reqVO.setCapacityMode("PLANNED");
        reqVO.setPreserveManualLockedTasks(true);
        return reqVO;
    }

}
