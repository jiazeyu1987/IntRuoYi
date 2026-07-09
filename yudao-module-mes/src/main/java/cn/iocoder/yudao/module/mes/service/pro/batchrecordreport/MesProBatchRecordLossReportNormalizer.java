package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public class MesProBatchRecordLossReportNormalizer {

    private static final int MIN_COLUMN_WIDTH_PX = 72;
    private static final int LOSS_REPORT_COLUMN_COUNT = 8;
    private static final String LOSS_REPORT_DISPOSAL_LABEL_TEXT = "□报废   □其他：";

    public boolean isLossReportSourceTable(MesProBatchRecordParsedTable table) {
        return table != null && table.getRows() != null && !table.getRows().isEmpty()
                && tableContainsText(table, "产品名称")
                && tableContainsText(table, "型号规格")
                && tableContainsText(table, "批号")
                && tableContainsText(table, "生产数量")
                && tableContainsText(table, "损耗描述")
                && tableContainsText(table, "批准人");
    }

    public MesProBatchRecordParsedTable normalizeLossReportSourceTable(int templateIndex,
                                                                       MesProBatchRecordParsedTable sourceTable) {
        List<List<MesProBatchRecordParsedCell>> rows = expandLossReportSourceRows(sourceTable);
        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(templateIndex)
                .sourceTopLevelTableIndex(sourceTable.getSourceTopLevelTableIndex())
                .sourceSplitIndex(sourceTable.getSourceSplitIndex())
                .tableTitle(sourceTable.getTableTitle())
                .rowCount(rows.size())
                .columnCount(resolveColumnCount(rows))
                .columnWidths(sourceTable.getColumnWidths())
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
                labelCell("处置方式", 2, width * 2 / LOSS_REPORT_COLUMN_COUNT, 44),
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
        row.add(staticTextCell(LOSS_REPORT_DISPOSAL_LABEL_TEXT, 1, width / LOSS_REPORT_COLUMN_COUNT, 32));
        row.add(fillableCell("", 1, width / LOSS_REPORT_COLUMN_COUNT, 32,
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
                fillableCell("", 6, width * 6 / LOSS_REPORT_COLUMN_COUNT, height,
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
}
