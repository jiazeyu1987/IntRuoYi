package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Component
@RequiredArgsConstructor
@Slf4j
public class MesProBatchRecordRouteERecognizer implements MesProBatchRecordRouteRecognizer {

    public static final String ROUTE_KEY = MesProBatchRecordRecognitionRouteKeys.E;
    public static final int PILOT_TEMPLATE_TARGET = 15;

    private static final int DEFAULT_COLUMN_WIDTH_PX = 620;
    private static final int DEFAULT_ROW_HEIGHT_PX = 28;
    private static final int TABLE_PADDING_PX = 20;
    private static final int TITLE_HEIGHT_PX = 40;
    private static final int CELL_PADDING_X = 8;
    private static final int CELL_PADDING_Y = 6;
    private static final int MAX_RENDER_LINES = 6;
    private static final int MAX_RENDER_CHARS_PER_LINE = 28;
    private static final int BATCH_TEMPLATE_COUNT = 5;
    private static final int BATCH_SPACING_PX = 24;
    private static final String DEFAULT_TABLE_TITLE = "\u7535\u5b50\u6279\u8bb0\u5f55\u6a21\u677f";

    private final MesProBatchRecordDocParser docParser;
    private final MesProBatchRecordImageParser imageParser;

    @Override
    public String routeKey() {
        return ROUTE_KEY;
    }

