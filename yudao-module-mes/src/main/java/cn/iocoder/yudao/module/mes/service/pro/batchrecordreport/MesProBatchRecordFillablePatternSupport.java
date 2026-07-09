package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;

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
        int labelWidth = Math.max(MIN_COLUMN_WIDTH_PX, totalWidthPx / 2);
        int fillableWidth = Math.max(MIN_COLUMN_WIDTH_PX, totalWidthPx - labelWidth);
        return List.of(
                staticInlineLabelCell(labelText, labelWidth, heightPx),
                fillableUnderlineCell(fillableWidth, heightPx, inputType)
        );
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
