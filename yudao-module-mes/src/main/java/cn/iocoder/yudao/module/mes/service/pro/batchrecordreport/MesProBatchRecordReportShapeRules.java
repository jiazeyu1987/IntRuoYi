package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

final class MesProBatchRecordReportShapeRules {

    static final int DEFAULT_FONT_SIZE = 10;
    static final int DEFAULT_ROW_HEIGHT = 37;
    static final int MIN_COLUMN_WIDTH_PX = 24;
    static final int MAX_COLUMN_WIDTH_PX = 100;
    static final int ESTIMATED_CELL_HORIZONTAL_PADDING = 12;
    static final int DEFAULT_ROWS_LEN = 100;
    static final int DEFAULT_COLS_LEN = 100;
    static final String DEFAULT_HORIZONTAL_ALIGN = "center";
    static final String DEFAULT_VERTICAL_ALIGN = "middle";
    static final String DEFAULT_SHEET_NAME = "默认Sheet";
    static final String EMPTY_CELL_TEXT = " ";

    private MesProBatchRecordReportShapeRules() {
    }

    static String normalizeText(String text) {
        return text == null || text.isBlank() ? EMPTY_CELL_TEXT : text;
    }

    static int clampColumnWidth(int width) {
        return Math.max(MIN_COLUMN_WIDTH_PX, Math.min(MAX_COLUMN_WIDTH_PX, width));
    }

    static int estimateRowHeight(String text, int effectiveWidth) {
        if (text == null || text.isBlank()) {
            return DEFAULT_ROW_HEIGHT;
        }
        int availableWidth = Math.max(effectiveWidth - ESTIMATED_CELL_HORIZONTAL_PADDING, MIN_COLUMN_WIDTH_PX);
        int charsPerLine = Math.max(1, availableWidth / DEFAULT_FONT_SIZE);
        int visualLines = 0;
        for (String line : text.split("\\R", -1)) {
            int length = Math.max(line.trim().length(), 1);
            visualLines += Math.max(1, (int) Math.ceil(length / (double) charsPerLine));
        }
        return Math.max(DEFAULT_ROW_HEIGHT, visualLines * DEFAULT_ROW_HEIGHT);
    }

    static String resolveHorizontalAlign(MesProBatchRecordParsedCell cell) {
        String text = cell == null || cell.getText() == null ? "" : cell.getText().trim();
        if (isNarrativeText(text)) {
            return "left";
        }
        return DEFAULT_HORIZONTAL_ALIGN;
    }

    static String resolveVerticalAlign() {
        return DEFAULT_VERTICAL_ALIGN;
    }

    private static boolean isNarrativeText(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return text.startsWith("备注")
                || text.startsWith("检验方法")
                || text.startsWith("合格标准")
                || text.contains("工作场所")
                || text.contains("请洁净生产")
                || (text.contains("\n") && text.length() > 16)
                || text.contains("；")
                || text.contains("。")
                || text.contains("《")
                || text.contains("》")
                || text.length() > 40;
    }
}
