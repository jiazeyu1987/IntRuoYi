package cn.iocoder.yudao.module.mes.service.md.item.sync;

import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductUnitDO;
import cn.iocoder.yudao.module.erp.dal.mysql.product.ErpProductMapper;
import cn.iocoder.yudao.module.erp.service.product.ErpProductUnitService;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemTypeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.unitmeasure.MesMdUnitMeasureDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemTypeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.unitmeasure.MesMdUnitMeasureMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.enums.CommonStatusEnum.DISABLE;
import static cn.iocoder.yudao.framework.common.enums.CommonStatusEnum.ENABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesKingdeeItemSyncServiceImplTest {

    @Mock
    private ErpProductMapper productMapper;
    @Mock
    private ErpProductUnitService productUnitService;
    @Mock
    private MesMdItemMapper itemMapper;
    @Mock
    private MesMdItemTypeMapper itemTypeMapper;
    @Mock
    private MesMdUnitMeasureMapper unitMeasureMapper;

    private MesKingdeeItemSyncServiceImpl syncService;

    @BeforeEach
    void setUp() {
        syncService = new MesKingdeeItemSyncServiceImpl(
                productMapper, productUnitService, itemMapper, itemTypeMapper, unitMeasureMapper);
    }

    @Test
    void syncItems_usesErpProductsAndDisablesOnlyManagedRows() {
        ErpProductDO created = buildProduct(101L, "YXN.037.011.1004", "PTCA Balloon A", "S012015-4", 1L, ENABLE.getStatus());
        ErpProductDO updated = buildProduct(102L, "YXN.037.011.1005", "PTCA Balloon B", "S012015-5", 2L, ENABLE.getStatus());
        when(productMapper.selectList()).thenReturn(List.of(created, updated));
        doReturn(Map.of(
                1L, new ErpProductUnitDO().setId(1L).setName("PCS"),
                2L, new ErpProductUnitDO().setId(2L).setName("BOX")
        )).when(productUnitService).getProductUnitMap(anyCollection());
        when(itemTypeMapper.selectByParentIdAndCode(MesMdItemTypeDO.PARENT_ID_ROOT, "KINGDEE_PRODUCT")).thenReturn(null);
        when(unitMeasureMapper.selectByCode("PCS")).thenReturn(new MesMdUnitMeasureDO().setId(200L).setCode("PCS").setName("PCS"));
        when(unitMeasureMapper.selectByCode("BOX")).thenReturn(null);
        when(unitMeasureMapper.selectByName("BOX")).thenReturn(null);
        when(itemMapper.selectListAll()).thenReturn(List.of(
                new MesMdItemDO().setId(11L).setCode("YXN.037.011.1005").setName("Old Name").setSpecification("Old Spec")
                        .setUnitMeasureId(1L).setItemTypeId(100L).setStatus(DISABLE.getStatus())
                        .setSafeStockFlag(Boolean.TRUE).setMinStock(BigDecimal.TEN).setMaxStock(BigDecimal.TEN)
                        .setHighValue(Boolean.TRUE).setBatchFlag(Boolean.TRUE).setRemark("local"),
                new MesMdItemDO().setId(12L).setCode("A001.02.054.613").setName("Missing Managed Item")
                        .setUnitMeasureId(1L).setItemTypeId(100L).setStatus(ENABLE.getStatus())
                        .setSafeStockFlag(Boolean.TRUE).setMinStock(BigDecimal.ONE).setMaxStock(BigDecimal.ONE)
                        .setHighValue(Boolean.TRUE).setBatchFlag(Boolean.TRUE).setRemark("keep"),
                new MesMdItemDO().setId(13L).setCode("LOCAL-001").setName("Local Manual Item")
                        .setUnitMeasureId(1L).setItemTypeId(999L).setStatus(ENABLE.getStatus())
        ));
        doAnswer(invocation -> {
            MesMdItemTypeDO type = invocation.getArgument(0);
            type.setId(100L);
            return 1;
        }).when(itemTypeMapper).insert(any(MesMdItemTypeDO.class));
        doAnswer(invocation -> {
            MesMdUnitMeasureDO unit = invocation.getArgument(0);
            unit.setId(300L);
            return 1;
        }).when(unitMeasureMapper).insert(any(MesMdUnitMeasureDO.class));
        doAnswer(invocation -> {
            MesMdItemDO item = invocation.getArgument(0);
            item.setId(400L);
            return 1;
        }).when(itemMapper).insert(any(MesMdItemDO.class));

        MesKingdeeItemSyncResult result = syncService.syncItems();

        assertEquals(1, result.getCreatedCount());
        assertEquals(1, result.getUpdatedCount());
        assertEquals(1, result.getDisabledCount());
        assertEquals(0, result.getSkippedCount());

        ArgumentCaptor<MesMdItemDO> createCaptor = ArgumentCaptor.forClass(MesMdItemDO.class);
        verify(itemMapper).insert(createCaptor.capture());
        MesMdItemDO createdRow = createCaptor.getValue();
        assertEquals("YXN.037.011.1004", createdRow.getCode());
        assertEquals("PTCA Balloon A", createdRow.getName());
        assertEquals("S012015-4", createdRow.getSpecification());
        assertEquals(200L, createdRow.getUnitMeasureId());
        assertEquals(100L, createdRow.getItemTypeId());
        assertEquals(ENABLE.getStatus(), createdRow.getStatus());

        ArgumentCaptor<MesMdItemDO> updateCaptor = ArgumentCaptor.forClass(MesMdItemDO.class);
        verify(itemMapper, times(2)).updateById(updateCaptor.capture());
        MesMdItemDO updatedRow = updateCaptor.getAllValues().get(0);
        assertEquals(11L, updatedRow.getId());
        assertEquals("YXN.037.011.1005", updatedRow.getCode());
        assertEquals("PTCA Balloon B", updatedRow.getName());
        assertEquals("S012015-5", updatedRow.getSpecification());
        assertEquals(300L, updatedRow.getUnitMeasureId());
        assertEquals(100L, updatedRow.getItemTypeId());
        assertEquals(ENABLE.getStatus(), updatedRow.getStatus());
        assertNull(updatedRow.getSafeStockFlag());
        assertNull(updatedRow.getMinStock());
        assertNull(updatedRow.getMaxStock());
        assertNull(updatedRow.getHighValue());
        assertNull(updatedRow.getBatchFlag());
        assertNull(updatedRow.getRemark());

        MesMdItemDO disabledRow = updateCaptor.getAllValues().get(1);
        assertEquals(12L, disabledRow.getId());
        assertEquals(DISABLE.getStatus(), disabledRow.getStatus());
    }

        @Test
    void syncItems_skipsUnchangedRowsFromErpProducts() {
        ErpProductDO product = buildProduct(101L, "YXN.037.011.1004", "PTCA Balloon", "S012015-4", 1L, ENABLE.getStatus());
        when(productMapper.selectList()).thenReturn(List.of(product));
        doReturn(Map.of(
                1L, new ErpProductUnitDO().setId(1L).setName("PCS")
        )).when(productUnitService).getProductUnitMap(anyCollection());
        when(itemTypeMapper.selectByParentIdAndCode(MesMdItemTypeDO.PARENT_ID_ROOT, "KINGDEE_PRODUCT"))
                .thenReturn(new MesMdItemTypeDO().setId(100L));
        when(unitMeasureMapper.selectByCode("PCS")).thenReturn(new MesMdUnitMeasureDO().setId(200L).setCode("PCS").setName("PCS"));
        when(itemMapper.selectListAll()).thenReturn(List.of(
                new MesMdItemDO().setId(11L).setCode("YXN.037.011.1004").setName("PTCA Balloon")
                        .setSpecification("S012015-4").setUnitMeasureId(200L).setItemTypeId(100L).setStatus(ENABLE.getStatus())
        ));

        MesKingdeeItemSyncResult result = syncService.syncItems();

        assertEquals(0, result.getCreatedCount());
        assertEquals(0, result.getUpdatedCount());
        assertEquals(0, result.getDisabledCount());
        assertEquals(1, result.getSkippedCount());
    }

    private static ErpProductDO buildProduct(Long id, String barCode, String name, String standard,
                                             Long unitId, Integer status) {
        ErpProductDO product = new ErpProductDO();
        product.setId(id);
        product.setBarCode(barCode);
        product.setName(name);
        product.setStandard(standard);
        product.setUnitId(unitId);
        product.setStatus(status);
        return product;
    }

}
