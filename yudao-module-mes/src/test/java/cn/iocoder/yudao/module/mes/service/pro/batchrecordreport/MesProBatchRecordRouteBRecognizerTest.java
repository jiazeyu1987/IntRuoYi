package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordRouteBRecognizerTest {

    private static final Path PILOT_SAMPLE = Path.of(
            "C:\\Users\\BJB110\\Desktop\\2\\2\\RE-PP-ID-01\uFF08A 1\uFF09\u7403\u56CA\u6269\u5F20\u538B\u529B\u6CF5\u751F\u4EA7\u8BB0\u5F55(1).doc");

    private static final List<String> EXPECTED_TITLES = List.of(
            "\u4ea7\u54c1\u4fe1\u606f",
            "\u7c97\u6d17\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7cbe\u6d17\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u6e05\u6d17\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u6e05\u6d01\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7ec4\u88c5\u2160\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u5149\u56fa\u2160\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7845\u5316\u2160\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7845\u5316\u2161\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7ec4\u88c5\u2161\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u68c0\u6d4b\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u5149\u56fa\u2161\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u5355\u5305\u88c5\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u4e2d\u5305\u88c5\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u5927\u5305\u88c5\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55"
    );

    private static final List<Integer> EXPECTED_ROW_COUNTS = List.of(
            46, 19, 19, 37, 21, 17, 17, 19, 18, 19, 19, 19, 23, 17, 17
    );

    @Test
    void recognizePilotSample_returnsFifteenBusinessTemplatesViaWordCom() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordRouteBRecognizer recognizer = new MesProBatchRecordRouteBRecognizer();

        List<MesProBatchRecordParsedTable> tables = recognizer.recognize(
                PILOT_SAMPLE,
                bytes,
                PILOT_SAMPLE.getFileName().toString());

        assertEquals(15, tables.size());
        assertEquals(1, tables.get(0).getSourceTableIndex());
        assertEquals(15, tables.get(14).getSourceTableIndex());
        assertIterableEquals(EXPECTED_TITLES,
                tables.stream().map(MesProBatchRecordParsedTable::getTableTitle).toList());
        assertIterableEquals(EXPECTED_ROW_COUNTS,
                tables.stream().map(MesProBatchRecordParsedTable::getRowCount).toList());
        assertTrue(tables.stream().allMatch(table -> !table.getRows().isEmpty()));
    }

    @Test
    void recognize_whenPythonCommandMissing_failFast() {
        MesProBatchRecordRouteBRecognizer recognizer = new MesProBatchRecordRouteBRecognizer(
                "__missing_route_b_python__",
                Path.of(System.getProperty("java.io.tmpdir")),
                5000L);

        ServiceException exception = assertThrows(ServiceException.class, () ->
                recognizer.recognize(PILOT_SAMPLE, new byte[]{1}, PILOT_SAMPLE.getFileName().toString()));

        assertEquals(PRO_BATCH_RECORD_REPORT_PARSE_FAILED.getCode(), exception.getCode());
        assertTrue(exception.getMessage().contains("route_b_python_process_start_failed"));
    }
}
