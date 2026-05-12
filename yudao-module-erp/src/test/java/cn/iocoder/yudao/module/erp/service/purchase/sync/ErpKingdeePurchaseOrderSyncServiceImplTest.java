package cn.iocoder.yudao.module.erp.service.purchase.sync;

import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.order.ErpPurchaseOrderSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpKingdeePurchaseOrderSyncRecordDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpKingdeePurchaseOrderSyncRecordMapper;
import cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.erp.service.purchase.ErpPurchaseOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ErpKingdeePurchaseOrderSyncServiceImplTest {

    @Mock
    private ErpKingdeePurchaseOrderClient kingdeePurchaseOrderClient;
    @Mock
    private ErpKingdeePurchaseOrderSyncRecordMapper syncRecordMapper;
    @Mock
    private ErpPurchaseOrderService purchaseOrderService;

    private ErpKingdeeProperties kingdeeProperties;
    private ErpKingdeePurchaseOrderSyncServiceImpl syncService;

    @BeforeEach
    void setUp() {
        kingdeeProperties = buildConfiguredProperties();
        syncService = new ErpKingdeePurchaseOrderSyncServiceImpl(
                kingdeePurchaseOrderClient, kingdeeProperties, syncRecordMapper, purchaseOrderService);
    }

    @Test
    void syncPurchaseOrders_createsLocalPurchaseOrderAndRecord() {
        ErpKingdeePurchaseOrder kingdeeOrder = buildKingdeeOrder("10001", "PO20260512001", "MAT-001");
        when(kingdeePurchaseOrderClient.fetchPurchaseOrders(kingdeeProperties)).thenReturn(List.of(kingdeeOrder));
        when(syncRecordMapper.selectBySourceKey(ErpKingdeePurchaseOrder.FORM_ID, "10001")).thenReturn(null);
        when(purchaseOrderService.createPurchaseOrder(any(ErpPurchaseOrderSaveReqVO.class))).thenReturn(501L);

        ErpKingdeePurchaseOrderSyncResult result = syncService.syncPurchaseOrders();

        assertEquals(1, result.getCreatedCount());
        assertEquals(0, result.getSkippedCount());
        assertEquals(List.of(501L), result.getCreatedPurchaseOrderIds());

        ArgumentCaptor<ErpPurchaseOrderSaveReqVO> orderCaptor = ArgumentCaptor.forClass(ErpPurchaseOrderSaveReqVO.class);
        verify(purchaseOrderService).createPurchaseOrder(orderCaptor.capture());
        ErpPurchaseOrderSaveReqVO createReqVO = orderCaptor.getValue();
        assertEquals(10L, createReqVO.getSupplierId());
        assertEquals(LocalDateTime.of(2026, 5, 12, 9, 30), createReqVO.getOrderTime());
        assertEquals(1, createReqVO.getItems().size());
        assertEquals(20L, createReqVO.getItems().get(0).getProductId());
        assertEquals(new BigDecimal("3.500"), createReqVO.getItems().get(0).getCount());
        assertEquals(new BigDecimal("15.20"), createReqVO.getItems().get(0).getProductPrice());
        assertEquals(new BigDecimal("13"), createReqVO.getItems().get(0).getTaxPercent());

        ArgumentCaptor<ErpKingdeePurchaseOrderSyncRecordDO> recordCaptor =
                ArgumentCaptor.forClass(ErpKingdeePurchaseOrderSyncRecordDO.class);
        verify(syncRecordMapper).insert(recordCaptor.capture());
        ErpKingdeePurchaseOrderSyncRecordDO syncRecord = recordCaptor.getValue();
        assertEquals(ErpKingdeePurchaseOrder.FORM_ID, syncRecord.getSourceFormId());
        assertEquals("10001", syncRecord.getSourceFid());
        assertEquals("PO20260512001", syncRecord.getSourceBillNo());
        assertEquals(501L, syncRecord.getPurchaseOrderId());
        assertEquals(ErpKingdeePurchaseOrderSyncRecordDO.SYNC_STATUS_SUCCESS, syncRecord.getSyncStatus());
    }

    @Test
    void syncPurchaseOrders_skipsExistingSourceRecord() {
        ErpKingdeePurchaseOrder kingdeeOrder = buildKingdeeOrder("10001", "PO20260512001", "MAT-001");
        when(kingdeePurchaseOrderClient.fetchPurchaseOrders(kingdeeProperties)).thenReturn(List.of(kingdeeOrder));
        when(syncRecordMapper.selectBySourceKey(ErpKingdeePurchaseOrder.FORM_ID, "10001"))
                .thenReturn(new ErpKingdeePurchaseOrderSyncRecordDO().setPurchaseOrderId(501L));

        ErpKingdeePurchaseOrderSyncResult result = syncService.syncPurchaseOrders();

        assertEquals(0, result.getCreatedCount());
        assertEquals(1, result.getSkippedCount());
        assertEquals(List.of("10001"), result.getSkippedSourceFids());
        verify(purchaseOrderService, never()).createPurchaseOrder(any());
        verify(syncRecordMapper, never()).insert(any(ErpKingdeePurchaseOrderSyncRecordDO.class));
    }

    @Test
    void syncPurchaseOrders_missingBaseUrlFailsBeforeExternalCall() {
        kingdeeProperties.setBaseUrl("");

        assertServiceException(() -> syncService.syncPurchaseOrders(),
                ErrorCodeConstants.KINGDEE_PURCHASE_ORDER_CONFIG_MISSING,
                "yudao.erp.kingdee.base-url");
        verifyNoInteractions(kingdeePurchaseOrderClient, syncRecordMapper, purchaseOrderService);
    }

    @Test
    void syncPurchaseOrders_missingMaterialMappingFailsWithoutCreatingOrder() {
        ErpKingdeePurchaseOrder kingdeeOrder = buildKingdeeOrder("10001", "PO20260512001", "MAT-NO-MAP");
        when(kingdeePurchaseOrderClient.fetchPurchaseOrders(kingdeeProperties)).thenReturn(List.of(kingdeeOrder));
        when(syncRecordMapper.selectBySourceKey(ErpKingdeePurchaseOrder.FORM_ID, "10001")).thenReturn(null);

        assertServiceException(() -> syncService.syncPurchaseOrders(),
                ErrorCodeConstants.KINGDEE_PURCHASE_ORDER_PRODUCT_MAPPING_MISSING,
                "MAT-NO-MAP");
        verify(purchaseOrderService, never()).createPurchaseOrder(any());
        verify(syncRecordMapper, never()).insert(any(ErpKingdeePurchaseOrderSyncRecordDO.class));
    }

    private static ErpKingdeeProperties buildConfiguredProperties() {
        ErpKingdeeProperties properties = new ErpKingdeeProperties();
        properties.setBaseUrl("https://k3.example.com/K3Cloud");
        properties.setAcctId("acct");
        properties.setUsername("kingdee-user");
        properties.setPassword("kingdee-password");
        properties.setLcid(2052);

        ErpKingdeeProperties.PurchaseOrderProperties purchaseOrder = new ErpKingdeeProperties.PurchaseOrderProperties();
        purchaseOrder.setPurchaseOrgNumber("881");
        purchaseOrder.setQueryDays(1);
        purchaseOrder.setQueryLimit(200);
        purchaseOrder.setSupplierMappings(Map.of("SUP-001", 10L));
        purchaseOrder.setMaterialMappings(Map.of("MAT-001", 20L));
        properties.setPurchaseOrder(purchaseOrder);
        return properties;
    }

    private static ErpKingdeePurchaseOrder buildKingdeeOrder(String fid, String billNo, String materialNumber) {
        ErpKingdeePurchaseOrder.Line line = new ErpKingdeePurchaseOrder.Line();
        line.setMaterialNumber(materialNumber);
        line.setMaterialName("Material A");
        line.setQuantity(new BigDecimal("3.500"));
        line.setPrice(new BigDecimal("15.20"));
        line.setTaxPercent(new BigDecimal("13"));
        line.setRemark("Line remark");

        ErpKingdeePurchaseOrder order = new ErpKingdeePurchaseOrder();
        order.setFid(fid);
        order.setBillNo(billNo);
        order.setBillDate(LocalDateTime.of(2026, 5, 12, 9, 30));
        order.setDocumentStatus("C");
        order.setSupplierNumber("SUP-001");
        order.setSupplierName("Supplier A");
        order.setLines(List.of(line));
        return order;
    }

}
