package cn.iocoder.yudao.module.dcc.service.productcatalog;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRespVO;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_HEADER_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_READ_FAILED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_SHEET_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_SOURCE_FILE_MISSING;

@Component
public class DccProductCatalogWorkbookParser {

    private static final String SUBCOMPANY_SHEET = "子公司产品";
    private static final String YINGTAI_SHEET = "瑛泰产品（含璞慧、七木）";
    private static final String SUBCOMPANY_SOURCE = "子公司产品";
    private static final String YINGTAI_SOURCE = "瑛泰产品";
    private static final List<String> EXPECTED_HEADERS = List.of(
            "产品类别I", "产品类别II", "产品序号", "产品", "产品编码",
            "注册证名称", "注册证号", "持证人", "注册地", "生效日期",
            "有效期至", "分类", "注册证信息链接", "产品状态（在研N/在售S/已取消C）", "备注");
    private static final DataFormatter DATA_FORMATTER = new DataFormatter();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public List<DccProductCatalogRespVO> parse(Path workbookPath) {
        if (!Files.exists(workbookPath)) {
            throw exception(DCC_PRODUCT_CATALOG_SOURCE_FILE_MISSING, workbookPath.toString());
        }
        try (InputStream inputStream = Files.newInputStream(workbookPath);
             Workbook workbook = WorkbookFactory.create(inputStream)) {
            List<DccProductCatalogRespVO> rows = new ArrayList<>();
            rows.addAll(parseSheet(workbook, SUBCOMPANY_SHEET, SUBCOMPANY_SOURCE));
            rows.addAll(parseSheet(workbook, YINGTAI_SHEET, YINGTAI_SOURCE));
            rows.sort(Comparator
                    .comparingInt(this::dataSourceOrder)
                    .thenComparing(DccProductCatalogRespVO::getOriginalRowNo));
            return rows;
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw exception(DCC_PRODUCT_CATALOG_READ_FAILED, ex.getMessage());
        }
    }

