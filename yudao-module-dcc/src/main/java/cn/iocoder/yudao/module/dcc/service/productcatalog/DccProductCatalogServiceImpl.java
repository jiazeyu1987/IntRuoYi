package cn.iocoder.yudao.module.dcc.service.productcatalog;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRegistrationExpiryCompareReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRegistrationExpiryCompareRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogUpdateReqVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_ROW_KEY_INVALID;

@Service
@Validated
public class DccProductCatalogServiceImpl implements DccProductCatalogService {

    private static final String STATUS_MATCH = "MATCH";
    private static final String STATUS_MISMATCH = "MISMATCH";
    private static final String STATUS_FETCH_FAILED = "FETCH_FAILED";
    private static final String STATUS_NO_LINK = "NO_LINK";
    private static final String STATUS_UNSUPPORTED = "UNSUPPORTED";
    private static final Pattern EXPIRY_DATE_PATTERN = Pattern.compile(
            "(?:有效期至|有效期)\\s*[:：]?\\s*([0-9]{4})\\s*[./\\-/年]\\s*([0-9]{1,2})\\s*[./\\-/月]\\s*([0-9]{1,2})\\s*(?:日)?");
    private static final DateTimeFormatter NORMALIZED_DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    public static final Path PRODUCT_CATALOG_WORKBOOK_PATH =
            Paths.get("C:\\Users\\BJB110\\Desktop\\总经办瑛泰产品目录0420.xlsx");

    @Resource
    private DccProductCatalogWorkbookParser workbookParser;

    @Resource
    private DccProductCatalogWorkbookWriter workbookWriter;

    @Resource
    private DccRegistrationExpiryExternalPageClient externalPageClient;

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

    @Override
    public DccProductCatalogRespVO createProductCatalog(DccProductCatalogSaveReqVO reqVO) {
        return workbookWriter.createProductCatalog(PRODUCT_CATALOG_WORKBOOK_PATH, reqVO);
    }

    @Override
    public void updateProductCatalog(DccProductCatalogUpdateReqVO reqVO) {
        workbookWriter.updateProductCatalog(PRODUCT_CATALOG_WORKBOOK_PATH, reqVO);
    }

    @Override
    public void deleteProductCatalog(String dataSource, Integer originalRowNo) {
        workbookWriter.deleteProductCatalog(PRODUCT_CATALOG_WORKBOOK_PATH, dataSource, originalRowNo);
    }

    @Override
    public List<DccProductCatalogRegistrationExpiryCompareRespVO> compareRegistrationExpiry(
            DccProductCatalogRegistrationExpiryCompareReqVO reqVO) {
        Map<RowKey, DccProductCatalogRespVO> rowMap = buildRowMap(
                workbookParser.parse(PRODUCT_CATALOG_WORKBOOK_PATH));
        return reqVO.getRows().stream()
                .map(rowKey -> compareRow(rowKey, rowMap))
                .toList();
    }

    private DccProductCatalogRegistrationExpiryCompareRespVO compareRow(
            DccProductCatalogRegistrationExpiryCompareReqVO.RowKey rowKey,
            Map<RowKey, DccProductCatalogRespVO> rowMap) {
        RowKey key = new RowKey(rowKey.getDataSource(), rowKey.getOriginalRowNo());
        DccProductCatalogRespVO row = rowMap.get(key);
        if (row == null) {
            throw exception(DCC_PRODUCT_CATALOG_ROW_KEY_INVALID, key.toMessage());
        }

        DccProductCatalogRegistrationExpiryCompareRespVO result = baseCompareResult(row);
        LocalDate localDate = parseDate(row.getExpiryDate());
        result.setLocalExpiryDate(formatDate(localDate));
        if (StrUtil.isBlank(row.getRegistrationInfoLink())) {
            result.setStatus(STATUS_NO_LINK);
            result.setMessage("注册证信息链接为空");
            return result;
        }

        String remotePage;
        try {
            remotePage = externalPageClient.fetch(row.getRegistrationInfoLink());
        } catch (DccRegistrationExpiryExternalPageFetchException ex) {
            result.setStatus(STATUS_FETCH_FAILED);
            result.setMessage(StrUtil.blankToDefault(ex.getMessage(), "注册证信息链接访问失败"));
            return result;
        }

        LocalDate remoteDate = parseRemoteExpiryDate(remotePage);
        result.setRemoteExpiryDate(formatDate(remoteDate));
        if (remoteDate == null || localDate == null) {
            result.setStatus(STATUS_UNSUPPORTED);
            result.setMessage("页面没有可解析的有效期至");
            return result;
        }
        if (localDate.equals(remoteDate)) {
            result.setStatus(STATUS_MATCH);
            result.setMessage("有效期一致");
        } else {
            result.setStatus(STATUS_MISMATCH);
            result.setMessage("有效期不一致");
        }
        return result;
    }

    private DccProductCatalogRegistrationExpiryCompareRespVO baseCompareResult(DccProductCatalogRespVO row) {
        DccProductCatalogRegistrationExpiryCompareRespVO result =
                new DccProductCatalogRegistrationExpiryCompareRespVO();
        result.setDataSource(row.getDataSource());
        result.setOriginalRowNo(row.getOriginalRowNo());
        return result;
    }

    private Map<RowKey, DccProductCatalogRespVO> buildRowMap(List<DccProductCatalogRespVO> rows) {
        Map<RowKey, DccProductCatalogRespVO> rowMap = new HashMap<>();
        for (DccProductCatalogRespVO row : rows) {
            RowKey key = new RowKey(row.getDataSource(), row.getOriginalRowNo());
            DccProductCatalogRespVO previous = rowMap.putIfAbsent(key, row);
            if (previous != null) {
                throw exception(DCC_PRODUCT_CATALOG_ROW_KEY_INVALID, key.toMessage());
            }
        }
        return rowMap;
    }

    private LocalDate parseRemoteExpiryDate(String pageText) {
        if (StrUtil.isBlank(pageText)) {
            return null;
        }
        String normalizedText = pageText
                .replace('\u00A0', ' ')
                .replace("&nbsp;", " ")
                .replace("&#160;", " ")
                .replaceAll("<[^>]+>", " ");
        Matcher matcher = EXPIRY_DATE_PATTERN.matcher(normalizedText);
        if (!matcher.find()) {
            return null;
        }
        return toDate(matcher.group(1), matcher.group(2), matcher.group(3));
    }

    private LocalDate parseDate(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        Matcher matcher = Pattern.compile("^\\s*([0-9]{4})\\s*[./\\-/年]\\s*([0-9]{1,2})\\s*[./\\-/月]\\s*([0-9]{1,2})\\s*(?:日)?\\s*$")
                .matcher(value);
        if (!matcher.matches()) {
            return null;
        }
        return toDate(matcher.group(1), matcher.group(2), matcher.group(3));
    }

    private LocalDate toDate(String year, String month, String day) {
        return LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), Integer.parseInt(day));
    }

    private String formatDate(LocalDate date) {
        return date == null ? null : NORMALIZED_DATE_FORMATTER.format(date);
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

    private record RowKey(String dataSource, Integer originalRowNo) {

        private RowKey {
            dataSource = StrUtil.trimToEmpty(dataSource).toLowerCase(Locale.ROOT);
        }

        private String toMessage() {
            return dataSource + "#" + originalRowNo;
        }
    }
}
