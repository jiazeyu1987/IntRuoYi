package cn.iocoder.yudao.module.mes.service.pro.workorder.sync;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil;
import cn.iocoder.yudao.module.erp.service.config.ErpKingdeeConfigService;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProductionOrder;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProductionOrderClient;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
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
import cn.iocoder.yudao.module.mes.enums.md.MesMdItemTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkOrderSourceTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkOrderStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkOrderTypeEnum;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID;

@Service
@Validated
@RequiredArgsConstructor
public class MesKingdeeProductionOrderSyncServiceImpl implements MesKingdeeProductionOrderSyncService {

    private static final String DEFAULT_ITEM_TYPE_CODE = "KINGDEE_PRODUCT";
    private static final String DEFAULT_ITEM_TYPE_NAME = "Kingdee Imported Product";

    private final ErpKingdeeProductionOrderClient productionOrderClient;
    private final ErpKingdeeConfigService kingdeeConfigService;
    private final MesProWorkOrderService workOrderService;
    private final MesProWorkOrderMapper workOrderMapper;
    private final MesKingdeeProductionOrderSyncRecordMapper syncRecordMapper;
    private final MesMdItemMapper itemMapper;
    private final MesMdItemTypeMapper itemTypeMapper;
    private final MesMdUnitMeasureMapper unitMeasureMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesKingdeeProductionOrderSyncResult syncWorkOrders() {
        ErpKingdeeProperties kingdeeProperties = kingdeeConfigService.getEffectiveProperties();
        kingdeeProperties.validateBaseConfig();
        List<ErpKingdeeProductionOrder> productionOrders = productionOrderClient.fetchProductionOrders(kingdeeProperties);
        MesKingdeeProductionOrderSyncResult result = new MesKingdeeProductionOrderSyncResult();
        for (ErpKingdeeProductionOrder productionOrder : productionOrders) {
            String sourceKey = buildSourceKey(productionOrder);
            if (syncRecordMapper.selectBySourceKey(productionOrder.getFid(), productionOrder.getMaterialNumber()) != null) {
                result.addSkipped(sourceKey);
                continue;
            }
            Long productId = ensureMesItem(productionOrder);
            Long workOrderId = workOrderService.createWorkOrder(buildCreateReqVO(productionOrder, productId));
            updateWorkOrderStatus(workOrderId, productionOrder);
            syncRecordMapper.insert(new MesKingdeeProductionOrderSyncRecordDO()
                    .setSourceFid(productionOrder.getFid())
                    .setSourceBillNo(productionOrder.getBillNo())
                    .setSourceMaterialNumber(productionOrder.getMaterialNumber())
                    .setWorkOrderId(workOrderId));
            result.addCreated(workOrderId);
        }
        return result;
    }

    private MesProWorkOrderSaveReqVO buildCreateReqVO(ErpKingdeeProductionOrder productionOrder, Long productId) {
        MesProWorkOrderSaveReqVO reqVO = new MesProWorkOrderSaveReqVO();
        reqVO.setCode(buildWorkOrderCode(productionOrder));
        reqVO.setName(productionOrder.getMaterialName());
        reqVO.setType(MesProWorkOrderTypeEnum.SELF.getType());
        reqVO.setOrderSourceType(resolveSourceType(productionOrder));
        reqVO.setOrderSourceCode(productionOrder.getBillNo());
        reqVO.setProductId(productId);
        reqVO.setQuantity(productionOrder.getQuantity());
        reqVO.setQuantityProduced(BigDecimal.ZERO);
        reqVO.setQuantityChanged(BigDecimal.ZERO);
        reqVO.setQuantityScheduled(BigDecimal.ZERO);
        reqVO.setRequestDate(resolveRequestDate(productionOrder));
        reqVO.setRemark("Kingdee K3Cloud production order: " + productionOrder.getBillNo());
        return reqVO;
    }

    private Integer resolveSourceType(ErpKingdeeProductionOrder productionOrder) {
        return StrUtil.isNotBlank(productionOrder.getSourceBillNo())
                ? MesProWorkOrderSourceTypeEnum.ORDER.getType()
                : MesProWorkOrderSourceTypeEnum.STORE.getType();
    }

