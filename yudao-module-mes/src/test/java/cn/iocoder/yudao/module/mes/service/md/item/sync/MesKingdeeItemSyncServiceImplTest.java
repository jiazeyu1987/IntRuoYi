package cn.iocoder.yudao.module.mes.service.md.item.sync;

import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeMaterial;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeMaterialClient;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
import cn.iocoder.yudao.module.erp.service.config.ErpKingdeeConfigService;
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

import static cn.iocoder.yudao.framework.common.enums.CommonStatusEnum.DISABLE;
import static cn.iocoder.yudao.framework.common.enums.CommonStatusEnum.ENABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesKingdeeItemSyncServiceImplTest {

    @Mock
    private ErpKingdeeMaterialClient materialClient;
    @Mock
    private ErpKingdeeConfigService kingdeeConfigService;
    @Mock
    private MesMdItemMapper itemMapper;
    @Mock
    private MesMdItemTypeMapper itemTypeMapper;
    @Mock
    private MesMdUnitMeasureMapper unitMeasureMapper;

    private ErpKingdeeProperties kingdeeProperties;
    private MesKingdeeItemSyncServiceImpl syncService;

    @BeforeEach
    void setUp() {
        kingdeeProperties = new ErpKingdeeProperties();
        kingdeeProperties.setBaseUrl("https://k3.example.com");
        kingdeeProperties.setAcctId("acct");
        kingdeeProperties.setUsername("user");
        kingdeeProperties.setPassword("password");
        kingdeeProperties.setLcid(2052);
        kingdeeProperties.getProduct().setQueryLimit(5000);
        when(kingdeeConfigService.getEffectiveProperties()).thenReturn(kingdeeProperties);
        syncService = new MesKingdeeItemSyncServiceImpl(
                materialClient, kingdeeConfigService, itemMapper, itemTypeMapper, unitMeasureMapper);
    }

    @Test
    void syncItems_createsUpdatesAndDisablesMissingRows() {
        ErpKingdeeMaterial created = buildMaterial("YXN.037.011.1004", "PTCA球囊扩张导管A", "S012015-4", "CP", "产品", "支", "A");
        ErpKingdeeMaterial updated = buildMaterial("YXN.037.011.1005", "PTCA球囊扩张导管B", "S012015-5", "CP", "产品", "支", "A");
        when(materialClient.fetchMaterials(kingdeeProperties)).thenReturn(List.of(created, updated));
        when(itemTypeMapper.selectByParentIdAndCode(MesMdItemTypeDO.PARENT_ID_ROOT, "KINGDEE_PRODUCT")).thenReturn(null);
        when(unitMeasureMapper.selectByCode("支")).thenReturn(null);
        when(unitMeasureMapper.selectByName("支")).thenReturn(null);
        when(itemMapper.selectListAll()).thenReturn(List.of(
                new MesMdItemDO().setId(11L).setCode("YXN.037.011.1005").setName("旧名称").setSpecification("旧规格")
                        .setUnitMeasureId(1L).setItemTypeId(1L).setStatus(DISABLE.getStatus())
                        .setSafeStockFlag(Boolean.TRUE).setMinStock(BigDecimal.TEN).setMaxStock(BigDecimal.TEN)
                        .setHighValue(Boolean.TRUE).setBatchFlag(Boolean.TRUE).setRemark("local"),
                new MesMdItemDO().setId(12L).setCode("A001.02.054.613").setName("未同步旧项")
                        .setUnitMeasureId(1L).setItemTypeId(1L).setStatus(ENABLE.getStatus())
                        .setSafeStockFlag(Boolean.TRUE).setMinStock(BigDecimal.ONE).setMaxStock(BigDecimal.ONE)
                        .setHighValue(Boolean.TRUE).setBatchFlag(Boolean.TRUE).setRemark("keep")
        ));
        doAnswer(invocation -> {
            MesMdItemTypeDO type = invocation.getArgument(0);
            type.setId(100L);
            return 1;
        }).when(itemTypeMapper).insert(any(MesMdItemTypeDO.class));
        doAnswer(invocation -> {
            MesMdUnitMeasureDO unit = invocation.getArgument(0);
            unit.setId(200L);
            return 1;
        }).when(unitMeasureMapper).insert(any(MesMdUnitMeasureDO.class));
        doAnswer(invocation -> {
            MesMdItemDO item = invocation.getArgument(0);
            item.setId(300L);
            return 1;
        }).when(itemMapper).insert(any(MesMdItemDO.class));

        MesKingdeeItemSyncResult result = syncService.syncItems();

        assertEquals(1, result.getCreatedCount());
        assertEquals(1, result.getUpdatedCount());
        assertEquals(1, result.getDisabledCount());
        assertEquals(0, result.getSkippedCount());
        ArgumentCaptor<MesMdItemDO> updateCaptor = ArgumentCaptor.forClass(MesMdItemDO.class);
        verify(itemMapper, times(2)).updateById(updateCaptor.capture());
        MesMdItemDO updatedRow = updateCaptor.getAllValues().get(0);
        assertEquals("YXN.037.011.1005", updatedRow.getCode());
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
    void syncItems_skipsUnchangedRows() {
        ErpKingdeeMaterial material = buildMaterial("YXN.037.011.1004", "PTCA球囊扩张导管", "S012015-4", "CP", "产品", "支", "A");
        when(materialClient.fetchMaterials(kingdeeProperties)).thenReturn(List.of(material));
        when(itemTypeMapper.selectByParentIdAndCode(MesMdItemTypeDO.PARENT_ID_ROOT, "KINGDEE_PRODUCT"))
                .thenReturn(new MesMdItemTypeDO().setId(100L));
        when(unitMeasureMapper.selectByCode("支")).thenReturn(new MesMdUnitMeasureDO().setId(200L));
        when(itemMapper.selectListAll()).thenReturn(List.of(
                new MesMdItemDO().setId(11L).setCode("YXN.037.011.1004").setName("PTCA球囊扩张导管")
                        .setSpecification("S012015-4").setUnitMeasureId(200L).setItemTypeId(100L).setStatus(ENABLE.getStatus())
        ));

        MesKingdeeItemSyncResult result = syncService.syncItems();

        assertEquals(0, result.getCreatedCount());
        assertEquals(0, result.getUpdatedCount());
        assertEquals(0, result.getDisabledCount());
        assertEquals(1, result.getSkippedCount());
    }

    private static ErpKingdeeMaterial buildMaterial(String number, String name, String spec,
                                                    String categoryCode, String categoryName,
                                                    String unitName, String forbidStatus) {
        ErpKingdeeMaterial material = new ErpKingdeeMaterial();
        material.setMaterialNumber(number);
        material.setMaterialName(name);
        material.setSpecification(spec);
        material.setCategoryCode(categoryCode);
        material.setCategoryName(categoryName);
        material.setUnitName(unitName);
        material.setForbidStatus(forbidStatus);
        return material;
    }

}
