package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordDocParserTest {

    private static final Path PILOT_SAMPLE = Path.of(
            "C:\\Users\\BJB110\\Desktop\\2\\2\\RE-PP-ID-01\uFF08A 1\uFF09\u7403\u56CA\u6269\u5F20\u538B\u529B\u6CF5\u751F\u4EA7\u8BB0\u5F55(1).doc");

    private final MesProBatchRecordDocParser parser = new MesProBatchRecordDocParser();

    @Test
    void parsePilotSample_returnsAllTablesFromPilotDoc() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);

        List<MesProBatchRecordParsedTable> tables = parser.parse(bytes);

        assertEquals(11, tables.size());
        assertEquals(1, tables.get(0).getSourceTableIndex());
        assertEquals(11, tables.get(10).getSourceTableIndex());
        assertFalse(tables.get(0).getTableTitle().isBlank());
        assertTrue(tables.stream().allMatch(table -> !table.getRows().isEmpty()));
    }
}