    private LocalDateTime resolveRequestDate(ErpKingdeeProductionOrder productionOrder) {
        if (productionOrder.getPlannedEndDate() != null) {
            return productionOrder.getPlannedEndDate();
        }
        if (productionOrder.getPlannedStartDate() != null) {
            return productionOrder.getPlannedStartDate();
        }
        throw ServiceExceptionUtil.exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID,
                "production order request date is blank for bill " + productionOrder.getBillNo());
    }

    private Long ensureMesItem(ErpKingdeeProductionOrder productionOrder) {
        MesMdItemDO item = itemMapper.selectByCode(productionOrder.getMaterialNumber());
        if (item != null) {
            return item.getId();
        }
        item = new MesMdItemDO();
        item.setCode(productionOrder.getMaterialNumber());
        item.setName(productionOrder.getMaterialName());
        item.setSpecification(productionOrder.getMaterialSpecification());
        item.setUnitMeasureId(ensureUnitMeasure(productionOrder));
        item.setItemTypeId(ensureItemType());
        item.setStatus(CommonStatusEnum.ENABLE.getStatus());
        item.setSafeStockFlag(Boolean.FALSE);
        item.setMinStock(BigDecimal.ZERO);
        item.setMaxStock(BigDecimal.ZERO);
        item.setHighValue(Boolean.FALSE);
        item.setBatchFlag(Boolean.FALSE);
        item.setRemark("Kingdee imported item");
        itemMapper.insert(item);
        return item.getId();
    }

    private Long ensureItemType() {
        MesMdItemTypeDO itemType = itemTypeMapper.selectByParentIdAndCode(MesMdItemTypeDO.PARENT_ID_ROOT, DEFAULT_ITEM_TYPE_CODE);
        if (itemType != null) {
            return itemType.getId();
        }
        itemType = new MesMdItemTypeDO();
        itemType.setParentId(MesMdItemTypeDO.PARENT_ID_ROOT);
        itemType.setCode(DEFAULT_ITEM_TYPE_CODE);
        itemType.setName(DEFAULT_ITEM_TYPE_NAME);
        itemType.setItemOrProduct(MesMdItemTypeEnum.PRODUCT.getValue());
        itemType.setSort(0);
        itemType.setStatus(CommonStatusEnum.ENABLE.getStatus());
        itemTypeMapper.insert(itemType);
        return itemType.getId();
    }

    private Long ensureUnitMeasure(ErpKingdeeProductionOrder productionOrder) {
        String unitCode = StrUtil.blankToDefault(productionOrder.getUnitCode(), productionOrder.getUnitName());
        String unitName = StrUtil.blankToDefault(productionOrder.getUnitName(), unitCode);
        if (StrUtil.isBlank(unitCode) || StrUtil.isBlank(unitName)) {
            throw ServiceExceptionUtil.exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID,
                    "production order unit is blank for material " + productionOrder.getMaterialNumber());
        }
        MesMdUnitMeasureDO unitMeasure = unitMeasureMapper.selectByCode(unitCode);
        if (unitMeasure == null) {
            unitMeasure = unitMeasureMapper.selectByName(unitName);
        }
        if (unitMeasure != null) {
            return unitMeasure.getId();
        }
        unitMeasure = new MesMdUnitMeasureDO();
        unitMeasure.setCode(unitCode);
        unitMeasure.setName(unitName);
        unitMeasure.setPrimaryFlag(Boolean.TRUE);
        unitMeasure.setChangeRate(BigDecimal.ONE);
        unitMeasure.setStatus(CommonStatusEnum.ENABLE.getStatus());
        unitMeasure.setRemark("Kingdee imported unit");
        unitMeasureMapper.insert(unitMeasure);
        return unitMeasure.getId();
    }

    private void updateWorkOrderStatus(Long workOrderId, ErpKingdeeProductionOrder productionOrder) {
        Integer targetStatus = mapStatus(productionOrder.getStatus());
        if (targetStatus == null || targetStatus.equals(MesProWorkOrderStatusEnum.PREPARE.getStatus())) {
            return;
        }
        MesProWorkOrderDO update = new MesProWorkOrderDO().setId(workOrderId).setStatus(targetStatus);
        if (targetStatus.equals(MesProWorkOrderStatusEnum.FINISHED.getStatus())) {
            update.setFinishDate(LocalDateTime.now());
        }
        if (targetStatus.equals(MesProWorkOrderStatusEnum.CANCELED.getStatus())) {
            update.setCancelDate(LocalDateTime.now());
        }
        workOrderMapper.updateById(update);
    }

    private Integer mapStatus(String status) {
        // Kingdee PRD_MO business statuses: 1 plan, 2 plan-confirmed, 3 issued, 4 started,
        // 5 finished, 6 closed, 7 settled.
        return switch (StrUtil.nullToEmpty(status)) {
            case "1" -> MesProWorkOrderStatusEnum.PREPARE.getStatus();
            case "2", "3", "4" -> MesProWorkOrderStatusEnum.CONFIRMED.getStatus();
            case "5", "6", "7" -> MesProWorkOrderStatusEnum.FINISHED.getStatus();
            default -> throw ServiceExceptionUtil.exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID,
                    "unsupported production status: " + status);
        };
    }

    private String buildWorkOrderCode(ErpKingdeeProductionOrder productionOrder) {
        if (StrUtil.isBlank(productionOrder.getBillNo())) {
            throw ServiceExceptionUtil.exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID,
                    "production order billNo is blank for fid " + productionOrder.getFid());
        }
        return productionOrder.getBillNo();
    }

    private String buildSourceKey(ErpKingdeeProductionOrder productionOrder) {
        return productionOrder.getFid() + ":" + productionOrder.getMaterialNumber();
    }

}
