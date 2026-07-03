package cn.iocoder.yudao.module.dcc.service.productcatalog;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogUpdateReqVO;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_DATA_SOURCE_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_HEADER_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_ROW_KEY_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_SHEET_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_SOURCE_FILE_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_WRITE_FAILED;

@Component
public class DccProductCatalogWorkbookWriter {

    private static final String SUBCOMPANY_SOURCE = "子公司产品";
    private static final String YINGTAI_SOURCE = "瑛泰产品";
    private static final String SUBCOMPANY_SHEET = "子公司产品";
    private static final String YINGTAI_SHEET = "瑛泰产品（含璞慧、七木）";
    private static final List<String> EXPECTED_HEADERS = List.of(
            "产品类别I", "产品类别II", "产品序号", "产品", "产品编码",
            "注册证名称", "注册证号", "持证人", "注册地", "生效日期",
            "有效期至", "分类", "注册证信息链接", "产品状态（在研N/在售S/已取消C）", "备注");
    private static final Map<String, String> SOURCE_SHEET_MAP = Map.of(
            SUBCOMPANY_SOURCE, SUBCOMPANY_SHEET,
            YINGTAI_SOURCE, YINGTAI_SHEET);
    private static final DataFormatter DATA_FORMATTER = new DataFormatter();

