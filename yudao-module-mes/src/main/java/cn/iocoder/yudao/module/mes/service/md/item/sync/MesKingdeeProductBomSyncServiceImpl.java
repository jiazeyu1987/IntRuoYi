package cn.iocoder.yudao.module.mes.service.md.item.sync;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil;
import cn.iocoder.yudao.module.erp.service.config.ErpKingdeeConfigService;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeBomClient;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeBomLine;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdProductBomDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdProductBomMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.MD_ITEM_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.MD_PRODUCT_BOM_ERP_SYNC_ITEM_CODE_MISSING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.MD_PRODUCT_BOM_ERP_SYNC_ITEM_MISSING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.MD_PRODUCT_BOM_ERP_SYNC_MULTI_VERSION;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.MD_PRODUCT_BOM_ERP_SYNC_NOT_FOUND;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.MD_PRODUCT_BOM_ERP_SYNC_RECURSIVE_ITEM;

@Service
@Validated
@RequiredArgsConstructor
public class MesKingdeeProductBomSyncServiceImpl implements MesKingdeeProductBomSyncService {

    private static final int ERP_BOM_QUANTITY_SCALE = 6;

    private final ErpKingdeeBomClient bomClient;
    private final ErpKingdeeConfigService kingdeeConfigService;
    private final MesMdItemMapper itemMapper;
    private final MesMdProductBomMapper productBomMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesKingdeeProductBomSyncResult syncErpBom(Long itemId) {
        MesMdItemDO item = itemMapper.selectById(itemId);
        if (item == null) {
            throw exception(MD_ITEM_NOT_EXISTS);
        }
        if (StrUtil.isBlank(item.getCode())) {
            throw exception(MD_PRODUCT_BOM_ERP_SYNC_ITEM_CODE_MISSING);
        }

        ErpKingdeeProperties kingdeeProperties = kingdeeConfigService.getEffectiveProperties();
        List<ErpKingdeeBomLine> bomLines = bomClient.fetchApprovedBomByParentMaterialNumber(
                kingdeeProperties, item.getCode());
        if (CollUtil.isEmpty(bomLines)) {
            throw exception(MD_PRODUCT_BOM_ERP_SYNC_NOT_FOUND, item.getCode());
        }

        Map<String, List<ErpKingdeeBomLine>> versionMap = groupByVersion(bomLines);
        if (versionMap.size() > 1) {
            throw ServiceExceptionUtil.exception(MD_PRODUCT_BOM_ERP_SYNC_MULTI_VERSION,
                    item.getCode(), String.join(", ", versionMap.keySet()));
        }
        Map.Entry<String, List<ErpKingdeeBomLine>> versionEntry = versionMap.entrySet().iterator().next();

        List<MesMdProductBomDO> newBomRows = buildProductBomRows(itemId, versionEntry.getValue());
        productBomMapper.deleteByItemId(itemId);
        if (CollUtil.isNotEmpty(newBomRows)) {
            productBomMapper.insertBatch(newBomRows);
        }

        MesKingdeeProductBomSyncResult result = new MesKingdeeProductBomSyncResult();
        result.setItemId(itemId);
        result.setErpBomVersion(versionEntry.getKey());
        result.setSyncedBomCount(newBomRows.size());
        return result;
    }

    private Map<String, List<ErpKingdeeBomLine>> groupByVersion(List<ErpKingdeeBomLine> bomLines) {
        Map<String, List<ErpKingdeeBomLine>> versionMap = new LinkedHashMap<>();
        for (ErpKingdeeBomLine line : bomLines) {
            versionMap.computeIfAbsent(line.getBomVersion(), key -> new ArrayList<>()).add(line);
        }
        return versionMap;
    }

    private List<MesMdProductBomDO> buildProductBomRows(Long itemId, List<ErpKingdeeBomLine> bomLines) {
        Set<String> missingCodes = new LinkedHashSet<>();
        List<MesMdProductBomDO> result = new ArrayList<>(bomLines.size());
        for (ErpKingdeeBomLine bomLine : bomLines) {
            MesMdItemDO localItem = itemMapper.selectByCode(bomLine.getChildMaterialNumber());
            if (localItem == null) {
                missingCodes.add(bomLine.getChildMaterialNumber());
                continue;
            }
            if (CollUtil.isNotEmpty(productBomMapper.selectByItemId(localItem.getId()))) {
                throw ServiceExceptionUtil.exception(MD_PRODUCT_BOM_ERP_SYNC_RECURSIVE_ITEM, localItem.getCode());
            }
            result.add(MesMdProductBomDO.builder()
                    .itemId(itemId)
                    .bomItemId(localItem.getId())
                    .quantity(calculateBomQuantity(bomLine))
                    .status(CommonStatusEnum.ENABLE.getStatus())
                    .remark("ERP BOM版本: " + bomLine.getBomVersion())
                    .build());
        }
        if (CollUtil.isNotEmpty(missingCodes)) {
            throw ServiceExceptionUtil.exception(MD_PRODUCT_BOM_ERP_SYNC_ITEM_MISSING,
                    String.join(", ", missingCodes));
        }
        return result;
    }

    private BigDecimal calculateBomQuantity(ErpKingdeeBomLine bomLine) {
        BigDecimal quantity = bomLine.getNumerator()
                .divide(bomLine.getDenominator(), ERP_BOM_QUANTITY_SCALE, RoundingMode.HALF_UP);
        quantity = quantity.stripTrailingZeros();
        return quantity.scale() < 0 ? quantity.setScale(0) : quantity;
    }

}
