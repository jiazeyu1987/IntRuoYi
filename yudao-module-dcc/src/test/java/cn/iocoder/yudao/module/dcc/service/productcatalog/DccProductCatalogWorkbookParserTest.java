package cn.iocoder.yudao.module.dcc.service.productcatalog;

import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRespVO;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Arrays;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_HEADER_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_SHEET_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.DCC_PRODUCT_CATALOG_SOURCE_FILE_MISSING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DccProductCatalogWorkbookParserTest {

    private static final List<String> STANDARD_HEADERS = List.of(
            "产品类别 I", "产品类别 II", "产品序号", "产品", "产品编码",
            "注册证名称", "注册证号", "持证人", "注册地", "生效日期",
            "有效期至", "分类", "注册证信息链接", "产品状态 （在研N/在售S/已取消C）", "备注");
    private static final List<String> SUBCOMPANY_HEADERS = List.of(
            "产品类别 I", "产品类别 II", "产品序号", "产品", "产品编码",
            "注册证名称", "注册证号", "持证人", "注册地", "生效日期",
            "有效期至", "分类", "注册证信息链接\n（国家药监局数据库）", "产品状态 （在研N/在售S/已取消C）", "备注");

    @TempDir
    Path tempDir;

    private final DccProductCatalogWorkbookParser parser = new DccProductCatalogWorkbookParser();

    @Test
    void parseShouldMergeSheetsDropBlankRowsAndSortByDataSourceThenOriginalRow() throws Exception {
        Path workbook = tempDir.resolve("catalog.xlsx");
        writeWorkbook(workbook);

        List<DccProductCatalogRespVO> rows = parser.parse(workbook);

        assertEquals(3, rows.size());
        assertEquals(List.of("子公司产品", "子公司产品", "瑛泰产品"),
                rows.stream().map(DccProductCatalogRespVO::getDataSource).toList());
        assertEquals(List.of(2, 3, 2),
                rows.stream().map(DccProductCatalogRespVO::getOriginalRowNo).toList());
        assertEquals("2025-01-02", rows.get(0).getEffectiveDate());
        assertEquals("2030-02-03", rows.get(1).getExpiryDate());
        assertEquals("https://example.com/sub-1", rows.get(0).getRegistrationInfoLink());
    }

    @Test
    void parseShouldFillDownHierarchyColumnsAndKeepTextDatesTrimmed() throws Exception {
        Path workbook = tempDir.resolve("catalog-filldown.xlsx");
        writeWorkbook(workbook);

        List<DccProductCatalogRespVO> rows = parser.parse(workbook);
        DccProductCatalogRespVO secondRow = rows.get(1);

        assertEquals("神经和心血管手术器械", secondRow.getCategoryLevel1());
        assertEquals("鞘", secondRow.getCategoryLevel2());
        assertEquals("01", secondRow.getProductSequence());
        assertEquals("导管鞘组（大腔鞘）", secondRow.getProduct());
        assertEquals("2025.2.3", secondRow.getEffectiveDate());
    }

    @Test
    void parseShouldFailWhenWorkbookFileMissing() {
        Path missingFile = tempDir.resolve("missing.xlsx");

        assertServiceException(() -> parser.parse(missingFile),
                DCC_PRODUCT_CATALOG_SOURCE_FILE_MISSING, missingFile.toString());
    }

    @Test
    void parseShouldFailWhenRequiredSheetMissing() throws Exception {
        Path workbook = tempDir.resolve("missing-sheet.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            createSheet(wb, "子公司产品", SUBCOMPANY_HEADERS, List.of(
                    List.of("神经和心血管手术器械", "鞘", "01", "导管鞘组（大腔鞘）", "031314",
                            "导管鞘组（大腔鞘）", "REG-1", "翰凌", "中国", "2025.6.3",
                            "2030.6.2", "二类", "https://example.com/sub-1", "S", "")
            ));
            try (OutputStream outputStream = Files.newOutputStream(workbook)) {
                wb.write(outputStream);
            }
        }

        assertServiceException(() -> parser.parse(workbook),
                DCC_PRODUCT_CATALOG_SHEET_MISSING, "瑛泰产品（含璞慧、七木）");
    }

    @Test
    void parseShouldFailWhenHeaderIsInvalid() throws Exception {
        Path workbook = tempDir.resolve("invalid-header.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            createSheet(wb, "子公司产品", List.of(
                    "错误表头", "产品类别 II", "产品序号", "产品", "产品编码",
                    "注册证名称", "注册证号", "持证人", "注册地", "生效日期",
                    "有效期至", "分类", "注册证信息链接", "产品状态 （在研N/在售S/已取消C）", "备注"
            ), List.of());
            createSheet(wb, "瑛泰产品（含璞慧、七木）", STANDARD_HEADERS, List.of());
            try (OutputStream outputStream = Files.newOutputStream(workbook)) {
                wb.write(outputStream);
            }
        }

        ServiceException exception = assertThrows(ServiceException.class, () -> parser.parse(workbook));
        assertEquals(DCC_PRODUCT_CATALOG_HEADER_INVALID.getCode(), exception.getCode());
        assertTrue(exception.getMessage().contains("子公司产品"));
        assertTrue(exception.getMessage().contains("错误表头"));
    }

    private void writeWorkbook(Path workbook) throws IOException {
        try (Workbook wb = new XSSFWorkbook()) {
            createSheet(wb, "子公司产品", SUBCOMPANY_HEADERS, List.of(
                    List.of("神经和心血管手术器械", "鞘", "01", "导管鞘组（大腔鞘）", "031314",
                            "导管鞘组（大腔鞘）", "REG-1", "翰凌", "中国", LocalDate.of(2025, 1, 2),
                            "2030.6.2", "二类", "https://example.com/sub-1", "S", ""),
                    Arrays.asList(null, null, null, null, "031315",
                            "High Pressure Tubing", "REG-2", "翰凌", "美国", "2025.2.3",
                            LocalDate.of(2030, 2, 3), "Class II", null, "S", "1200psi"),
                    Arrays.asList(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null)
            ));
            createSheet(wb, "瑛泰产品（含璞慧、七木）", STANDARD_HEADERS, List.of(
                    List.of("神经和心血管手术器械", "球囊", "02", "心脏瓣膜球囊扩张导管", "031302",
                            "心脏瓣膜球囊扩张导管", "REG-3", "瑛泰", "中国", "2024.8.20",
                            "2029.8.19", "三类", "https://example.com/yt-1", "N", "")
            ), true);
            createSheet(wb, "制表规则", List.of("说明"), List.of(List.of("ignored")));
            try (OutputStream outputStream = Files.newOutputStream(workbook)) {
                wb.write(outputStream);
            }
        }
    }

    private void createSheet(Workbook workbook, String sheetName, List<String> headers, List<List<?>> rows)
            throws IOException {
        createSheet(workbook, sheetName, headers, rows, false);
    }

    private void createSheet(Workbook workbook, String sheetName, List<String> headers, List<List<?>> rows,
                             boolean addTrailingBlankHeaderCell) {
        Sheet sheet = workbook.createSheet(sheetName);
        CellStyle dateCellStyle = createDateCellStyle(workbook);
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.size(); i++) {
            headerRow.createCell(i).setCellValue(headers.get(i));
        }
        if (addTrailingBlankHeaderCell) {
            headerRow.createCell(headers.size()).setBlank();
        }
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            Row row = sheet.createRow(rowIndex + 1);
            List<?> values = rows.get(rowIndex);
            for (int cellIndex = 0; cellIndex < values.size(); cellIndex++) {
                Object value = values.get(cellIndex);
                if (value == null) {
                    continue;
                }
                Cell cell = row.createCell(cellIndex);
                if (value instanceof LocalDate localDate) {
                    cell.setCellValue(Date.valueOf(localDate));
                    cell.setCellStyle(dateCellStyle);
                } else {
                    cell.setCellValue(String.valueOf(value));
                }
            }
        }
    }

    private CellStyle createDateCellStyle(Workbook workbook) {
        CreationHelper creationHelper = workbook.getCreationHelper();
        CellStyle cellStyle = workbook.createCellStyle();
        cellStyle.setDataFormat(creationHelper.createDataFormat().getFormat("yyyy-mm-dd"));
        return cellStyle;
    }

}
