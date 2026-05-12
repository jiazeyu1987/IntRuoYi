package cn.iocoder.yudao.module.erp.service.purchase.sync;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.order.ErpPurchaseOrderSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpKingdeePurchaseOrderSyncRecordDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpKingdeePurchaseOrderSyncRecordMapper;
import cn.iocoder.yudao.module.erp.service.purchase.ErpPurchaseOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;

@Service
@Validated
@RequiredArgsConstructor
public class ErpKingdeePurchaseOrderSyncServiceImpl implements ErpKingdeePurchaseOrderSyncService {

    private final ErpKingdeePurchaseOrderClient kingdeePurchaseOrderClient;
    private final ErpKingdeeProperties kingdeeProperties;
    private final ErpKingdeePurchaseOrderSyncRecordMapper syncRecordMapper;
    private final ErpPurchaseOrderService purchaseOrderService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErpKingdeePurchaseOrderSyncResult syncPurchaseOrders() {
        kingdeeProperties.validatePurchaseOrderSyncConfig();
        List<ErpKingdeePurchaseOrder> purchaseOrders = kingdeePurchaseOrderClient.fetchPurchaseOrders(kingdeeProperties);

        ErpKingdeePurchaseOrderSyncResult result = new ErpKingdeePurchaseOrderSyncResult();
        for (ErpKingdeePurchaseOrder purchaseOrder : purchaseOrders) {
            if (syncRecordMapper.selectBySourceKey(ErpKingdeePurchaseOrder.FORM_ID, purchaseOrder.getFid()) != null) {
                result.addSkipped(purchaseOrder.getFid());
                continue;
            }

            ErpPurchaseOrderSaveReqVO createReqVO = buildCreateReqVO(purchaseOrder);
            Long purchaseOrderId = purchaseOrderService.createPurchaseOrder(createReqVO);
            syncRecordMapper.insert(buildSyncRecord(purchaseOrder, purchaseOrderId));
            result.addCreated(purchaseOrderId);
        }
        return result;
    }

    private ErpPurchaseOrderSaveReqVO buildCreateReqVO(ErpKingdeePurchaseOrder kingdeeOrder) {
        ErpPurchaseOrderSaveReqVO createReqVO = new ErpPurchaseOrderSaveReqVO();
        createReqVO.setSupplierId(resolveSupplierId(kingdeeOrder));
        createReqVO.setOrderTime(kingdeeOrder.getBillDate());
        createReqVO.setDiscountPercent(BigDecimal.ZERO);
        createReqVO.setRemark("Kingdee K3Cloud采购订单：" + kingdeeOrder.getBillNo());
        createReqVO.setItems(buildItems(kingdeeOrder));
        return createReqVO;
    }

    private List<ErpPurchaseOrderSaveReqVO.Item> buildItems(ErpKingdeePurchaseOrder kingdeeOrder) {
        if (CollUtil.isEmpty(kingdeeOrder.getLines())) {
            throw exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID, "purchase order lines are empty");
        }
        List<ErpPurchaseOrderSaveReqVO.Item> items = new ArrayList<>(kingdeeOrder.getLines().size());
        for (ErpKingdeePurchaseOrder.Line line : kingdeeOrder.getLines()) {
            ErpPurchaseOrderSaveReqVO.Item item = new ErpPurchaseOrderSaveReqVO.Item();
            item.setProductId(resolveProductId(line));
            item.setProductPrice(line.getPrice());
            item.setCount(line.getQuantity());
            item.setTaxPercent(line.getTaxPercent());
            item.setRemark(line.getRemark());
            items.add(item);
        }
        return items;
    }

    private Long resolveSupplierId(ErpKingdeePurchaseOrder kingdeeOrder) {
        Long supplierId = kingdeeProperties.getSupplierId(kingdeeOrder.getSupplierNumber());
        if (supplierId == null) {
            throw exception(KINGDEE_PURCHASE_ORDER_SUPPLIER_MAPPING_MISSING, kingdeeOrder.getSupplierNumber());
        }
        return supplierId;
    }

    private Long resolveProductId(ErpKingdeePurchaseOrder.Line line) {
        Long productId = kingdeeProperties.getProductId(line.getMaterialNumber());
        if (productId == null) {
            throw exception(KINGDEE_PURCHASE_ORDER_PRODUCT_MAPPING_MISSING, line.getMaterialNumber());
        }
        return productId;
    }

    private ErpKingdeePurchaseOrderSyncRecordDO buildSyncRecord(ErpKingdeePurchaseOrder kingdeeOrder,
                                                               Long purchaseOrderId) {
        ErpKingdeePurchaseOrderSyncRecordDO record = new ErpKingdeePurchaseOrderSyncRecordDO();
        record.setSourceFormId(ErpKingdeePurchaseOrder.FORM_ID);
        record.setSourceFid(kingdeeOrder.getFid());
        record.setSourceBillNo(kingdeeOrder.getBillNo());
        record.setPurchaseOrderId(purchaseOrderId);
        record.setSyncStatus(ErpKingdeePurchaseOrderSyncRecordDO.SYNC_STATUS_SUCCESS);
        record.setRawPayload(JsonUtils.toJsonString(kingdeeOrder));
        return record;
    }

}
