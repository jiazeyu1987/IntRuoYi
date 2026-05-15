package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordDocParserTest {

    private static final Path PILOT_SAMPLE = Path.of(
            "C:\\Users\\BJB110\\Desktop\\2\\2\\RE-PP-ID-01\uFF08A 1\uFF09\u7403\u56CA\u6269\u5F20\u538B\u529B\u6CF5\u751F\u4EA7\u8BB0\u5F55(1).doc");

    private final MesProBatchRecordDocParser parser = new MesProBatchRecordDocParser();

    @Test
    void parsePilotSample_returnsTemplatesFromPilotDoc() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);

        List<MesProBatchRecordParsedTable> tables = parser.parse(bytes);

        assertEquals(15, tables.size());
        assertEquals(1, tables.get(0).getSourceTableIndex());
        assertEquals(15, tables.get(14).getSourceTableIndex());
        assertFalse(tables.get(0).getTableTitle().isBlank());
        assertTrue(tables.stream().allMatch(table -> !table.getRows().isEmpty()));
        assertTrue(tables.stream().noneMatch(table -> "物料编码".equals(table.getTableTitle())));
        assertIterableEquals(List.of(
                "产品信息",
                "粗洗工序生产记录",
                "精洗工序生产记录",
                "清洗工序生产记录",
                "清洁工序生产记录",
                "组装Ⅰ工序生产记录",
                "光固Ⅰ工序生产记录",
                "硅化Ⅰ工序生产记录",
                "硅化Ⅱ工序生产记录",
                "组装Ⅱ工序生产记录",
                "检测工序生产记录",
                "光固Ⅱ工序生产记录",
                "单包装工序生产记录",
                "中包装工序生产记录",
                "大包装工序生产记录"
        ), tables.stream().map(MesProBatchRecordParsedTable::getTableTitle).collect(Collectors.toList()));
        assertIterableEquals(List.of(46, 19, 19, 37, 21, 17, 17, 19, 18, 19, 19, 19, 23, 17, 17),
                tables.stream().map(MesProBatchRecordParsedTable::getRowCount).collect(Collectors.toList()));
    }
}