    public synchronized DccProductCatalogRespVO createProductCatalog(Path workbookPath,
                                                                     DccProductCatalogSaveReqVO reqVO) {
        try (Workbook workbook = openWorkbook(workbookPath)) {
            Sheet sheet = getSheet(workbook, reqVO.getDataSource());
            assertHeader(sheet);
            int rowIndex = findAppendRowIndex(sheet);
            Row row = sheet.createRow(rowIndex);
            copyStyleFromPreviousDataRow(sheet, row);
            writeRow(row, reqVO);
            save(workbook, workbookPath);
            return toRespVO(reqVO, rowIndex + 1);
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw exception(DCC_PRODUCT_CATALOG_WRITE_FAILED, StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        }
    }

    public synchronized void updateProductCatalog(Path workbookPath, DccProductCatalogUpdateReqVO reqVO) {
        try (Workbook workbook = openWorkbook(workbookPath)) {
            Sheet sheet = getSheet(workbook, reqVO.getDataSource());
            assertHeader(sheet);
            Row row = getRequiredDataRow(sheet, reqVO.getDataSource(), reqVO.getOriginalRowNo());
            writeRow(row, reqVO);
            save(workbook, workbookPath);
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw exception(DCC_PRODUCT_CATALOG_WRITE_FAILED, StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        }
    }

    public synchronized void deleteProductCatalog(Path workbookPath, String dataSource, Integer originalRowNo) {
        try (Workbook workbook = openWorkbook(workbookPath)) {
            Sheet sheet = getSheet(workbook, dataSource);
            assertHeader(sheet);
            int rowIndex = originalRowNo - 1;
            Row row = getRequiredDataRow(sheet, dataSource, originalRowNo);
            sheet.removeRow(row);
            int lastRowNum = sheet.getLastRowNum();
            if (rowIndex < lastRowNum) {
                sheet.shiftRows(rowIndex + 1, lastRowNum, -1);
            }
            save(workbook, workbookPath);
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw exception(DCC_PRODUCT_CATALOG_WRITE_FAILED, StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        }
    }

    private Workbook openWorkbook(Path workbookPath) throws Exception {
        if (!Files.exists(workbookPath)) {
            throw exception(DCC_PRODUCT_CATALOG_SOURCE_FILE_MISSING, workbookPath.toString());
        }
        try (InputStream inputStream = Files.newInputStream(workbookPath)) {
            return WorkbookFactory.create(inputStream);
        }
    }

    private Sheet getSheet(Workbook workbook, String dataSource) {
        String sheetName = SOURCE_SHEET_MAP.get(StrUtil.trim(dataSource));
        if (sheetName == null) {
            throw exception(DCC_PRODUCT_CATALOG_DATA_SOURCE_INVALID, dataSource);
        }
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw exception(DCC_PRODUCT_CATALOG_SHEET_MISSING, sheetName);
        }
        return sheet;
    }

    private void assertHeader(Sheet sheet) {
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            throw exception(DCC_PRODUCT_CATALOG_HEADER_INVALID, sheet.getSheetName(), "<empty>");
        }
        List<String> actualHeaders = readHeaders(headerRow);
        if (!EXPECTED_HEADERS.equals(actualHeaders)) {
            throw exception(DCC_PRODUCT_CATALOG_HEADER_INVALID, sheet.getSheetName(), String.join("|", actualHeaders));
        }
    }

    private List<String> readHeaders(Row headerRow) {
        return java.util.stream.IntStream.range(0, headerRow.getLastCellNum())
                .mapToObj(cellIndex -> normalizeHeader(readCellText(headerRow.getCell(cellIndex))))
                .filter(StrUtil::isNotBlank)
                .toList();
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

    private int findAppendRowIndex(Sheet sheet) {
        for (int rowIndex = sheet.getLastRowNum(); rowIndex >= 1; rowIndex--) {
            Row row = sheet.getRow(rowIndex);
            if (row != null && !isAllBlank(row)) {
                return rowIndex + 1;
            }
        }
        return 1;
    }

    private Row getRequiredDataRow(Sheet sheet, String dataSource, Integer originalRowNo) {
        if (originalRowNo == null || originalRowNo < 2) {
            throw exception(DCC_PRODUCT_CATALOG_ROW_KEY_INVALID, dataSource + "#" + originalRowNo);
        }
        Row row = sheet.getRow(originalRowNo - 1);
        if (row == null || isAllBlank(row)) {
            throw exception(DCC_PRODUCT_CATALOG_ROW_KEY_INVALID, dataSource + "#" + originalRowNo);
        }
        return row;
    }

    private boolean isAllBlank(Row row) {
        for (int cellIndex = 0; cellIndex <= 14; cellIndex++) {
            if (StrUtil.isNotBlank(readCellText(row.getCell(cellIndex)))) {
                return false;
            }
        }
        return true;
    }

    private void copyStyleFromPreviousDataRow(Sheet sheet, Row row) {
        Row sourceRow = sheet.getRow(row.getRowNum() - 1);
        if (sourceRow == null) {
            return;
        }
        for (int cellIndex = 0; cellIndex <= 14; cellIndex++) {
            Cell sourceCell = sourceRow.getCell(cellIndex);
            if (sourceCell == null) {
                continue;
            }
            CellStyle style = sourceCell.getCellStyle();
            if (style != null) {
                row.createCell(cellIndex).setCellStyle(style);
            }
        }
    }

    private void writeRow(Row row, DccProductCatalogSaveReqVO reqVO) {
        setCellText(row, 0, reqVO.getCategoryLevel1());
        setCellText(row, 1, reqVO.getCategoryLevel2());
        setCellText(row, 2, reqVO.getProductSequence());
        setCellText(row, 3, reqVO.getProduct());
        setCellText(row, 4, reqVO.getProductCode());
        setCellText(row, 5, reqVO.getRegistrationCertificateName());
        setCellText(row, 6, reqVO.getRegistrationCertificateNumber());
        setCellText(row, 7, reqVO.getCertificateHolder());
        setCellText(row, 8, reqVO.getRegistrationPlace());
        setCellText(row, 9, reqVO.getEffectiveDate());
        setCellText(row, 10, reqVO.getExpiryDate());
        setCellText(row, 11, reqVO.getClassification());
        setCellText(row, 12, reqVO.getRegistrationInfoLink());
        setCellText(row, 13, reqVO.getProductStatus());
        setCellText(row, 14, reqVO.getRemark());
    }

    private void setCellText(Row row, int cellIndex, String value) {
        Cell cell = row.getCell(cellIndex, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
        String normalized = StrUtil.trimToNull(value);
        if (normalized == null) {
            cell.setBlank();
            return;
        }
        cell.setCellValue(normalized);
    }

    private String readCellText(Cell cell) {
        if (cell == null) {
            return null;
        }
        String text = DATA_FORMATTER.formatCellValue(cell);
        return StrUtil.emptyToNull(text == null ? null : text.replace('\u00A0', ' ').trim());
    }

    private void save(Workbook workbook, Path workbookPath) throws Exception {
        try (OutputStream outputStream = Files.newOutputStream(workbookPath)) {
            workbook.write(outputStream);
        }
    }

    private DccProductCatalogRespVO toRespVO(DccProductCatalogSaveReqVO reqVO, Integer originalRowNo) {
        DccProductCatalogRespVO row = new DccProductCatalogRespVO();
        row.setDataSource(reqVO.getDataSource());
        row.setCategoryLevel1(StrUtil.trimToNull(reqVO.getCategoryLevel1()));
        row.setCategoryLevel2(StrUtil.trimToNull(reqVO.getCategoryLevel2()));
        row.setProductSequence(StrUtil.trimToNull(reqVO.getProductSequence()));
        row.setProduct(StrUtil.trimToNull(reqVO.getProduct()));
        row.setProductCode(StrUtil.trimToNull(reqVO.getProductCode()));
        row.setRegistrationCertificateName(StrUtil.trimToNull(reqVO.getRegistrationCertificateName()));
        row.setRegistrationCertificateNumber(StrUtil.trimToNull(reqVO.getRegistrationCertificateNumber()));
        row.setCertificateHolder(StrUtil.trimToNull(reqVO.getCertificateHolder()));
        row.setRegistrationPlace(StrUtil.trimToNull(reqVO.getRegistrationPlace()));
        row.setEffectiveDate(StrUtil.trimToNull(reqVO.getEffectiveDate()));
        row.setExpiryDate(StrUtil.trimToNull(reqVO.getExpiryDate()));
        row.setClassification(StrUtil.trimToNull(reqVO.getClassification()));
        row.setRegistrationInfoLink(StrUtil.trimToNull(reqVO.getRegistrationInfoLink()));
        row.setProductStatus(StrUtil.trimToNull(reqVO.getProductStatus()));
        row.setRemark(StrUtil.trimToNull(reqVO.getRemark()));
        row.setOriginalRowNo(originalRowNo);
        return row;
    }
}
