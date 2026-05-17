package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class TmpPrintBatchRecordTableTest {

    @Test
    void printTable() throws Exception {
        Path source = Path.of("C:\\Users\\BJB110\\Desktop\\2\\2\\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc");
        byte[] bytes = Files.readAllBytes(source);
        MesProBatchRecordDocParser parser = new MesProBatchRecordDocParser();
        List<MesProBatchRecordParsedTable> tables = parser.parse(bytes);
        MesProBatchRecordParsedTable table = new MesProBatchRecordReportLayoutCalibrator().calibrate(tables.get(1));
        StringBuilder builder = new StringBuilder();
        builder.append("tableTitle=").append(table.getTableTitle()).append('\n');
        builder.append("rowCount=").append(table.getRowCount()).append('\n');
        builder.append("columnCount=").append(table.getColumnCount()).append('\n');
        for (int rowIndex = 0; rowIndex < table.getRows().size(); rowIndex++) {
            builder.append("ROW ").append(rowIndex + 1).append(':').append('\n');
            List<MesProBatchRecordParsedCell> row = table.getRows().get(rowIndex);
            for (int cellIndex = 0; cellIndex < row.size(); cellIndex++) {
                MesProBatchRecordParsedCell cell = row.get(cellIndex);
                builder.append("  CELL ").append(cellIndex + 1)
                        .append(" rs=").append(cell.getRowSpan())
                        .append(" cs=").append(cell.getColSpan())
                        .append(" text=").append(cell.getText().replace("\r", "\\r").replace("\n", "\\n"))
                        .append('\n');
            }
        }
        System.out.write(builder.toString().getBytes(StandardCharsets.UTF_8));
    }
}
