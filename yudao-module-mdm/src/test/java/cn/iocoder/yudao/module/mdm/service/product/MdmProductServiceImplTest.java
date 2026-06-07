package cn.iocoder.yudao.module.mdm.service.product;

import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductShowroomSyncReqDTO;
import cn.iocoder.yudao.module.mdm.controller.admin.product.vo.MdmProductSaveReqVO;
import cn.iocoder.yudao.module.mdm.dal.dataobject.product.MdmProductDO;
import cn.iocoder.yudao.module.mdm.dal.mysql.product.MdmProductImportBatchMapper;
import cn.iocoder.yudao.module.mdm.dal.mysql.product.MdmProductImportRowMapper;
import cn.iocoder.yudao.module.mdm.dal.mysql.product.MdmProductMapper;
import cn.iocoder.yudao.module.mdm.dal.mysql.product.MdmProductReferenceMapper;
import cn.iocoder.yudao.module.mdm.enums.MdmProductStatusConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MdmProductServiceImplTest {

    @Mock
    private MdmProductMapper productMapper;
    @Mock
    private MdmProductImportBatchMapper importBatchMapper;
    @Mock
    private MdmProductImportRowMapper importRowMapper;
    @Mock
    private MdmProductReferenceMapper referenceMapper;

    private MdmProductServiceImpl productService;

    @BeforeEach
    void setUp() {
        productService = new MdmProductServiceImpl();
        ReflectionTestUtils.setField(productService, "productMapper", productMapper);
        ReflectionTestUtils.setField(productService, "importBatchMapper", importBatchMapper);
        ReflectionTestUtils.setField(productService, "importRowMapper", importRowMapper);
        ReflectionTestUtils.setField(productService, "referenceMapper", referenceMapper);
    }

    @Test
    void saveProductFromShowroomShouldPreserveBoundProductCodeAndDccCode() {
        MdmProductDO existing = MdmProductDO.builder()
                .id(100L)
                .productCode("OFFICIAL-001")
                .dccProductCode("A1234567890123")
                .nameCn("旧名称")
                .status(MdmProductStatusConstants.ENABLE)
                .build();
        MdmProductDO updated = MdmProductDO.builder()
                .id(100L)
                .productCode("OFFICIAL-001")
                .dccProductCode("A1234567890123")
                .nameCn("产品一")
                .nameEn("Product One")
                .category("瑛泰医疗")
                .status(MdmProductStatusConstants.ENABLE)
                .build();
        when(productMapper.selectById(100L)).thenReturn(existing, updated);
        when(productMapper.selectByProductCode("OFFICIAL-001")).thenReturn(existing);
        when(productMapper.selectByDccProductCode("A1234567890123")).thenReturn(existing);

        productService.saveProductFromShowroom(MdmProductShowroomSyncReqDTO.builder()
                .productMasterId(100L)
                .productCode("INT-1")
                .nameCn("产品一")
                .nameEn("Product One")
                .modelSpecification("M1")
                .category("瑛泰医疗")
                .build());

        ArgumentCaptor<MdmProductDO> updateCaptor = ArgumentCaptor.forClass(MdmProductDO.class);
        verify(productMapper).updateById(updateCaptor.capture());
        assertEquals(100L, updateCaptor.getValue().getId());
        assertEquals("OFFICIAL-001", updateCaptor.getValue().getProductCode());
        assertEquals("A1234567890123", updateCaptor.getValue().getDccProductCode());
        assertEquals("产品一", updateCaptor.getValue().getNameCn());
        assertEquals("Product One", updateCaptor.getValue().getNameEn());
        assertEquals("瑛泰医疗", updateCaptor.getValue().getCategory());
    }

    @Test
    void updateProductShouldAllowProductCodeChangeForSameMasterId() {
        MdmProductDO existing = MdmProductDO.builder()
                .id(100L)
                .productCode("OLD-CODE")
                .dccProductCode("A1234567890123")
                .nameCn("旧名称")
                .status(MdmProductStatusConstants.ENABLE)
                .build();
        when(productMapper.selectById(100L)).thenReturn(existing);
        when(productMapper.selectByProductCode("NEW-CODE")).thenReturn(null);
        when(productMapper.selectByDccProductCode("A1234567890123")).thenReturn(existing);

        MdmProductSaveReqVO reqVO = new MdmProductSaveReqVO();
        reqVO.setId(100L);
        reqVO.setProductCode("NEW-CODE");
        reqVO.setDccProductCode("A1234567890123");
        reqVO.setNameCn("新名称");
        reqVO.setNameEn("New Name");
        reqVO.setModelSpecification("M1");
        reqVO.setCategory("分类");
        reqVO.setStatus(MdmProductStatusConstants.ENABLE);

        productService.updateProduct(reqVO);

        ArgumentCaptor<MdmProductDO> updateCaptor = ArgumentCaptor.forClass(MdmProductDO.class);
        verify(productMapper).updateById(updateCaptor.capture());
        assertEquals(100L, updateCaptor.getValue().getId());
        assertEquals("NEW-CODE", updateCaptor.getValue().getProductCode());
        assertEquals("A1234567890123", updateCaptor.getValue().getDccProductCode());
        assertEquals("新名称", updateCaptor.getValue().getNameCn());
    }

}
