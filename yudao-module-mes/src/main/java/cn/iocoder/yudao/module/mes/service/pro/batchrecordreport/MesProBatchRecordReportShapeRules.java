package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

final class MesProBatchRecordReportShapeRules {

    static final int TARGET_RENDER_WIDTH_PX = 640;
    static final int SINGLE_PAGE_MAX_HEIGHT_PX = 820;
    static final int DEFAULT_FONT_SIZE = 9;
    static final int MAX_RENDER_FONT_SIZE = 10;
    static final int MIN_RENDER_FONT_SIZE = 8;
    static final int DEFAULT_ROW_HEIGHT = 28;
    static final int MIN_ROW_HEIGHT_PX = 20;
    static final int MAX_ROW_HEIGHT_PX = 36;
    static final int MIN_COLUMN_WIDTH_PX = 18;
    static final int MAX_COLUMN_WIDTH_PX = 72;
    static final int ESTIMATED_CELL_HORIZONTAL_PADDING = 8;
    static final int ESTIMATED_LINE_PADDING = 6;
    static final int DEFAULT_ROWS_LEN = 100;
    static final int DEFAULT_COLS_LEN = 100;
    static final String DEFAULT_HORIZONTAL_ALIGN = "center";
    static final String DEFAULT_VERTICAL_ALIGN = "middle";
    static final String DEFAULT_SHEET_NAME = "默认Sheet";
    static final String EMPTY_CELL_TEXT = " ";
    static final String EDITABLE_PLACEHOLDER_TEXT = "请填写";
    static final String INPUT_TYPE_INPUT = "Input";
    static final String INPUT_TYPE_TEXTAREA = "Textarea";

    private MesProBatchRecordReportShapeRules() {
    }

    static String normalizeRecognizedText(String text) {
        return text == null ? "" : text.trim();
    }

    static String normalizePaddingText() {
        return EMPTY_CELL_TEXT;
    }

    static int clampColumnWidth(int width) {
        return Math.max(MIN_COLUMN_WIDTH_PX, Math.min(MAX_COLUMN_WIDTH_PX, width));
    }

    static int clampFontSize(int fontSize, boolean bold) {
        int fallback = bold ? MAX_RENDER_FONT_SIZE : DEFAULT_FONT_SIZE;
        int resolved = fontSize <= 0 ? fallback : fontSize;
        int max = bold ? MAX_RENDER_FONT_SIZE : DEFAULT_FONT_SIZE;
        return Math.max(MIN_RENDER_FONT_SIZE, Math.min(max, resolved));
    }

    static int shrinkFontSize(int fontSize, boolean bold) {
        return clampFontSize(fontSize - 1, bold);
    }

    static int clampRowHeight(int height) {
        return Math.max(MIN_ROW_HEIGHT_PX, Math.min(MAX_ROW_HEIGHT_PX, height));
    }

    static int estimateRowHeight(String text, int effectiveWidth, int fontSize) {
        if (text == null || text.isBlank()) {
            return DEFAULT_ROW_HEIGHT;
        }
        int availableWidth = Math.max(effectiveWidth - ESTIMATED_CELL_HORIZONTAL_PADDING, MIN_COLUMN_WIDTH_PX);
        int effectiveFontSize = Math.max(1, fontSize);
        int charsPerLine = Math.max(1, availableWidth / effectiveFontSize);
        int visualLines = 0;
        for (String line : text.split("\\R", -1)) {
            int length = Math.max(line.trim().length(), 1);
            visualLines += Math.max(1, (int) Math.ceil(length / (double) charsPerLine));
        }
        int lineHeight = effectiveFontSize + ESTIMATED_LINE_PADDING;
        return clampRowHeight(Math.max(DEFAULT_ROW_HEIGHT, visualLines * lineHeight));
    }

    static String resolveHorizontalAlign(MesProBatchRecordParsedCell cell) {
        if (cell != null && cell.isBorderless()) {
            return cell.getHorizontalAlign() == null || cell.getHorizontalAlign().isBlank()
                    ? "left"
                    : cell.getHorizontalAlign();
        }
        if (cell != null && ("center".equalsIgnoreCase(cell.getHorizontalAlign())
                || "right".equalsIgnoreCase(cell.getHorizontalAlign()))) {
            return cell.getHorizontalAlign();
        }
        String text = cell == null || cell.getText() == null ? "" : cell.getText().trim();
        if (isNarrativeText(text)) {
            return "left";
        }
        return DEFAULT_HORIZONTAL_ALIGN;
    }

    static String resolveVerticalAlign() {
        return DEFAULT_VERTICAL_ALIGN;
    }

    static boolean isFillable(MesProBatchRecordParsedCell cell) {
        if (cell == null) {
            return false;
        }
        if (cell.isVisualBlank()) {
            return false;
        }
        return cell.isFillable() || cell.getText() == null || cell.getText().isBlank();
    }

    static String resolvePlaceholder(MesProBatchRecordParsedCell cell) {
        if (cell == null || cell.getPlaceholder() == null || cell.getPlaceholder().isBlank()) {
            return EDITABLE_PLACEHOLDER_TEXT;
        }
        return cell.getPlaceholder().trim();
    }

    static String resolveInputType(MesProBatchRecordParsedCell cell) {
        if (cell == null) {
            return INPUT_TYPE_INPUT;
        }
        if (INPUT_TYPE_TEXTAREA.equalsIgnoreCase(cell.getInputType())) {
            return INPUT_TYPE_TEXTAREA;
        }
        if (cell.getRowSpan() > 1 || cell.getHeightPx() >= 56) {
            return INPUT_TYPE_TEXTAREA;
        }
        return INPUT_TYPE_INPUT;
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
                || text.contains("、")
                || text.length() > 40;
    }
}
