package cn.iocoder.yudao.module.mes.service.md.item.sync;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil;
import cn.iocoder.yudao.module.erp.service.config.ErpKingdeeConfigService;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeMaterial;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeMaterialClient;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemTypeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.unitmeasure.MesMdUnitMeasureDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemTypeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.unitmeasure.MesMdUnitMeasureMapper;
import cn.iocoder.yudao.module.mes.enums.md.MesMdItemTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID;

@Service
@Validated
@RequiredArgsConstructor
public class MesKingdeeItemSyncServiceImpl implements MesKingdeeItemSyncService {

    static final String DEFAULT_ITEM_TYPE_CODE = "KINGDEE_PRODUCT";
    static final String DEFAULT_ITEM_TYPE_NAME = "金蝶同步产品";
    private static final String DEFAULT_ITEM_REMARK = "Kingdee imported item";
    private static final String DEFAULT_UNIT_REMARK = "Kingdee imported unit";

    private final ErpKingdeeMaterialClient materialClient;
    private final ErpKingdeeConfigService kingdeeConfigService;
    private final MesMdItemMapper itemMapper;
    private final MesMdItemTypeMapper itemTypeMapper;
    private final MesMdUnitMeasureMapper unitMeasureMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesKingdeeItemSyncResult syncItems() {
        ErpKingdeeProperties kingdeeProperties = kingdeeConfigService.getEffectiveProperties();
        kingdeeProperties.validateProductSyncConfig();
        List<ErpKingdeeMaterial> materials = materialClient.fetchMaterials(kingdeeProperties);

        Map<String, ErpKingdeeMaterial> materialMap = new LinkedHashMap<>();
        for (ErpKingdeeMaterial material : materials) {
            if (StrUtil.isBlank(material.getMaterialNumber())) {
                throw ServiceExceptionUtil.exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID,
                        "material number is blank");
            }
            materialMap.putIfAbsent(material.getMaterialNumber(), material);
        }

        List<MesMdItemDO> existingItems = itemMapper.selectListAll();
        Map<String, MesMdItemDO> existingItemMap = new LinkedHashMap<>();
        for (MesMdItemDO item : existingItems) {
            existingItemMap.putIfAbsent(item.getCode(), item);
        }

        Long itemTypeId = ensureProductItemTypeId();
        Map<String, Long> unitIds = new LinkedHashMap<>();
        MesKingdeeItemSyncResult result = new MesKingdeeItemSyncResult();
        for (ErpKingdeeMaterial material : materialMap.values()) {
            Long unitMeasureId = ensureUnitMeasureId(material, unitIds);
            Integer status = resolveStatus(material);
            MesMdItemDO existingItem = existingItemMap.remove(material.getMaterialNumber());
            if (existingItem == null) {
                itemMapper.insert(buildCreateItem(material, itemTypeId, unitMeasureId, status));
                result.addCreated();
                continue;
            }
            MesMdItemDO updateItem = buildUpdateItem(existingItem, material, itemTypeId, unitMeasureId, status);
            if (updateItem == null) {
                result.addSkipped();
                continue;
            }
            itemMapper.updateById(updateItem);
            result.addUpdated();
        }

