package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Common fillable-pattern rules shared by form profiles.
 */
public final class MesProBatchRecordFillablePatternSupport {

    private static final int MIN_COLUMN_WIDTH_PX = 72;
    private static final Pattern TRAILING_UNDERLINE_PATTERN = Pattern.compile("[_＿—\\-－─]{3,}\\s*$");

    private MesProBatchRecordFillablePatternSupport() {
    }

    public static boolean hasTrailingUnderlineFillable(String text) {
        return TRAILING_UNDERLINE_PATTERN.matcher(StrUtil.blankToDefault(text, "")).find();
    }

    public static String removeTrailingUnderline(String text) {
        return TRAILING_UNDERLINE_PATTERN.matcher(StrUtil.blankToDefault(text, "")).replaceFirst("");
    }

    public static List<MesProBatchRecordParsedCell> splitTrailingUnderlineFillable(String text,
                                                                                  int totalWidthPx,
                                                                                  int heightPx,
                                                                                  String inputType) {
        if (!hasTrailingUnderlineFillable(text)) {
            throw new IllegalArgumentException("text does not contain a trailing underline fillable area");
        }
        String labelText = removeTrailingUnderline(text);
        List<String> checkboxLabels = splitUncheckedCheckboxChoiceLabels(labelText);
        if (checkboxLabels.size() > 1) {
            int labelWidth = Math.max(MIN_COLUMN_WIDTH_PX, totalWidthPx / (checkboxLabels.size() + 1));
            int fillableWidth = Math.max(MIN_COLUMN_WIDTH_PX, totalWidthPx - labelWidth * checkboxLabels.size());
            List<MesProBatchRecordParsedCell> cells = new ArrayList<>();
            checkboxLabels.forEach(label -> cells.add(staticCheckboxChoiceCell(label, labelWidth, heightPx)));
            cells.add(fillableUnderlineCell(fillableWidth, heightPx, inputType));
            return cells;
        }
        int labelWidth = Math.max(MIN_COLUMN_WIDTH_PX, totalWidthPx / 2);
        int fillableWidth = Math.max(MIN_COLUMN_WIDTH_PX, totalWidthPx - labelWidth);
        return List.of(
                staticInlineLabelCell(labelText, labelWidth, heightPx),
                fillableUnderlineCell(fillableWidth, heightPx, inputType)
        );
    }

    private static List<String> splitUncheckedCheckboxChoiceLabels(String text) {
        String normalized = StrUtil.blankToDefault(text, "")
                .replace('\r', ' ')
                .replace('\n', ' ')
                .replaceAll("\\s+", " ")
                .trim();
        if (normalized.isBlank() || !startsWithUncheckedCheckboxMarker(normalized)) {
            return List.of();
        }
        List<Integer> markerIndexes = uncheckedCheckboxMarkerIndexes(normalized);
        if (markerIndexes.size() <= 1) {
            return List.of();
        }
        List<String> labels = new ArrayList<>();
        for (int index = 0; index < markerIndexes.size(); index++) {
            int start = markerIndexes.get(index);
            int end = index + 1 < markerIndexes.size() ? markerIndexes.get(index + 1) : normalized.length();
            String label = normalized.substring(start, end).trim();
            if (!label.isBlank()) {
                labels.add(label);
            }
        }
        return labels;
    }

    private static boolean startsWithUncheckedCheckboxMarker(String text) {
        return text.startsWith("□") || text.startsWith("☐");
    }

    private static List<Integer> uncheckedCheckboxMarkerIndexes(String text) {
        List<Integer> indexes = new ArrayList<>();
        for (int offset = 0; offset < text.length(); ) {
            int codePoint = text.codePointAt(offset);
            if (codePoint == '□' || codePoint == '☐') {
                indexes.add(offset);
            }
            offset += Character.charCount(codePoint);
        }
        return indexes;
    }

    private static MesProBatchRecordParsedCell staticCheckboxChoiceCell(String text, int widthPx, int heightPx) {
        return MesProBatchRecordParsedCell.builder()
                .text(StrUtil.blankToDefault(text, ""))
                .rowSpan(1)
                .colSpan(1)
                .widthPx(widthPx)
                .heightPx(heightPx)
                .bold(false)
                .horizontalAlign("center")
                .verticalAlign("middle")
                .build();
    }

    private static MesProBatchRecordParsedCell staticInlineLabelCell(String text, int widthPx, int heightPx) {
        return MesProBatchRecordParsedCell.builder()
                .text(StrUtil.blankToDefault(text, ""))
                .rowSpan(1)
                .colSpan(1)
                .widthPx(widthPx)
                .heightPx(heightPx)
                .bold(false)
                .horizontalAlign("right")
                .verticalAlign("middle")
                .build();
    }

    private static MesProBatchRecordParsedCell fillableUnderlineCell(int widthPx, int heightPx, String inputType) {
        return MesProBatchRecordParsedCell.builder()
                .text("")
                .rowSpan(1)
                .colSpan(1)
                .widthPx(widthPx)
                .heightPx(heightPx)
                .fillable(true)
                .placeholder("")
                .inputType(inputType)
                .horizontalAlign("left")
                .verticalAlign("middle")
                .build();
    }
}
