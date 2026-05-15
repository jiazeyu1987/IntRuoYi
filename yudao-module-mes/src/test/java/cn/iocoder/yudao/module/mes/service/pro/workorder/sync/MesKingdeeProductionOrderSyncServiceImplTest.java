package cn.iocoder.yudao.module.mes.service.pro.workorder.sync;

import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProductionOrder;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProductionOrderClient;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
import cn.iocoder.yudao.module.erp.service.config.ErpKingdeeConfigService;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.MesProWorkOrderSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemTypeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.unitmeasure.MesMdUnitMeasureDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesKingdeeProductionOrderSyncRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemTypeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.unitmeasure.MesMdUnitMeasureMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesKingdeeProductionOrderSyncRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkOrderStatusEnum;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesKingdeeProductionOrderSyncServiceImplTest {

    @Mock
    private ErpKingdeeProductionOrderClient productionOrderClient;
    @Mock
    private ErpKingdeeConfigService kingdeeConfigService;
    @Mock
    private MesProWorkOrderService workOrderService;
    @Mock
    private MesProWorkOrderMapper workOrderMapper;
    @Mock
    private MesKingdeeProductionOrderSyncRecordMapper syncRecordMapper;
    @Mock
    private MesMdItemMapper itemMapper;
    @Mock
    private MesMdItemTypeMapper itemTypeMapper;
    @Mock
    private MesMdUnitMeasureMapper unitMeasureMapper;

    private ErpKingdeeProperties kingdeeProperties;
    private MesKingdeeProductionOrderSyncServiceImpl syncService;

    @BeforeEach
    void setUp() {
        kingdeeProperties = new ErpKingdeeProperties();
        kingdeeProperties.setBaseUrl("https://k3.example.com");
        kingdeeProperties.setAcctId("acct");
        kingdeeProperties.setUsername("user");
        kingdeeProperties.setPassword("password");
        kingdeeProperties.setLcid(2052);
        when(kingdeeConfigService.getEffectiveProperties()).thenReturn(kingdeeProperties);
        syncService = new MesKingdeeProductionOrderSyncServiceImpl(
                productionOrderClient, kingdeeConfigService, workOrderService, workOrderMapper,
                syncRecordMapper, itemMapper, itemTypeMapper, unitMeasureMapper);
    }

    @Test
    void syncWorkOrders_autoCreatesItemUnitTypeAndWorkOrder() {
        ErpKingdeeProductionOrder order = buildOrder();
        when(productionOrderClient.fetchProductionOrders(kingdeeProperties)).thenReturn(List.of(order));
        when(syncRecordMapper.selectBySourceKey("310119", "MAT-001")).thenReturn(null);
        when(itemMapper.selectByCode("MAT-001")).thenReturn(null);
        when(itemTypeMapper.selectByParentIdAndCode(MesMdItemTypeDO.PARENT_ID_ROOT, "KINGDEE_PRODUCT")).thenReturn(null);
        when(unitMeasureMapper.selectByCode("kg")).thenReturn(null);
        when(unitMeasureMapper.selectByName("千克")).thenReturn(null);
        when(workOrderService.createWorkOrder(any(MesProWorkOrderSaveReqVO.class))).thenReturn(501L);
        doAnswer(invocation -> {
            MesMdItemTypeDO itemType = invocation.getArgument(0);
            itemType.setId(30L);
            return 1;
        }).when(itemTypeMapper).insert(any(MesMdItemTypeDO.class));
        doAnswer(invocation -> {
            MesMdUnitMeasureDO unit = invocation.getArgument(0);
            unit.setId(40L);
            return 1;
        }).when(unitMeasureMapper).insert(any(MesMdUnitMeasureDO.class));
        doAnswer(invocation -> {
            MesMdItemDO item = invocation.getArgument(0);
            item.setId(20L);
            return 1;
        }).when(itemMapper).insert(any(MesMdItemDO.class));

        MesKingdeeProductionOrderSyncResult result = syncService.syncWorkOrders();

        assertEquals(1, result.getCreatedCount());
        ArgumentCaptor<MesProWorkOrderSaveReqVO> workOrderCaptor = ArgumentCaptor.forClass(MesProWorkOrderSaveReqVO.class);
        verify(workOrderService).createWorkOrder(workOrderCaptor.capture());
        MesProWorkOrderSaveReqVO reqVO = workOrderCaptor.getValue();
        assertEquals(20L, reqVO.getProductId());
        assertEquals("881MO091049", reqVO.getCode());
        assertEquals("881MO091049", reqVO.getOrderSourceCode());
        verify(workOrderMapper).updateById(any(MesProWorkOrderDO.class));
        verify(syncRecordMapper).insert(any(MesKingdeeProductionOrderSyncRecordDO.class));
    }

    @Test
    void syncWorkOrders_skipsExistingSourceRecord() {
        ErpKingdeeProductionOrder order = buildOrder();
        when(productionOrderClient.fetchProductionOrders(kingdeeProperties)).thenReturn(List.of(order));
        when(syncRecordMapper.selectBySourceKey("310119", "MAT-001"))
                .thenReturn(new MesKingdeeProductionOrderSyncRecordDO().setWorkOrderId(501L));

        MesKingdeeProductionOrderSyncResult result = syncService.syncWorkOrders();

        assertEquals(0, result.getCreatedCount());
        assertEquals(1, result.getSkippedCount());
        verify(workOrderService, never()).createWorkOrder(any(MesProWorkOrderSaveReqVO.class));
    }

    @Test
    void syncWorkOrders_mapsClosedKingdeeStatusToFinished() {
        ErpKingdeeProductionOrder order = buildOrder();
        order.setStatus("6");
        when(productionOrderClient.fetchProductionOrders(kingdeeProperties)).thenReturn(List.of(order));
        when(syncRecordMapper.selectBySourceKey("310119", "MAT-001")).thenReturn(null);
        when(itemMapper.selectByCode("MAT-001")).thenReturn(new MesMdItemDO().setId(20L));
        when(workOrderService.createWorkOrder(any(MesProWorkOrderSaveReqVO.class))).thenReturn(501L);

        syncService.syncWorkOrders();

        ArgumentCaptor<MesProWorkOrderDO> updateCaptor = ArgumentCaptor.forClass(MesProWorkOrderDO.class);
        verify(workOrderMapper).updateById(updateCaptor.capture());
        MesProWorkOrderDO update = updateCaptor.getValue();
        assertEquals(MesProWorkOrderStatusEnum.FINISHED.getStatus(), update.getStatus());
        assertNotNull(update.getFinishDate());
    }

    private static ErpKingdeeProductionOrder buildOrder() {
        ErpKingdeeProductionOrder order = new ErpKingdeeProductionOrder();
        order.setFid("310119");
        order.setBillNo("881MO091049");
        order.setMaterialNumber("MAT-001");
        order.setMaterialName("Material A");
        order.setMaterialSpecification("Spec A");
        order.setUnitCode("kg");
        order.setUnitName("千克");
        order.setQuantity(new BigDecimal("12"));
        order.setPlannedStartDate(LocalDateTime.of(2026, 3, 25, 0, 0));
        order.setPlannedEndDate(LocalDateTime.of(2026, 3, 25, 0, 0));
        order.setStatus("2");
        return order;
    }

}