    @Override
    public List<MesProBatchRecordParsedTable> recognize(Path sourcePath, byte[] sourceBytes, String originalFileName) {
        if (sourceBytes == null || sourceBytes.length == 0) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    "route_e_word_bytes_empty");
        }
        List<MesProBatchRecordParsedTable> sourceTables = docParser.parse(sourceBytes);
        if (sourceTables.size() != PILOT_TEMPLATE_TARGET) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    "route_e_expected_15_source_templates_actual_" + sourceTables.size());
        }
        log.info("Route E batch record recognition started, sourcePath={}, fileName={}, sourceTemplateCount={}",
                sourcePath, originalFileName, sourceTables.size());
        List<MesProBatchRecordParsedTable> recognizedTables = new ArrayList<>();
        for (int batchStart = 0; batchStart < sourceTables.size(); batchStart += BATCH_TEMPLATE_COUNT) {
            int batchEnd = Math.min(batchStart + BATCH_TEMPLATE_COUNT, sourceTables.size());
            List<MesProBatchRecordParsedTable> sourceBatch = sourceTables.subList(batchStart, batchEnd);
            byte[] imageBytes = renderBatchPng(sourceBatch, batchStart + 1);
            log.info("Route E rendered summary batch, batchStartTemplateIndex={}, batchTemplateCount={}, sizeBytes={}",
                    batchStart + 1, sourceBatch.size(), imageBytes.length);
            List<MesProBatchRecordParsedTable> imageTables = imageParser.parse(
                    buildRenderedBatchFileName(originalFileName, batchStart + 1, batchEnd), imageBytes);
            if (imageTables.size() != sourceBatch.size()) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID,
                        "route_e_expected_batch_table_count_" + sourceBatch.size() + "_actual_" + imageTables.size()
                                + "_batch_start_" + (batchStart + 1));
            }
            for (int batchOffset = 0; batchOffset < imageTables.size(); batchOffset++) {
                int templateIndex = batchStart + batchOffset + 1;
                MesProBatchRecordParsedTable recognized = imageTables.get(batchOffset);
                if (recognized.getRows() == null || recognized.getRows().isEmpty()) {
                    throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID,
                            "route_e_template_rows_empty_" + templateIndex);
                }
                recognizedTables.add(MesProBatchRecordParsedTable.builder()
                        .sourceTableIndex(templateIndex)
                        .tableTitle(StrUtil.blankToDefault(recognized.getTableTitle(), "").trim())
                        .rowCount(recognized.getRowCount())
                        .columnCount(recognized.getColumnCount())
                        .rows(recognized.getRows())
                        .build());
            }
        }
        if (recognizedTables.size() != PILOT_TEMPLATE_TARGET) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID,
                    "route_e_expected_15_recognized_templates_actual_" + recognizedTables.size());
        }
        log.info("Route E batch record recognition finished, fileName={}, recognizedTemplateCount={}",
                originalFileName, recognizedTables.size());
        return recognizedTables;
    }

    protected byte[] renderTemplatePng(MesProBatchRecordParsedTable sourceTable, int templateIndex) {
        RenderPlan renderPlan = buildSummaryRenderPlan(sourceTable, templateIndex);
        int[] columnWidths = renderPlan.columnWidths();
        int[] rowHeights = renderPlan.rowHeights();
        int imageWidth = TABLE_PADDING_PX * 2 + Arrays.stream(columnWidths).sum();
        int imageHeight = TABLE_PADDING_PX * 2 + TITLE_HEIGHT_PX + Arrays.stream(rowHeights).sum();
        BufferedImage image = new BufferedImage(Math.max(imageWidth, 1), Math.max(imageHeight, 1),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());

            int tableLeft = TABLE_PADDING_PX;
            int titleTop = TABLE_PADDING_PX;
            int titleWidth = Arrays.stream(columnWidths).sum();
            drawTitle(graphics, renderPlan.tableTitle(), tableLeft, titleTop, titleWidth, TITLE_HEIGHT_PX);

            int[] columnOffsets = buildOffsets(columnWidths, tableLeft);
            int[] rowOffsets = buildOffsets(rowHeights, titleTop + TITLE_HEIGHT_PX);
            for (RenderedCellPlacement placement : renderPlan.placements()) {
                drawCell(graphics, placement, columnOffsets, rowOffsets, columnWidths, rowHeights);
            }
        } finally {
            graphics.dispose();
        }

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", outputStream);
            return outputStream.toByteArray();
        } catch (IOException ex) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    "route_e_render_png_failed_template_" + templateIndex + ":" + ex.getMessage());
        }
    }

    protected byte[] renderBatchPng(List<MesProBatchRecordParsedTable> batchTables, int batchStartTemplateIndex) {
        List<BufferedImage> images = new ArrayList<>();
        int batchWidth = 0;
        int batchHeight = 0;
        for (int index = 0; index < batchTables.size(); index++) {
            byte[] bytes = renderTemplatePng(batchTables.get(index), batchStartTemplateIndex + index);
            BufferedImage image = decodePng(bytes, batchStartTemplateIndex + index);
            images.add(image);
            batchWidth = Math.max(batchWidth, image.getWidth());
            batchHeight += image.getHeight();
            if (index > 0) {
                batchHeight += BATCH_SPACING_PX;
            }
        }
        BufferedImage batchImage = new BufferedImage(Math.max(batchWidth, 1), Math.max(batchHeight, 1),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = batchImage.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, batchImage.getWidth(), batchImage.getHeight());
            int top = 0;
            for (BufferedImage image : images) {
                graphics.drawImage(image, 0, top, null);
                top += image.getHeight() + BATCH_SPACING_PX;
            }
        } finally {
            graphics.dispose();
        }
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(batchImage, "png", outputStream);
            return outputStream.toByteArray();
        } catch (IOException ex) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    "route_e_render_batch_png_failed_template_" + batchStartTemplateIndex + ":" + ex.getMessage());
        }
    }

    private RenderPlan buildSummaryRenderPlan(MesProBatchRecordParsedTable table, int templateIndex) {
        List<List<MesProBatchRecordParsedCell>> rows = table.getRows();
        if (rows == null || rows.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    "route_e_source_rows_empty_template_" + templateIndex);
        }
        List<String> summaryLines = buildSummaryLines(rows);
        int rowCount = Math.max(1, summaryLines.size());
        int[] rowHeights = new int[rowCount];
        Arrays.fill(rowHeights, DEFAULT_ROW_HEIGHT_PX);
        List<RenderedCellPlacement> placements = new ArrayList<>();
        for (int rowIndex = 0; rowIndex < summaryLines.size(); rowIndex++) {
            String line = summaryLines.get(rowIndex);
            placements.add(new RenderedCellPlacement(
                    MesProBatchRecordParsedCell.builder()
                            .text(line)
                            .rowSpan(1)
                            .colSpan(1)
                            .bold(rowIndex == 0)
                            .fontSize(rowIndex == 0 ? 14 : 12)
                            .horizontalAlign("left")
                            .verticalAlign("middle")
                            .widthPx(DEFAULT_COLUMN_WIDTH_PX)
                            .heightPx(DEFAULT_ROW_HEIGHT_PX)
                            .build(),
                    rowIndex,
                    0,
                    1,
                    1
            ));
        }
        int[] columnWidths = new int[]{DEFAULT_COLUMN_WIDTH_PX};
        return new RenderPlan(resolveTableTitle(table), columnWidths, rowHeights, placements);
    }

    private void drawTitle(Graphics2D graphics, String title, int left, int top, int width, int height) {
        graphics.setColor(new Color(236, 240, 245));
        graphics.fillRect(left, top, width, height);
        graphics.setColor(new Color(160, 174, 192));
        graphics.drawRect(left, top, width, height);
        Font titleFont = new Font(Font.SANS_SERIF, Font.BOLD, 20);
        graphics.setFont(titleFont);
        FontMetrics metrics = graphics.getFontMetrics(titleFont);
        String text = StrUtil.blankToDefault(title, DEFAULT_TABLE_TITLE);
        int textX = left + CELL_PADDING_X;
        int textY = top + Math.max((height - metrics.getHeight()) / 2 + metrics.getAscent(), metrics.getAscent() + 4);
        graphics.setColor(new Color(31, 41, 55));
        graphics.drawString(text, textX, textY);
    }

    private void drawCell(Graphics2D graphics, RenderedCellPlacement placement, int[] columnOffsets, int[] rowOffsets,
                          int[] columnWidths, int[] rowHeights) {
        int x = columnOffsets[placement.columnIndex()];
        int y = rowOffsets[placement.rowIndex()];
        int width = spanSize(columnWidths, placement.columnIndex(), placement.colSpan());
        int height = spanSize(rowHeights, placement.rowIndex(), placement.rowSpan());

        graphics.setColor(Color.WHITE);
        graphics.fillRect(x, y, width, height);
        graphics.setColor(new Color(148, 163, 184));
        graphics.setStroke(new BasicStroke(1f));
        graphics.drawRect(x, y, width, height);

        MesProBatchRecordParsedCell cell = placement.sourceCell();
        int fontSize = Math.max(10, cell.getFontSize());
        Font font = new Font(Font.SANS_SERIF, cell.isBold() ? Font.BOLD : Font.PLAIN, fontSize);
        graphics.setFont(font);
        graphics.setColor(new Color(15, 23, 42));
        FontMetrics metrics = graphics.getFontMetrics(font);
        int contentWidth = Math.max(12, width - CELL_PADDING_X * 2);
        List<String> lines = wrapLines(cell.getText(), metrics, contentWidth);
        int lineHeight = metrics.getHeight();
        int textBlockHeight = Math.max(lineHeight, lines.size() * lineHeight);
        int baseline = y + resolveTextTop(height, textBlockHeight, cell.getVerticalAlign()) + metrics.getAscent();
        for (String line : lines) {
            int textX = resolveTextLeft(x, width, metrics.stringWidth(line), cell.getHorizontalAlign());
            graphics.drawString(line, textX, baseline);
            baseline += lineHeight;
        }
    }

    private int[] buildOffsets(int[] sizes, int start) {
        int[] offsets = new int[sizes.length];
        int cursor = start;
        for (int index = 0; index < sizes.length; index++) {
            offsets[index] = cursor;
            cursor += sizes[index];
        }
        return offsets;
    }

    private int spanSize(int[] sizes, int startIndex, int span) {
        int total = 0;
        for (int index = 0; index < span && startIndex + index < sizes.length; index++) {
            total += sizes[startIndex + index];
        }
        return total;
    }

    private List<String> buildSummaryLines(List<List<MesProBatchRecordParsedCell>> rows) {
        List<String> lines = new ArrayList<>();
        boolean truncated = false;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            List<String> parts = new ArrayList<>();
            for (MesProBatchRecordParsedCell cell : row) {
                String text = Objects.toString(cell.getText(), "").replaceAll("\\s+", " ").trim();
                if (!text.isBlank()) {
                    parts.add(text);
                }
            }
            if (!parts.isEmpty()) {
                lines.add(truncateLine(String.join(" | ", parts)));
            }
            if (lines.size() >= MAX_RENDER_LINES) {
                truncated = true;
                break;
            }
        }
        if (lines.isEmpty()) {
            lines.add(resolveTableTitle(MesProBatchRecordParsedTable.builder().tableTitle("").rows(rows).build()));
        }
        if (truncated && !lines.isEmpty()) {
            int lastIndex = lines.size() - 1;
            lines.set(lastIndex, truncateLine(lines.get(lastIndex) + " ..."));
        }
        return lines;
    }

    private String truncateLine(String text) {
        String normalized = Objects.toString(text, "").replaceAll("\\s+", " ").trim();
        if (normalized.length() <= MAX_RENDER_CHARS_PER_LINE) {
            return normalized;
        }
        return normalized.substring(0, MAX_RENDER_CHARS_PER_LINE) + "...";
    }

    private List<String> wrapLines(String text, FontMetrics metrics, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String normalized = Objects.toString(text, "").replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.isBlank()) {
            lines.add("");
            return lines;
        }
        for (String paragraph : normalized.split("\n", -1)) {
            if (paragraph.isEmpty()) {
                lines.add("");
                continue;
            }
            StringBuilder current = new StringBuilder();
            for (int index = 0; index < paragraph.length(); index++) {
                char ch = paragraph.charAt(index);
                String candidate = current + String.valueOf(ch);
                if (!current.isEmpty() && metrics.stringWidth(candidate) > maxWidth) {
                    lines.add(current.toString());
                    current.setLength(0);
                    if (!Character.isWhitespace(ch)) {
                        current.append(ch);
                    }
                } else {
                    current.append(ch);
                }
            }
            if (!current.isEmpty()) {
                lines.add(current.toString());
            }
        }
        if (lines.isEmpty()) {
            lines.add("");
        }
        return lines;
    }

    private int resolveTextTop(int cellHeight, int textBlockHeight, String verticalAlign) {
        if ("top".equalsIgnoreCase(verticalAlign)) {
            return CELL_PADDING_Y;
        }
        if ("bottom".equalsIgnoreCase(verticalAlign)) {
            return Math.max(CELL_PADDING_Y, cellHeight - textBlockHeight - CELL_PADDING_Y);
        }
        return Math.max(CELL_PADDING_Y, (cellHeight - textBlockHeight) / 2);
    }

    private int resolveTextLeft(int cellX, int cellWidth, int textWidth, String horizontalAlign) {
        if ("center".equalsIgnoreCase(horizontalAlign)) {
            return cellX + Math.max(CELL_PADDING_X, (cellWidth - textWidth) / 2);
        }
        if ("right".equalsIgnoreCase(horizontalAlign)) {
            return cellX + Math.max(CELL_PADDING_X, cellWidth - textWidth - CELL_PADDING_X);
        }
        return cellX + CELL_PADDING_X;
    }

    private String buildRenderedFileName(String originalFileName, int templateIndex) {
        String baseName = Objects.toString(originalFileName, "").trim();
        if (baseName.toLowerCase(Locale.ROOT).endsWith(".doc")) {
            baseName = baseName.substring(0, baseName.length() - 4);
        }
        if (baseName.isBlank()) {
            baseName = "batch-record-route-e";
        }
        String safeBaseName = baseName.replaceAll("[\\\\/:*?\"<>|]", "_");
        return safeBaseName + "-route-e-template-" + String.format("%02d", templateIndex) + ".png";
    }

    private String buildRenderedBatchFileName(String originalFileName, int startTemplateIndex, int endTemplateIndex) {
        String baseName = Objects.toString(originalFileName, "").trim();
        if (baseName.toLowerCase(Locale.ROOT).endsWith(".doc")) {
            baseName = baseName.substring(0, baseName.length() - 4);
        }
        if (baseName.isBlank()) {
            baseName = "batch-record-route-e";
        }
        String safeBaseName = baseName.replaceAll("[\\\\/:*?\"<>|]", "_");
        return safeBaseName + "-route-e-batch-" + String.format("%02d", startTemplateIndex)
                + "-" + String.format("%02d", endTemplateIndex) + ".png";
    }

    private BufferedImage decodePng(byte[] bytes, int templateIndex) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new IOException("decoded_image_null");
            }
            return image;
        } catch (IOException ex) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    "route_e_decode_png_failed_template_" + templateIndex + ":" + ex.getMessage());
        }
    }

    private String resolveTableTitle(MesProBatchRecordParsedTable table) {
        String title = Objects.toString(table.getTableTitle(), "").trim();
        if (!title.isBlank()) {
            return title;
        }
        for (List<MesProBatchRecordParsedCell> row : table.getRows()) {
            for (MesProBatchRecordParsedCell cell : row) {
                String text = Objects.toString(cell.getText(), "").trim();
                if (!text.isBlank()) {
                    return text;
                }
            }
        }
        return DEFAULT_TABLE_TITLE;
    }

    private int sizeOf(List<?> items) {
        return items == null ? 0 : items.size();
    }

    private record RenderPlan(String tableTitle, int[] columnWidths, int[] rowHeights,
                              List<RenderedCellPlacement> placements) {
    }

    private record RenderedCellPlacement(MesProBatchRecordParsedCell sourceCell, int rowIndex, int columnIndex,
                                         int rowSpan, int colSpan) {
    }
}
