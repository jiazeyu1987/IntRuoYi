package cn.iocoder.yudao.module.dcc.service.productcatalog;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRespVO;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccProductCatalogServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private DccProductCatalogServiceImpl service;

    @Mock
    private DccProductCatalogWorkbookParser workbookParser;

    @Test
    void getProductCatalogPageShouldFilterByKeywordCategoryStatusAndDataSource() {
        when(workbookParser.parse(DccProductCatalogServiceImpl.PRODUCT_CATALOG_WORKBOOK_PATH))
                .thenReturn(List.of(
                        row("子公司产品", "神经和心血管手术器械", "鞘", "01", "导管鞘组（大腔鞘）", "031314",
                                "导管鞘组（大腔鞘）", "REG-1", "翰凌", "中国", "2025-01-02",
                                "2030.6.2", "二类", "https://example.com/sub-1", "S", "", 2),
                        row("瑛泰产品", "神经和心血管手术器械", "球囊", "02", "心脏瓣膜球囊扩张导管", "031302",
                                "心脏瓣膜球囊扩张导管", "REG-2", "瑛泰", "中国", "2024.8.20",
                                "2029.8.19", "三类", "https://example.com/yt-1", "N", "", 2),
                        row("子公司产品", "输注、护理和防护器械", "止血带", "03", "无源止血器", "140402",
                                "无源止血器", "REG-3", "翰凌", "中国", "2023.11.13",
                                "2028.11.12", "二类", null, "S", "", 4)
                ));

        DccProductCatalogPageReqVO reqVO = new DccProductCatalogPageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        reqVO.setKeyword("翰凌");
        reqVO.setCategoryLevel1("输注、护理和防护器械");
        reqVO.setCategoryLevel2("止血带");
        reqVO.setProductStatus("S");
        reqVO.setDataSource("子公司产品");

        PageResult<DccProductCatalogRespVO> result = service.getProductCatalogPage(reqVO);

        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getList().size());
        assertEquals("无源止血器", result.getList().get(0).getProduct());
        verify(workbookParser).parse(DccProductCatalogServiceImpl.PRODUCT_CATALOG_WORKBOOK_PATH);
    }

    private DccProductCatalogRespVO row(String dataSource, String categoryLevel1, String categoryLevel2,
                                        String productSequence, String product, String productCode,
                                        String registrationName, String registrationNumber, String certificateHolder,
                                        String registrationPlace, String effectiveDate, String expiryDate,
                                        String classification, String registrationInfoLink, String productStatus,
                                        String remark, Integer originalRowNo) {
        DccProductCatalogRespVO row = new DccProductCatalogRespVO();
        row.setDataSource(dataSource);
        row.setCategoryLevel1(categoryLevel1);
        row.setCategoryLevel2(categoryLevel2);
        row.setProductSequence(productSequence);
        row.setProduct(product);
        row.setProductCode(productCode);
        row.setRegistrationCertificateName(registrationName);
        row.setRegistrationCertificateNumber(registrationNumber);
        row.setCertificateHolder(certificateHolder);
        row.setRegistrationPlace(registrationPlace);
        row.setEffectiveDate(effectiveDate);
        row.setExpiryDate(expiryDate);
        row.setClassification(classification);
        row.setRegistrationInfoLink(registrationInfoLink);
        row.setProductStatus(productStatus);
        row.setRemark(remark);
        row.setOriginalRowNo(originalRowNo);
        return row;
    }

}
