package cn.iocoder.yudao.module.showroom.content;

import cn.iocoder.yudao.module.mdm.api.product.MdmProductApi;
import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductRespDTO;
import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductShowroomSyncReqDTO;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomMdmProductMappingPreview;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomMdmProductMappingService;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomCompanyDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductRevisionDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomCompanyMapper;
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
    private ShowroomCompanyMapper companyMapper;
    @Mock
    private ObjectProvider<MdmProductApi> productApiProvider;
    @Mock
    private MdmProductApi productApi;

    private ShowroomMdmProductMappingService mappingService;

    @BeforeEach
    void setUp() {
        mappingService = new ShowroomMdmProductMappingService(productMapper, productRevisionMapper,
                companyMapper, productApiProvider);
        when(productApiProvider.getIfAvailable()).thenReturn(productApi);
    }

    @Test
    void previewShouldClassifyCreateBindAndInvalidRows() {
        ShowroomProductDO productOne = product(1L, null, "P-001");
        ShowroomProductDO productTwo = product(2L, null, "P-002");
        ShowroomProductDO productThree = product(3L, null, "P-003");
        when(productMapper.selectListOrdered()).thenReturn(List.of(productOne, productTwo, productThree));
        stubCompany(11L, "瑛泰医疗");
        stubCompany(12L, "上海子公司");
        stubRevision(1L, "产品一", "Product One", "M1", 11L, "YINGTAI");
        stubRevision(2L, "产品二", "Product Two", "M2", 12L, "SUBSIDIARY");
        stubRevision(3L, null, "Product Three", "M3", 11L, "YINGTAI");
        when(productApi.getProductByProductCode("INT-1")).thenReturn(null);
        when(productApi.getProductByProductCode("INT-2")).thenReturn(MdmProductRespDTO.builder()
                .id(200L)
                .productCode("INT-2")
                .nameCn("产品二旧名")
                .build());

        ShowroomMdmProductMappingPreview preview = mappingService.previewMapping();

        assertNotNull(preview.mappingHash());
        assertEquals(3, preview.totalCount());
        assertEquals(1, preview.createCount());
        assertEquals(1, preview.linkedCount());
        assertEquals(0, preview.updateCount());
        assertEquals(1, preview.failureCount());
        assertEquals("INT-1", preview.rows().get(0).productCode());
        assertEquals("瑛泰医疗", preview.rows().get(0).category());
        assertEquals("INT-2", preview.rows().get(1).productCode());
        assertEquals("上海子公司", preview.rows().get(1).category());
        assertEquals("CREATE_FROM_SHOWROOM", preview.rows().get(0).action());
        assertEquals("MATCH_BY_PRODUCT_CODE", preview.rows().get(1).action());
        assertEquals("INVALID", preview.rows().get(2).action());
    }

    @Test
    void confirmShouldSyncBoundMasterWithoutReplacingProductCode() {
        when(productMapper.selectListOrdered()).thenReturn(List.of(product(1L, 100L, "P-001")));
        stubCompany(11L, "瑛泰医疗");
        stubRevision(1L, "产品一", "Product One", "M1", 11L, "YINGTAI");
        when(productApi.getProduct(100L)).thenReturn(MdmProductRespDTO.builder()
                .id(100L)
                .productCode("OFFICIAL-001")
                .nameCn("产品一旧名")
                .build());
        when(productApi.saveProductFromShowroom(any(MdmProductShowroomSyncReqDTO.class)))
                .thenReturn(MdmProductRespDTO.builder()
                        .id(100L)
                        .productCode("OFFICIAL-001")
                        .nameCn("产品一")
                        .build());
        ShowroomMdmProductMappingPreview preview = mappingService.previewMapping();
        assertEquals("OFFICIAL-001", preview.rows().get(0).productCode());
        assertEquals("UPDATE_BOUND_MASTER", preview.rows().get(0).action());

        mappingService.confirmMapping(preview.mappingHash());

        ArgumentCaptor<MdmProductShowroomSyncReqDTO> syncReqCaptor =
                ArgumentCaptor.forClass(MdmProductShowroomSyncReqDTO.class);
        verify(productApi).saveProductFromShowroom(syncReqCaptor.capture());
        assertEquals(100L, syncReqCaptor.getValue().getProductMasterId());
        assertEquals("OFFICIAL-001", syncReqCaptor.getValue().getProductCode());
        assertEquals("产品一", syncReqCaptor.getValue().getNameCn());
        assertEquals("Product One", syncReqCaptor.getValue().getNameEn());
        assertEquals("瑛泰医疗", syncReqCaptor.getValue().getCategory());

        ArgumentCaptor<ShowroomProductDO> updateCaptor = ArgumentCaptor.forClass(ShowroomProductDO.class);
        verify(productMapper).updateById(updateCaptor.capture());
        assertEquals(1L, updateCaptor.getValue().getId());
        assertEquals(100L, updateCaptor.getValue().getProductMasterId());
    }

    @Test
    void previewShouldResolveLegacyYingtaiOwnerCompanyAndAllowBlankOwnerCompany() {
        ShowroomProductDO legacyYingtaiProduct = product(10L, null, "P-010");
        ShowroomProductDO blankOwnerProduct = product(11L, null, "P-011");
        when(productMapper.selectListOrdered()).thenReturn(List.of(legacyYingtaiProduct, blankOwnerProduct));
        when(companyMapper.selectById(124L)).thenReturn(null);
        when(companyMapper.selectListOrdered()).thenReturn(List.of(company(1L, "瑛泰", "MAIN")));
        stubRevision(10L, "历史瑛泰产品", "Legacy Yingtai Product", "M10", 124L, "YINGTAI");
        stubRevision(11L, "空持证产品", "Blank Owner Product", "M11", null, null);
        when(productApi.getProductByProductCode("INT-10")).thenReturn(null);
        when(productApi.getProductByProductCode("INT-11")).thenReturn(null);

        ShowroomMdmProductMappingPreview preview = mappingService.previewMapping();

        assertEquals(2, preview.createCount());
        assertEquals(0, preview.failureCount());
        assertEquals("瑛泰", preview.rows().get(0).category());
        assertEquals(null, preview.rows().get(1).category());
    }

    private ShowroomProductDO product(Long id, Long productMasterId, String productCode) {
        return ShowroomProductDO.builder()
                .id(id)
                .productMasterId(productMasterId)
                .productCode(productCode)
                .build();
    }

    private void stubRevision(Long productId, String nameCn, String nameEn, String modelSpecification,
                              Long ownerCompanyId, String productOwnerType) {
        when(productRevisionMapper.selectLatestByProductId(productId)).thenReturn(ShowroomProductRevisionDO.builder()
                .productId(productId)
                .nameCn(nameCn)
                .nameEn(nameEn)
                .modelSpecification(modelSpecification)
                .ownerCompanyId(ownerCompanyId)
                .productOwnerType(productOwnerType)
                .build());
    }

    private void stubCompany(Long companyId, String displayName) {
        when(companyMapper.selectById(companyId)).thenReturn(company(companyId, displayName, "SUBSIDIARY"));
    }

    private ShowroomCompanyDO company(Long companyId, String displayName, String companyType) {
        return ShowroomCompanyDO.builder()
                .id(companyId)
                .displayName(displayName)
                .companyType(companyType)
                .build();
    }

}
