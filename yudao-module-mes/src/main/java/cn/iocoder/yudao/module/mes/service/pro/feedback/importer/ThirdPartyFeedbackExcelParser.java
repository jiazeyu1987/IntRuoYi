package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FEEDBACK_TIME_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_HEADERS_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_REQUIRED_CELL_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_WORKBOOK_EMPTY;

@Component
public class ThirdPartyFeedbackExcelParser {

    private static final List<String> REQUIRED_HEADERS = List.of(
            "报工日期", "报工人编码", "报工人名称", "工段长", "生产订单号", "生产资源组", "生产资源", "派工单号",
            "产品编码", "产品名称", "规格", "模具编码", "工序编码", "工序名称", "所属部门", "报工数量", "支数",
            "公斤数", "实腔数", "全程时间", "生产定额", "工作时长", "注塑合模/组装公斤数", "注塑个数/组装个重", "操作"
    );

    private static final List<DateTimeFormatter> FEEDBACK_TIME_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm:ss.SSS"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm:ss.SSSSSS")
    );

    public ThirdPartyFeedbackExcelParseResult parse(InputStream inputStream) {
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            DataFormatter formatter = new DataFormatter();
            List<ThirdPartyFeedbackExcelRow> rows = new ArrayList<>();
            int nonEmptySheetCount = 0;
            for (int sheetIndex = 0; sheetIndex < workbook.getNumberOfSheets(); sheetIndex++) {
                Sheet sheet = workbook.getSheetAt(sheetIndex);
                if (isBlankSheet(sheet, formatter)) {
                    continue;
                }
                nonEmptySheetCount++;
                validateHeaders(sheet, formatter);
                rows.addAll(parseRows(sheet, formatter));
            }
            if (nonEmptySheetCount == 0 || rows.isEmpty()) {
                throw exception(PRO_FEEDBACK_IMPORT_WORKBOOK_EMPTY);
            }
            return new ThirdPartyFeedbackExcelParseResult(nonEmptySheetCount, rows);
        } catch (cn.iocoder.yudao.framework.common.exception.ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw exception(PRO_FEEDBACK_IMPORT_HEADERS_INVALID, ex.getMessage());
        }
    }

    private boolean isBlankSheet(Sheet sheet, DataFormatter formatter) {
        if (sheet == null) {
            return true;
        }
        for (int rowIndex = sheet.getFirstRowNum(); rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null) {
                continue;
            }
            short lastCellNum = row.getLastCellNum();
            for (int cellIndex = 0; cellIndex < Math.max(lastCellNum, REQUIRED_HEADERS.size()); cellIndex++) {
                if (!normalize(formatter.formatCellValue(row.getCell(cellIndex))).isBlank()) {
                    return false;
                }
            }
        }
        return true;
    }

    private void validateHeaders(Sheet sheet, DataFormatter formatter) {
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            throw exception(PRO_FEEDBACK_IMPORT_HEADERS_INVALID, sheet.getSheetName());
        }
        List<String> actualHeaders = new ArrayList<>(REQUIRED_HEADERS.size());
        for (int cellIndex = 0; cellIndex < REQUIRED_HEADERS.size(); cellIndex++) {
            actualHeaders.add(normalize(formatter.formatCellValue(headerRow.getCell(cellIndex))));
        }
        if (!REQUIRED_HEADERS.equals(actualHeaders)) {
            throw exception(PRO_FEEDBACK_IMPORT_HEADERS_INVALID, sheet.getSheetName());
        }
    }

    private List<ThirdPartyFeedbackExcelRow> parseRows(Sheet sheet, DataFormatter formatter) {
        List<ThirdPartyFeedbackExcelRow> result = new ArrayList<>();
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null || isBlankRow(row, formatter)) {
                continue;
            }
            int rowNo = rowIndex + 1;
            String feedbackTimeText = requireCell(sheet.getSheetName(), rowNo, formatter, row, 0, "报工日期");
            String feedbackUserCode = requireCell(sheet.getSheetName(), rowNo, formatter, row, 1, "报工人编码");
            String feedbackUserName = normalize(formatter.formatCellValue(row.getCell(2)));
            String approverName = requireCell(sheet.getSheetName(), rowNo, formatter, row, 3, "工段长");
            String workOrderCode = requireCell(sheet.getSheetName(), rowNo, formatter, row, 4, "生产订单号");
            String resourceGroup = normalize(formatter.formatCellValue(row.getCell(5)));
            String resourceName = normalize(formatter.formatCellValue(row.getCell(6)));
            String taskCode = requireCell(sheet.getSheetName(), rowNo, formatter, row, 7, "派工单号");
            String itemCode = requireCell(sheet.getSheetName(), rowNo, formatter, row, 8, "产品编码");
            String itemName = normalize(formatter.formatCellValue(row.getCell(9)));
            String specification = normalize(formatter.formatCellValue(row.getCell(10)));
            String moldCode = normalize(formatter.formatCellValue(row.getCell(11)));
            String processCode = requireCell(sheet.getSheetName(), rowNo, formatter, row, 12, "工序编码");
            String processName = requireCell(sheet.getSheetName(), rowNo, formatter, row, 13, "工序名称");
            String department = normalize(formatter.formatCellValue(row.getCell(14)));
            String feedbackQuantityText = requireCell(sheet.getSheetName(), rowNo, formatter, row, 15, "报工数量");
            BigDecimal feedbackQuantity = parseDecimal(sheet.getSheetName(), rowNo, "报工数量", feedbackQuantityText);
            LocalDateTime feedbackTime = parseFeedbackTime(sheet.getSheetName(), rowNo, row.getCell(0), feedbackTimeText);
            result.add(new ThirdPartyFeedbackExcelRow(
                    sheet.getSheetName(), rowNo, feedbackTime, feedbackUserCode, feedbackUserName, approverName,
                    workOrderCode, resourceGroup, resourceName, taskCode, itemCode, itemName, specification,
                    moldCode, processCode, processName, department, feedbackQuantity
            ));
        }
        return result;
    }

    private boolean isBlankRow(Row row, DataFormatter formatter) {
        short lastCellNum = row.getLastCellNum();
        for (int cellIndex = 0; cellIndex < Math.max(lastCellNum, REQUIRED_HEADERS.size()); cellIndex++) {
            if (!normalize(formatter.formatCellValue(row.getCell(cellIndex))).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String requireCell(String sheetName, int rowNo, DataFormatter formatter, Row row, int cellIndex, String headerName) {
        String value = normalize(formatter.formatCellValue(row.getCell(cellIndex)));
        if (value.isBlank()) {
            throw exception(PRO_FEEDBACK_IMPORT_REQUIRED_CELL_EMPTY, sheetName, rowNo, headerName);
        }
        return value;
    }

    private BigDecimal parseDecimal(String sheetName, int rowNo, String headerName, String value) {
        try {
            return new BigDecimal(value.trim());
        } catch (Exception ex) {
            throw exception(PRO_FEEDBACK_IMPORT_REQUIRED_CELL_EMPTY, sheetName, rowNo, headerName);
        }
    }

    private LocalDateTime parseFeedbackTime(String sheetName, int rowNo, Cell cell, String text) {
        try {
            if (cell != null && cell.getCellType() == CellType.NUMERIC) {
                double numericValue = cell.getNumericCellValue();
                if (DateUtil.isCellDateFormatted(cell) || DateUtil.isValidExcelDate(numericValue)) {
                    return LocalDateTime.ofInstant(
                            Instant.ofEpochMilli(DateUtil.getJavaDate(numericValue).getTime()),
                            ZoneId.systemDefault()
                    );
                }
            }
            for (DateTimeFormatter formatter : FEEDBACK_TIME_FORMATTERS) {
                try {
                    return LocalDateTime.parse(text, formatter);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        throw exception(PRO_FEEDBACK_IMPORT_FEEDBACK_TIME_INVALID, sheetName, rowNo, text);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