    private List<DccProductCatalogRespVO> parseSheet(Workbook workbook, String sheetName, String dataSource) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw exception(DCC_PRODUCT_CATALOG_SHEET_MISSING, sheetName);
        }
        Iterator<Row> rowIterator = sheet.rowIterator();
        if (!rowIterator.hasNext()) {
            throw exception(DCC_PRODUCT_CATALOG_HEADER_INVALID, sheetName, "<empty>");
        }
        Row headerRow = rowIterator.next();
        List<String> actualHeaders = readHeaders(headerRow);
        if (!EXPECTED_HEADERS.equals(actualHeaders)) {
            throw exception(DCC_PRODUCT_CATALOG_HEADER_INVALID, sheetName, String.join("|", actualHeaders));
        }
        List<DccProductCatalogRespVO> rows = new ArrayList<>();
        FillDownState fillDownState = new FillDownState();
        while (rowIterator.hasNext()) {
            Row row = rowIterator.next();
            RowValues values = readRowValues(row);
            if (values.isAllBlank()) {
                continue;
            }
            fillDownState.apply(values);
            rows.add(values.toRespVO(dataSource, row.getRowNum() + 1));
        }
        return rows;
    }

    private List<String> readHeaders(Row headerRow) {
        List<String> headers = new ArrayList<>();
        short lastCellNum = headerRow.getLastCellNum();
        for (int cellIndex = 0; cellIndex < lastCellNum; cellIndex++) {
            String header = normalizeHeader(readCellText(headerRow.getCell(cellIndex)));
            if (StrUtil.isBlank(header)) {
                continue;
            }
            headers.add(header);
        }
        return headers;
    }

    private RowValues readRowValues(Row row) {
        RowValues values = new RowValues();
        values.categoryLevel1 = readCellText(row.getCell(0));
        values.categoryLevel2 = readCellText(row.getCell(1));
        values.productSequence = readCellText(row.getCell(2));
        values.product = readCellText(row.getCell(3));
        values.productCode = readCellText(row.getCell(4));
        values.registrationCertificateName = readCellText(row.getCell(5));
        values.registrationCertificateNumber = readCellText(row.getCell(6));
        values.certificateHolder = readCellText(row.getCell(7));
        values.registrationPlace = readCellText(row.getCell(8));
        values.effectiveDate = readDateAwareText(row.getCell(9));
        values.expiryDate = readDateAwareText(row.getCell(10));
        values.classification = readCellText(row.getCell(11));
        values.registrationInfoLink = readCellText(row.getCell(12));
        values.productStatus = readCellText(row.getCell(13));
        values.remark = readCellText(row.getCell(14));
        return values;
    }

    private String readDateAwareText(Cell cell) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            LocalDateTime localDateTime = cell.getLocalDateTimeCellValue();
            LocalDate localDate = localDateTime == null ? null : localDateTime.toLocalDate();
            return localDate == null ? null : DATE_FORMATTER.format(localDate);
        }
        return readCellText(cell);
    }

    private String readCellText(Cell cell) {
        if (cell == null) {
            return null;
        }
        String text = DATA_FORMATTER.formatCellValue(cell);
        if (text == null) {
            return null;
        }
        String normalized = text.replace('\u00A0', ' ').trim();
        return StrUtil.emptyToNull(normalized);
    }

    private String normalizeHeader(String header) {
        if (header == null) {
            return null;
        }
        String normalized = header.replace("　", "").replaceAll("\\s+", "");
        if ("注册证信息链接（国家药监局数据库）".equals(normalized)) {
            return "注册证信息链接";
        }
        return normalized;
    }

    private int dataSourceOrder(DccProductCatalogRespVO row) {
        return SUBCOMPANY_SOURCE.equals(row.getDataSource()) ? 0 : 1;
    }

    private static final class FillDownState {

        private String categoryLevel1;
        private String categoryLevel2;
        private String productSequence;
        private String product;

        private void apply(RowValues values) {
            values.categoryLevel1 = fill(values.categoryLevel1, true);
            values.categoryLevel2 = fill(values.categoryLevel2, false);
            values.productSequence = fillSequence(values.productSequence);
            values.product = fillProduct(values.product);
        }

        private String fill(String value, boolean level1) {
            if (StrUtil.isNotBlank(value)) {
                if (level1) {
                    categoryLevel1 = value;
                } else {
                    categoryLevel2 = value;
                }
                return value;
            }
            return level1 ? categoryLevel1 : categoryLevel2;
        }

        private String fillSequence(String value) {
            if (StrUtil.isNotBlank(value)) {
                productSequence = value;
                return value;
            }
            return productSequence;
        }

        private String fillProduct(String value) {
            if (StrUtil.isNotBlank(value)) {
                product = value;
                return value;
            }
            return product;
        }
    }

    private static final class RowValues {

        private String categoryLevel1;
        private String categoryLevel2;
        private String productSequence;
        private String product;
        private String productCode;
        private String registrationCertificateName;
        private String registrationCertificateNumber;
        private String certificateHolder;
        private String registrationPlace;
        private String effectiveDate;
        private String expiryDate;
        private String classification;
        private String registrationInfoLink;
        private String productStatus;
        private String remark;

        private boolean isAllBlank() {
            return StrUtil.isAllBlank(
                    categoryLevel1,
                    categoryLevel2,
                    productSequence,
                    product,
                    productCode,
                    registrationCertificateName,
                    registrationCertificateNumber,
                    certificateHolder,
                    registrationPlace,
                    effectiveDate,
                    expiryDate,
                    classification,
                    registrationInfoLink,
                    productStatus,
                    remark);
        }

        private DccProductCatalogRespVO toRespVO(String dataSource, int originalRowNo) {
            DccProductCatalogRespVO row = new DccProductCatalogRespVO();
            row.setDataSource(dataSource);
            row.setCategoryLevel1(categoryLevel1);
            row.setCategoryLevel2(categoryLevel2);
            row.setProductSequence(productSequence);
            row.setProduct(product);
            row.setProductCode(productCode);
            row.setRegistrationCertificateName(registrationCertificateName);
            row.setRegistrationCertificateNumber(registrationCertificateNumber);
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
}
