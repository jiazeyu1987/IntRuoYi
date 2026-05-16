package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

final class MesProBatchRecordTemplateLayoutRules {

    static final int TARGET_VIEWPORT_WIDTH_PX = 960;
    static final int TARGET_VIEWPORT_HEIGHT_PX = 560;
    static final int MIN_COLUMN_WIDTH_PX = 52;
    static final int MAX_COLUMN_WIDTH_PX = 88;
    static final int MIN_ROW_HEIGHT_PX = 22;
    static final int MAX_ROW_HEIGHT_PX = 32;
    static final int MIN_FONT_SIZE_PX = 9;
    static final int MAX_FONT_SIZE_PX = 12;
    static final int DEFAULT_FONT_SIZE_PX = 10;
    static final int DEFAULT_CELL_PADDING_X_PX = 6;
    static final int DEFAULT_CELL_PADDING_Y_PX = 4;
    static final String EDITABLE_PLACEHOLDER_TEXT = "\u8bf7\u586b\u5199";

    private MesProBatchRecordTemplateLayoutRules() {
    }

    static int resolveColumnWidthPx(int columnCount) {
        int safeCount = Math.max(columnCount, 1);
        int width = TARGET_VIEWPORT_WIDTH_PX / safeCount;
        return clamp(width, MIN_COLUMN_WIDTH_PX, MAX_COLUMN_WIDTH_PX);
    }

    static int resolveRowHeightPx(int rowCount) {
        int safeCount = Math.max(rowCount, 1);
        int height = TARGET_VIEWPORT_HEIGHT_PX / safeCount;
        return clamp(height, MIN_ROW_HEIGHT_PX, MAX_ROW_HEIGHT_PX);
    }

    static int resolveFontSizePx(int columnWidthPx, int rowHeightPx) {
        int byWidth = Math.max(1, columnWidthPx / 7);
        int byHeight = Math.max(1, rowHeightPx / 2);
        int fontSize = Math.min(byWidth, byHeight);
        if (fontSize <= 0) {
            fontSize = DEFAULT_FONT_SIZE_PX;
        }
        return clamp(fontSize, MIN_FONT_SIZE_PX, MAX_FONT_SIZE_PX);
    }

    static String normalizeCellText(String text) {
        return text == null ? "" : text.trim();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