        Set<String> syncedCodes = new LinkedHashSet<>(materialMap.keySet());
        for (MesMdItemDO existingItem : existingItemMap.values()) {
            if (syncedCodes.contains(existingItem.getCode())) {
                continue;
            }
            if (CommonStatusEnum.isDisable(existingItem.getStatus())) {
                result.addSkipped();
                continue;
            }
            itemMapper.updateById(new MesMdItemDO()
                    .setId(existingItem.getId())
                    .setStatus(CommonStatusEnum.DISABLE.getStatus()));
            result.addDisabled();
        }
        return result;
    }

    private MesMdItemDO buildCreateItem(ErpKingdeeMaterial material, Long itemTypeId,
                                        Long unitMeasureId, Integer status) {
        MesMdItemDO item = new MesMdItemDO();
        item.setCode(material.getMaterialNumber());
        item.setName(material.getMaterialName());
        item.setSpecification(StrUtil.emptyToNull(material.getSpecification()));
        item.setUnitMeasureId(unitMeasureId);
        item.setItemTypeId(itemTypeId);
        item.setStatus(status);
        item.setSafeStockFlag(Boolean.FALSE);
        item.setMinStock(BigDecimal.ZERO);
        item.setMaxStock(BigDecimal.ZERO);
        item.setHighValue(Boolean.FALSE);
        item.setBatchFlag(Boolean.FALSE);
        item.setRemark(DEFAULT_ITEM_REMARK);
        return item;
    }

    private MesMdItemDO buildUpdateItem(MesMdItemDO existingItem, ErpKingdeeMaterial material,
                                        Long itemTypeId, Long unitMeasureId, Integer status) {
        String specification = StrUtil.emptyToNull(material.getSpecification());
        if (Objects.equals(existingItem.getCode(), material.getMaterialNumber())
                && Objects.equals(existingItem.getName(), material.getMaterialName())
                && Objects.equals(existingItem.getSpecification(), specification)
                && Objects.equals(existingItem.getUnitMeasureId(), unitMeasureId)
                && Objects.equals(existingItem.getItemTypeId(), itemTypeId)
                && Objects.equals(existingItem.getStatus(), status)) {
            return null;
        }
        MesMdItemDO update = new MesMdItemDO();
        update.setId(existingItem.getId());
        update.setCode(material.getMaterialNumber());
        update.setName(material.getMaterialName());
        update.setSpecification(specification);
        update.setUnitMeasureId(unitMeasureId);
        update.setItemTypeId(itemTypeId);
        update.setStatus(status);
        return update;
    }

    private Long ensureProductItemTypeId() {
        MesMdItemTypeDO itemType = itemTypeMapper.selectByParentIdAndCode(
                MesMdItemTypeDO.PARENT_ID_ROOT, DEFAULT_ITEM_TYPE_CODE);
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

    private Long ensureUnitMeasureId(ErpKingdeeMaterial material, Map<String, Long> unitIds) {
        String unitName = StrUtil.trimToEmpty(material.getUnitName());
        if (StrUtil.isBlank(unitName)) {
            throw ServiceExceptionUtil.exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID,
                    "material unit is blank for material " + material.getMaterialNumber());
        }
        return unitIds.computeIfAbsent(unitName, key -> {
            MesMdUnitMeasureDO unitMeasure = unitMeasureMapper.selectByCode(key);
            if (unitMeasure == null) {
                unitMeasure = unitMeasureMapper.selectByName(key);
            }
            if (unitMeasure != null) {
                return unitMeasure.getId();
            }
            unitMeasure = new MesMdUnitMeasureDO();
            unitMeasure.setCode(key);
            unitMeasure.setName(key);
            unitMeasure.setPrimaryFlag(Boolean.TRUE);
            unitMeasure.setChangeRate(BigDecimal.ONE);
            unitMeasure.setStatus(CommonStatusEnum.ENABLE.getStatus());
            unitMeasure.setRemark(DEFAULT_UNIT_REMARK);
            unitMeasureMapper.insert(unitMeasure);
            return unitMeasure.getId();
        });
    }

    private Integer resolveStatus(ErpKingdeeMaterial material) {
        return switch (StrUtil.nullToEmpty(material.getForbidStatus())) {
            case "A" -> CommonStatusEnum.ENABLE.getStatus();
            case "B" -> CommonStatusEnum.DISABLE.getStatus();
            default -> throw ServiceExceptionUtil.exception(KINGDEE_PURCHASE_ORDER_RESPONSE_INVALID,
                    "unsupported material forbid status: " + material.getForbidStatus());
        };
    }

}
