package cn.iocoder.yudao.module.showroom.content;

import cn.iocoder.yudao.module.mdm.api.product.MdmProductApi;
import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductRespDTO;
import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductShowroomSyncReqDTO;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomMdmProductMappingPreview;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomMdmProductMappingService;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductRevisionDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductRevisionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShowroomMdmProductMappingServiceTest {

    @Mock
    private ShowroomProductMapper productMapper;
    @Mock
    private ShowroomProductRevisionMapper productRevisionMapper;
    @Mock
    private ObjectProvider<MdmProductApi> productApiProvider;
    @Mock
    private MdmProductApi productApi;

    private ShowroomMdmProductMappingService mappingService;

    @BeforeEach
    void setUp() {
        mappingService = new ShowroomMdmProductMappingService(productMapper, productRevisionMapper,
                productApiProvider);
        when(productApiProvider.getIfAvailable()).thenReturn(productApi);
    }

    @Test
    void previewShouldClassifyCreateBindAndInvalidRows() {
        ShowroomProductDO productOne = product(1L, null, "P-001");
        ShowroomProductDO productTwo = product(2L, null, "P-002");
        ShowroomProductDO productThree = product(3L, null, "P-003");
        when(productMapper.selectListOrdered()).thenReturn(List.of(productOne, productTwo, productThree));
        stubRevision(1L, "产品一", "Product One", "M1", "YINGTAI");
        stubRevision(2L, "产品二", "Product Two", "M2", "SUBSIDIARY");
        stubRevision(3L, null, "Product Three", "M3", "YINGTAI");
        when(productApi.getProductByProductCode("P-001")).thenReturn(null);
        when(productApi.getProductByProductCode("P-002")).thenReturn(MdmProductRespDTO.builder()
                .id(200L)
                .productCode("P-002")
                .nameCn("产品二旧名")
                .build());

        ShowroomMdmProductMappingPreview preview = mappingService.previewMapping();

        assertNotNull(preview.mappingHash());
        assertEquals(3, preview.totalCount());
        assertEquals(1, preview.createCount());
        assertEquals(1, preview.linkedCount());
        assertEquals(0, preview.updateCount());
        assertEquals(1, preview.failureCount());
        assertEquals("CREATE_FROM_SHOWROOM", preview.rows().get(0).action());
        assertEquals("MATCH_BY_PRODUCT_CODE", preview.rows().get(1).action());
        assertEquals("INVALID", preview.rows().get(2).action());
    }

    @Test
    void confirmShouldPersistProductMasterIdFromSavedProduct() {
        when(productMapper.selectListOrdered()).thenReturn(List.of(product(1L, null, "P-001")));
        stubRevision(1L, "产品一", "Product One", "M1", "YINGTAI");
        when(productApi.getProductByProductCode("P-001")).thenReturn(null);
        when(productApi.saveProductFromShowroom(any(MdmProductShowroomSyncReqDTO.class)))
                .thenReturn(MdmProductRespDTO.builder()
                        .id(101L)
                        .productCode("P-001")
                        .nameCn("产品一")
                        .build());
        ShowroomMdmProductMappingPreview preview = mappingService.previewMapping();

        mappingService.confirmMapping(preview.mappingHash());

        ArgumentCaptor<MdmProductShowroomSyncReqDTO> syncReqCaptor =
                ArgumentCaptor.forClass(MdmProductShowroomSyncReqDTO.class);
        verify(productApi).saveProductFromShowroom(syncReqCaptor.capture());
        assertEquals("P-001", syncReqCaptor.getValue().getProductCode());
        assertEquals("产品一", syncReqCaptor.getValue().getNameCn());

        ArgumentCaptor<ShowroomProductDO> updateCaptor = ArgumentCaptor.forClass(ShowroomProductDO.class);
        verify(productMapper).updateById(updateCaptor.capture());
        assertEquals(1L, updateCaptor.getValue().getId());
        assertEquals(101L, updateCaptor.getValue().getProductMasterId());
    }

    private ShowroomProductDO product(Long id, Long productMasterId, String productCode) {
        return ShowroomProductDO.builder()
                .id(id)
                .productMasterId(productMasterId)
                .productCode(productCode)
                .build();
    }

    private void stubRevision(Long productId, String nameCn, String nameEn, String modelSpecification,
                              String productOwnerType) {
        when(productRevisionMapper.selectLatestByProductId(productId)).thenReturn(ShowroomProductRevisionDO.builder()
                .productId(productId)
                .nameCn(nameCn)
                .nameEn(nameEn)
                .modelSpecification(modelSpecification)
                .productOwnerType(productOwnerType)
                .build());
    }

}
