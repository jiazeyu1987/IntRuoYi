package cn.iocoder.yudao.module.dcc.service.productcatalog;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRespVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Service
@Validated
public class DccProductCatalogServiceImpl implements DccProductCatalogService {

    public static final Path PRODUCT_CATALOG_WORKBOOK_PATH =
            Paths.get("C:\\Users\\BJB110\\Desktop\\总经办瑛泰产品目录0420.xlsx");

    @Resource
    private DccProductCatalogWorkbookParser workbookParser;

    @Override
    public PageResult<DccProductCatalogRespVO> getProductCatalogPage(DccProductCatalogPageReqVO reqVO) {
        List<DccProductCatalogRespVO> rows = workbookParser.parse(PRODUCT_CATALOG_WORKBOOK_PATH);
        List<DccProductCatalogRespVO> filteredRows = rows.stream()
                .filter(row -> matchesKeyword(row, reqVO.getKeyword()))
                .filter(row -> matchesExact(row.getCategoryLevel1(), reqVO.getCategoryLevel1()))
                .filter(row -> matchesExact(row.getCategoryLevel2(), reqVO.getCategoryLevel2()))
                .filter(row -> matchesExact(row.getProductStatus(), reqVO.getProductStatus()))
                .filter(row -> matchesExact(row.getDataSource(), reqVO.getDataSource()))
                .toList();
        return buildPageResult(filteredRows, reqVO);
    }

    private boolean matchesKeyword(DccProductCatalogRespVO row, String keyword) {
        String normalizedKeyword = normalizeKeyword(keyword);
        if (normalizedKeyword == null) {
            return true;
        }
        return contains(row.getProduct(), normalizedKeyword)
                || contains(row.getProductCode(), normalizedKeyword)
                || contains(row.getRegistrationCertificateName(), normalizedKeyword)
                || contains(row.getRegistrationCertificateNumber(), normalizedKeyword)
                || contains(row.getCertificateHolder(), normalizedKeyword);
    }

    private boolean matchesExact(String actual, String expected) {
        String normalizedExpected = normalizeKeyword(expected);
        if (normalizedExpected == null) {
            return true;
        }
        return StrUtil.equalsIgnoreCase(StrUtil.trimToEmpty(actual), normalizedExpected);
    }

    private boolean contains(String actual, String keyword) {
        return StrUtil.containsIgnoreCase(StrUtil.trimToEmpty(actual), keyword);
    }

    private String normalizeKeyword(String value) {
        String normalized = StrUtil.trim(value);
        return StrUtil.isBlank(normalized) ? null : normalized;
    }

    private PageResult<DccProductCatalogRespVO> buildPageResult(List<DccProductCatalogRespVO> rows,
                                                                DccProductCatalogPageReqVO reqVO) {
        long total = rows.size();
        if (PageParam.PAGE_SIZE_NONE.equals(reqVO.getPageSize())) {
            return new PageResult<>(rows, total);
        }
        int fromIndex = Math.min((reqVO.getPageNo() - 1) * reqVO.getPageSize(), rows.size());
        int toIndex = Math.min(fromIndex + reqVO.getPageSize(), rows.size());
        return new PageResult<>(new ArrayList<>(rows.subList(fromIndex, toIndex)), total);
    }
}
