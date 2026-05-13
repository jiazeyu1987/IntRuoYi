package cn.iocoder.yudao.module.mes.service.dv.machinery;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public class Sheet1MachineryProcessExcelParser {

    public static final String SHEET_NAME = "Sheet1";
    public static final String PLACEHOLDER_CODE = "/";
    public static final BigDecimal DAY_HOURS = new BigDecimal("10.5");
    private static final List<String> EXPECTED_HEADERS = List.of(
            "产品名称",
            "物料编码",
            "设备编码",
            "工序名称",
            "设备名称",
            "设备数量",
            "10.5小时日产能",
            "人工"
    );

    public ParsedSheet parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ServiceExceptionUtil.invalidParamException("Excel 文件不能为空");
        }
        DataFormatter formatter = new DataFormatter();
        List<DeviceRow> deviceRows = new ArrayList<>();
        List<ManualRow> manualRows = new ArrayList<>();
        int ignoredPlaceholderRowCount = 0;
        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {
            Sheet sheet = workbook.getSheet(SHEET_NAME);
            if (sheet == null) {
                throw ServiceExceptionUtil.invalidParamException("Excel 缺少 {} 工作表", SHEET_NAME);
            }
            validateHeader(sheet.getRow(0), formatter);
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isEmptyRow(row, formatter)) {
                    continue;
                }
                int sourceRowNo = rowIndex + 1;
                String machineryCode = readString(row.getCell(2), formatter);
                String processName = readString(row.getCell(3), formatter);
                if (StrUtil.isBlank(processName)) {
                    throw ServiceExceptionUtil.invalidParamException("Excel 第 {} 行工序名称不能为空", sourceRowNo);
                }
                if (StrUtil.isBlank(machineryCode)) {
                    throw ServiceExceptionUtil.invalidParamException("Excel 第 {} 行设备编码不能为空", sourceRowNo);
                }
                if (PLACEHOLDER_CODE.equals(machineryCode)) {
                    String rawManualCapacity = readString(row.getCell(7), formatter);
                    if (StrUtil.isBlank(rawManualCapacity) || PLACEHOLDER_CODE.equals(rawManualCapacity)) {
                        ignoredPlaceholderRowCount++;
                        continue;
                    }
                    BigDecimal manualDailyCapacity = parsePositiveDecimal(rawManualCapacity, "人工", sourceRowNo);
                    manualRows.add(new ManualRow(sourceRowNo, processName, manualDailyCapacity,
                            manualDailyCapacity.divide(DAY_HOURS, 6, RoundingMode.HALF_UP)));
                    continue;
                }

                String deviceName = readString(row.getCell(4), formatter);
                if (StrUtil.isBlank(deviceName) || PLACEHOLDER_CODE.equals(deviceName)) {
                    throw ServiceExceptionUtil.invalidParamException("Excel 第 {} 行设备名称不能为空", sourceRowNo);
                }
                BigDecimal deviceQuantity = readPositiveDecimal(row.getCell(5), formatter, "设备数量", sourceRowNo);
                BigDecimal tenHalfHourDailyCapacity = readPositiveDecimal(row.getCell(6), formatter,
                        "10.5小时日产能", sourceRowNo);
                BigDecimal standardHourlyCapacity = tenHalfHourDailyCapacity
                        .divide(DAY_HOURS, 6, RoundingMode.HALF_UP)
                        .divide(deviceQuantity, 6, RoundingMode.HALF_UP);
                deviceRows.add(new DeviceRow(sourceRowNo, machineryCode, processName, deviceName, deviceQuantity,
                        tenHalfHourDailyCapacity, standardHourlyCapacity));
            }
        } catch (ServiceException exception) {
            throw exception;
        } catch (Exception exception) {
            throw ServiceExceptionUtil.invalidParamException("解析 Excel 失败: {}", exception.getMessage());
        }
        return new ParsedSheet(deviceRows, manualRows, ignoredPlaceholderRowCount);
    }

    private void validateHeader(Row headerRow, DataFormatter formatter) {
        if (headerRow == null) {
            throw ServiceExceptionUtil.invalidParamException("Excel 缺少表头");
        }
        for (int i = 0; i < EXPECTED_HEADERS.size(); i++) {
            String actual = readString(headerRow.getCell(i), formatter);
            String expected = EXPECTED_HEADERS.get(i);
            if (!Objects.equals(expected, actual)) {
                throw ServiceExceptionUtil.invalidParamException(
                        "Excel 表头不符合预期: 第 {} 列应为 [{}], 实际为 [{}]", i + 1, expected, actual);
            }
        }
    }

    private boolean isEmptyRow(Row row, DataFormatter formatter) {
        for (int i = 0; i < EXPECTED_HEADERS.size(); i++) {
            if (StrUtil.isNotBlank(readString(row.getCell(i), formatter))) {
                return false;
            }
        }
        return true;
    }

    private String readString(Cell cell, DataFormatter formatter) {
        if (cell == null) {
            return "";
        }
        return StrUtil.trim(formatter.formatCellValue(cell));
    }

    private BigDecimal readPositiveDecimal(Cell cell, DataFormatter formatter, String fieldName, int sourceRowNo) {
        String raw = readString(cell, formatter);
        if (StrUtil.isBlank(raw) || PLACEHOLDER_CODE.equals(raw)) {
            throw ServiceExceptionUtil.invalidParamException("Excel 第 {} 行{} 不能为空", sourceRowNo, fieldName);
        }
        return parsePositiveDecimal(raw, fieldName, sourceRowNo);
    }

    private BigDecimal parsePositiveDecimal(String raw, String fieldName, int sourceRowNo) {
        try {
            BigDecimal value = new BigDecimal(raw);
            if (value.compareTo(BigDecimal.ZERO) <= 0) {
                throw ServiceExceptionUtil.invalidParamException("Excel 第 {} 行{} 必须大于 0", sourceRowNo, fieldName);
            }
            return value;
        } catch (NumberFormatException exception) {
            throw ServiceExceptionUtil.invalidParamException("Excel 第 {} 行{} 不是有效数值", sourceRowNo, fieldName);
        }
    }

    public record ParsedSheet(List<DeviceRow> deviceRows,
                              List<ManualRow> manualRows,
                              Integer ignoredPlaceholderRowCount) {
    }

    public record DeviceRow(Integer sourceRowNo,
                            String machineryCode,
                            String processName,
                            String deviceName,
                            BigDecimal deviceQuantity,
                            BigDecimal tenHalfHourDailyCapacity,
                            BigDecimal standardHourlyCapacity) {
    }

    public record ManualRow(Integer sourceRowNo,
                            String processName,
                            BigDecimal manualDailyCapacity,
                            BigDecimal singleStandardHourlyCapacity) {
    }
}
