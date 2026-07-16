package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public class MesProBatchRecordLossReportNormalizer implements MesProBatchRecordFormProfile {

    private static final int MIN_COLUMN_WIDTH_PX = 72;
    private static final int LOSS_REPORT_COLUMN_COUNT = 9;
    private static final String LOSS_REPORT_DISPOSAL_LABEL_TEXT = "□报废   □其他：";

    @Override
    public String formSlotType() {
        return MesProBatchRecordFormSlotType.LOSS_REPORT.getType();
    }

    @Override
    public int priority() {
        return 10;
    }

    @Override
    public boolean supportsSourceTable(MesProBatchRecordParsedTable table) {
        return isLossReportSourceTable(table);
    }

    public boolean isLossReportSourceTable(MesProBatchRecordParsedTable table) {
        return table != null && table.getRows() != null && !table.getRows().isEmpty()
                && tableContainsText(table, "产品名称")
                && tableContainsText(table, "型号规格")
                && tableContainsText(table, "批号")
                && tableContainsText(table, "生产数量")
                && tableContainsText(table, "损耗描述")
                && tableContainsText(table, "批准人");
    }

    @Override
    public MesProBatchRecordParsedTable normalizeSourceTable(int templateIndex,
                                                            MesProBatchRecordParsedTable sourceTable) {
        return normalizeLossReportSourceTable(templateIndex, sourceTable);
    }

    public MesProBatchRecordParsedTable normalizeLossReportSourceTable(int templateIndex,
                                                                       MesProBatchRecordParsedTable sourceTable) {
        List<List<MesProBatchRecordParsedCell>> rows = expandLossReportSourceRows(sourceTable);
        int columnCount = resolveColumnCount(rows);
        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(templateIndex)
                .sourceTopLevelTableIndex(sourceTable.getSourceTopLevelTableIndex())
                .sourceSplitIndex(sourceTable.getSourceSplitIndex())
                .tableTitle(sourceTable.getTableTitle())
                .rowCount(rows.size())
                .columnCount(columnCount)
                .columnWidths(normalizeColumnWidths(sourceTable.getColumnWidths(), columnCount))
                .preserveSourceGrid(Boolean.TRUE)
                .routeBSource(sourceTable.getRouteBSource())
                .documentFrame(sourceTable.getDocumentFrame())
                .rows(rows)
                .build();
    }

    public List<MesProBatchRecordParsedTable> normalizeLossReportTables(List<MesProBatchRecordParsedTable> sourceTables) {
        if (sourceTables == null || sourceTables.isEmpty()) {
            return List.of();
        }
        List<MesProBatchRecordParsedTable> normalizedTables = new ArrayList<>();
        for (int index = 0; index < sourceTables.size(); index++) {
            MesProBatchRecordParsedTable sourceTable = sourceTables.get(index);
            if (!isLossReportSourceTable(sourceTable)) {
                return sourceTables;
            }
            int templateIndex = sourceTable.getSourceTableIndex() == null ? index + 1 : sourceTable.getSourceTableIndex();
            normalizedTables.add(normalizeLossReportSourceTable(templateIndex, sourceTable));
        }
        return normalizedTables;
    }

    @Override
    public boolean supportsLegacyLayout(MesProBatchRecordReportDO metadata, JSONObject root) {
        if (metadata == null || !formSlotType().equals(metadata.getFormSlotType())) {
            return false;
        }
        return isLegacyMergedLossReportLayout(root)
                || isLegacyVerticalLossReportLayout(root)
                || isLegacyWholeDisposalLossReportLayout(root);
    }

    @Override
    public MesProBatchRecordParsedTable normalizeLegacyLayout(MesProBatchRecordReportDO metadata, JSONObject root) {
        boolean legacyVerticalLayout = isLegacyVerticalLossReportLayout(root);
        boolean legacyWholeDisposalLayout = isLegacyWholeDisposalLossReportLayout(root);
        MesProBatchRecordParsedTable sourceTable = legacyVerticalLayout || legacyWholeDisposalLayout
                ? toLegacyVerticalLossReportParsedTable(metadata, root)
                : toLegacyLossReportParsedTable(metadata, root);
        return normalizeLossReportSourceTable(
                metadata.getSourceTableIndex() == null ? 1 : metadata.getSourceTableIndex(), sourceTable);
    }

    public List<List<MesProBatchRecordParsedCell>> cloneRows(List<List<MesProBatchRecordParsedCell>> sourceRows) {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        if (sourceRows == null) {
            return rows;
        }
        for (List<MesProBatchRecordParsedCell> row : sourceRows) {
            rows.add(row == null ? List.of() : cloneRow(row));
        }
        return rows;
    }

    public MesProBatchRecordParsedCell cloneCell(MesProBatchRecordParsedCell source) {
        if (source == null) {
            return null;
        }
        return MesProBatchRecordParsedCell.builder()
                .text(source.getText())
                .rowSpan(source.getRowSpan())
                .colSpan(source.getColSpan())
                .columnIndex(source.getColumnIndex())
                .logicalColumnIndex(source.getLogicalColumnIndex())
                .logicalColSpan(source.getLogicalColSpan())
                .bold(source.isBold())
                .fontSize(source.getFontSize())
                .horizontalAlign(source.getHorizontalAlign())
                .verticalAlign(source.getVerticalAlign())
                .widthPx(source.getWidthPx())
                .heightPx(source.getHeightPx())
                .fillable(source.isFillable())
                .visualBlank(source.isVisualBlank())
                .borderless(source.isBorderless())
                .diagonalSlash(source.isDiagonalSlash())
                .topBorderStyle(source.getTopBorderStyle())
                .bottomBorderStyle(source.getBottomBorderStyle())
                .leftBorderStyle(source.getLeftBorderStyle())
                .rightBorderStyle(source.getRightBorderStyle())
                .backgroundColor(source.getBackgroundColor())
                .documentFrameRole(source.getDocumentFrameRole())
                .placeholder(source.getPlaceholder())
                .inputType(source.getInputType())
                .build();
    }

    public String textOf(MesProBatchRecordParsedCell cell) {
        return cell == null || cell.getText() == null ? "" : cell.getText().trim();
    }

    private List<Integer> normalizeColumnWidths(List<Integer> sourceColumnWidths, int columnCount) {
        if (sourceColumnWidths == null || sourceColumnWidths.isEmpty() || sourceColumnWidths.size() == columnCount) {
            return sourceColumnWidths;
        }
        if (sourceColumnWidths.size() == 8 && columnCount == LOSS_REPORT_COLUMN_COUNT) {
            int disposalWidth = Math.max(3, sourceColumnWidths.get(4) + sourceColumnWidths.get(5));
            int firstDisposalWidth = Math.max(1, disposalWidth / 3);
            int secondDisposalWidth = Math.max(1, disposalWidth / 3);
            int otherTextWidth = Math.max(1, disposalWidth - firstDisposalWidth - secondDisposalWidth);
            List<Integer> widths = new ArrayList<>();
            widths.addAll(sourceColumnWidths.subList(0, 4));
            widths.add(firstDisposalWidth);
            widths.add(secondDisposalWidth);
            widths.add(otherTextWidth);
            widths.add(sourceColumnWidths.get(6));
            widths.add(sourceColumnWidths.get(7));
            return widths;
        }
        return sourceColumnWidths;
    }

    private List<List<MesProBatchRecordParsedCell>> expandLossReportSourceRows(MesProBatchRecordParsedTable sourceTable) {
        List<List<MesProBatchRecordParsedCell>> sourceRows = sourceTable.getRows();
        if (!isLossReportSourceTable(sourceTable) || sourceRows == null || sourceRows.size() < 3) {
            return cloneRows(sourceRows);
        }
        MesProBatchRecordParsedCell bodyCell = firstCellContaining(sourceRows, "损耗描述");
        if (!isLossReportMergedBodyCell(bodyCell)) {
            return cloneRows(sourceRows);
        }
        MesProBatchRecordParsedCell approvalCell = firstCellContaining(sourceRows, "批准人");
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        rows.add(markAlternatingBlankCellsFillable(sourceRows.get(0)));
        rows.add(lossReportDescriptionRow(bodyCell));
        rows.add(lossReportDetailHeaderRow(bodyCell));
        int disposalLineCount = countLossReportDisposalLines(bodyCell);
        for (int index = 0; index < disposalLineCount; index++) {
            rows.add(lossReportDetailDataRow(bodyCell, index, disposalLineCount));
        }
        rows.add(lossReportApprovalRow(approvalCell == null ? bodyCell : approvalCell));
        appendNonSemanticLossReportTailRows(sourceRows, rows);
        return rows;
    }

    private boolean tableContainsText(MesProBatchRecordParsedTable table, String expectedText) {
        for (List<MesProBatchRecordParsedCell> row : table.getRows()) {
            if (row == null) {
                continue;
            }
            for (MesProBatchRecordParsedCell cell : row) {
                if (textOf(cell).contains(expectedText)) {
                    return true;
                }
            }
        }
        return false;
    }

    private MesProBatchRecordParsedCell firstCellContaining(List<List<MesProBatchRecordParsedCell>> rows,
                                                           String expectedText) {
        if (rows == null) {
            return null;
        }
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (row == null) {
                continue;
            }
            for (MesProBatchRecordParsedCell cell : row) {
                if (textOf(cell).contains(expectedText)) {
                    return cell;
                }
            }
        }
        return null;
    }

    private boolean isLossReportMergedBodyCell(MesProBatchRecordParsedCell bodyCell) {
        String text = textOf(bodyCell);
        return bodyCell != null
                && Math.max(1, bodyCell.getColSpan()) >= 4
                && text.contains("损耗描述")
                && text.contains("不合格日期")
                && text.contains("工序名称")
                && text.contains("不合格数量")
                && text.contains("不合格原因")
                && text.contains("处置方式")
                && text.contains("生产人员/日期")
                && text.contains("检验人员")
                && text.contains("确认/日期")
                && text.contains("□报废")
                && text.contains("□其他");
    }

    private List<MesProBatchRecordParsedCell> markAlternatingBlankCellsFillable(List<MesProBatchRecordParsedCell> sourceRow) {
        if (sourceRow == null || sourceRow.isEmpty()) {
            return List.of();
        }
        List<MesProBatchRecordParsedCell> row = new ArrayList<>();
        for (int index = 0; index < sourceRow.size(); index++) {
            MesProBatchRecordParsedCell source = sourceRow.get(index);
            if (index % 2 == 1 && textOf(source).isBlank()) {
                row.add(fillableCell("", Math.max(1, source.getColSpan()), source.getWidthPx(), source.getHeightPx(),
                        MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT));
            } else {
                row.add(cloneCell(source));
            }
        }
        return row;
    }

    private List<MesProBatchRecordParsedCell> lossReportDescriptionRow(MesProBatchRecordParsedCell sourceCell) {
        return List.of(MesProBatchRecordParsedCell.builder()
                .text("损耗描述：")
                .rowSpan(1)
                .colSpan(LOSS_REPORT_COLUMN_COUNT)
                .widthPx(resolveLossReportWidth(sourceCell))
                .heightPx(28)
                .bold(true)
                .horizontalAlign("left")
                .verticalAlign("middle")
                .build());
    }

    private List<MesProBatchRecordParsedCell> lossReportDetailHeaderRow(MesProBatchRecordParsedCell sourceCell) {
        int width = resolveLossReportWidth(sourceCell);
        return List.of(
                labelCell("不合格日期", 1, width / LOSS_REPORT_COLUMN_COUNT, 44),
                labelCell("工序名称", 1, width / LOSS_REPORT_COLUMN_COUNT, 44),
                labelCell("不合格数量", 1, width / LOSS_REPORT_COLUMN_COUNT, 44),
                labelCell("不合格原因", 1, width / LOSS_REPORT_COLUMN_COUNT, 44),
                labelCell("处置方式", 3, width * 3 / LOSS_REPORT_COLUMN_COUNT, 44),
                labelCell("生产人员/日期", 1, width / LOSS_REPORT_COLUMN_COUNT, 44),
                labelCell("检验人员\n确认/日期", 1, width / LOSS_REPORT_COLUMN_COUNT, 44)
        );
    }

    private List<MesProBatchRecordParsedCell> lossReportDetailDataRow(MesProBatchRecordParsedCell sourceCell,
                                                                      int detailIndex,
                                                                      int detailRowCount) {
        int width = resolveLossReportWidth(sourceCell);
        List<MesProBatchRecordParsedCell> row = new ArrayList<>();
        row.add(fillableCell("", 1, width / LOSS_REPORT_COLUMN_COUNT, 32,
                MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT));
        row.add(fillableCell("", 1, width / LOSS_REPORT_COLUMN_COUNT, 32,
                MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT));
        row.add(fillableCell("", 1, width / LOSS_REPORT_COLUMN_COUNT, 32,
                MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT));
        row.add(fillableCell("", 1, width / LOSS_REPORT_COLUMN_COUNT, 32,
                MesProBatchRecordReportShapeRules.INPUT_TYPE_TEXTAREA));
        row.addAll(MesProBatchRecordFillablePatternSupport.splitTrailingUnderlineFillable(
                LOSS_REPORT_DISPOSAL_LABEL_TEXT + "______________",
                width * 3 / LOSS_REPORT_COLUMN_COUNT,
                32,
                MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT));
        if (detailIndex == 0) {
            row.add(fillableCell("", 1, width / LOSS_REPORT_COLUMN_COUNT, 32 * detailRowCount,
                    detailRowCount, MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT));
            row.add(fillableCell("", 1, width / LOSS_REPORT_COLUMN_COUNT, 32 * detailRowCount,
                    detailRowCount, MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT));
        }
        return row;
    }

    private List<MesProBatchRecordParsedCell> lossReportApprovalRow(MesProBatchRecordParsedCell sourceCell) {
        int width = resolveLossReportWidth(sourceCell);
        int height = sourceCell == null || sourceCell.getHeightPx() <= 0 ? 48 : sourceCell.getHeightPx();
        return List.of(
                labelCell("批准人/日期：", 2, width * 2 / LOSS_REPORT_COLUMN_COUNT, height),
                fillableCell("", 7, width * 7 / LOSS_REPORT_COLUMN_COUNT, height,
                        MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT)
        );
    }

    private MesProBatchRecordParsedCell labelCell(String text, int colSpan, int widthPx, int heightPx) {
        return MesProBatchRecordParsedCell.builder()
                .text(text)
                .rowSpan(1)
                .colSpan(colSpan)
                .widthPx(Math.max(MIN_COLUMN_WIDTH_PX, widthPx))
                .heightPx(heightPx)
                .bold(true)
                .horizontalAlign("center")
                .verticalAlign("middle")
                .build();
    }

    private MesProBatchRecordParsedCell staticTextCell(String text, int colSpan, int widthPx, int heightPx) {
        return MesProBatchRecordParsedCell.builder()
                .text(text)
                .rowSpan(1)
                .colSpan(colSpan)
                .widthPx(Math.max(MIN_COLUMN_WIDTH_PX, widthPx))
                .heightPx(heightPx)
                .bold(false)
                .horizontalAlign("right")
                .verticalAlign("middle")
                .build();
    }

    private MesProBatchRecordParsedCell fillableCell(String text, int colSpan, int widthPx, int heightPx,
                                                     String inputType) {
        return fillableCell(text, colSpan, widthPx, heightPx, 1, inputType);
    }

    private MesProBatchRecordParsedCell fillableCell(String text, int colSpan, int widthPx, int heightPx,
                                                     int rowSpan, String inputType) {
        return MesProBatchRecordParsedCell.builder()
                .text(text)
                .rowSpan(rowSpan)
                .colSpan(colSpan)
                .widthPx(Math.max(MIN_COLUMN_WIDTH_PX, widthPx))
                .heightPx(heightPx)
                .fillable(true)
                .placeholder("")
                .inputType(inputType)
                .horizontalAlign("left")
                .verticalAlign("middle")
                .build();
    }

    private int countLossReportDisposalLines(MesProBatchRecordParsedCell bodyCell) {
        String text = textOf(bodyCell);
        int count = 0;
        int start = 0;
        while (start >= 0 && start < text.length()) {
            int index = text.indexOf("□报废", start);
            if (index < 0) {
                break;
            }
            count++;
            start = index + "□报废".length();
        }
        return Math.max(1, count);
    }

    private int resolveLossReportWidth(MesProBatchRecordParsedCell sourceCell) {
        return sourceCell == null || sourceCell.getWidthPx() <= 0 ? 960 : sourceCell.getWidthPx();
    }

    private void appendNonSemanticLossReportTailRows(List<List<MesProBatchRecordParsedCell>> sourceRows,
                                                     List<List<MesProBatchRecordParsedCell>> rows) {
        if (sourceRows == null) {
            return;
        }
        for (List<MesProBatchRecordParsedCell> sourceRow : sourceRows) {
            if (sourceRow == null || sourceRow.isEmpty()) {
                continue;
            }
            String rowText = String.join("\n", nonBlankTexts(sourceRow));
            if (rowText.contains("损耗描述") || rowText.contains("批准人")) {
                continue;
            }
            if (rowText.startsWith("生效日期") || rowText.startsWith("打印日期")) {
                rows.add(cloneRow(sourceRow));
            }
        }
    }

    private List<MesProBatchRecordParsedCell> cloneRow(List<MesProBatchRecordParsedCell> row) {
        List<MesProBatchRecordParsedCell> clones = new ArrayList<>();
        for (MesProBatchRecordParsedCell cell : row) {
            clones.add(cloneCell(cell));
        }
        return clones;
    }

    private List<String> nonBlankTexts(List<MesProBatchRecordParsedCell> row) {
        List<String> texts = new ArrayList<>();
        if (row == null) {
            return texts;
        }
        for (MesProBatchRecordParsedCell cell : row) {
            String text = textOf(cell);
            if (!text.isBlank()) {
                texts.add(text);
            }
        }
        return texts;
    }

    private int resolveColumnCount(List<List<MesProBatchRecordParsedCell>> rows) {
        if (rows == null || rows.isEmpty()) {
            return 1;
        }
        return rows.stream()
                .filter(Objects::nonNull)
                .mapToInt(this::resolveEstimatedColumnCount)
                .max()
                .orElse(1);
    }

    private int resolveEstimatedColumnCount(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return 0;
        }
        return row.stream()
                .filter(Objects::nonNull)
                .mapToInt(cell -> Math.max(1, cell.getColSpan()))
                .sum();
    }

    private boolean isLegacyMergedLossReportLayout(JSONObject root) {
        JSONObject rows = root == null ? null : root.getJSONObject("rows");
        if (rows == null || isHorizontalLossReportLayout(root)) {
            return false;
        }
        for (String rowKey : rows.keySet()) {
            if (!StrUtil.isNumeric(rowKey)) {
                continue;
            }
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells == null) {
                continue;
            }
            for (String columnKey : cells.keySet()) {
                JSONObject cell = cells.getJSONObject(columnKey);
                if (isLegacyMergedLossReportBodyCell(cell)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isLegacyVerticalLossReportLayout(JSONObject root) {
        JSONObject rows = root == null ? null : root.getJSONObject("rows");
        if (rows == null || isHorizontalLossReportLayout(root)) {
            return false;
        }
        return hasLegacyVerticalLabelValueRow(rows, "不合格日期")
                && hasLegacyVerticalLabelValueRow(rows, "工序名称")
                && hasLegacyVerticalLabelValueRow(rows, "不合格数量")
                && hasLegacyVerticalLabelValueRow(rows, "不合格原因")
                && hasLegacyVerticalLabelValueRow(rows, "处置方式")
                && hasLegacyVerticalLabelValueRow(rows, "生产人员/日期")
                && hasLegacyVerticalLabelValueRow(rows, "检验人员")
                && hasLegacyVerticalLabelValueRow(rows, "确认/日期")
                && countLegacyVerticalDisposalRows(rows) >= 1
                && rowTextContains(rows, "批准人/日期");
    }

    private boolean isHorizontalLossReportLayout(JSONObject root) {
        JSONObject rows = root == null ? null : root.getJSONObject("rows");
        if (rows == null) {
            return false;
        }
        JSONObject descriptionCell = cellAt(rows, 1, 0);
        JSONObject headerRow = rows.getJSONObject("2");
        JSONObject headerCells = headerRow == null ? null : headerRow.getJSONObject("cells");
        boolean oldEightColumnTail = headerCells != null
                && "生产人员/日期".equals(cellText(headerCells.getJSONObject("6")))
                && cellText(headerCells.getJSONObject("7")).contains("检验人员");
        boolean splitDisposalTail = headerCells != null
                && "生产人员/日期".equals(cellText(headerCells.getJSONObject("7")))
                && cellText(headerCells.getJSONObject("8")).contains("检验人员");
        return cellText(descriptionCell).contains("损耗描述")
                && headerCells != null
                && "不合格日期".equals(cellText(headerCells.getJSONObject("0")))
                && "工序名称".equals(cellText(headerCells.getJSONObject("1")))
                && "不合格数量".equals(cellText(headerCells.getJSONObject("2")))
                && "不合格原因".equals(cellText(headerCells.getJSONObject("3")))
                && "处置方式".equals(cellText(headerCells.getJSONObject("4")))
                && (oldEightColumnTail || splitDisposalTail);
    }

    private boolean isLegacyWholeDisposalLossReportLayout(JSONObject root) {
        JSONObject rows = root == null ? null : root.getJSONObject("rows");
        if (rows == null || !isHorizontalLossReportLayout(root)) {
            return false;
        }
        JSONObject firstDetailCells = rows.getJSONObject("3") == null
                ? null : rows.getJSONObject("3").getJSONObject("cells");
        if (firstDetailCells == null) {
            return false;
        }
        JSONObject disposalCell = firstDetailCells.getJSONObject("4");
        return disposalCell != null
                && cellText(disposalCell).contains("□报废")
                && cellText(disposalCell).contains("□其他")
                && cellText(disposalCell).contains("_")
                && disposalCell.containsKey("fillForm");
    }

    private boolean hasLegacyVerticalLabelValueRow(JSONObject rows, String label) {
        for (String rowKey : rows.keySet()) {
            if (!StrUtil.isNumeric(rowKey)) {
                continue;
            }
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells == null || cells.size() > 3) {
                continue;
            }
            if (!label.equals(cellText(cells.getJSONObject("0")))) {
                continue;
            }
            if (cells.keySet().stream()
                    .filter(StrUtil::isNumeric)
                    .map(cells::getJSONObject)
                    .anyMatch(cell -> cell != null && cell.containsKey("fillForm"))) {
                return true;
            }
        }
        return false;
    }

    private int countLegacyVerticalDisposalRows(JSONObject rows) {
        int count = 0;
        for (String rowKey : rows.keySet()) {
            if (!StrUtil.isNumeric(rowKey)) {
                continue;
            }
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            String rowText = rowText(cells);
            if (cells != null && rowText.contains("□报废") && rowText.contains("□其他")) {
                count++;
            }
        }
        return count;
    }

    private boolean rowTextContains(JSONObject rows, String expectedText) {
        for (String rowKey : rows.keySet()) {
            if (!StrUtil.isNumeric(rowKey)) {
                continue;
            }
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells != null && rowText(cells).contains(expectedText)) {
                return true;
            }
        }
        return false;
    }

    private boolean isLegacyMergedLossReportBodyCell(JSONObject cell) {
        if (cell == null) {
            return false;
        }
        String text = StrUtil.blankToDefault(cell.getString("text"), "");
        int colSpan = resolveJsonCellColSpan(cell);
        return colSpan >= 4
                && text.contains("损耗描述")
                && text.contains("不合格日期")
                && text.contains("工序名称")
                && text.contains("不合格数量")
                && text.contains("不合格原因")
                && text.contains("处置方式")
                && text.contains("生产人员/日期")
                && text.contains("检验人员")
                && text.contains("确认/日期")
                && text.contains("□报废")
                && text.contains("□其他");
    }

    private MesProBatchRecordParsedTable toLegacyLossReportParsedTable(MesProBatchRecordReportDO metadata,
                                                                       JSONObject root) {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        JSONObject rowsObject = root.getJSONObject("rows");
        rowsObject.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(Integer::valueOf)
                .sorted()
                .forEach(rowIndex -> {
                    JSONObject rowObject = rowsObject.getJSONObject(String.valueOf(rowIndex));
                    List<MesProBatchRecordParsedCell> row = toLegacyLossReportParsedRow(rowObject);
                    if (isLossReportSemanticSourceRow(row)) {
                        rows.add(row);
                    }
                });
        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(metadata.getSourceTableIndex())
                .tableTitle(metadata.getReportName())
                .rowCount(rows.size())
                .columnCount(resolveLegacyParsedColumnCount(rows))
                .columnWidths(readLegacyColumnWidths(root))
                .preserveSourceGrid(Boolean.TRUE)
                .rows(rows)
                .build();
    }

    private MesProBatchRecordParsedTable toLegacyVerticalLossReportParsedTable(MesProBatchRecordReportDO metadata,
                                                                               JSONObject root) {
        JSONObject rowsObject = root.getJSONObject("rows");
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        List<MesProBatchRecordParsedCell> metadataRow = firstLegacyRowContaining(rowsObject, "产品名称");
        if (metadataRow != null) {
            rows.add(metadataRow);
        }
        int fullWidth = resolveLegacyFullWidth(root);
        int disposalLineCount = Math.max(1, countLegacyVerticalDisposalRows(rowsObject));
        rows.add(List.of(MesProBatchRecordParsedCell.builder()
                .text(buildLegacyVerticalLossReportBodyText(disposalLineCount))
                .rowSpan(1)
                .colSpan(LOSS_REPORT_COLUMN_COUNT)
                .widthPx(fullWidth)
                .heightPx(220)
                .build()));
        rows.add(List.of(MesProBatchRecordParsedCell.builder()
                .text("批准人/日期：")
                .rowSpan(1)
                .colSpan(LOSS_REPORT_COLUMN_COUNT)
                .widthPx(fullWidth)
                .heightPx(48)
                .build()));
        List<MesProBatchRecordParsedCell> footerRow = firstLegacyRowStartingWith(rowsObject, "生效日期");
        if (footerRow != null) {
            rows.add(footerRow);
        }
        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(metadata.getSourceTableIndex())
                .tableTitle(metadata.getReportName())
                .rowCount(rows.size())
                .columnCount(LOSS_REPORT_COLUMN_COUNT)
                .columnWidths(readLegacyColumnWidths(root))
                .preserveSourceGrid(Boolean.TRUE)
                .rows(rows)
                .build();
    }

    private List<MesProBatchRecordParsedCell> firstLegacyRowContaining(JSONObject rowsObject, String expectedText) {
        return firstLegacyRowMatching(rowsObject, expectedText, false);
    }

    private List<MesProBatchRecordParsedCell> firstLegacyRowStartingWith(JSONObject rowsObject, String expectedText) {
        return firstLegacyRowMatching(rowsObject, expectedText, true);
    }

    private List<MesProBatchRecordParsedCell> firstLegacyRowMatching(JSONObject rowsObject, String expectedText,
                                                                    boolean startsWith) {
        if (rowsObject == null) {
            return null;
        }
        return rowsObject.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(Integer::valueOf)
                .sorted()
                .map(rowIndex -> toLegacyLossReportParsedRow(rowsObject.getJSONObject(String.valueOf(rowIndex))))
                .filter(row -> startsWith
                        ? rowText(row).startsWith(expectedText)
                        : rowText(row).contains(expectedText))
                .findFirst()
                .orElse(null);
    }

    private String buildLegacyVerticalLossReportBodyText(int disposalLineCount) {
        StringBuilder text = new StringBuilder("""
                损耗描述：
                不合格日期
                工序名称
                不合格数量
                不合格原因
                处置方式
                生产人员/日期
                检验人员
                确认/日期
                """);
        for (int index = 0; index < disposalLineCount; index++) {
            text.append("\n□报废   □其他：______________");
        }
        return text.toString();
    }

    private List<MesProBatchRecordParsedCell> toLegacyLossReportParsedRow(JSONObject rowObject) {
        JSONObject cells = rowObject == null ? null : rowObject.getJSONObject("cells");
        if (cells == null) {
            return List.of();
        }
        List<MesProBatchRecordParsedCell> row = new ArrayList<>();
        cells.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(Integer::valueOf)
                .sorted()
                .forEach(columnIndex -> row.add(toLegacyLossReportParsedCell(
                        cells.getJSONObject(String.valueOf(columnIndex)), columnIndex)));
        return row;
    }

    private MesProBatchRecordParsedCell toLegacyLossReportParsedCell(JSONObject cell, int columnIndex) {
        return MesProBatchRecordParsedCell.builder()
                .text(cell == null ? "" : StrUtil.blankToDefault(cell.getString("text"), ""))
                .rowSpan(resolveJsonCellRowSpan(cell))
                .colSpan(resolveJsonCellColSpan(cell))
                .columnIndex(columnIndex)
                .logicalColumnIndex(columnIndex)
                .logicalColSpan(resolveJsonCellColSpan(cell))
                .bold(cell != null && Boolean.TRUE.equals(cell.getBoolean("bold")))
                .fontSize(resolveJsonCellFontSize(cell))
                .horizontalAlign(cell == null ? "center" : StrUtil.blankToDefault(cell.getString("align"), "center"))
                .verticalAlign(cell == null ? "middle" : StrUtil.blankToDefault(cell.getString("valign"), "middle"))
                .widthPx(resolveJsonCellWidthPx(cell))
                .heightPx(resolveJsonCellHeightPx(cell))
                .fillable(cell != null && cell.containsKey("fillForm"))
                .inputType(MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT)
                .build();
    }

    private boolean isLossReportSemanticSourceRow(List<MesProBatchRecordParsedCell> row) {
        String rowText = rowText(row);
        return rowText.contains("产品名称")
                || rowText.contains("损耗描述")
                || rowText.contains("批准人")
                || rowText.startsWith("生效日期")
                || rowText.startsWith("打印日期");
    }

    private String rowText(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (MesProBatchRecordParsedCell cell : row) {
            text.append(textOf(cell));
        }
        return text.toString();
    }

    private int resolveJsonCellRowSpan(JSONObject cell) {
        JSONArray merge = cell == null ? null : cell.getJSONArray("merge");
        return merge == null || merge.isEmpty() ? 1 : merge.getIntValue(0) + 1;
    }

    private int resolveJsonCellColSpan(JSONObject cell) {
        JSONArray merge = cell == null ? null : cell.getJSONArray("merge");
        return merge == null || merge.size() < 2 ? 1 : merge.getIntValue(1) + 1;
    }

    private int resolveJsonCellFontSize(JSONObject cell) {
        Integer fontSize = cell == null ? null : cell.getInteger("fontSize");
        return fontSize == null || fontSize <= 0 ? 10 : fontSize;
    }

    private int resolveJsonCellWidthPx(JSONObject cell) {
        Integer width = cell == null ? null : cell.getInteger("width");
        return width == null || width <= 0 ? 960 : width;
    }

    private int resolveJsonCellHeightPx(JSONObject cell) {
        Integer height = cell == null ? null : cell.getInteger("height");
        return height == null || height <= 0 ? 36 : height;
    }

    private int resolveLegacyParsedColumnCount(List<List<MesProBatchRecordParsedCell>> rows) {
        return rows.stream()
                .mapToInt(row -> row.stream().mapToInt(cell -> Math.max(1, cell.getColSpan())).sum())
                .max()
                .orElse(1);
    }

    private int resolveLegacyFullWidth(JSONObject root) {
        return readLegacyColumnWidths(root).stream()
                .filter(width -> width != null && width > 0)
                .mapToInt(Integer::intValue)
                .sum();
    }

    private List<Integer> readLegacyColumnWidths(JSONObject root) {
        JSONObject cols = root.getJSONObject("cols");
        if (cols == null) {
            return List.of();
        }
        int len = cols.getIntValue("len");
        List<Integer> widths = new ArrayList<>();
        for (int columnIndex = 0; columnIndex < len; columnIndex++) {
            JSONObject col = cols.getJSONObject(String.valueOf(columnIndex));
            int width = col == null ? 120 : col.getIntValue("width");
            widths.add(width <= 0 ? 120 : width);
        }
        return widths;
    }

    private JSONObject cellAt(JSONObject rows, int rowIndex, int columnIndex) {
        JSONObject row = rows == null ? null : rows.getJSONObject(String.valueOf(rowIndex));
        JSONObject cells = row == null ? null : row.getJSONObject("cells");
        return cells == null ? null : cells.getJSONObject(String.valueOf(columnIndex));
    }

    private String cellText(JSONObject cell) {
        return cell == null ? "" : StrUtil.blankToDefault(cell.getString("text"), "").trim();
    }

    private String rowText(JSONObject cells) {
        if (cells == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        cells.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(Integer::valueOf)
                .sorted()
                .forEach(columnIndex -> text.append(cellText(cells.getJSONObject(String.valueOf(columnIndex)))));
        return text.toString();
    }
}
